#!/usr/bin/env bash
# Runs the API or the worker directly on this machine. Kafka, PostgreSQL and ClickHouse must be running.
# Usage: scripts/run-server.sh api | worker
set -euo pipefail
cd "$(dirname "$0")/.."
role="${1:-}"
case "$role" in
  api) port=8090 ;;
  worker) port=8091; profiles=worker,telemetry ;; # one terminal for errors and performance data
  *) echo "Usage: scripts/run-server.sh api | worker"; exit 1 ;;
esac
source .env
if [[ -z "${TXM_ACCESS_TOKEN:-}" || -z "${CLICKHOUSE_PASSWORD:-}" ]]; then echo "Run scripts/setup-dev.sh first."; exit 1; fi
if [[ -n "$(docker compose ps --status running -q "$role")" ]]; then
  echo "The $role is already running in Docker. Stop it first: docker compose stop $role"
  exit 1
fi
export SPRING_PROFILES_ACTIVE="${profiles:-$role}" SERVER_PORT="$port" SPRING_DATASOURCE_PASSWORD="$POSTGRES_PASSWORD"
export TX_MONITOR_ACCESS_TOKEN="$TXM_ACCESS_TOKEN" TX_MONITOR_TELEMETRY_PASSWORD="$CLICKHOUSE_PASSWORD"
export TX_MONITOR_BOOTSTRAP_0_NAME="Sample React" TX_MONITOR_BOOTSTRAP_0_PLATFORM=REACT
export TX_MONITOR_BOOTSTRAP_0_KEY="$TXM_KEY_REACT"
export TX_MONITOR_BOOTSTRAP_1_NAME="Sample Spring Boot" TX_MONITOR_BOOTSTRAP_1_PLATFORM=SPRING_BOOT
export TX_MONITOR_BOOTSTRAP_1_KEY="$TXM_KEY_SPRING"
export TX_MONITOR_BOOTSTRAP_2_NAME="Sample FastAPI" TX_MONITOR_BOOTSTRAP_2_PLATFORM=FASTAPI
export TX_MONITOR_BOOTSTRAP_2_KEY="$TXM_KEY_FASTAPI"
cd server
exec ./gradlew bootRun
