package com.fleetmanager.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

/**
 * HeartbeatRequest DTO is sent periodically by fleet management agents to signal they are online and responsive.
 * 
 * This lightweight request is used for health checking and status updates. Agents send a heartbeat signal
 * every N seconds (configurable) to indicate they are alive and operational. The backend uses these
 * heartbeats to determine if a node should be marked as ONLINE or OFFLINE.
 * 
 * Endpoint: POST /api/nodes/heartbeat
 * 
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HeartbeatRequest {

    /**
     * Unique identifier for the node sending the heartbeat.
     * Must match an existing node's nodeId in the database.
     * 
     * Example: "node-ubuntu-server-a1b2c3d4"
     */
    @NotBlank(message = "nodeId is required and cannot be blank")
    private String nodeId;

    /**
     * The hostname of the Linux machine.
     * Used for verification and logging purposes.
     * 
     * Example: "ubuntu-server-01"
     */
    @NotBlank(message = "hostname is required and cannot be blank")
    private String hostname;

    /**
     * The IP address of the node.
     * Used for verification and network communication.
     * 
     * Example: "192.168.1.100"
     */
    @NotBlank(message = "ipAddress is required and cannot be blank")
    private String ipAddress;

    /**
     * Operating system information including name and version.
     * Optional field for reference and logging.
     * 
     * Example: "Ubuntu 22.04"
     */
    @JsonProperty("osInfo")
    private String osInfo;

}
