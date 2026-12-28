CREATE TABLE uptime_checks (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id    BIGINT       NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    name          VARCHAR(100) NOT NULL,
    url           TEXT         NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT true,
    next_check_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    failures      INT          NOT NULL DEFAULT 0
);
CREATE INDEX uptime_checks_project_idx ON uptime_checks (project_id);

CREATE TABLE uptime_results (
    check_id    BIGINT           NOT NULL REFERENCES uptime_checks (id) ON DELETE CASCADE,
    checked_at  TIMESTAMPTZ      NOT NULL,
    up          BOOLEAN          NOT NULL,
    duration_ms DOUBLE PRECISION NOT NULL,
    problem     TEXT,
    PRIMARY KEY (check_id, checked_at)
);

-- Each check has its own alert, which starts after some failures in a row.
ALTER TABLE alert_rules ADD COLUMN check_id BIGINT UNIQUE REFERENCES uptime_checks (id) ON DELETE CASCADE;
ALTER TABLE alert_rules ADD CHECK ((kind = 'DOWN') = (check_id IS NOT NULL));
