#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
source ../../.env
export OTEL_SERVICE_NAME=sample-fastapi
export OTEL_RESOURCE_ATTRIBUTES=deployment.environment.name=local,service.version=0.1.0
export OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:8090
export OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf
export OTEL_EXPORTER_OTLP_HEADERS="x-tx-monitor-key=$TXM_KEY_FASTAPI"
export OTEL_METRICS_EXPORTER=otlp
# Milliseconds. Short, so that Live graphs move every 2 seconds.
export OTEL_METRIC_EXPORT_INTERVAL=2000
export OTEL_BSP_SCHEDULE_DELAY=1000
export OTEL_TRACES_SAMPLER=parentbased_always_on
exec uv run opentelemetry-instrument uvicorn main:app --host 127.0.0.1 --port 8182
