-- V6: SSH credentials on nodes + node action audit log (onboarding / remote actions)

ALTER TABLE nodes
    ADD COLUMN IF NOT EXISTS ssh_port INTEGER,
    ADD COLUMN IF NOT EXISTS ssh_username VARCHAR(255),
    ADD COLUMN IF NOT EXISTS ssh_credential VARCHAR(8192);

CREATE TABLE IF NOT EXISTS node_actions (
    id BIGSERIAL PRIMARY KEY,
    node_id VARCHAR(255) NOT NULL,
    action VARCHAR(255) NOT NULL,
    command VARCHAR(1024),
    requested_by VARCHAR(255) NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    result VARCHAR(50),
    log TEXT
);

CREATE INDEX IF NOT EXISTS idx_node_actions_node_id ON node_actions (node_id);
