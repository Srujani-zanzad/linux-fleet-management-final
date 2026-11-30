package com.fleetmanager.controller;

import com.fleetmanager.dto.HeartbeatRequest;
import com.fleetmanager.model.Node;
import com.fleetmanager.dto.NodeResponse;
import com.fleetmanager.model.NodeStatus;
import com.fleetmanager.service.NodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.MDC;

/**
 * NodeController handles all REST API endpoints for fleet node management.
 * 
 * This controller exposes endpoints for:
 * - Node registration and heartbeat updates
 * - Querying node inventory (all nodes, specific node, by status)
 * - Fleet status overview (node counts)
 * 
 * All endpoints are prefixed with /api/nodes and support CORS for frontend access.
 * Error handling is centralized through GlobalExceptionHandler for consistent responses.
 * 
 * @author Fleet Management Team
 * @version 2.0.0
 */
@RestController
@RequestMapping("/api/nodes")
@Slf4j
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    /**
     * Receives and processes a heartbeat signal from a fleet node.
     * 
     * Heartbeats are sent periodically by agents to indicate they are online and responsive.
     * This endpoint either registers a new node or updates an existing one with the latest
     * status information. The node is automatically marked as ONLINE when a heartbeat is received.
     * 
     * HTTP Method: POST
     * Endpoint: /api/nodes/heartbeat
     * Request Body: HeartbeatRequest (JSON)
     * Response: Saved Node entity (JSON) with HTTP 200 OK
     * Error: HTTP 500 if processing fails
     * 
     * @param request the heartbeat request containing node identification and status
     * @return ResponseEntity containing the registered/updated Node entity
     */
    @PostMapping("/heartbeat")
    public ResponseEntity<?> handleHeartbeat(@Valid @RequestBody HeartbeatRequest request) {
        MDC.put("nodeId", request.getNodeId());
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Heartbeat received from IP: {}", request.getIpAddress());
            Node savedNode = nodeService.registerOrUpdateNode(request);
            return ResponseEntity.ok(new NodeResponse(savedNode));
        } finally {
            MDC.clear();
        }
    }

    /**
     * Retrieves all nodes currently registered in the fleet with pagination support.
     * 
     * Used by dashboard, frontend, and administrative interfaces to list the fleet inventory.
     * Returns all nodes regardless of status (both ONLINE and OFFLINE), sorted by most recent
     * heartbeat first.
     * 
     * HTTP Method: GET
     * Endpoint: /api/nodes?page=0&size=50
     * Query Parameters: page (default 0), size (default 50)
     * Response: Page of Node entities (JSON) with content, totalElements, totalPages, etc. with HTTP 200 OK
     * Error: HTTP 500 if retrieval fails
     * 
     * @param page the page number (0-indexed), defaults to 0
     * @param size the number of nodes per page, defaults to 50
     * @return ResponseEntity containing a Page of Node entities
     */
    @GetMapping
    public ResponseEntity<?> getAllNodes(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Retrieving all nodes - page: {}, size: {}", page, size);
            Page<Node> nodes = nodeService.getAllNodesPaginated(page, size);
            return ResponseEntity.ok(nodes.map(NodeResponse::new));
        } finally {
            MDC.clear();
        }
    }

    /**
     * Retrieves a specific node by its unique nodeId.
     * 
     * Used when fetching details for a particular node, such as in a node detail view
     * or when processing metrics for that node.
     * 
     * HTTP Method: GET
     * Endpoint: /api/nodes/{nodeId}
     * Path Parameter: nodeId - the unique node identifier
     * Response: Node entity (JSON) with HTTP 200 OK, or HTTP 404 Not Found if not found
     * Error: HTTP 500 if retrieval fails
     * 
     * @param nodeId the unique node identifier to retrieve
     * @return ResponseEntity containing the Node entity, or 404 if not found
     */
    @GetMapping("/{nodeId}")
    public ResponseEntity<?> getNodeById(@PathVariable String nodeId) {
        MDC.put("nodeId", nodeId);
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Retrieving node by ID: {}", nodeId);
                Optional<Node> node = nodeService.getNodeById(nodeId);
                return node.map(n -> ResponseEntity.ok(new NodeResponse(n)))
                    .orElse(ResponseEntity.notFound().build());
        } finally {
            MDC.clear();
        }
    }

    /**
     * Retrieves all nodes with a specific operational status.
     * 
     * Used to query fleet status, for example to get all ONLINE nodes for a health check
     * or all OFFLINE nodes for troubleshooting.
     * 
     * HTTP Method: GET
     * Endpoint: /api/nodes/status/{status}
     * Path Parameter: status - the status filter (ONLINE or OFFLINE)
     * Response: List of Node entities matching the status (JSON) with HTTP 200 OK
     * Error: HTTP 400 if status is invalid, HTTP 500 if retrieval fails
     * 
     * @param status the NodeStatus to filter by (as string, will be converted to enum)
     * @return ResponseEntity containing a list of matching Node entities
     */
    @GetMapping("/status/{status}")
    public ResponseEntity<?> getNodesByStatus(@PathVariable String status) {
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Retrieving nodes by status: {}", status);
            
            // Parse string to NodeStatus enum - throws IllegalArgumentException if invalid
            NodeStatus nodeStatus = NodeStatus.valueOf(status.toUpperCase());
            
            List<Node> nodes = nodeService.getNodesByStatus(nodeStatus);
            List<NodeResponse> response = nodes.stream().map(NodeResponse::new).toList();
            return ResponseEntity.ok(response);
        } finally {
            MDC.clear();
        }
    }

    /**
     * Retrieves fleet-level statistics and node counts.
     * 
     * Provides a summary of fleet status including total nodes, online count, and offline count.
     * Used by dashboards and monitoring systems for quick fleet health overview.
     * Uses an optimized single query with GROUP BY instead of multiple separate queries.
     * 
     * HTTP Method: GET
     * Endpoint: /api/nodes/count
     * Response: JSON object with {"total": N, "online": N, "offline": N} and HTTP 200 OK
     * Error: HTTP 500 if retrieval fails
     * 
     * @return ResponseEntity containing a map with node count statistics
     */
    @GetMapping("/count")
    public ResponseEntity<?> getNodeCounts() {
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Retrieving node counts");
            Map<String, Long> counts = nodeService.getNodeCountsSummary();
            return ResponseEntity.ok(counts);
        } finally {
            MDC.clear();
        }
    }

}