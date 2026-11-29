#!/usr/bin/env bash
# End-to-end smoke test against the running compose stack: web -> api -> (db, redis, storage, ai) and the
# API -> AI service -> API job round trip. Usage: scripts/smoke-test.sh [base_url]
set -euo pipefail
BASE="${1:-http://localhost:${WEB_HOST_PORT:-3000}}"
JAR="$(mktemp)"; trap 'rm -f "$JAR"' EXIT
pass() { printf '  \033[32mPASS\033[0m %s\n' "$1"; }
fail() { printf '  \033[31mFAIL\033[0m %s\n' "$1"; exit 1; }
json() { python3 -c "import json,sys;d=json.load(sys.stdin);print(eval('d'+sys.argv[1]))" "$1"; }

echo "Smoke test against $BASE"
code=$(curl -s -o /dev/null -w '%{http_code}' -H 'Accept-Language: hi-IN,hi' "$BASE/")
[[ "$code" == "307" || "$code" == "308" ]] && pass "locale redirect ($code)" || fail "locale redirect returned $code"
curl -fsS "$BASE/en" | grep -q "DEMO" && pass "web renders with DEMO banner" || fail "web page"

status=$(curl -fsS -c "$JAR" "$BASE/api/v1/system/status")
overall=$(echo "$status" | json "['data']['status']")
for c in database redis objectStorage aiService; do
  s=$(echo "$status" | json "['data']['components']['$c']['status']")
  [[ "$s" == "UP" ]] && pass "component $c UP" || fail "component $c is $s"
done
[[ "$overall" == "UP" ]] && pass "overall UP" || fail "overall $overall"

xsrf=$(awk '$6=="XSRF-TOKEN"{print $7}' "$JAR")
[[ -n "$xsrf" ]] && pass "CSRF cookie issued" || fail "no XSRF-TOKEN cookie"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$BASE/api/v1/system/ai-roundtrip")
[[ "$code" == "403" ]] && pass "POST without CSRF rejected (403)" || fail "POST without CSRF returned $code"

job=$(curl -fsS -b "$JAR" -H "X-XSRF-TOKEN: $xsrf" -X POST "$BASE/api/v1/system/ai-roundtrip" | json "['data']['jobId']")
for _ in $(seq 1 30); do
  st=$(curl -fsS "$BASE/api/v1/system/ai-roundtrip/$job" | json "['data']['status']")
  [[ "$st" == "SUCCEEDED" || "$st" == "FAILED" || "$st" == "DEAD" ]] && break
  sleep 1
done
[[ "$st" == "SUCCEEDED" ]] && pass "AI round trip job $job SUCCEEDED" || fail "AI round trip ended as $st"

code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/v1/applications")
[[ "$code" == "401" ]] && pass "protected route closed (401)" || fail "protected route returned $code"

code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/v1/schemes")
[[ "$code" == "200" ]] && pass "public scheme catalogue (200)" || fail "scheme catalogue returned $code"
code=$(curl -s -o /dev/null -w '%{http_code}' "$BASE/api/v1/admin/schemes")
[[ "$code" == "401" ]] && pass "scheme admin API closed (401)" || fail "scheme admin API returned $code"
echo "All smoke checks passed."
