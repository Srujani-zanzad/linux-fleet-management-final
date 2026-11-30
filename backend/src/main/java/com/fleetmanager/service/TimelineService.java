package com.fleetmanager.service;

import com.fleetmanager.dto.TimelineEventResponse;
import com.fleetmanager.model.MetricsSnapshot;
import com.fleetmanager.model.Node;
import com.fleetmanager.repository.MetricsRepository;
import com.fleetmanager.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * TimelineService builds timeline events for the dashboard.
 *
 * Since the current schema does not store a dedicated status-change history table,
 * status events are derived as a best-effort reconstruction from registration timestamps
 * and gaps between metric activity. This means the timeline is approximate for
 * events like STATUS_CHANGE_ONLINE/OFFLINE.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class TimelineService {

    private final NodeRepository nodeRepository;
    private final MetricsRepository metricsRepository;

    public List<TimelineEventResponse> getTimeline(int hours) {
        Instant cutoff = Instant.now().minusSeconds(hours * 3600L);

        List<TimelineEventResponse> events = new ArrayList<>();

        List<Node> nodes = nodeRepository.findAll();
        for (Node node : nodes) {
            events.add(new TimelineEventResponse(
                    UUID.randomUUID().toString(),
                    node.getNodeId(),
                    node.getHostname(),
                    "NODE_REGISTERED",
                    node.getRegisteredAt(),
                    null
            ));
        }

        List<MetricsSnapshot> snapshots = metricsRepository.findByCollectedAtAfter(cutoff);

        List<MetricsSnapshot> spikeSnapshots = snapshots.stream()
                .filter(ms -> ms.getCollectedAt() != null)
                .filter(ms -> ms.getCpuUsagePercent() != null && ms.getCpuUsagePercent() > 90)
                .collect(Collectors.toList());

        for (MetricsSnapshot snapshot : spikeSnapshots) {
            if (snapshot.getNode() == null) {
                continue;
            }
            events.add(new TimelineEventResponse(
                    UUID.randomUUID().toString(),
                    snapshot.getNode().getNodeId(),
                    snapshot.getNode().getHostname(),
                    "METRICS_SPIKE",
                    snapshot.getCollectedAt(),
                    String.format("CPU spiked to %.0f%%", snapshot.getCpuUsagePercent())
            ));
        }

        Map<String, List<MetricsSnapshot>> snapshotsByNode = snapshots.stream()
                .filter(ms -> ms.getCollectedAt() != null && ms.getNode() != null)
                .collect(Collectors.groupingBy(ms -> ms.getNode().getNodeId()));

        for (Map.Entry<String, List<MetricsSnapshot>> entry : snapshotsByNode.entrySet()) {
            List<MetricsSnapshot> nodeSnapshots = entry.getValue().stream()
                    .sorted(Comparator.comparing(MetricsSnapshot::getCollectedAt))
                    .collect(Collectors.toList());

            for (int i = 1; i < nodeSnapshots.size(); i++) {
                MetricsSnapshot previous = nodeSnapshots.get(i - 1);
                MetricsSnapshot current = nodeSnapshots.get(i);
                long gapSeconds = Duration.between(previous.getCollectedAt(), current.getCollectedAt()).getSeconds();
                if (gapSeconds > 60) {
                    events.add(new TimelineEventResponse(
                            UUID.randomUUID().toString(),
                            current.getNode().getNodeId(),
                            current.getNode().getHostname(),
                            "STATUS_CHANGE_OFFLINE",
                            previous.getCollectedAt().plusSeconds(1),
                            String.format("No metrics for %d seconds", gapSeconds)
                    ));
                    events.add(new TimelineEventResponse(
                            UUID.randomUUID().toString(),
                            current.getNode().getNodeId(),
                            current.getNode().getHostname(),
                            "STATUS_CHANGE_ONLINE",
                            current.getCollectedAt(),
                            "Node reappeared after a gap"
                    ));
                }
            }
        }

        List<TimelineEventResponse> filtered = events.stream()
                .filter(event -> event.getTimestamp() != null && !event.getTimestamp().isBefore(cutoff))
                .sorted(Comparator.comparing(TimelineEventResponse::getTimestamp).reversed())
                .limit(200)
                .collect(Collectors.toList());

        return filtered;
    }
}
