-- Logs can hold private text, so each project must turn them on.
ALTER TABLE projects ADD COLUMN store_logs BOOLEAN NOT NULL DEFAULT false;
