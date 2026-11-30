-- V2: Create metrics_snapshots table
-- This table stores performance metrics collected from fleet nodes

CREATE TABLE metrics_snapshots (
    id BIGSERIAL PRIMARY KEY,
    node_id VARCHAR(255) NOT NULL,
    cpu_usage_percent DOUBLE PRECISION,
    memory_used_mb INTEGER,
    memory_total_mb INTEGER,
    disk_used_gb DOUBLE PRECISION,
    disk_total_gb DOUBLE PRECISION,
    uptime_seconds BIGINT,
    collected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (node_id) REFERENCES nodes(node_id)
);
