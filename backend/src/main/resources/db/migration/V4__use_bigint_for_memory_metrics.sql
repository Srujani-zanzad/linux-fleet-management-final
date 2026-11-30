-- V4: Align memory metric columns with MetricsSnapshot Long fields

ALTER TABLE metrics_snapshots
    ALTER COLUMN memory_used_mb TYPE BIGINT,
    ALTER COLUMN memory_total_mb TYPE BIGINT;
