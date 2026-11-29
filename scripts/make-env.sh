#!/usr/bin/env bash
# Creates .env from .env.example with freshly generated LOCAL secrets (never overwrites an existing .env).
# With --add-missing, appends any keys present in .env.example but missing from an existing .env (also generated).
set -euo pipefail
cd "$(dirname "$0")/.."
gen() {
  case "$1" in
    AI_SERVICE_TOKEN|API_INTERNAL_TOKEN) openssl rand -hex 24 ;;
    DATABASE_PASSWORD) openssl rand -hex 16 ;;
    OBJECT_STORAGE_SECRET_KEY) openssl rand -hex 20 ;;
    PII_ENCRYPTION_KEY|HMAC_KEY) openssl rand -base64 32 ;;
    DEMO_ACCOUNT_PASSWORD) echo "Demo-$(openssl rand -hex 6)-Pass" ;;
    *) return 1 ;;
  esac
}
render_line() {
  local line="$1" key="${1%%=*}"
  if [[ "$line" =~ ^[A-Z_]+= ]] && value="$(gen "$key")"; then echo "$key=$value"; else echo "$line"; fi
}
if [[ "${1:-}" == "--add-missing" && -f .env ]]; then
  added=0
  while IFS= read -r line; do
    [[ "$line" =~ ^([A-Z_]+)= ]] || continue
    key="${BASH_REMATCH[1]}"
    grep -q "^$key=" .env || { render_line "$line" >> .env; added=$((added+1)); }
  done < .env.example
  echo "Added $added missing key(s) to .env"
  exit 0
fi
if [[ -f .env ]]; then echo ".env already exists (use: scripts/make-env.sh --add-missing)"; exit 0; fi
umask 077
while IFS= read -r line; do render_line "$line"; done < .env.example > .env
echo "Created .env with random local secrets"
