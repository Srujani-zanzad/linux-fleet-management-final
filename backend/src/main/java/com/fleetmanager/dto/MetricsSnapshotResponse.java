package com.fleetmanager.dto;

import com.fleetmanager.model.MetricsSnapshot;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MetricsSnapshotResponse {

    private Long id;
    private NodeResponse node;
    private Double cpuUsagePercent;
    private Long memoryUsedMb;
    private Long memoryTotalMb;
    private Double diskUsedGb;
    private Double diskTotalGb;
    private Long uptimeSeconds;
    private Instant collectedAt;

    // Computed fields - must expose the same JSON names as before
    private Double memoryUsagePercent;
    private Double diskUsagePercent;

    public MetricsSnapshotResponse(MetricsSnapshot ms) {
        if (ms == null) return;
        this.id = ms.getId();
        this.node = ms.getNode() != null ? new NodeResponse(ms.getNode()) : null;
        this.cpuUsagePercent = ms.getCpuUsagePercent();
        this.memoryUsedMb = ms.getMemoryUsedMb();
        this.memoryTotalMb = ms.getMemoryTotalMb();
        this.diskUsedGb = ms.getDiskUsedGb();
        this.diskTotalGb = ms.getDiskTotalGb();
        this.uptimeSeconds = ms.getUptimeSeconds();
        this.collectedAt = ms.getCollectedAt();

        // Preserve the same computation logic as the entity
        this.memoryUsagePercent = ms.getMemoryUsagePercent();
        this.diskUsagePercent = ms.getDiskUsagePercent();
    }

}
