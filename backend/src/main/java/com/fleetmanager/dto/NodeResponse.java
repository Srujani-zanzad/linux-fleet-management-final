package com.fleetmanager.dto;

import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class NodeResponse {

    private Long id;
    private String nodeId;
    private String hostname;
    private String ipAddress;
    private String osInfo;
    private NodeStatus status;
    private Instant lastHeartbeat;
    private Instant registeredAt;

    public NodeResponse(Node node) {
        if (node == null) return;
        this.id = node.getId();
        this.nodeId = node.getNodeId();
        this.hostname = node.getHostname();
        this.ipAddress = node.getIpAddress();
        this.osInfo = node.getOsInfo();
        this.status = node.getStatus();
        this.lastHeartbeat = node.getLastHeartbeat();
        this.registeredAt = node.getRegisteredAt();
    }
}
