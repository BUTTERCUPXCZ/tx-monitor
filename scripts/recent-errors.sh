#!/usr/bin/env bash
# Shows the newest saved errors.
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose exec -T postgres psql -U txmonitor -d txmonitor -c "
  SELECT p.name AS project, e.source, e.exception_type, left(e.message, 60) AS message,
         left(e.trace_id, 8) AS trace, e.environment AS env, e.received_at::timestamp(0) AS received
  FROM events e JOIN projects p ON p.id = e.project_id
  ORDER BY e.id DESC LIMIT ${1:-20};"
