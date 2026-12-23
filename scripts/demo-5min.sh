#!/usr/bin/env bash
# Clean-machine demo: Compose up, admin login, create one flag, evaluate it.
# Needs Docker, curl, and python3. Does not use the default password admin.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

BACKEND_URL="${BACKEND_URL:-http://localhost:18000}"
ENV_FILE="$ROOT/.env"
if [ -f "$ENV_FILE" ]; then
  set -a
  # shellcheck disable=SC1090
  . "$ENV_FILE"
  set +a
fi
export POSTGRES_PASSWORD="${POSTGRES_PASSWORD:-demo-db-$(openssl rand -hex 8)}"
export FLAGENT_ADMIN_PASSWORD="${FLAGENT_ADMIN_PASSWORD:-demo-admin-$(openssl rand -hex 8)}"
export FLAGENT_JWT_AUTH_SECRET="${FLAGENT_JWT_AUTH_SECRET:-demo-jwt-$(openssl rand -hex 16)}"
export FLAGENT_ADMIN_EMAIL="${FLAGENT_ADMIN_EMAIL:-admin@local}"
if [ ! -f "$ENV_FILE" ]; then
  umask 077
  cat > "$ENV_FILE" <<EOF
POSTGRES_PASSWORD=$POSTGRES_PASSWORD
FLAGENT_ADMIN_PASSWORD=$FLAGENT_ADMIN_PASSWORD
FLAGENT_JWT_AUTH_SECRET=$FLAGENT_JWT_AUTH_SECRET
FLAGENT_ADMIN_EMAIL=$FLAGENT_ADMIN_EMAIL
EOF
fi

echo "Starting Compose..."
docker compose up -d

echo "Waiting for $BACKEND_URL/api/v1/health"
for i in $(seq 1 90); do
  if curl -sf "$BACKEND_URL/api/v1/health" >/dev/null; then
    break
  fi
  if [ "$i" -eq 90 ]; then
    echo "Health check timed out" >&2
    exit 1
  fi
  sleep 2
done

TOKEN="$(curl -sf -X POST "$BACKEND_URL/auth/login" \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"$FLAGENT_ADMIN_EMAIL\",\"password\":\"$FLAGENT_ADMIN_PASSWORD\"}" \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["token"])')"

FLAG_KEY="demo_$(date +%s)"
CREATED="$(curl -sf -X POST "$BACKEND_URL/api/v1/flags" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d "{\"key\":\"$FLAG_KEY\",\"description\":\"5 minute demo\"}")"
FID="$(printf '%s' "$CREATED" | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')"

curl -sf -X PUT "$BACKEND_URL/api/v1/flags/$FID/enabled" \
  -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"enabled":true}' >/dev/null

EVAL="$(curl -sf -X POST "$BACKEND_URL/api/v1/evaluation" \
  -H 'Content-Type: application/json' \
  -d "{\"flagKey\":\"$FLAG_KEY\",\"entityID\":\"demo-user\"}")"
printf '%s' "$EVAL" | python3 -c 'import json,sys; json.load(sys.stdin)'

echo "Login and evaluation succeeded for $FLAG_KEY"
echo "UI: $BACKEND_URL"
echo "Admin email: $FLAGENT_ADMIN_EMAIL"
echo "Admin password is FLAGENT_ADMIN_PASSWORD in $ENV_FILE"
echo "Stop with: docker compose down"
