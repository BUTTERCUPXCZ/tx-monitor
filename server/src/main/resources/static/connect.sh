#!/usr/bin/env bash
# Connects the app in the current folder to TX Monitor. It never changes the code of the app.
# Usage: curl -fsSL SERVER/connect.sh | bash -s -- SERVER spring-boot|fastapi|react KEY [--live] [--yes]
set -euo pipefail

AGENT_VERSION=2.34.0
AGENT_SHA256=da44154cea128257779c8a782b9651fd7c0c6aa177cd3810f9a867ac8509555d
AGENT_URL="https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v$AGENT_VERSION/opentelemetry-javaagent.jar"
PYTHON_PACKAGES="opentelemetry-distro==0.67b2 opentelemetry-exporter-otlp-proto-http==1.46.2
opentelemetry-instrumentation-fastapi==0.67b2 opentelemetry-instrumentation-logging==0.67b2
opentelemetry-instrumentation-system-metrics==0.67b2"
REACT_PACKAGE=vendor/tx-monitor-react.tgz

stop() { echo "Stopped: $1" >&2; exit 1; }

# The script itself comes through standard input, so questions go to the terminal.
ask() {
  [ "$yes" = 1 ] && return 0
  if ! { exec 3<>/dev/tty; } 2>/dev/null; then stop "there is no terminal to ask you. Add --yes to agree to everything."; fi
  printf '%s [y/N] ' "$1" >&3
  local answer=''
  read -r answer <&3 || true
  exec 3>&-
  case "$answer" in y | Y | yes | Yes) return 0 ;; *) return 1 ;; esac
}

# Reads the new contents from standard input.
write_file() {
  local file="$1" new
  new="$(cat)"
  if [ -e "$file" ]; then
    if [ "$(cat "$file")" = "$new" ]; then echo "  $file is already right"; return; fi
    if ! ask "$file already exists and is different. Replace it?"; then echo "  kept your $file"; return; fi
  fi
  mkdir -p "$(dirname "$file")"
  printf '%s\n' "$new" > "$file"
  echo "  wrote $file"
}

keep_out_of_git() {
  git rev-parse --is-inside-work-tree >/dev/null 2>&1 || return 0
  local entry
  for entry in "$@"; do
    if [ -f .gitignore ] && grep -qxF -- "$entry" .gitignore; then continue; fi
    # A last line without a line break would otherwise be joined with the new one.
    if [ -s .gitignore ] && [ -n "$(tail -c 1 .gitignore)" ]; then echo >> .gitignore; fi
    printf '%s\n' "$entry" >> .gitignore
    echo "  added $entry to .gitignore"
  done
}

write_settings() {
  write_file tx-monitor.env <<SETTINGS
# Settings for TX Monitor. Load them before the app starts: source tx-monitor.env
export OTEL_SERVICE_NAME=$app
export OTEL_RESOURCE_ATTRIBUTES=deployment.environment.name=local,service.version=1.0.0
export OTEL_EXPORTER_OTLP_ENDPOINT=$server
export OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf
# This key can only send data, not read it.
export OTEL_EXPORTER_OTLP_HEADERS="x-tx-monitor-key=$key"
export OTEL_METRICS_EXPORTER=otlp
# Milliseconds between two measurements of memory and CPU. 2000 makes Live graphs smoother.
export OTEL_METRIC_EXPORT_INTERVAL=$interval
export OTEL_BSP_SCHEDULE_DELAY=1000
export OTEL_TRACES_SAMPLER=parentbased_always_on
SETTINGS
}

checksum() { if command -v sha256sum >/dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d ' ' -f 1; }

connect_spring_boot() {
  local agent=tx-monitor/opentelemetry-javaagent.jar build
  if [ -f build.gradle ] || [ -f build.gradle.kts ]; then build=gradle
  elif [ -f pom.xml ]; then build=maven
  else stop "no build.gradle or pom.xml here. Run this in the folder of your Spring Boot app."; fi
  plan "download the OpenTelemetry Java agent $AGENT_VERSION (26 MB) into tx-monitor/" "write tx-monitor.env" "keep both out of Git"
  mkdir -p tx-monitor
  if [ -f "$agent" ] && [ "$(checksum "$agent")" = "$AGENT_SHA256" ]; then
    echo "  the Java agent is already there"
  else
    curl -fL --progress-bar -o "$agent.part" "$AGENT_URL" || stop "the Java agent could not be downloaded."
    if [ "$(checksum "$agent.part")" != "$AGENT_SHA256" ]; then rm -f "$agent.part"; stop "the downloaded Java agent is not the expected file."; fi
    mv "$agent.part" "$agent"
    echo "  downloaded and checked the Java agent"
  fi
  if [ "$build" = gradle ]; then
    write_file tx-monitor/bootrun.gradle <<'GRADLE'
// Adds the OpenTelemetry agent to bootRun, without a change in your build file.
def agent = new File(initscript.sourceFile.parentFile, 'opentelemetry-javaagent.jar')
allprojects {
  tasks.configureEach { task ->
    if (task.name == 'bootRun' && task instanceof JavaExec) task.jvmArgs("-javaagent:$agent")
  }
}
GRADLE
  fi
  write_settings
  keep_out_of_git tx-monitor.env /tx-monitor/
  local tool
  if [ "$build" = gradle ]; then
    tool=gradle; [ -f gradlew ] && tool=./gradlew
    finish "source tx-monitor.env && $tool -I tx-monitor/bootrun.gradle bootRun"
  else
    tool=mvn; [ -f mvnw ] && tool=./mvnw
    finish "source tx-monitor.env && $tool spring-boot:run -Dspring-boot.run.agents=$agent"
  fi
  echo "Or with a finished jar:  source tx-monitor.env && java -javaagent:$agent -jar YOUR-APP.jar"
}

connect_fastapi() {
  local start='opentelemetry-instrument uvicorn' pip='' module='' file
  if [ -f uv.lock ] || { [ -f pyproject.toml ] && [ ! -f poetry.lock ] && command -v uv >/dev/null; }; then
    command -v uv >/dev/null || stop "this app uses uv, but uv is not installed."
    start="uv run $start"
  elif [ -f poetry.lock ]; then stop "Poetry is not supported yet. Use \"Set up by hand\" in TX Monitor."
  elif [ -n "${VIRTUAL_ENV:-}" ]; then pip="$VIRTUAL_ENV/bin/python"
  elif [ -x .venv/bin/python ]; then pip=.venv/bin/python; start='.venv/bin/opentelemetry-instrument .venv/bin/uvicorn'
  elif [ -f requirements.txt ] || [ -f pyproject.toml ]; then stop "activate the virtual environment of the app first."
  else stop "no pyproject.toml or requirements.txt here. Run this in the folder of your FastAPI app."; fi
  if [ -n "$pip" ]; then
    plan "install OpenTelemetry with pip, listed in tx-monitor-requirements.txt" "write tx-monitor.env and keep it out of Git"
    printf '%s\n' $PYTHON_PACKAGES | write_file tx-monitor-requirements.txt
    "$pip" -m pip install -q $PYTHON_PACKAGES < /dev/null || stop "pip could not install the packages."
  else
    plan "add OpenTelemetry with uv, which updates pyproject.toml and uv.lock" "write tx-monitor.env and keep it out of Git"
    uv add -q $PYTHON_PACKAGES < /dev/null || stop "uv could not install the packages."
  fi
  echo "  installed OpenTelemetry"
  write_settings
  keep_out_of_git tx-monitor.env
  for file in main.py app/main.py src/main.py app.py; do
    if [ -f "$file" ] && grep -q 'FastAPI(' "$file"; then module="$(printf '%s' "${file%.py}" | tr / .)"; break; fi
  done
  finish "source tx-monitor.env && $start ${module:-YOUR_MODULE}:app"
}

connect_react() {
  { [ -f package.json ] && grep -q '"react"' package.json; } || stop "no package.json with React here. Run this in the folder of your React app."
  local tool=npm add='npm install' target=src/monitoring.ts entry='src/main.tsx' file
  if [ -f pnpm-lock.yaml ]; then tool=pnpm; add='pnpm add'
  elif [ -f yarn.lock ]; then tool=yarn; add='yarn add'
  elif [ -f bun.lock ] || [ -f bun.lockb ]; then tool=bun; add='bun add'; fi
  command -v "$tool" >/dev/null || stop "this app uses $tool, but $tool is not installed."
  [ -f tsconfig.json ] || target=src/monitoring.js
  for file in src/main.tsx src/main.jsx src/main.ts src/main.js src/index.tsx src/index.jsx src/index.js; do
    if [ -f "$file" ]; then entry="$file"; break; fi
  done
  plan "download our React package to $REACT_PACKAGE and add it with $tool" "write $target"
  mkdir -p vendor
  curl -fsS -o "$REACT_PACKAGE.part" "$server/connect/tx-monitor-react.tgz" || stop "the React package could not be downloaded."
  mv "$REACT_PACKAGE.part" "$REACT_PACKAGE"
  $add "@tx-monitor/react@file:./$REACT_PACKAGE" < /dev/null || stop "$tool could not add the package."
  write_file "$target" <<MONITORING
import { startMonitor } from '@tx-monitor/react'

startMonitor({
  server: '$server',
  projectKey: '$key',
  app: '$app',
  version: '1.0.0',
  environment: 'local',
})
MONITORING
  echo
  if grep -q "['\"]\./monitoring['\"]" "$entry" 2>/dev/null; then
    echo "Done. $entry already loads it. Start your app as usual."
  else
    echo "Done. One thing is left for you: make this the first line of $entry, then start your app as usual."
    echo
    echo "  import './monitoring'"
  fi
  echo
  echo "Commit the vendor folder too, so that the app also installs on other computers."
}

plan() {
  echo "This connects \"$app\" to TX Monitor at $server. It will:"
  printf '  - %s\n' "$@"
  ask "Continue?" || stop "nothing was changed."
}

finish() {
  echo
  echo "Done. Start your app with:"
  echo
  echo "  $1"
  echo
}

main() {
  [ $# -ge 3 ] || stop "copy the whole command from TX Monitor: Projects, Connect your app."
  server="${1%/}"; platform="$2"; key="$3"; shift 3
  yes=0; interval=10000
  while [ $# -gt 0 ]; do
    case "$1" in
      --yes) yes=1 ;;
      --live) interval=2000 ;;
      *) stop "unknown option $1" ;;
    esac
    shift
  done
  # These values are written into files that a shell or a browser runs.
  [[ "$server" =~ ^https?://[A-Za-z0-9.:-]+$ ]] || stop "the server address is not valid."
  [[ "$key" =~ ^txm_[0-9a-f]{32}$ ]] || stop "the project key is not valid."
  app="$(basename "$PWD" | tr -c 'A-Za-z0-9._\n-' '-')"
  case "$(curl -s -m 10 -o /dev/null -w '%{http_code}' -H "x-tx-monitor-key: $key" -H 'content-type: application/json' -d '{}' "$server/v1/traces" || true)" in
    200) ;;
    401 | 403) stop "TX Monitor does not accept this key. Copy the command again." ;;
    *) stop "TX Monitor does not answer at $server. Is it running?" ;;
  esac
  case "$platform" in
    spring-boot) connect_spring_boot ;;
    fastapi) connect_fastapi ;;
    react) connect_react ;;
    *) stop "unknown kind of app: $platform" ;;
  esac
}

# At the end, so that a broken download runs nothing.
main "$@"
