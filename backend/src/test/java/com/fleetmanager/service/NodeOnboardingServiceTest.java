package com.fleetmanager.service;

import com.fleetmanager.dto.NodeOnboardingRequest;
import com.fleetmanager.dto.OnboardingResult;
import com.fleetmanager.exception.NodeOnboardingException;
import com.fleetmanager.model.Node;
import com.fleetmanager.repository.NodeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NodeOnboardingServiceTest {

    @Mock
    private NodeRepository nodeRepository;

    @Mock
    private RemoteSshClient remoteSshClient;

    private NodeOnboardingService onboardingService;

    @BeforeEach
    void setUp() {
        onboardingService = new NodeOnboardingService(nodeRepository, remoteSshClient);
        ReflectionTestUtils.setField(onboardingService, "agentDirectory", "../agent");
        ReflectionTestUtils.setField(onboardingService, "agentServerUrl", "http://backend:8080");
        ReflectionTestUtils.setField(onboardingService, "fleetApiKey", "test-key");
    }

    @Test
    void onboard_success_whenRemoteStepsSucceedAndHeartbeatIsObserved() {
        NodeOnboardingRequest request = new NodeOnboardingRequest();
        request.setHostname("node-01");
        request.setIpAddress("192.168.1.10");
        request.setSshPort(22);
        request.setSshUsername("ubuntu");
        request.setSshPassword("secret");

        Node existingNode = new Node();
        existingNode.setNodeId("node-node-01-1234");
        existingNode.setHostname("node-01");
        existingNode.setIpAddress("192.168.1.10");

        when(remoteSshClient.connect("192.168.1.10", 22, "ubuntu", "secret", null)).thenReturn(true);
        when(remoteSshClient.execute(anyString())).thenReturn("ok");
        when(remoteSshClient.uploadDirectory(anyString(), anyString())).thenReturn(true);
        when(remoteSshClient.writeRemoteFile(anyString(), anyString())).thenReturn(true);
        when(nodeRepository.findAllByHostnameOrIpAddress("node-01", "192.168.1.10")).thenReturn(List.of(existingNode));
        when(nodeRepository.save(any(Node.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OnboardingResult result = onboardingService.onboard(request);

        assertEquals("SUCCESS", result.getStatus());
        assertEquals("node-node-01-1234", result.getNodeId());
        assertFalse(result.getLog().isEmpty());
        verify(remoteSshClient).connect("192.168.1.10", 22, "ubuntu", "secret", null);
    }

    @Test
    void onboard_returnsFailedResult_whenSshConnectionRefuses() {
        NodeOnboardingRequest request = new NodeOnboardingRequest();
        request.setHostname("node-02");
        request.setIpAddress("192.168.1.20");
        request.setSshPort(22);
        request.setSshUsername("root");
        request.setSshPassword("secret");

        when(remoteSshClient.connect("192.168.1.20", 22, "root", "secret", null))
                .thenThrow(new NodeOnboardingException("Connection refused while connecting to host 192.168.1.20"));

        OnboardingResult result = onboardingService.onboard(request);

        assertEquals("FAILED", result.getStatus());
        assertNull(result.getNodeId());
        assertTrue(result.getLog().stream().anyMatch(entry -> entry.contains("Connection refused")));
    }
}
