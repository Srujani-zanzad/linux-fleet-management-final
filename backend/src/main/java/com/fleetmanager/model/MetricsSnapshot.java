package com.fleetmanager.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * MetricsSnapshot entity represents a single metrics reading from a Linux node at a specific point in time.
 *
 * Each snapshot captures CPU, memory, disk, and uptime metrics for a node. Multiple snapshots for
 * the same node over time enable historical analysis, trend detection, and performance monitoring.
 *
 * This entity is persisted in the PostgreSQL database and serves as the basis for performance
 * analytics, alerting, and capacity planning features.
 *
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Entity
@Table(name = "metrics_snapshots")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetricsSnapshot {

    /**
     * Unique database primary key for this metrics snapshot record.
     * Auto-generated using IDENTITY strategy.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Reference to the Node that this metrics snapshot was collected from.
     *
     * ManyToOne relationship: many metrics snapshots can belong to a single node.
     * Foreign key constraint ensures referential integrity.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "node_id", referencedColumnName = "node_id", nullable = false)
    private Node node;

    /**
     * CPU usage as a percentage at the time of collection.
     *
     * Valid range: 0.0 to 100.0
     * Represents the average CPU utilization across all cores.
     * Example: 45.5 means 45.5% CPU usage
     */
    @Column(name = "cpu_usage_percent", nullable = false)
    private Double cpuUsagePercent;

    /**
     * Amount of RAM currently used by the system in megabytes.
     *
     * Example: 4096 means 4 GB of memory is in use
     */
    @Column(name = "memory_used_mb", nullable = false)
    private Long memoryUsedMb;

    /**
     * Total amount of RAM installed on the system in megabytes.
     *
     * Example: 8192 means the system has 8 GB of total memory
     */
    @Column(name = "memory_total_mb", nullable = false)
    private Long memoryTotalMb;

    /**
     * Amount of disk space currently used in gigabytes.
     *
     * Example: 250.5 means approximately 250.5 GB of disk is in use
     */
    @Column(name = "disk_used_gb", nullable = false)
    private Double diskUsedGb;

    /**
     * Total amount of disk space available in gigabytes.
     *
     * Example: 500.0 means the system has 500 GB of total disk space
     */
    @Column(name = "disk_total_gb", nullable = false)
    private Double diskTotalGb;

    /**
     * System uptime in seconds at the time of collection.
     *
     * Represents how long the Linux machine has been running since last boot.
     * Example: 86400 means the system has been up for 1 day (86400 seconds)
     */
    @Column(name = "uptime_seconds", nullable = false)
    private Long uptimeSeconds;

    /**
     * Timestamp when this metrics snapshot was collected.
     *
     * Set automatically on entity creation using @CreationTimestamp.
     * Used for time-series analysis and historical queries.
     * Stored as UTC epoch. Serialized with 'Z' suffix by Jackson so browsers parse correctly.
     */
    @Column(name = "collected_at", nullable = false, updatable = false)
    @CreationTimestamp
    private Instant collectedAt;

    /**
     * Calculates the memory usage percentage based on used and total memory.
     *
     * @return memory usage as a percentage (0.0 to 100.0)
     */
    public Double getMemoryUsagePercent() {
        if (memoryTotalMb == null || memoryTotalMb == 0L) {
            return 0.0;
        }
        return (memoryUsedMb.doubleValue() / memoryTotalMb.doubleValue()) * 100.0;
    }

    /**
     * Calculates the disk usage percentage based on used and total disk space.
     *
     * @return disk usage as a percentage (0.0 to 100.0)
     */
    public Double getDiskUsagePercent() {
        if (diskTotalGb == null || diskTotalGb == 0.0) {
            return 0.0;
        }
        return (diskUsedGb / diskTotalGb) * 100.0;
    }

}
