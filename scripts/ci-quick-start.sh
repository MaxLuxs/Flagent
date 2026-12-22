#!/usr/bin/env bash
# Cold Quick Start: published image, login, create flag, evaluate, restart.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

IMAGE="${FLAGENT_IMAGE:-ghcr.io/maxluxs/flagent:v0.2.1}"
BASE="${BACKEND_URL:-http://localhost:18000}"
EMAIL="${FLAGENT_ADMIN_EMAIL:-admin@local}"
PASSWORD="${FLAGENT_ADMIN_PASSWORD:-qs-admin-password-not-default}"
JWT="${FLAGENT_JWT_AUTH_SECRET:-qs-jwt-secret-at-least-32-characters}"
PGPASS="${POSTGRES_PASSWORD:-qs-postgres-password}"

need() {
  command -v "$1" >/dev/null || { echo "missing $1"; exit 1; }
}
need docker
need curl
need python3

wait_health() {
  local i status
  for i in $(seq 1 90); do
    status=$(curl -s -o /dev/null -w "%{http_code}" "$BASE/api/v1/health" || true)
    if [ "$status" = "200" ]; then
      echo "health 200"
      return 0
    fi
    sleep 2
  done
  echo "health timeout"
  docker compose logs --no-color || true
  docker logs flagent-qs || true
  return 1
}

login_token() {
  python3 - "$BASE" "$EMAIL" "$PASSWORD" <<'PY'
import json, sys, urllib.request
base, email, password = sys.argv[1:]
req = urllib.request.Request(
    base + "/auth/login",
    data=json.dumps({"email": email, "password": password}).encode(),
    headers={"Content-Type": "application/json"},
    method="POST",
)
with urllib.request.urlopen(req, timeout=20) as resp:
    body = json.load(resp)
token = body.get("token")
if not token:
    raise SystemExit("login returned no token: %r" % body)
print(token)
PY
}

api() {
  local method="$1" path="$2" token="$3" data="${4:-}"
  if [ -n "$data" ]; then
    curl -sS -X "$method" "$BASE$path" \
      -H "Authorization: Bearer $token" \
      -H "Content-Type: application/json" \
      -d "$data"
  else
    curl -sS -X "$method" "$BASE$path" \
      -H "Authorization: Bearer $token" \
      -H "Content-Type: application/json"
  fi
}

json_id() {
  python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])'
}

exercise() {
  local token flag_id segment_id variant_id eval_body ui
  token=$(login_token)
  echo "login ok"

  ui=$(curl -s -o /dev/null -w "%{http_code}" "$BASE/")
  if [ "$ui" != "200" ]; then
    echo "UI status $ui"
    exit 1
  fi

  flag_id=$(api POST /api/v1/flags "$token" '{"key":"qs_checkout","description":"quick start","enabled":true}' | json_id)
  api PUT "/api/v1/flags/${flag_id}/enabled" "$token" '{"enabled":true}' >/dev/null
  segment_id=$(api POST "/api/v1/flags/${flag_id}/segments" "$token" '{"description":"all","rolloutPercent":100}' | json_id)
  variant_id=$(api POST "/api/v1/flags/${flag_id}/variants" "$token" '{"key":"on"}' | json_id)
  api PUT "/api/v1/flags/${flag_id}/segments/${segment_id}/distributions" "$token" \
    "{\"distributions\":[{\"variantID\":${variant_id},\"variantKey\":\"on\",\"percent\":100}]}" >/dev/null

  eval_body=$(curl -sS -X POST "$BASE/api/v1/evaluation" \
    -H "Content-Type: application/json" \
    -d '{"flagKey":"qs_checkout","entityID":"user-1"}')
  echo "$eval_body" | python3 -c 'import json,sys; d=json.load(sys.stdin); assert d.get("variantKey")=="on", d'
  echo "evaluate ok"
}

echo "=== docker run (SQLite) ==="
docker rm -f flagent-qs >/dev/null 2>&1 || true
docker volume rm flagent-qs-data >/dev/null 2>&1 || true
docker run -d --name flagent-qs -p 18000:18000 \
  -v flagent-qs-data:/data \
  -e FLAGENT_ADMIN_EMAIL="$EMAIL" \
  -e FLAGENT_ADMIN_PASSWORD="$PASSWORD" \
  -e FLAGENT_JWT_AUTH_SECRET="$JWT" \
  "$IMAGE"
wait_health
exercise
docker rm -f flagent-qs >/dev/null

echo "=== docker compose (PostgreSQL) from empty volumes ==="
docker compose down -v >/dev/null 2>&1 || true
export POSTGRES_PASSWORD="$PGPASS"
export FLAGENT_ADMIN_EMAIL="$EMAIL"
export FLAGENT_ADMIN_PASSWORD="$PASSWORD"
export FLAGENT_JWT_AUTH_SECRET="$JWT"
export FLAGENT_IMAGE="$IMAGE"
docker compose up -d
wait_health
exercise
echo "restart compose and log in again"
docker compose restart backend
wait_health
login_token >/dev/null
echo "compose restart login ok"
docker compose down -v >/dev/null
echo "Quick Start passed"
