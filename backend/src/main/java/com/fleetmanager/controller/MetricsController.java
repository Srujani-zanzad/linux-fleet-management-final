package com.fleetmanager.controller;

import com.fleetmanager.dto.MetricsRequest;
import com.fleetmanager.model.MetricsSnapshot;
import com.fleetmanager.dto.MetricsSnapshotResponse;
import com.fleetmanager.service.MetricsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.MDC;

/**
 * MetricsController handles all REST API endpoints for system metrics management.
 * 
 * This controller exposes endpoints for:
 * - Submitting new metrics snapshots from fleet nodes
 * - Querying historical metrics for analysis and trending
 * - Retrieving the latest metrics for status pages
 * - Getting summary metrics for dashboards
 * 
 * All endpoints are prefixed with /api/metrics and support CORS for frontend access.
 * Error handling is centralized through GlobalExceptionHandler for consistent responses.
 * 
 * @author Fleet Management Team
 * @version 2.0.0
 */
@RestController
@RequestMapping("/api/metrics")
@Slf4j
@RequiredArgsConstructor
public class MetricsController {

    private final MetricsService metricsService;

    /**
     * Receives and processes system metrics from a fleet node.
     * 
     * This endpoint accepts a MetricsRequest containing CPU, memory, disk, and uptime metrics
     * from a node agent. The metrics are validated and persisted to the database as a
     * MetricsSnapshot entity. These snapshots form the time-series data for historical analysis
     * and performance monitoring.
     * 
     * HTTP Method: POST
     * Endpoint: /api/metrics
     * Request Body: MetricsRequest (JSON)
     * Response: Saved MetricsSnapshot entity (JSON) with HTTP 201 CREATED
     * Error: HTTP 500 if processing fails
     * 
     * @param request the metrics request containing system performance data
     * @return ResponseEntity containing the saved MetricsSnapshot entity with status 201
     */
    @PostMapping
    public ResponseEntity<?> saveMetrics(@Valid @RequestBody MetricsRequest request) {
        MDC.put("nodeId", request.getNodeId());
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Metrics received from node: {}", request.getNodeId());
            MetricsSnapshot savedSnapshot = metricsService.saveMetrics(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(new MetricsSnapshotResponse(savedSnapshot));
        } finally {
            MDC.clear();
        }
    }

    /**
     * Retrieves recent metrics snapshots for a specific node.
     * 
     * Used for dashboard displays, performance graphs, and recent trend analysis.
     * Returns newest-first metrics snapshots with optional paging support.
     * Existing callers without query parameters continue to receive the same
     * top-10 behavior through default page=0,size=10.
     * 
     * HTTP Method: GET
     * Endpoint: /api/metrics/{nodeId}
     * Path Parameter: nodeId - the unique node identifier
     * Query Parameters: page (default 0), size (default 10)
     * Response: Page of MetricsSnapshotResponse entities (JSON) with HTTP 200 OK
     * Error: HTTP 500 if retrieval fails
     * 
     * @param nodeId the unique node identifier
     * @param page the page index (0-based), default 0
     * @param size the page size, default 10
     * @return ResponseEntity containing a Page of MetricsSnapshotResponse entities
     */
    @GetMapping("/{nodeId}")
    public ResponseEntity<?> getRecentMetrics(
            @PathVariable String nodeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        MDC.put("nodeId", nodeId);
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Retrieving recent metrics for node: {} page={} size={}", nodeId, page, size);
            Pageable pageable = PageRequest.of(page, size);
            Page<MetricsSnapshot> recentMetrics = metricsService.getRecentMetrics(nodeId, pageable);
            Page<MetricsSnapshotResponse> response = recentMetrics.map(MetricsSnapshotResponse::new);
            return ResponseEntity.ok(response);
        } finally {
            MDC.clear();
        }
    }

    /**
     * Retrieves the single most recent metrics snapshot for a specific node.
     * 
     * Used to display the latest system metrics on status pages, health checks, and
     * dashboard cards. Provides the most current CPU, memory, and disk usage data
     * for a node.
     * 
     * HTTP Method: GET
     * Endpoint: /api/metrics/{nodeId}/latest
     * Path Parameter: nodeId - the unique node identifier
     * Response: MetricsSnapshot entity (JSON) with HTTP 200 OK, or HTTP 404 Not Found if no metrics exist
     * Error: HTTP 500 if retrieval fails
     * 
     * @param nodeId the unique node identifier
     * @return ResponseEntity containing the latest MetricsSnapshot, or 404 if none found
     */
    @GetMapping("/{nodeId}/latest")
    public ResponseEntity<?> getLatestMetrics(@PathVariable String nodeId) {
        MDC.put("nodeId", nodeId);
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Retrieving latest metrics for node: {}", nodeId);
                Optional<MetricsSnapshot> latestMetrics = metricsService.getLatestMetrics(nodeId);
                return latestMetrics.map(ms -> ResponseEntity.ok(new MetricsSnapshotResponse(ms)))
                    .orElse(ResponseEntity.notFound().build());
        } finally {
            MDC.clear();
        }
    }

    /**
     * Retrieves a summary of the latest metrics and statistics for a specific node.
     * 
     * Returns a map containing the most recent CPU, memory, and disk usage percentages,
     * as well as the total count of metrics snapshots collected for the node. Useful
     * for dashboard widgets and quick node status summaries.
     * 
     * The response JSON contains:
     * - "nodeId": the node identifier
     * - "latestCpu": latest CPU usage percentage (or null if no metrics)
     * - "latestMemoryPercent": latest calculated memory usage percentage (or null if no metrics)
     * - "latestDiskPercent": latest calculated disk usage percentage (or null if no metrics)
     * - "snapshotCount": total number of metrics snapshots for this node
     * 
     * HTTP Method: GET
     * Endpoint: /api/metrics/{nodeId}/summary
     * Path Parameter: nodeId - the unique node identifier
     * Response: Summary map (JSON) with HTTP 200 OK
     * Error: HTTP 500 if retrieval fails
     * 
     * @param nodeId the unique node identifier
     * @return ResponseEntity containing the summary map with node metrics statistics
     */
    @GetMapping("/{nodeId}/summary")
    public ResponseEntity<?> getNodeSummary(@PathVariable String nodeId) {
        MDC.put("nodeId", nodeId);
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            log.info("Retrieving summary for node: {}", nodeId);
            Map<String, Object> summary = metricsService.getNodeSummary(nodeId);
            return ResponseEntity.ok(summary);
        } finally {
            MDC.clear();
        }
    }

}