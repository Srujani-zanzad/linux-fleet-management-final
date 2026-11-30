package com.fleetmanager.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fleetmanager.dto.HeartbeatRequest;
import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import com.fleetmanager.security.ApiKeyAuthFilter;
import com.fleetmanager.security.RateLimitFilter;
import com.fleetmanager.security.SecurityConfig;
import com.fleetmanager.service.NodeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NodeController.class)
@Import({SecurityConfig.class, ApiKeyAuthFilter.class, RateLimitFilter.class})
@TestPropertySource(properties = {
    "fleet.api.key=test-secret-key",
    "fleet.cors.allowed-origins=http://localhost:3000"
})
public class NodeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private NodeService nodeService;

    @Test
    public void testHandleHeartbeat_validRequest_returns200() throws Exception {
        HeartbeatRequest request = new HeartbeatRequest();
        request.setNodeId("test-node");
        request.setHostname("test-host");
        request.setIpAddress("10.0.0.1");
        request.setOsInfo("Linux");

        Node mockNode = new Node();
        mockNode.setNodeId("test-node");
        mockNode.setStatus(NodeStatus.ONLINE);

        when(nodeService.registerOrUpdateNode(any())).thenReturn(mockNode);

        mockMvc.perform(post("/api/nodes/heartbeat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
                .header("X-API-KEY", "test-secret-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nodeId").value("test-node"));
    }

    @Test
    public void testHandleHeartbeat_missingApiKey_returns401() throws Exception {
        HeartbeatRequest request = new HeartbeatRequest();
        request.setNodeId("test-node");

        mockMvc.perform(post("/api/nodes/heartbeat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void testGetAllNodes_returns200WithPage() throws Exception {
        when(nodeService.getAllNodesPaginated(0, 10)).thenReturn(Page.empty());

        mockMvc.perform(get("/api/nodes")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk());
    }

    @Test
    public void testGetNodeById_notFound_returns404() throws Exception {
        when(nodeService.getNodeById("nonexistent-node")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/nodes/nonexistent-node"))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testGetNodesByStatus_invalidStatus_returns400() throws Exception {
        mockMvc.perform(get("/api/nodes/status/INVALID"))
                .andExpect(status().isBadRequest());
    }
}
