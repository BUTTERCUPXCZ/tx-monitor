-- When each kind of data of a project last arrived, for its "Connected" status.
CREATE TABLE project_signals (
    project_id BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    signal     VARCHAR(20) NOT NULL CHECK (signal IN ('ERRORS', 'REQUESTS', 'LOGS', 'METRICS')),
    last_at    TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (project_id, signal)
);
