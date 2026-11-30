package com.fleetmanager.service;

import com.fleetmanager.dto.HeartbeatRequest;
import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import com.fleetmanager.repository.NodeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class NodeServiceTest {

    @Mock
    private NodeRepository nodeRepository;

    @InjectMocks
    private NodeService nodeService;

    @Test
    public void testRegisterNewNode_success() {
        HeartbeatRequest request = mock(HeartbeatRequest.class);
        when(request.getNodeId()).thenReturn("node-1");
        when(request.getHostname()).thenReturn("host-1");
        
        when(nodeRepository.findByNodeId("node-1")).thenReturn(Optional.empty());
        when(nodeRepository.save(any(Node.class))).thenAnswer(i -> i.getArguments()[0]);

        Node result = nodeService.registerOrUpdateNode(request);

        assertNotNull(result);
        assertEquals("node-1", result.getNodeId());
        assertEquals(NodeStatus.ONLINE, result.getStatus());
        assertNotNull(result.getLastHeartbeat());

        ArgumentCaptor<Node> nodeCaptor = ArgumentCaptor.forClass(Node.class);
        verify(nodeRepository, times(1)).save(nodeCaptor.capture());

        Node savedNode = nodeCaptor.getValue();
        assertEquals(NodeStatus.ONLINE, savedNode.getStatus());
        assertNotNull(savedNode.getLastHeartbeat());
    }

    @Test
    public void testUpdateExistingNode_updatesHeartbeat() {
        HeartbeatRequest request = mock(HeartbeatRequest.class);
        when(request.getNodeId()).thenReturn("node-1");
        when(request.getHostname()).thenReturn("updated-host");
        
        Node existingNode = new Node();
        existingNode.setNodeId("node-1");
        existingNode.setStatus(NodeStatus.OFFLINE);
        Instant oldTime = Instant.now().minusSeconds(86400);
        existingNode.setLastHeartbeat(oldTime);

        when(nodeRepository.findByNodeId("node-1")).thenReturn(Optional.of(existingNode));
        when(nodeRepository.save(any(Node.class))).thenAnswer(i -> i.getArguments()[0]);

        Node result = nodeService.registerOrUpdateNode(request);

        assertEquals(NodeStatus.ONLINE, result.getStatus());
        assertTrue(result.getLastHeartbeat().isAfter(oldTime));
        
        verify(nodeRepository, times(1)).save(existingNode);
    }

    @Test
    public void testGetNodeById_notFound_returnsEmpty() {
        when(nodeRepository.findByNodeId("unknown")).thenReturn(Optional.empty());
        Optional<Node> result = nodeService.getNodeById("unknown");
        assertTrue(result.isEmpty());
    }

    @Test
    public void testMarkOfflineNodes_usesBulkUpdateAndCountsAffectedRows() {
        Instant threshold = Instant.now().minusSeconds(300);
        when(nodeRepository.markStaleNodesOffline(any(Instant.class))).thenReturn(2);

        nodeService.markOfflineNodes(300);

        verify(nodeRepository, times(1)).markStaleNodesOffline(any(Instant.class));
        verify(nodeRepository, never()).save(any(Node.class));
    }

    @Test
    public void testMarkOfflineNodes_negativeTimeout_throwsIllegalArgument() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            nodeService.markOfflineNodes(-1);
        });
        assertEquals("heartbeatTimeoutSeconds cannot be negative", exception.getMessage());
    }

    @Test
    public void testRegisterOrUpdateNode_nullRequest_throwsIllegalArgument() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            nodeService.registerOrUpdateNode(null);
        });
        assertEquals("HeartbeatRequest cannot be null", exception.getMessage());
    }
}
