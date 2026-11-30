package com.fleetmanager.repository;

import com.fleetmanager.model.MetricsSnapshot;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * MetricsRepository provides data access operations for MetricsSnapshot entities.
 *
 * Spring Data JPA automatically implements CRUD operations and custom query methods.
 * This repository handles all database interactions related to system metrics collected
 * from fleet nodes, enabling historical analysis, trend detection, and performance reporting.
 *
 * Query method naming conventions use JPA's method name parsing to build queries:
 * - "Node_NodeId" navigates the relationship from MetricsSnapshot to Node.nodeId
 * - "OrderByCollectedAtDesc" sorts by collection timestamp in descending order (newest first)
 * - "Top10" limits results to the 10 most recent records
 *
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Repository
public interface MetricsRepository extends JpaRepository<MetricsSnapshot, Long> {

    /**
     * Finds all metrics snapshots for a given node, ordered by collection time (newest first).
     *
     * Used for comprehensive historical analysis, trend detection, and performance reports.
     * Can return a large result set, so pagination is recommended for production use.
     *
     * @param nodeId the unique node identifier
     * @return List of MetricsSnapshot entities for the node, ordered newest first
     */
    List<MetricsSnapshot> findByNode_NodeIdOrderByCollectedAtDesc(String nodeId);

    /**
     * Finds the 10 most recent metrics snapshots for a given node.
     *
     * Used for dashboard displays, recent performance summaries, and quick trend analysis.
     * Returns a bounded result set suitable for UI rendering or quick reports.
     *
     * @param nodeId the unique node identifier
     * @return List of up to 10 most recent MetricsSnapshot entities, ordered newest first
     */
    List<MetricsSnapshot> findTop10ByNode_NodeIdOrderByCollectedAtDesc(String nodeId);

    /**
     * Finds a page of metrics snapshots for a given node, ordered by collection time (newest first).
     *
     * Used by paginated node metrics APIs to support offset-based loading while preserving
     * the existing newest-first ordering.
     *
     * @param nodeId the unique node identifier
     * @param pageable pagination and sorting information
     * @return Page of MetricsSnapshot entities ordered newest first
     */
    Page<MetricsSnapshot> findByNode_NodeIdOrderByCollectedAtDesc(String nodeId, Pageable pageable);

    /**
     * Finds the single most recent metrics snapshot for a given node.
     *
     * Used to display the latest metrics on dashboards, health checks, and status pages.
     * Returns an Optional since a node may have no metrics collected yet (e.g., newly registered).
     *
     * @param nodeId the unique node identifier
     * @return Optional containing the most recent MetricsSnapshot, or empty if no metrics exist
     */
    Optional<MetricsSnapshot> findTopByNode_NodeIdOrderByCollectedAtDesc(String nodeId);

    /**
     * Finds metrics snapshots collected after a given cutoff.
     *
     * Used to power timeline and recent-history features without retrieving the entire history.
     *
     * @param cutoff the Instant cutoff
     * @return List of MetricsSnapshot entities collected after the cutoff
     */
    List<MetricsSnapshot> findByCollectedAtAfter(Instant cutoff);

}
