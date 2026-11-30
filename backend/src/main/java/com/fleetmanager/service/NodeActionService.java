package com.fleetmanager.service;

import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeAction;
import com.fleetmanager.repository.NodeActionRepository;
import com.fleetmanager.repository.NodeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class NodeActionService {

    private final NodeRepository nodeRepository;
    private final NodeActionRepository nodeActionRepository;
    private final JschRemoteSshClient remoteSshClient;

    private static final List<String> ALLOWED_COMMANDS = List.of(
            "df -h",
            "uptime",
            "free -m",
            "systemctl status fleet-agent"
    );

    public NodeActionService(NodeRepository nodeRepository,
                             NodeActionRepository nodeActionRepository,
                             RemoteSshClient remoteSshClient) {
        this.nodeRepository = nodeRepository;
        this.nodeActionRepository = nodeActionRepository;
        // We depend on the concrete JschRemoteSshClient because we need
        // executeWithResult(). The interface only exposes execute() (used by
        // the onboarding flow which needs fail-fast semantics). Remote Actions
        // need caller-controlled exit-code interpretation.
        this.remoteSshClient = (JschRemoteSshClient) remoteSshClient;
    }

    public List<NodeAction> getActionHistory(String nodeId) {
        return nodeActionRepository.findByNodeIdOrderByTimestampDesc(nodeId);
    }

    public NodeAction restartAgent(String nodeId, String requestedBy) {
        return executeAction(nodeId, "RESTART_AGENT",
                "systemctl restart fleet-agent.service", requestedBy, false);
    }

    public NodeAction rebootNode(String nodeId, String requestedBy) {
        // In a demo container topology there is no real init system, so
        // "sudo reboot" would fail immediately (no reboot binary, no PID 1).
        //
        // Instead we use the reboot-shim installed in demo-nodes/Dockerfile at
        // /usr/sbin/reboot — which stops the fleet-agent process and restarts
        // it after a short delay, giving a visible offline → online cycle.
        //
        // On a real Linux host (with a real /usr/sbin/reboot and systemd) the
        // same command path triggers an actual reboot. We detect which case we
        // are in by checking whether a real reboot binary exists:
        //   • If `command -v reboot` succeeds → run `sudo reboot` (real host).
        //   • If it fails → fall back to the shim at /usr/sbin/reboot.
        //   • If neither is available → record FAILED clearly so there is no
        //     silent misrepresentation.
        return executeAction(nodeId, "REBOOT", "__REBOOT__", requestedBy, true);
    }

    public NodeAction runCommand(String nodeId, String command, String requestedBy) {
        if (command == null || !ALLOWED_COMMANDS.contains(command.trim())) {
            throw new IllegalArgumentException("Command not allowed. Allowed commands are: " + ALLOWED_COMMANDS);
        }
        return executeAction(nodeId, "RUN_COMMAND", command.trim(), requestedBy, true);
    }

    // -------------------------------------------------------------------------
    // executeAction: always produces and persists a NodeAction row,
    // even if the target node does not exist — audit integrity must never
    // depend on whether the target node exists (BUG 2 fix).
    // -------------------------------------------------------------------------
    private NodeAction executeAction(String nodeId, String actionType,
                                     String command, String requestedBy,
                                     boolean captureOutput) {

        // Build the audit row immediately so we can persist it regardless of
        // whether the Node lookup succeeds.
        NodeAction action = new NodeAction();
        action.setNodeId(nodeId);
        action.setAction(actionType);
        action.setCommand("__REBOOT__".equals(command) ? "reboot" : command);
        action.setRequestedBy(requestedBy);

        // -------------------------------------------------------------------
        // BUG 2 fix: look up the node INSIDE try/catch and write an audit row
        // even when the node is not found, instead of throwing before any row
        // is created.
        // -------------------------------------------------------------------
        Optional<Node> nodeOpt = nodeRepository.findByNodeId(nodeId);
        if (nodeOpt.isEmpty()) {
            action.setResult("FAILED");
            action.setLog("Node " + nodeId + " not found in database. "
                    + "Ensure the node has been onboarded before executing remote actions.");
            log.warn("Remote action '{}' requested for non-existent node '{}'", actionType, nodeId);
            return nodeActionRepository.save(action);
        }

        Node node = nodeOpt.get();

        // -------------------------------------------------------------------
        // BUG 1 / BUG 4 fix: validate SSH credentials on the node row before
        // trying to connect. Heartbeat-only rows (created by NodeService
        // without going through onboarding) have null sshUsername, so SSH
        // would fail immediately with a misleading error. Surface a clear
        // FAILED audit entry instead.
        // -------------------------------------------------------------------
        if (node.getSshUsername() == null || node.getSshUsername().isBlank()) {
            action.setResult("FAILED");
            action.setLog("Node " + nodeId + " has no SSH credentials configured. "
                    + "Onboard the node via the Onboard page to enable remote actions.");
            log.warn("SSH action '{}' attempted on node '{}' which has no SSH credentials", actionType, nodeId);
            return nodeActionRepository.save(action);
        }

        try {
            String decryptedCredential = node.getSshCredential();

            // SSH private keys start with -----BEGIN; everything else is a password.
            String password = null;
            String privateKey = null;
            if (decryptedCredential != null && decryptedCredential.contains("-----BEGIN")) {
                privateKey = decryptedCredential;
            } else {
                password = decryptedCredential;
            }

            remoteSshClient.connect(
                    node.getIpAddress(),
                    node.getSshPort() != null ? (int) node.getSshPort() : 22,
                    node.getSshUsername(),
                    password,
                    privateKey);

            if ("__REBOOT__".equals(command)) {
                performReboot(action, captureOutput);
            } else {
                performCommand(action, command, captureOutput);
            }
        } catch (Exception e) {
            action.setResult("FAILED");
            action.setLog(e.getMessage());
        } finally {
            try {
                remoteSshClient.close();
            } catch (Exception ignored) {
            }
        }

        return nodeActionRepository.save(action);
    }

    // -------------------------------------------------------------------------
    // performCommand: executes a regular SSH command and interprets its exit
    // code according to LSB/systemd conventions.
    //
    // BUG 1 fix — "systemctl status <unit>" legitimately exits 3 when the unit
    // is inactive. Treating that as FAILED is wrong. Per LSB:
    //   0 = active (running)
    //   1 = dead with /var/run/*.pid file
    //   2 = dead with lock file
    //   3 = not running (stopped/inactive) — valid informational result
    //   4 = unknown
    // We treat 0 and 3 as SUCCESS for status queries; everything else FAILED.
    // -------------------------------------------------------------------------
    private void performCommand(NodeAction action, String command, boolean captureOutput) {
        JschRemoteSshClient.SshResult result = remoteSshClient.executeWithResult(command);

        boolean isStatusCheck = command.contains("systemctl") && command.contains("status");
        boolean succeeded;
        if (isStatusCheck) {
            // Exit 0 = active, exit 3 = inactive (but unit exists/is known).
            // Both are valid informational responses — not execution errors.
            succeeded = (result.exitStatus() == 0 || result.exitStatus() == 3);
        } else {
            succeeded = result.isSuccess();
        }

        if (succeeded) {
            action.setResult("SUCCESS");
            String output = result.combined();
            if (captureOutput) {
                action.setLog("exit=" + result.exitStatus() + "\n" + output);
            } else {
                action.setLog("Action executed successfully. exit=" + result.exitStatus());
            }
        } else {
            action.setResult("FAILED");
            action.setLog("Command exited with status " + result.exitStatus()
                    + "\n" + result.combined());
        }
    }

    // -------------------------------------------------------------------------
    // performReboot: implements a "reboot" that works on both real Linux hosts
    // and the demo-container topology (no real init system).
    //
    // Strategy:
    //   1. Try `command -v reboot` to test whether a reboot binary is in PATH.
    //   2. If found (exit 0), run `sudo reboot` — appropriate for a real host.
    //   3. If not found, try `/usr/sbin/reboot` directly — this is where the
    //      demo-nodes shim is installed (see demo-nodes/Dockerfile + reboot-shim.sh).
    //   4. If that also fails, record FAILED with a clear explanation (no silent
    //      misrepresentation).
    //
    // Expected demo behaviour: the shim stops and restarts fleet-agent after a
    // short delay, causing the node to appear OFFLINE briefly then come back
    // ONLINE within the heartbeat window.
    // -------------------------------------------------------------------------
    private void performReboot(NodeAction action, boolean captureOutput) {
        // Step 1: probe for a real reboot binary
        JschRemoteSshClient.SshResult probe = remoteSshClient.executeWithResult("command -v reboot");
        String rebootCmd;
        if (probe.isSuccess() && !probe.stdout().isBlank()) {
            // Real host with a reboot binary in PATH
            rebootCmd = "sudo reboot";
        } else {
            // Demo container: try the shim installed at /usr/sbin/reboot
            JschRemoteSshClient.SshResult shimCheck =
                    remoteSshClient.executeWithResult("test -x /usr/sbin/reboot");
            if (shimCheck.isSuccess()) {
                rebootCmd = "/usr/sbin/reboot";
            } else {
                // Neither real reboot nor shim found — report clearly
                action.setResult("FAILED");
                action.setLog("Reboot is not supported on this target: no reboot binary found "
                        + "in PATH and /usr/sbin/reboot shim is not present. "
                        + "On a real Linux host, ensure /sbin/reboot exists. "
                        + "For demo containers, ensure the reboot-shim is installed via Dockerfile.");
                log.warn("Reboot unsupported on node: no reboot binary and no shim");
                return;
            }
        }

        // Step 2: execute the reboot (it may disconnect SSH mid-flight on a real host)
        try {
            JschRemoteSshClient.SshResult result = remoteSshClient.executeWithResult(rebootCmd);
            // On a real host, the connection is lost before a response arrives —
            // exit code may be -1. That is not a failure; the machine is rebooting.
            // On the demo shim, exit 0 means the restart cycle started.
            boolean realHostReboot = (result.exitStatus() == -1 || result.exitStatus() == 0);
            if (realHostReboot) {
                action.setResult("SUCCESS");
                action.setLog("Reboot initiated via '" + rebootCmd + "'. "
                        + "exit=" + result.exitStatus() + ". "
                        + "Node will be briefly OFFLINE then come back ONLINE.");
            } else {
                action.setResult("FAILED");
                action.setLog("Reboot command '" + rebootCmd + "' exited with status "
                        + result.exitStatus() + "\n" + result.combined());
            }
        } catch (Exception e) {
            // Connection lost during reboot is expected for a real host
            String msg = e.getMessage() == null ? "" : e.getMessage();
            if (msg.contains("channel is not opened") || msg.contains("connection is closed")
                    || msg.contains("Session.connect") || msg.contains("Broken pipe")) {
                action.setResult("SUCCESS");
                action.setLog("Reboot initiated via '" + rebootCmd + "'. "
                        + "SSH connection dropped as expected during reboot.");
            } else {
                action.setResult("FAILED");
                action.setLog("Reboot via '" + rebootCmd + "' failed: " + msg);
            }
        }
    }
}
