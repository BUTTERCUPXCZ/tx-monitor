CREATE TABLE projects (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    platform   VARCHAR(20)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE project_keys (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    public_key VARCHAR(64) NOT NULL UNIQUE,
    active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE events (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id     BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    error_id       VARCHAR(64) NOT NULL,
    source         VARCHAR(10) NOT NULL,
    level          VARCHAR(10) NOT NULL,
    exception_type TEXT,
    message        TEXT,
    trace_id       VARCHAR(32),
    span_id        VARCHAR(16),
    service_name   TEXT,
    environment    TEXT,
    release        TEXT,
    payload        JSONB       NOT NULL,
    occurred_at    TIMESTAMPTZ NOT NULL,
    received_at    TIMESTAMPTZ NOT NULL,
    UNIQUE (project_id, error_id)
);

CREATE INDEX events_trace_idx ON events (trace_id) WHERE trace_id IS NOT NULL;
CREATE INDEX events_received_idx ON events (received_at);
