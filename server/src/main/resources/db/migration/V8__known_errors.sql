-- Apps that sent errors before V7 were connected already.
INSERT INTO project_signals (project_id, signal, last_at)
SELECT project_id, 'ERRORS', max(last_seen) FROM issues GROUP BY project_id
ON CONFLICT DO NOTHING;
