package com.fleetmanager.service;

import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeAction;
import com.fleetmanager.repository.NodeActionRepository;
import com.fleetmanager.repository.NodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NodeActionServiceTest {

    @Mock
    private NodeRepository nodeRepository;

    @Mock
    private NodeActionRepository nodeActionRepository;

    @Mock
    private RemoteSshClient remoteSshClient;

    private NodeActionService nodeActionService;

    @BeforeEach
    void setUp() {
        nodeActionService = new NodeActionService(nodeRepository, nodeActionRepository, remoteSshClient);
    }

    @Test
    void runCommand_success_withAllowedCommand() {
        String nodeId = "node-123";
        Node node = new Node();
        node.setNodeId(nodeId);
        node.setIpAddress("10.0.0.1");
        node.setSshPort(22);
        node.setSshUsername("admin");
        node.setSshCredential("secret");

        when(nodeRepository.findByNodeId(nodeId)).thenReturn(Optional.of(node));
        when(remoteSshClient.connect("10.0.0.1", 22, "admin", "secret", null)).thenReturn(true);
        when(remoteSshClient.execute("uptime")).thenReturn("up 2 days");
        
        when(nodeActionRepository.save(any(NodeAction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NodeAction result = nodeActionService.runCommand(nodeId, "uptime", "user1");

        assertEquals("SUCCESS", result.getResult());
        assertEquals("RUN_COMMAND", result.getAction());
        assertEquals("up 2 days", result.getLog());
        assertEquals("user1", result.getRequestedBy());
        assertEquals("uptime", result.getCommand());
    }

    @Test
    void runCommand_throwsIllegalArgumentException_whenCommandNotAllowed() {
        String nodeId = "node-123";

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            nodeActionService.runCommand(nodeId, "rm -rf /", "user1");
        });

        assertTrue(exception.getMessage().contains("Command not allowed"));
        verify(remoteSshClient, never()).connect(anyString(), anyInt(), anyString(), anyString(), anyString());
        verify(nodeActionRepository, never()).save(any(NodeAction.class));
    }

    @Test
    void restartAgent_success() {
        String nodeId = "node-123";
        Node node = new Node();
        node.setNodeId(nodeId);
        node.setIpAddress("10.0.0.1");
        node.setSshPort(22);
        node.setSshUsername("admin");
        node.setSshCredential("secret");

        when(nodeRepository.findByNodeId(nodeId)).thenReturn(Optional.of(node));
        when(remoteSshClient.connect("10.0.0.1", 22, "admin", "secret", null)).thenReturn(true);
        when(remoteSshClient.execute("systemctl restart fleet-agent.service")).thenReturn("");
        when(nodeActionRepository.save(any(NodeAction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NodeAction result = nodeActionService.restartAgent(nodeId, "user1");

        assertEquals("SUCCESS", result.getResult());
        assertEquals("RESTART_AGENT", result.getAction());
        assertEquals("systemctl restart fleet-agent.service", result.getCommand());
    }
}
