#!/usr/bin/env bash
# Fails if the running services' OpenAPI documents differ from the committed contracts (D-027).
# Regenerate after an intentional, reviewed API change with: scripts/check-contracts.sh --update
set -euo pipefail
API="${API_URL:-http://localhost:${API_HOST_PORT:-8080}}"
AI="${AI_URL:-http://localhost:${AI_HOST_PORT:-8000}}"
cd "$(dirname "$0")/.."
status=0
check() {
  local url="$1" file="$2" tmp; tmp="$(mktemp)"
  curl -fsS "$url" | python3 -m json.tool --indent 2 > "$tmp"
  if [[ "${UPDATE:-}" == "1" ]]; then mv "$tmp" "$file"; echo "updated $file"; return; fi
  if diff -u "$file" "$tmp"; then echo "OK   $file matches $url"; else echo "DRIFT $file differs from $url"; status=1; fi
  rm -f "$tmp"
}
[[ "${1:-}" == "--update" ]] && UPDATE=1
check "$API/v3/api-docs" docs/api/openapi.json
check "$AI/openapi.json" docs/api/ai-service.openapi.json
exit $status
