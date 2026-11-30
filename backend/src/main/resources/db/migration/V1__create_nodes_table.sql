-- V1: Create nodes table
-- This table stores information about managed fleet nodes (Linux machines)

CREATE TABLE nodes (
    id BIGSERIAL PRIMARY KEY,
    node_id VARCHAR(255) UNIQUE NOT NULL,
    hostname VARCHAR(255),
    ip_address VARCHAR(255),
    os_info VARCHAR(255),
    status VARCHAR(50),
    last_heartbeat TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
