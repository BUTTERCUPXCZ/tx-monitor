#!/usr/bin/env bash
# Shows the latest issues. Usage: scripts/issues.sh [number]
set -euo pipefail
cd "$(dirname "$0")/.."
limit="${1:-20}"
[[ "$limit" =~ ^[0-9]{1,4}$ ]] || { echo "Usage: scripts/issues.sh [number]"; exit 1; }
docker compose exec -T postgres psql -U txmonitor -d txmonitor -c "
  SELECT i.id, p.name AS project, i.status, i.event_count AS count, i.exception_type AS type,
         left(i.title, 50) AS title, left(i.location, 45) AS location,
         i.last_seen::timestamp(0) AS last_seen_utc
  FROM issues i JOIN projects p ON p.id = i.project_id
  ORDER BY i.last_seen DESC LIMIT $limit"
