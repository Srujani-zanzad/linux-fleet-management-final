package com.fleetmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class NodeOnboardingRequest {

    @NotBlank
    private String hostname;

    @NotBlank
    private String ipAddress;

    @NotNull
    private Integer sshPort = 22;

    @NotBlank
    private String sshUsername;

    private String sshPassword;

    private String sshPrivateKey;

    public String getHostname() {
        return hostname;
    }

    public void setHostname(String hostname) {
        this.hostname = hostname;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public Integer getSshPort() {
        return sshPort;
    }

    public void setSshPort(Integer sshPort) {
        this.sshPort = sshPort;
    }

    public String getSshUsername() {
        return sshUsername;
    }

    public void setSshUsername(String sshUsername) {
        this.sshUsername = sshUsername;
    }

    public String getSshPassword() {
        return sshPassword;
    }

    public void setSshPassword(String sshPassword) {
        this.sshPassword = sshPassword;
    }

    public String getSshPrivateKey() {
        return sshPrivateKey;
    }

    public void setSshPrivateKey(String sshPrivateKey) {
        this.sshPrivateKey = sshPrivateKey;
    }

    public boolean hasPassword() {
        return sshPassword != null && !sshPassword.isBlank();
    }

    public boolean hasPrivateKey() {
        return sshPrivateKey != null && !sshPrivateKey.isBlank();
    }
}
