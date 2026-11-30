package com.fleetmanager.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.*;

/**
 * MetricsRequest DTO is sent periodically by fleet management agents with system performance metrics.
 * 
 * This request contains a snapshot of system resource usage at the time of collection, including CPU,
 * memory, disk, and uptime information. The backend processes these metrics to create MetricsSnapshot
 * entities for historical analysis, alerting, and capacity planning.
 * 
 * Agents typically send metrics every M seconds (configurable) along with a heartbeat or as a separate request.
 * The backend validates all numeric constraints to ensure data quality.
 * 
 * Endpoint: POST /api/nodes/metrics
 * 
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MetricsRequest {

    /**
     * Unique identifier for the node sending the metrics.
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

    /**
     * CPU usage as a percentage at the time of collection.
     * 
     * Valid range: 0.0 to 100.0
     * Represents the average CPU utilization across all cores.
     * Example: 45.5 means 45.5% CPU usage
     */
    @NotNull(message = "cpuUsagePercent is required")
    @Min(value = 0, message = "cpuUsagePercent must be >= 0")
    @Max(value = 100, message = "cpuUsagePercent must be <= 100")
    private Double cpuUsagePercent;

    /**
     * Amount of RAM currently used by the system in megabytes.
     * 
     * Example: 4096 means 4 GB of memory is in use
     */
    @NotNull(message = "memoryUsedMb is required")
    private Long memoryUsedMb;

    /**
     * Total amount of RAM installed on the system in megabytes.
     * 
     * Example: 8192 means the system has 8 GB of total memory
     */
    @NotNull(message = "memoryTotalMb is required")
    private Long memoryTotalMb;

    /**
     * Amount of disk space currently used in gigabytes.
     * 
     * Example: 250.5 means approximately 250.5 GB of disk is in use
     */
    @NotNull(message = "diskUsedGb is required")
    private Double diskUsedGb;

    /**
     * Total amount of disk space available in gigabytes.
     * 
     * Example: 500.0 means the system has 500 GB of total disk space
     */
    @NotNull(message = "diskTotalGb is required")
    private Double diskTotalGb;

    /**
     * System uptime in seconds at the time of collection.
     * 
     * Represents how long the Linux machine has been running since last boot.
     * Optional field used for informational purposes.
     * Example: 86400 means the system has been up for 1 day (86400 seconds)
     */
    @JsonProperty("uptimeSeconds")
    private Long uptimeSeconds;

}
