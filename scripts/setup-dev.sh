#!/usr/bin/env bash
# Creates .env with random local secrets. In an existing file, only adds what is missing.
set -euo pipefail
cd "$(dirname "$0")/.."
umask 077
random() { od -An -N16 -tx1 /dev/urandom | tr -d ' \n'; }
if [[ -f .env ]]; then
  if grep -q "^TXM_ACCESS_TOKEN=" .env; then echo ".env is complete, nothing changed."; exit 0; fi
  echo "TXM_ACCESS_TOKEN=txt_$(random)$(random)" >> .env
  echo "Added the access token to .env."
  exit 0
fi
cat > .env <<EOF
POSTGRES_PASSWORD=$(random)
TXM_KEY_REACT=txm_$(random)
TXM_KEY_SPRING=txm_$(random)
TXM_KEY_FASTAPI=txm_$(random)
TXM_ACCESS_TOKEN=txt_$(random)$(random)
EOF
echo "Created .env with new local secrets."
