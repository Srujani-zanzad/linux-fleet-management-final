-- V5: Align nodes table with Node.registeredAt

ALTER TABLE nodes
    ADD COLUMN registered_at TIMESTAMP;

UPDATE nodes
SET registered_at = COALESCE(created_at, CURRENT_TIMESTAMP)
WHERE registered_at IS NULL;

ALTER TABLE nodes
    ALTER COLUMN registered_at SET DEFAULT CURRENT_TIMESTAMP,
    ALTER COLUMN registered_at SET NOT NULL;
