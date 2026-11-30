-- V3: Add database indexes
-- These indexes optimize query performance for common access patterns

CREATE INDEX idx_nodes_status ON nodes(status);
CREATE INDEX idx_metrics_node_id ON metrics_snapshots(node_id);
CREATE INDEX idx_metrics_collected_at ON metrics_snapshots(collected_at DESC);
