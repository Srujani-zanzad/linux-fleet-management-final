package com.fleetmanager.dto;

import java.util.ArrayList;
import java.util.List;

public class OnboardingResult {

    private String status;
    private String nodeId;
    private List<String> log = new ArrayList<>();

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public List<String> getLog() {
        return log;
    }

    public void setLog(List<String> log) {
        this.log = log;
    }
}
