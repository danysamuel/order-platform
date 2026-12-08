CREATE TABLE processed_events (
                                  event_key VARCHAR(100) PRIMARY KEY,
                                  processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);