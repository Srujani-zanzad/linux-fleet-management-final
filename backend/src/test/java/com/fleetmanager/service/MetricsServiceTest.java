package com.fleetmanager.service;

import com.fleetmanager.dto.MetricsRequest;
import com.fleetmanager.model.MetricsSnapshot;
import com.fleetmanager.repository.MetricsRepository;
import com.fleetmanager.repository.NodeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.List;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MetricsServiceTest {

    @Mock
    private MetricsRepository metricsRepository;

    @Mock
    private NodeRepository nodeRepository;

    @InjectMocks
    private MetricsService metricsService;

    @Test
    public void testSaveMetrics_nodeNotFound_throwsException() {
        MetricsRequest request = mock(MetricsRequest.class);
        when(request.getNodeId()).thenReturn("unknown-node");
        when(nodeRepository.findByNodeId("unknown-node")).thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            metricsService.saveMetrics(request);
        });
        
        assertEquals("Node not found: unknown-node", exception.getMessage());
    }

    @Test
    public void testGetRecentMetrics_returnsTopTen() {
        String nodeId = "node-1";
        List<MetricsSnapshot> mockList = new ArrayList<>();
        when(metricsRepository.findTop10ByNode_NodeIdOrderByCollectedAtDesc(nodeId)).thenReturn(mockList);

        List<MetricsSnapshot> result = metricsService.getRecentMetrics(nodeId);

        assertSame(mockList, result);
        verify(metricsRepository, times(1)).findTop10ByNode_NodeIdOrderByCollectedAtDesc(nodeId);
    }

    @Test
    public void testGetRecentMetrics_withPageAndSize_returnsSecondPage() {
        String nodeId = "node-1";
        List<MetricsSnapshot> secondPage = new ArrayList<>();
        for (int i = 5; i < 10; i++) {
            MetricsSnapshot snapshot = new MetricsSnapshot();
            snapshot.setId((long) i);
            secondPage.add(snapshot);
        }

        Pageable pageable = PageRequest.of(1, 5);
        Page<MetricsSnapshot> pageResult = new PageImpl<>(secondPage, pageable, 15);

        when(metricsRepository.findByNode_NodeIdOrderByCollectedAtDesc(nodeId, pageable)).thenReturn(pageResult);

        Page<MetricsSnapshot> result = metricsService.getRecentMetrics(nodeId, pageable);

        assertEquals(5, result.getNumberOfElements());
        assertEquals(1, result.getNumber());
        assertEquals(15, result.getTotalElements());
        assertEquals(secondPage, result.getContent());
        verify(metricsRepository, times(1)).findByNode_NodeIdOrderByCollectedAtDesc(nodeId, pageable);
    }
}
