package com.fleetmanager.repository;

import com.fleetmanager.model.Node;
import com.fleetmanager.model.NodeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * NodeRepository provides data access operations for Node entities.
 *
 * Spring Data JPA automatically implements CRUD operations and custom query methods.
 * This repository handles all database interactions related to fleet nodes, including
 * registration, status queries, and heartbeat-based availability checks.
 *
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Repository
public interface NodeRepository extends JpaRepository<Node, Long> {

    /**
     * Finds a node by its unique nodeId string.
     *
     * Used during heartbeat and metrics reception to locate the corresponding node record.
     * Returns an Optional since a node might not exist if the agent is sending data for an
     * unregistered node ID.
     *
     * @param nodeId the unique node identifier (e.g., "node-ubuntu-server-a1b2c3d4")
     * @return Optional containing the node if found, or empty if not found
     */
    Optional<Node> findByNodeId(String nodeId);

    /**
     * Finds nodes by hostname or IP address during onboarding checks.
     * Returns a list because repeated onboardings / agent heartbeats can create
     * multiple rows that share a hostname.
     * Kept for duplicate-prevention checks; no longer the merge key for onboarding.
     */
    @Query("SELECT n FROM Node n WHERE n.hostname = :hostname OR n.ipAddress = :ipAddress ORDER BY n.id DESC")
    List<Node> findAllByHostnameOrIpAddress(@Param("hostname") String hostname, @Param("ipAddress") String ipAddress);

    /**
     * Finds all nodes with a given operational status.
     *
     * Used to query fleet status, for example to get all currently ONLINE nodes
     * or all nodes that are marked as OFFLINE for troubleshooting.
     *
     * @param status the NodeStatus to filter by (ONLINE or OFFLINE)
     * @return List of nodes matching the given status; empty if none found
     */
    List<Node> findByStatus(NodeStatus status);

    /**
     * Finds all nodes whose last heartbeat was before a given threshold time.
     *
     * Used by a scheduled task to detect nodes that have gone offline. If a node's
     * lastHeartbeat is older than the configured timeout threshold, it should be marked
     * as OFFLINE.
     *
     * @param threshold the Instant cutoff point
     * @return List of nodes with lastHeartbeat before the threshold
     */
    List<Node> findByLastHeartbeatBefore(Instant threshold);

    /**
     * Checks whether a node with the given nodeId already exists in the database.
     *
     * Used during node registration to prevent duplicate registrations with the same nodeId.
     * Faster than findByNodeId() when only a boolean result is needed.
     *
     * @param nodeId the unique node identifier to check
     * @return true if a node with this ID exists, false otherwise
     */
    boolean existsByNodeId(String nodeId);

    /**
     * Marks stale online nodes as OFFLINE in a single bulk update.
     *
     * This is used by the heartbeat timeout scanner to avoid iterating over each
     * stale node and saving it individually.
     *
     * @param threshold the Instant cutoff before which online nodes are stale
     * @return number of rows updated
     */
    @Modifying
    @Query("UPDATE Node n SET n.status = com.fleetmanager.model.NodeStatus.OFFLINE " +
           "WHERE n.status = com.fleetmanager.model.NodeStatus.ONLINE " +
           "AND n.lastHeartbeat < :threshold")
    int markStaleNodesOffline(@Param("threshold") Instant threshold);

    /**
     * Finds all nodes with pagination support.
     *
     * Used for efficient retrieval of large node lists with sorting and paging.
     * Supports sorting by various node attributes.
     *
     * @param pageable pagination and sorting configuration
     * @return Page containing nodes for the requested page
     */
    Page<Node> findAll(Pageable pageable);

    /**
     * Groups nodes by status and counts them.
     *
     * Returns a list of Object arrays where each array contains:
     * - [0] NodeStatus (the status value)
     * - [1] Long (the count of nodes with that status)
     *
     * Used to efficiently retrieve node counts by status in a single query.
     *
     * @return List of Object arrays with status and count pairs
     */
    @Query("SELECT n.status, COUNT(n) FROM Node n GROUP BY n.status")
    List<Object[]> countByStatus();

}
