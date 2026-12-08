CREATE TABLE outbox_events (
                               id BIGSERIAL PRIMARY KEY,
                               topic VARCHAR(100) NOT NULL,
                               event_key VARCHAR(100) NOT NULL,
                               payload TEXT NOT NULL,
                               created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
                               sent_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_outbox_unsent ON outbox_events (id) WHERE sent_at IS NULL;