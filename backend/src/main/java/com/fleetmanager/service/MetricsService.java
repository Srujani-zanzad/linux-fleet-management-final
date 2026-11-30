package com.fleetmanager.service;

import com.fleetmanager.dto.MetricsRequest;
import com.fleetmanager.model.MetricsSnapshot;
import com.fleetmanager.model.Node;
import com.fleetmanager.repository.MetricsRepository;
import com.fleetmanager.repository.NodeRepository;
import com.fleetmanager.exception.NodeNotFoundException;
import com.fleetmanager.exception.MetricsCollectionException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * MetricsService provides business logic for managing and querying system metrics snapshots.
 * 
 * This service handles the storage of system performance metrics (CPU, memory, disk, uptime)
 * collected from fleet nodes. It acts as the intermediary between REST controllers and the
 * data access layer (MetricsRepository, NodeRepository).
 * 
 * Key responsibilities:
 * - Persist metrics snapshots collected from nodes
 * - Query historical metrics for analysis and trending
 * - Provide summary metrics for dashboards and status pages
 * - Calculate derived metrics (memory usage %, disk usage %)
 * 
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MetricsService {

    private final MetricsRepository metricsRepository;
    private final NodeRepository nodeRepository;

    /**
     * Saves a new metrics snapshot from a metrics request.
     * 
     * This method finds the corresponding Node entity, creates a MetricsSnapshot
     * from the request data, and persists it to the database. If the node does not
     * exist, a RuntimeException is thrown since metrics must be associated with a
     * registered node.
     * 
     * This method is transactional to ensure atomic database operations.
     * 
     * @param request the MetricsRequest containing system metrics data
     * @return the saved MetricsSnapshot entity
     * @throws RuntimeException if the node is not found or if save operation fails
     */
    @Transactional
    public MetricsSnapshot saveMetrics(MetricsRequest request) {
        try {
            if (request == null) {
                throw new IllegalArgumentException("MetricsRequest cannot be null");
            }

            String nodeId = request.getNodeId();
            
            // Find the node; throw exception if not found
            Optional<Node> nodeOptional = nodeRepository.findByNodeId(nodeId);
            if (nodeOptional.isEmpty()) {
                String errorMsg = "Node not found: " + nodeId;
                log.error(errorMsg);
                throw new NodeNotFoundException(errorMsg);
            }

            Node node = nodeOptional.get();

            // Build MetricsSnapshot from request
            MetricsSnapshot snapshot = MetricsSnapshot.builder()
                    .node(node)
                    .cpuUsagePercent(request.getCpuUsagePercent())
                    .memoryUsedMb(request.getMemoryUsedMb())
                    .memoryTotalMb(request.getMemoryTotalMb())
                    .diskUsedGb(request.getDiskUsedGb())
                    .diskTotalGb(request.getDiskTotalGb())
                    .uptimeSeconds(request.getUptimeSeconds())
                    .build();

            // Save and return
            MetricsSnapshot savedSnapshot = metricsRepository.save(snapshot);
            log.debug("Metrics saved for node: {} | CPU: {}%", nodeId, request.getCpuUsagePercent());
            return savedSnapshot;

        } catch (IllegalArgumentException e) {
            log.error("Invalid metrics request: {}", e.getMessage());
            throw e;
        } catch (NodeNotFoundException e) {
            // Re-throw NodeNotFoundException as-is
            throw e;
        } catch (Exception e) {
            log.error("Error saving metrics: {}", e.getMessage(), e);
            throw new MetricsCollectionException("Failed to save metrics", e);
        }
    }

    /**
     * Retrieves all metrics snapshots for a specific node, ordered by collection time (newest first).
     * 
     * Used for comprehensive historical analysis, trend detection, and performance reporting.
     * Can return a large result set, so pagination is recommended for production use.
     * 
     * @param nodeId the unique node identifier
     * @return List of MetricsSnapshot entities for the node, ordered newest first; empty list if no metrics exist
     * @throws IllegalArgumentException if nodeId is null or blank
     */
    public List<MetricsSnapshot> getMetricsForNode(String nodeId) {
        try {
            if (nodeId == null || nodeId.isBlank()) {
                throw new IllegalArgumentException("nodeId cannot be null or blank");
            }

            List<MetricsSnapshot> metrics = metricsRepository.findByNode_NodeIdOrderByCollectedAtDesc(nodeId);
            log.debug("Retrieved {} metrics snapshots for node: {}", metrics.size(), nodeId);
            return metrics;

        } catch (IllegalArgumentException e) {
            log.error("Invalid nodeId: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving metrics for node {}: {}", nodeId, e.getMessage(), e);
            throw new MetricsCollectionException("Failed to retrieve metrics for node", e);
        }
    }

    /**
     * Retrieves the 10 most recent metrics snapshots for a specific node.
     * 
     * Used for dashboard displays, recent performance summaries, and quick trend analysis.
     * Returns a bounded result set suitable for UI rendering without pagination.
     * 
     * @param nodeId the unique node identifier
     * @return List of up to 10 most recent MetricsSnapshot entities, ordered newest first
     * @throws IllegalArgumentException if nodeId is null or blank
     */
    public List<MetricsSnapshot> getRecentMetrics(String nodeId) {
        try {
            if (nodeId == null || nodeId.isBlank()) {
                throw new IllegalArgumentException("nodeId cannot be null or blank");
            }

            List<MetricsSnapshot> recentMetrics = metricsRepository.findTop10ByNode_NodeIdOrderByCollectedAtDesc(nodeId);
            log.debug("Retrieved {} recent metrics snapshots for node: {}", recentMetrics.size(), nodeId);
            return recentMetrics;

        } catch (IllegalArgumentException e) {
            log.error("Invalid nodeId: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving recent metrics for node {}: {}", nodeId, e.getMessage(), e);
            throw new MetricsCollectionException("Failed to retrieve recent metrics for node", e);
        }
    }

    /**
     * Retrieves a page of metrics snapshots for a specific node, ordered by collection time (newest first).
     * 
     * Default paging behavior preserves the existing top-10 newest-first result when callers
     * omit page and size parameters by defaulting to page=0, size=10 in the controller.
     * 
     * @param nodeId the unique node identifier
     * @param pageable pagination information
     * @return Page of MetricsSnapshot entities ordered newest first
     * @throws IllegalArgumentException if nodeId is null or blank
     */
    public Page<MetricsSnapshot> getRecentMetrics(String nodeId, Pageable pageable) {
        try {
            if (nodeId == null || nodeId.isBlank()) {
                throw new IllegalArgumentException("nodeId cannot be null or blank");
            }
            if (pageable == null) {
                throw new IllegalArgumentException("pageable cannot be null");
            }

            Page<MetricsSnapshot> recentMetrics = metricsRepository.findByNode_NodeIdOrderByCollectedAtDesc(nodeId, pageable);
            log.debug("Retrieved page {} of metrics snapshots for node: {} with {} elements", recentMetrics.getNumber(), nodeId, recentMetrics.getNumberOfElements());
            return recentMetrics;

        } catch (IllegalArgumentException e) {
            log.error("Invalid nodeId or pageable: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving paginated recent metrics for node {}: {}", nodeId, e.getMessage(), e);
            throw new MetricsCollectionException("Failed to retrieve recent metrics for node", e);
        }
    }

    /**
     * Retrieves the single most recent metrics snapshot for a specific node.
     * 
     * Used to display the latest metrics on dashboards, health checks, and status pages.
     * Returns an Optional since a node may have no metrics collected yet.
     * 
     * @param nodeId the unique node identifier
     * @return Optional containing the most recent MetricsSnapshot, or empty if no metrics exist
     * @throws IllegalArgumentException if nodeId is null or blank
     */
    public Optional<MetricsSnapshot> getLatestMetrics(String nodeId) {
        try {
            if (nodeId == null || nodeId.isBlank()) {
                throw new IllegalArgumentException("nodeId cannot be null or blank");
            }

            Optional<MetricsSnapshot> latestMetrics = metricsRepository.findTopByNode_NodeIdOrderByCollectedAtDesc(nodeId);
            if (latestMetrics.isPresent()) {
                log.debug("Retrieved latest metrics for node: {}", nodeId);
            } else {
                log.debug("No metrics found for node: {}", nodeId);
            }
            return latestMetrics;

        } catch (IllegalArgumentException e) {
            log.error("Invalid nodeId: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving latest metrics for node {}: {}", nodeId, e.getMessage(), e);
            throw new MetricsCollectionException("Failed to retrieve latest metrics for node", e);
        }
    }

    /**
     * Builds a summary map of the latest metrics and statistics for a node.
     * 
     * This method retrieves the most recent metrics snapshot and constructs a summary
     * containing the latest CPU, memory, and disk usage percentages, as well as the
     * total count of metrics snapshots for the node. Useful for dashboards and
     * quick status overviews.
     * 
     * The returned map contains:
     * - "nodeId": the node identifier
     * - "latestCpu": latest CPU usage percentage (or null if no metrics)
     * - "latestMemoryPercent": latest calculated memory usage percentage (or null if no metrics)
     * - "latestDiskPercent": latest calculated disk usage percentage (or null if no metrics)
     * - "snapshotCount": total number of metrics snapshots for this node
     * 
     * @param nodeId the unique node identifier
     * @return Map containing the node summary; keys may have null values if no metrics exist
     * @throws IllegalArgumentException if nodeId is null or blank
     */
    public Map<String, Object> getNodeSummary(String nodeId) {
        try {
            if (nodeId == null || nodeId.isBlank()) {
                throw new IllegalArgumentException("nodeId cannot be null or blank");
            }

            Map<String, Object> summary = new HashMap<>();
            summary.put("nodeId", nodeId);

            // Get latest metrics if available
            Optional<MetricsSnapshot> latestMetrics = getLatestMetrics(nodeId);
            
            if (latestMetrics.isPresent()) {
                MetricsSnapshot snapshot = latestMetrics.get();
                summary.put("latestCpu", snapshot.getCpuUsagePercent());
                summary.put("latestMemoryPercent", snapshot.getMemoryUsagePercent());
                summary.put("latestDiskPercent", snapshot.getDiskUsagePercent());
            } else {
                summary.put("latestCpu", null);
                summary.put("latestMemoryPercent", null);
                summary.put("latestDiskPercent", null);
            }

            // Get total snapshot count
            List<MetricsSnapshot> allMetrics = getMetricsForNode(nodeId);
            summary.put("snapshotCount", allMetrics.size());

            log.debug("Generated summary for node: {} with {} snapshots", nodeId, allMetrics.size());
            return summary;

        } catch (IllegalArgumentException e) {
            log.error("Invalid nodeId: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error generating summary for node {}: {}", nodeId, e.getMessage(), e);
            throw new MetricsCollectionException("Failed to generate node summary", e);
        }
    }

}
