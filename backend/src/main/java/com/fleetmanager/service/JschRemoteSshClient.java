package com.fleetmanager.service;

import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;
import com.fleetmanager.exception.NodeOnboardingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * JSch-based SSH client.
 */
@Component
@Scope("prototype")
@Slf4j
public class JschRemoteSshClient implements RemoteSshClient {

    private Session session;

    public record SshResult(String stdout, String stderr, int exitStatus) {
        public boolean isSuccess() { return exitStatus == 0; }

        public String combined() {
            String out = (stdout == null ? "" : stdout).trim();
            String err = (stderr == null ? "" : stderr).trim();
            if (out.isEmpty()) return err;
            if (err.isEmpty()) return out;
            return out + "\n" + err;
        }
    }

    @Override
    public boolean connect(String host, int port, String username, String password, String privateKey) {
        try {
            JSch jSch = new JSch();
            if (privateKey != null && !privateKey.isBlank()) {
                jSch.addIdentity("fleet-agent-key", privateKey.getBytes(StandardCharsets.UTF_8), null, null);
            }

            session = jSch.getSession(username, host, port);
            if (password != null && !password.isBlank()) {
                session.setPassword(password);
            }
            session.setConfig("StrictHostKeyChecking", "no");
            session.connect(10000);
            return true;
        } catch (JSchException ex) {
            String message = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
            if (message.contains("connection refused") || message.contains("connect timeout")) {
                throw new NodeOnboardingException("Connection refused while connecting to host " + host, ex);
            }
            if (message.contains("auth fail") || message.contains("authentication failed") || message.contains("publickey") || message.contains("password")) {
                throw new NodeOnboardingException("Authentication failed while connecting to host " + host, ex);
            }
            throw new NodeOnboardingException("Unable to connect to host " + host + ": " + ex.getMessage(), ex);
        }
    }

    public SshResult executeWithResult(String command) {
        if (session == null || !session.isConnected()) {
            throw new NodeOnboardingException("SSH session is not connected");
        }

        try {
            ChannelExec channel = (ChannelExec) session.openChannel("exec");
            channel.setCommand(command);
            ByteArrayOutputStream stdout = new ByteArrayOutputStream();
            ByteArrayOutputStream stderr = new ByteArrayOutputStream();
            channel.setOutputStream(stdout);
            channel.setErrStream(stderr);
            channel.connect();

            while (!channel.isClosed()) {
                Thread.sleep(200);
            }

            String outStr = stdout.toString(StandardCharsets.UTF_8);
            String errStr = stderr.toString(StandardCharsets.UTF_8);
            int exitStatus = channel.getExitStatus();
            channel.disconnect();

            log.debug("SSH command '{}' exited with status {}", command, exitStatus);
            return new SshResult(outStr, errStr, exitStatus);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new NodeOnboardingException("Remote command interrupted", ex);
        } catch (JSchException ex) {
            throw new NodeOnboardingException("Remote command execution failed", ex);
        }
    }

    @Override
    public String execute(String command) {
        SshResult result = executeWithResult(command);

        if (result.exitStatus() != 0) {
            String combined = result.combined();
            if (command.contains("python") && (combined.contains("command not found") || combined.contains("No module named pip") || combined.contains("No such file or directory"))) {
                throw new NodeOnboardingException("Python is not installed on the remote host.");
            }
            if (command.contains("systemctl") && (combined.contains("System has not been booted with systemd") || combined.contains("Failed to connect to bus"))) {
                throw new NodeOnboardingException("Systemd is not available on the remote host; cannot start the fleet-agent service.");
            }
            throw new NodeOnboardingException("Remote command failed: " + command + "\n" + combined);
        }
        return result.stdout().trim();
    }

    @Override
    public boolean uploadDirectory(String localDirectory, String remoteDirectory) {
        Path localPath = Paths.get(localDirectory);
        if (!Files.exists(localPath) || !Files.isDirectory(localPath)) {
            throw new NodeOnboardingException("Local agent directory does not exist: " + localDirectory);
        }

        execute("mkdir -p " + remoteDirectory);

        try (Stream<Path> files = Files.walk(localPath)) {
            files.sorted(Comparator.reverseOrder()).forEach(path -> {
                String relativePath = localPath.relativize(path).toString();
                if (path.equals(localPath)) {
                    return;
                }
                String remotePath = remoteDirectory + "/" + relativePath.replace('\\', '/');
                if (Files.isDirectory(path)) {
                    execute("mkdir -p " + remotePath);
                } else {
                    try {
                        byte[] content = Files.readAllBytes(path);
                        writeRemoteFile(remotePath, new String(content, StandardCharsets.UTF_8));
                    } catch (IOException ex) {
                        throw new NodeOnboardingException("Failed to read local file " + path, ex);
                    }
                }
            });
        } catch (IOException ex) {
            throw new NodeOnboardingException("Failed to upload agent directory", ex);
        }
        return true;
    }

    @Override
    public boolean writeRemoteFile(String remotePath, String content) {
        if (session == null || !session.isConnected()) {
            throw new NodeOnboardingException("SSH session is not connected");
        }

        try {
            ChannelSftp channel = (ChannelSftp) session.openChannel("sftp");
            channel.connect();
            channel.put(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)), remotePath);
            channel.disconnect();
            return true;
        } catch (JSchException | SftpException ex) {
            throw new NodeOnboardingException("Unable to write remote file " + remotePath, ex);
        }
    }

    @Override
    public void close() {
        if (session != null && session.isConnected()) {
            session.disconnect();
        }
    }
}
