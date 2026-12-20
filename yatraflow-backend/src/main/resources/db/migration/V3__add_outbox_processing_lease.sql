ALTER TABLE outbox_events
    ADD COLUMN claimed_at TIMESTAMPTZ;

CREATE INDEX idx_outbox_claimable_events
    ON outbox_events (status, next_attempt_at, claimed_at, id);