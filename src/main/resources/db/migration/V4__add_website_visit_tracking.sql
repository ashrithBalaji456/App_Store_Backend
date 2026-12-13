-- Track privacy-safe website open/click counts ("website users") across all web-enabled apps
ALTER TABLE applications
    ADD COLUMN IF NOT EXISTS website_visits BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS website_visit_events (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES applications(id) ON DELETE CASCADE,
    visited_at TIMESTAMP WITH TIME ZONE NOT NULL,
    anonymous_session_id VARCHAR(128)
);

CREATE INDEX IF NOT EXISTS idx_website_visits_app_time
    ON website_visit_events(application_id, visited_at);
