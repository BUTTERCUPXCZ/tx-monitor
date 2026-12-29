#!/usr/bin/env bash
# Saves the main database and .env in a new folder, and deletes older backups beyond the newest 14.
# Requests, logs and metrics in ClickHouse are not included: they are deleted after 7 to 30 days anyway.
# Usage: scripts/backup.sh FOLDER
set -euo pipefail
KEEP=14
[ $# = 1 ] || { echo "Usage: scripts/backup.sh FOLDER, best on another disk"; exit 1; }
# The backup holds passwords and keys, so only this user may read it.
umask 077
mkdir -p "$1"
folder="$(cd "$1" && pwd)"
cd "$(dirname "$0")/.."

name="tx-monitor-$(date +%Y-%m-%d-%H%M%S)"
unfinished="$folder/.unfinished-$name"
mkdir "$unfinished"
trap 'rm -rf "$unfinished"' EXIT
docker compose exec -T postgres pg_dump -U txmonitor -d txmonitor -Fc > "$unfinished/database.dump"
# Reads the whole file again, so that a damaged backup is noticed now and not when it is needed.
docker compose exec -T postgres pg_restore -f /dev/null < "$unfinished/database.dump"
cp .env "$unfinished/env"
mv "$unfinished" "$folder/$name"
echo "Saved $folder/$name ($(du -sh "$folder/$name" | cut -f 1))"

# The names contain the time, so they sort from old to new.
find "$folder" -mindepth 1 -maxdepth 1 -type d \
  -name 'tx-monitor-[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]-[0-9][0-9][0-9][0-9][0-9][0-9]' -print0 \
  | sort -z | head -z -n "-$KEEP" | xargs -0 -r rm -r --
