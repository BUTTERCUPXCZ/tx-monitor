#!/usr/bin/env bash
# Fails when a handwritten source file is longer than 300 lines (TradeXpress coding standard).
set -euo pipefail
cd "$(dirname "$0")/.."
status=0
while IFS= read -r -d '' file; do
  lines=$(wc -l < "$file")
  if (( lines > 300 )); then echo "$file has $lines lines (maximum 300)"; status=1; fi
done < <(find . \( -name node_modules -o -name build -o -name dist -o -name .venv -o -name .gradle -o -name .git -o -name target -o -name gen \) -prune -o \
  -type f \( -name '*.java' -o -name '*.kts' -o -name '*.py' -o -name '*.ts' -o -name '*.tsx' -o -name '*.sql' -o -name '*.sh' -o -name '*.rs' \) -print0)
exit $status
