#!/usr/bin/env bash
# Builds our React package into the server, which hands it out to apps that connect.
# Run it after changes in packages/react. With --check, only says whether it is up to date.
set -euo pipefail
cd "$(dirname "$0")/.."
target="$PWD/server/src/main/resources/static/connect/tx-monitor-react.tgz"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
(cd packages/react && pnpm install --frozen-lockfile --silent && pnpm build >/dev/null && pnpm pack --out "$work/new.tgz" >/dev/null)
if [[ "${1:-}" == "--check" ]]; then
  mkdir "$work/new" "$work/old"
  tar -xzf "$work/new.tgz" -C "$work/new"
  tar -xzf "$target" -C "$work/old"
  diff -r "$work/old" "$work/new" >/dev/null || { echo "The React package in the server is old. Run scripts/pack-react.sh"; exit 1; }
  echo "The React package in the server is up to date"
else
  mkdir -p "$(dirname "$target")"
  mv "$work/new.tgz" "$target"
  echo "Wrote $target"
fi
