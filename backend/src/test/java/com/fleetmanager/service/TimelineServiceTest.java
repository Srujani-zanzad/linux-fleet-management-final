package com.fleetmanager.service;

import com.fleetmanager.dto.TimelineEventResponse;
import com.fleetmanager.model.MetricsSnapshot;
import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import com.fleetmanager.repository.MetricsRepository;
import com.fleetmanager.repository.NodeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TimelineServiceTest {

    @Mock
    private NodeRepository nodeRepository;

    @Mock
    private MetricsRepository metricsRepository;

    @InjectMocks
    private TimelineService timelineService;

    @Test
    public void testGetTimeline_emptyFleet_returnsEmptyList() {
        when(nodeRepository.findAll()).thenReturn(List.of());
        when(metricsRepository.findByCollectedAtAfter(any(Instant.class))).thenReturn(List.of());

        List<TimelineEventResponse> events = timelineService.getTimeline(24);

        assertTrue(events.isEmpty());
    }

    @Test
    public void testGetTimeline_cpuSpikeProducesMetricsSpikeEvent() {
        Node node = new Node();
        node.setNodeId("node-1");
        node.setHostname("host-1");
        node.setRegisteredAt(Instant.now().minusSeconds(7200));

        MetricsSnapshot snapshot = new MetricsSnapshot();
        snapshot.setNode(node);
        snapshot.setCpuUsagePercent(95.0);
        snapshot.setCollectedAt(Instant.now().minusSeconds(3600));

        when(nodeRepository.findAll()).thenReturn(List.of(node));
        when(metricsRepository.findByCollectedAtAfter(any(Instant.class))).thenReturn(List.of(snapshot));

        List<TimelineEventResponse> events = timelineService.getTimeline(24);

        assertFalse(events.isEmpty());
        assertTrue(events.stream().anyMatch(e -> "METRICS_SPIKE".equals(e.getEventType())));
    }

    @Test
    public void testGetTimeline_resultsSortedNewestFirst() {
        Node node = new Node();
        node.setNodeId("node-1");
        node.setHostname("host-1");
        node.setRegisteredAt(Instant.now().minusSeconds(7200));

        MetricsSnapshot oldSnapshot = new MetricsSnapshot();
        oldSnapshot.setNode(node);
        oldSnapshot.setCpuUsagePercent(95.0);
        oldSnapshot.setCollectedAt(Instant.now().minusSeconds(7200));

        MetricsSnapshot newSnapshot = new MetricsSnapshot();
        newSnapshot.setNode(node);
        newSnapshot.setCpuUsagePercent(95.0);
        newSnapshot.setCollectedAt(Instant.now().minusSeconds(3600));

        when(nodeRepository.findAll()).thenReturn(List.of(node));
        when(metricsRepository.findByCollectedAtAfter(any(Instant.class))).thenReturn(List.of(oldSnapshot, newSnapshot));

        List<TimelineEventResponse> events = timelineService.getTimeline(24);

        assertEquals(newSnapshot.getCollectedAt(), events.get(0).getTimestamp());
    }
}
