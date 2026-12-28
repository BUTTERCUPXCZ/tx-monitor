CREATE TABLE dashboards (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    charts     JSONB        NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE alert_rules (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id BIGINT           NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    kind       VARCHAR(10)      NOT NULL,
    threshold  DOUBLE PRECISION NOT NULL,
    active     BOOLEAN          NOT NULL DEFAULT true
);
CREATE INDEX alert_rules_project_idx ON alert_rules (project_id);

CREATE TABLE alerts (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    rule_id    BIGINT           NOT NULL REFERENCES alert_rules (id) ON DELETE CASCADE,
    threshold  DOUBLE PRECISION NOT NULL,
    worst      DOUBLE PRECISION NOT NULL,
    started_at TIMESTAMPTZ      NOT NULL,
    ended_at   TIMESTAMPTZ
);
CREATE INDEX alerts_rule_idx ON alerts (rule_id, started_at DESC);
-- A rule has at most one open alert, so two workers cannot notify twice.
CREATE UNIQUE INDEX alerts_open_idx ON alerts (rule_id) WHERE ended_at IS NULL;

-- The outbox now also carries alerts.
ALTER TABLE outbox RENAME COLUMN issue_id TO message_key;
