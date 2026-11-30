package com.fleetmanager.scheduler;

import com.fleetmanager.service.NodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * NodeStatusScheduler is responsible for periodically checking and updating node statuses.
 * 
 * This component runs scheduled tasks to detect nodes that have stopped sending heartbeats
 * and automatically marks them as OFFLINE. This is the core mechanism for automatic online/offline
 * detection in the fleet management system.
 * 
 * The scheduler runs independently on a background thread and does not block other operations.
 * 
 * Key responsibilities:
 * - Periodically check for nodes with stale heartbeats
 * - Mark nodes as OFFLINE if they haven't sent a heartbeat within the threshold
 * - Log scheduling activities for monitoring and debugging
 * 
 * @author Fleet Management Team
 * @version 1.0.0
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class NodeStatusScheduler {

    private final NodeService nodeService;

    /**
     * Periodically checks and updates node statuses based on heartbeat activity.
     * 
     * This method runs every 30 seconds (fixedDelay = 30000 milliseconds). It invokes the
     * NodeService to find and mark any nodes as OFFLINE if they have not sent a heartbeat
     * within the 60-second threshold.
     * 
     * IMPORTANT CONCEPT: fixedDelay vs fixedRate
     * - fixedDelay: waits 30s AFTER the previous execution finishes before running again.
     *   If the task takes 5 seconds, the gap between end and start is 30 seconds.
     * - fixedRate: runs every 30s regardless of how long the task takes.
     *   If the task takes 5 seconds, it still runs at 30s intervals (5 seconds of overlap possible).
     * 
     * We use fixedDelay here to ensure each execution fully completes before the next one starts,
     * preventing concurrent scheduling conflicts.
     * 
     * OFFLINE THRESHOLD EXPLANATION (60 seconds):
     * - Agents typically send heartbeats every N seconds (e.g., 10-15 seconds)
     * - A 60-second threshold allows for 4-6 missed heartbeats before marking offline
     * - This provides a reasonable balance between:
     *   * Responsiveness: detecting problems within ~1 minute
     *   * Tolerance: allowing for transient network issues
     *   * Stability: avoiding false positives from temporary delays
     * 
     * If a node is detected offline but the issue is temporary, the next heartbeat will
     * immediately mark it back as ONLINE.
     * 
     * All exceptions are caught and logged to prevent scheduler thread crashes.
     */
    @Scheduled(fixedDelay = 30000)
    public void checkNodeStatuses() {
        try {
            log.info("Running node status check...");
            
            // Mark any nodes with stale heartbeats (older than 60 seconds) as OFFLINE
            nodeService.markOfflineNodes(60);
            
            log.info("Node status check complete");
        } catch (Exception e) {
            log.error("Error during node status check: {}", e.getMessage(), e);
        }
    }

}
