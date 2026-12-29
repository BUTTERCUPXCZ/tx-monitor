#!/usr/bin/env bash
# Replaces the main database with a backup of scripts/backup.sh. If it fails, the database stays as it was.
# Usage: scripts/restore.sh BACKUP_FOLDER [--yes]
set -euo pipefail
{ [ $# = 1 ] || { [ $# = 2 ] && [ "$2" = --yes ]; }; } && [ -f "$1/database.dump" ] \
  || { echo "Usage: scripts/restore.sh BACKUP_FOLDER [--yes]"; exit 1; }
dump="$(cd "$1" && pwd)/database.dump"
agreed="${2:-}"
cd "$(dirname "$0")/.."

if [ "$agreed" != --yes ]; then
  echo "This replaces all accounts, projects, errors, dashboards and alerts with those of $1."
  read -r -p "Continue? [y/N] " answer
  case "$answer" in y | Y | yes | Yes) ;; *) echo "Nothing was changed."; exit 1 ;; esac
fi

docker compose up -d --wait postgres
docker compose stop api worker telemetry
docker compose exec -T postgres sh -c '
  set -e
  umask 077
  trap "rm -f /tmp/restore.sql" EXIT
  # The whole file is read before anything changes.
  pg_restore --no-owner -f /tmp/restore.sql
  # An empty schema first: tables that are newer than the backup would stop later updates.
  psql -q -o /dev/null -U txmonitor -d txmonitor -v ON_ERROR_STOP=1 --single-transaction \
    -c "SET client_min_messages = warning" \
    -c "DROP SCHEMA public CASCADE" -c "CREATE SCHEMA public AUTHORIZATION pg_database_owner" \
    -c "GRANT USAGE ON SCHEMA public TO PUBLIC" -f /tmp/restore.sql
' < "$dump" || { echo "Not restored, the database is unchanged. Start again: docker compose up -d --wait"; exit 1; }
docker compose up -d --wait
echo "Restored $1"
