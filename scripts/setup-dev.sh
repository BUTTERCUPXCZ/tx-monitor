#!/usr/bin/env bash
# Creates .env with random local secrets. In an existing file, only adds what is missing.
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077
random() { od -An -N16 -tx1 /dev/urandom | tr -d ' \n'; }
touch .env
added=0
add() {
  if grep -q "^$1=." .env; then return; fi
  echo "$1=$2" >> .env
  echo "Added $1 to .env."
  added=1
}
add POSTGRES_PASSWORD "$(random)"
add CLICKHOUSE_PASSWORD "$(random)"
add TXM_KEY_REACT "txm_$(random)"
add TXM_KEY_SPRING "txm_$(random)"
add TXM_KEY_FASTAPI "txm_$(random)"
add TXM_ACCESS_TOKEN "txt_$(random)$(random)"
if (( added == 0 )); then echo ".env is complete, nothing changed."; fi
