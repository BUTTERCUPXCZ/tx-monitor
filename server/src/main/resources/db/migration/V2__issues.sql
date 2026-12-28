ALTER TABLE projects ADD COLUMN app_packages TEXT[] NOT NULL DEFAULT '{}';

CREATE TABLE issues (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    project_id       BIGINT      NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    fingerprint      VARCHAR(64) NOT NULL,
    grouping_version INT         NOT NULL,
    exception_type   TEXT,
    title            TEXT        NOT NULL,
    location         TEXT,
    level            VARCHAR(10) NOT NULL,
    status           VARCHAR(10) NOT NULL DEFAULT 'OPEN',
    event_count      BIGINT      NOT NULL DEFAULT 1,
    first_seen       TIMESTAMPTZ NOT NULL,
    last_seen        TIMESTAMPTZ NOT NULL,
    resolved_at      TIMESTAMPTZ,
    UNIQUE (project_id, fingerprint)
);
CREATE INDEX issues_status_idx ON issues (status, last_seen DESC);

ALTER TABLE events ADD COLUMN issue_id BIGINT REFERENCES issues (id) ON DELETE CASCADE;
CREATE INDEX events_issue_idx ON events (issue_id, id DESC);

CREATE TABLE outbox (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    issue_id   BIGINT      NOT NULL,
    payload    TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE access_tokens (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name         VARCHAR(100) NOT NULL,
    token_hash   VARCHAR(64)  NOT NULL UNIQUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_used_at TIMESTAMPTZ,
    revoked_at   TIMESTAMPTZ
);
