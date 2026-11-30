package com.fleetmanager.service;

import com.fleetmanager.dto.HeartbeatRequest;
import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import com.fleetmanager.exception.InvalidStatusException;
import com.fleetmanager.repository.NodeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * NodeService provides business logic for managing fleet nodes.
 *
 * This service handles node registration, heartbeat updates, status tracking, and
 * online/offline detection. It acts as the intermediary between REST controllers and
 * the data access layer (NodeRepository).
 *
 * Key responsibilities:
 * - Register new nodes or update existing ones based on heartbeat signals
 * - Query nodes by various criteria (all, by ID, by status)
 * - Detect offline nodes based on heartbeat timeout
 * - Maintain transactional consistency for database operations
 *
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class NodeService {

    private final NodeRepository nodeRepository;

    /**
     * Registers a new node or updates an existing one based on a heartbeat request.
     *
     * If the node does not exist, a new Node entity is created with ONLINE status
     * and initial registration timestamp. If the node already exists, its information
     * is updated with the latest details from the heartbeat, and the lastHeartbeat
     * timestamp is refreshed to the current time.
     *
     * SAFEGUARD: If a heartbeat arrives with a nodeId that doesn't already exist,
     * but the hostname+IP matches a DIFFERENT existing row, a warning is logged
     * (possible stale agent state) rather than silently creating a duplicate row.
     * The heartbeat still creates the new row as-is because the agent may legitimately
     * be running without SSH onboarding (e.g. the standalone docker-compose agent).
     *
     * This method is transactional to ensure atomic operations on the database.
     *
     * @param request the HeartbeatRequest containing node identification and status data
     * @return the registered or updated Node entity
     * @throws IllegalArgumentException if the request is null
     */
    @Transactional
    public Node registerOrUpdateNode(HeartbeatRequest request) {
        try {
            if (request == null) {
                throw new IllegalArgumentException("HeartbeatRequest cannot be null");
            }

            String nodeId = request.getNodeId();
            Instant now = Instant.now();

            Optional<Node> existingNode = nodeRepository.findByNodeId(nodeId);

            if (existingNode.isEmpty()) {
                // Safeguard: check if another row already has the same hostname/IP under a different nodeId
                List<Node> hostnameMatches = nodeRepository.findAllByHostnameOrIpAddress(
                        request.getHostname(), request.getIpAddress());
                if (!hostnameMatches.isEmpty()) {
                    log.warn("Heartbeat from nodeId='{}' (hostname='{}', ip='{}') but a node with the same " +
                             "hostname/IP already exists under nodeId='{}'. Possible stale agent state — " +
                             "the agent may be using a self-generated ID instead of the onboarded one.",
                            nodeId, request.getHostname(), request.getIpAddress(),
                            hostnameMatches.get(0).getNodeId());
                }

                // Create new node
                Node newNode = new Node();
                newNode.setNodeId(nodeId);
                newNode.setHostname(request.getHostname());
                newNode.setIpAddress(request.getIpAddress());
                newNode.setOsInfo(request.getOsInfo());
                newNode.setStatus(NodeStatus.ONLINE);
                newNode.setLastHeartbeat(now);

                Node savedNode = nodeRepository.save(newNode);
                log.info("New node registered: {}", nodeId);
                return savedNode;
            } else {
                // Update existing node — SSH credentials are NOT touched here, preserving onboarding values
                Node node = existingNode.get();
                node.setHostname(request.getHostname());
                node.setIpAddress(request.getIpAddress());
                node.setOsInfo(request.getOsInfo());
                node.setStatus(NodeStatus.ONLINE);
                node.setLastHeartbeat(now);

                Node updatedNode = nodeRepository.save(node);
                log.info("Heartbeat received from: {}", nodeId);
                return updatedNode;
            }
        } catch (IllegalArgumentException e) {
            log.error("Invalid heartbeat request: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error registering or updating node: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to register or update node", e);
        }
    }

    /**
     * Retrieves all nodes currently registered in the fleet.
     *
     * @return List of all Node entities; empty list if no nodes exist
     */
    public List<Node> getAllNodes() {
        try {
            List<Node> nodes = nodeRepository.findAll();
            log.debug("Retrieved {} nodes from database", nodes.size());
            return nodes;
        } catch (Exception e) {
            log.error("Error retrieving all nodes: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve all nodes", e);
        }
    }

    /**
     * Retrieves a specific node by its unique nodeId.
     *
     * @param nodeId the unique node identifier
     * @return Optional containing the Node if found, or empty if not found
     */
    public Optional<Node> getNodeById(String nodeId) {
        try {
            if (nodeId == null || nodeId.isBlank()) {
                throw new IllegalArgumentException("nodeId cannot be null or blank");
            }

            Optional<Node> node = nodeRepository.findByNodeId(nodeId);
            if (node.isPresent()) {
                log.debug("Node found: {}", nodeId);
            } else {
                log.warn("Node not found: {}", nodeId);
            }
            return node;
        } catch (IllegalArgumentException e) {
            log.error("Invalid nodeId: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving node by ID {}: {}", nodeId, e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve node by ID", e);
        }
    }

    /**
     * Retrieves all nodes with a specific operational status.
     *
     * @param status the NodeStatus to filter by (ONLINE or OFFLINE)
     * @return List of Node entities with the specified status; empty if none found
     */
    public List<Node> getNodesByStatus(NodeStatus status) {
        try {
            if (status == null) {
                throw new InvalidStatusException("NodeStatus cannot be null");
            }

            List<Node> nodes = nodeRepository.findByStatus(status);
            log.debug("Retrieved {} nodes with status {}", nodes.size(), status);
            return nodes;
        } catch (InvalidStatusException e) {
            log.error("Invalid status filter: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error retrieving nodes by status {}: {}", status, e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve nodes by status", e);
        }
    }

    /**
     * Retrieves all nodes with pagination support, sorted by lastHeartbeat descending.
     *
     * @param page the page number (0-indexed)
     * @param size the number of nodes per page
     * @return Page containing the requested page of nodes
     */
    public Page<Node> getAllNodesPaginated(int page, int size) {
        try {
            PageRequest pageRequest = PageRequest.of(page, size, Sort.by("lastHeartbeat").descending());
            Page<Node> nodes = nodeRepository.findAll(pageRequest);
            log.debug("Retrieved page {} with {} nodes", page, nodes.getSize());
            return nodes;
        } catch (Exception e) {
            log.error("Error retrieving paginated nodes: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve paginated nodes", e);
        }
    }

    /**
     * Retrieves node counts aggregated by status in a single query.
     *
     * @return Map containing "total", "online", and "offline" keys with their respective counts
     */
    public Map<String, Long> getNodeCountsSummary() {
        try {
            List<Object[]> results = nodeRepository.countByStatus();
            Map<String, Long> countMap = new HashMap<>();
            countMap.put("total", 0L);
            countMap.put("online", 0L);
            countMap.put("offline", 0L);

            // Aggregate results from GROUP BY query
            for (Object[] result : results) {
                NodeStatus status = (NodeStatus) result[0];
                Long count = ((Number) result[1]).longValue();
                countMap.put(status.toString().toLowerCase(), count);
                countMap.put("total", countMap.get("total") + count);
            }

            log.debug("Node counts: {}", countMap);
            return countMap;
        } catch (Exception e) {
            log.error("Error retrieving node counts summary: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to retrieve node counts summary", e);
        }
    }

    /**
     * Marks nodes as OFFLINE if their last heartbeat is older than the specified timeout.
     *
     * This method is typically called by a scheduled task (e.g., every minute) to detect
     * nodes that have stopped sending heartbeats. If a node's lastHeartbeat is before
     * (now - heartbeatTimeoutSeconds) and its status is currently ONLINE, it is marked
     * as OFFLINE.
     *
     * @param heartbeatTimeoutSeconds the number of seconds to wait before marking a node offline
     * @throws IllegalArgumentException if heartbeatTimeoutSeconds is negative
     */
    @Transactional
    public void markOfflineNodes(int heartbeatTimeoutSeconds) {
        try {
            if (heartbeatTimeoutSeconds < 0) {
                throw new IllegalArgumentException("heartbeatTimeoutSeconds cannot be negative");
            }

            Instant threshold = Instant.now().minusSeconds(heartbeatTimeoutSeconds);
            int markedOfflineCount = nodeRepository.markStaleNodesOffline(threshold);

            if (markedOfflineCount > 0) {
                log.info("Marked {} nodes as offline due to heartbeat timeout", markedOfflineCount);
            } else {
                log.debug("No nodes to mark offline. Timeout threshold: {} seconds", heartbeatTimeoutSeconds);
            }
        } catch (IllegalArgumentException e) {
            log.error("Invalid heartbeat timeout: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("Error marking offline nodes with timeout {} seconds: {}",
                    heartbeatTimeoutSeconds, e.getMessage(), e);
            throw new RuntimeException("Failed to mark offline nodes", e);
        }
    }

}
