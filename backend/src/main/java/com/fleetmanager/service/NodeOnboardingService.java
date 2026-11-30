package com.fleetmanager.service;

import com.fleetmanager.dto.NodeOnboardingRequest;
import com.fleetmanager.dto.OnboardingResult;
import com.fleetmanager.exception.NodeOnboardingException;
import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import com.fleetmanager.repository.NodeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Slf4j
public class NodeOnboardingService {

    private final NodeRepository nodeRepository;
    private final RemoteSshClient remoteSshClient;

    @Value("${fleet.agent.directory:../agent}")
    private String agentDirectory;

    @Value("${fleet.agent.server-url:http://127.0.0.1:8080}")
    private String agentServerUrl;

    @Value("${fleet.api.key}")
    private String fleetApiKey;

    public NodeOnboardingService(NodeRepository nodeRepository, RemoteSshClient remoteSshClient) {
        this.nodeRepository = nodeRepository;
        this.remoteSshClient = remoteSshClient;
    }

    public OnboardingResult onboard(NodeOnboardingRequest request) {
        OnboardingResult result = new OnboardingResult();
        List<String> log = new ArrayList<>();
        result.setLog(log);

        // BUG 1/2/4 FIX: Generate nodeId ONCE here, before any SSH connection.
        // The backend is the single source of truth. This same ID is embedded into
        // the systemd unit so the remote agent uses it instead of inventing its own.
        String nodeId = "node-" + request.getHostname() + "-"
                + UUID.randomUUID().toString().substring(0, 8);

        try {
            validateRequest(request);
            log.add("Starting onboarding for " + request.getHostname() + " (" + request.getIpAddress() + ")");
            log.add("Assigned nodeId: " + nodeId);

            String sshPassword = request.hasPassword() ? request.getSshPassword() : null;
            String sshPrivateKey = request.hasPrivateKey() ? request.getSshPrivateKey() : null;

            log.add("Connecting to SSH endpoint on port " + request.getSshPort());
            remoteSshClient.connect(request.getIpAddress(), request.getSshPort(), request.getSshUsername(), sshPassword, sshPrivateKey);
            log.add("SSH connection established");

            String agentDir = resolveAgentDirectory();
            log.add("Uploading agent directory from " + agentDir + " to /opt/fleet-agent/");
            remoteSshClient.uploadDirectory(agentDir, "/opt/fleet-agent");
            log.add("Agent directory uploaded");

            log.add("Installing Python dependencies remotely");
            remoteSshClient.execute(
                    "python3 -m pip install -r /opt/fleet-agent/requirements.txt --break-system-packages "
                            + "|| python3 -m pip install -r /opt/fleet-agent/requirements.txt");
            log.add("Python dependencies installed");

            // BUG 1/2/4 FIX: Pass nodeId into buildSystemdUnit() so the agent's
            // NODE_ID env-var is baked into the service unit, making the remote agent
            // use this exact ID instead of self-generating a different one.
            String serviceUnit = buildSystemdUnit(nodeId);
            remoteSshClient.writeRemoteFile("/etc/systemd/system/fleet-agent.service", serviceUnit);
            log.add("Wrote fleet-agent.service");

            remoteSshClient.execute("systemctl daemon-reload");
            remoteSshClient.execute("systemctl enable --now fleet-agent.service");
            log.add("Started and enabled fleet-agent.service");

            // BUG 1/2/4 FIX: Create the node row with SSH credentials BEFORE waiting
            // for the first heartbeat. This way, when the heartbeat arrives it updates
            // the existing row (preserving credentials) rather than creating a new one.
            Instant onboardingStarted = Instant.now();
            Node node = persistNode(request, nodeId, onboardingStarted);
            log.add("Node record created in database with SSH credentials");

            waitForHeartbeat(nodeId, onboardingStarted);
            log.add("Heartbeat observed; onboarding completed");

            result.setStatus("SUCCESS");
            result.setNodeId(node.getNodeId());
            return result;
        } catch (NodeOnboardingException ex) {
            log.add(ex.getMessage());
            result.setStatus("FAILED");
            return result;
        } catch (Exception ex) {
            log.add("Onboarding failed: " + ex.getMessage());
            result.setStatus("FAILED");
            return result;
        } finally {
            remoteSshClient.close();
        }
    }

    private void validateRequest(NodeOnboardingRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Onboarding request cannot be null");
        }
        if (request.getHostname() == null || request.getHostname().isBlank()) {
            throw new IllegalArgumentException("hostname is required");
        }
        if (request.getIpAddress() == null || request.getIpAddress().isBlank()) {
            throw new IllegalArgumentException("ipAddress is required");
        }
        if (request.getSshPort() == null || request.getSshPort() <= 0) {
            throw new IllegalArgumentException("sshPort must be positive");
        }
        if (request.getSshUsername() == null || request.getSshUsername().isBlank()) {
            throw new IllegalArgumentException("sshUsername is required");
        }
        if (!request.hasPassword() && !request.hasPrivateKey()) {
            throw new IllegalArgumentException("Either sshPassword or sshPrivateKey is required");
        }
    }

    private String resolveAgentDirectory() {
        return Path.of(agentDirectory).toAbsolutePath().normalize().toString();
    }

    /**
     * Builds the systemd service unit file content.
     *
     * BUG 1/2/4 FIX: Includes NODE_ID environment variable so the remote agent
     * uses the backend-assigned ID instead of generating its own.
     */
    private String buildSystemdUnit(String nodeId) {
        return """
                [Unit]
                Description=Fleet Agent
                After=network.target

                [Service]
                Type=simple
                WorkingDirectory=/opt/fleet-agent
                ExecStart=/usr/bin/python3 /opt/fleet-agent/agent.py
                Environment=SERVER_URL=%s
                Environment=FLEET_API_KEY=%s
                Environment=NODE_ID=%s
                Restart=always

                [Install]
                WantedBy=multi-user.target
                """.formatted(agentServerUrl, fleetApiKey, nodeId);
    }

    /**
     * Waits for a heartbeat from the specific nodeId generated during onboarding.
     *
     * BUG 1/2/4 FIX: Polls by the exact nodeId and checks that lastHeartbeat is
     * AFTER onboardingStarted, not just that any row exists. The row is now created
     * before this method runs, so we cannot rely on row-existence as the signal.
     */
    private void waitForHeartbeat(String nodeId, Instant onboardingStarted) {
        for (int i = 0; i < 30; i++) {
            Optional<Node> nodeOpt = nodeRepository.findByNodeId(nodeId);
            if (nodeOpt.isPresent()) {
                Instant lastBeat = nodeOpt.get().getLastHeartbeat();
                if (lastBeat != null && lastBeat.isAfter(onboardingStarted)) {
                    return;
                }
            }
            try {
                Thread.sleep(1000);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new NodeOnboardingException("Interrupted while waiting for first heartbeat", ex);
            }
        }
        throw new NodeOnboardingException("Timed out waiting for the first heartbeat from the onboarded node");
    }

    /**
     * Creates or updates the node row using the pre-generated nodeId.
     *
     * BUG 1/2/4 FIX: Looks up by exact nodeId (not by hostname/IP heuristic) so
     * SSH credentials are always on the same row that heartbeats will update.
     * The row is persisted BEFORE waitForHeartbeat() so SSH credentials exist
     * from the moment the agent starts sending heartbeats.
     */
    private Node persistNode(NodeOnboardingRequest request, String nodeId, Instant now) {
        Node node = nodeRepository.findByNodeId(nodeId).orElseGet(() -> {
            Node newNode = new Node();
            newNode.setNodeId(nodeId);
            newNode.setHostname(request.getHostname());
            newNode.setIpAddress(request.getIpAddress());
            newNode.setStatus(NodeStatus.ONLINE);
            newNode.setLastHeartbeat(now);
            return newNode;
        });
        node.setHostname(request.getHostname());
        node.setIpAddress(request.getIpAddress());
        node.setStatus(NodeStatus.ONLINE);
        node.setLastHeartbeat(now);

        node.setSshPort(request.getSshPort());
        node.setSshUsername(request.getSshUsername());
        String credential = request.hasPrivateKey() ? request.getSshPrivateKey() : request.getSshPassword();
        if (credential != null && !credential.isBlank()) {
            node.setSshCredential(credential);
        }

        return nodeRepository.save(node);
    }
}
