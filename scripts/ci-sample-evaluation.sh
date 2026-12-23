#!/usr/bin/env bash
# Fail if POST /api/v1/evaluation is not HTTP 200.
set -euo pipefail

BASE="${FLAGENT_BASE_URL:-http://localhost:18000}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOG="${FLAGENT_CI_BACKEND_LOG:-/tmp/flagent-ci-backend.log}"

started=0
if ! curl -sf "$BASE/api/v1/health" >/dev/null; then
  (
    cd "$ROOT"
    export FLAGENT_DB_DBDRIVER=sqlite3
    export FLAGENT_DB_DBCONNECTIONSTR="${FLAGENT_DB_DBCONNECTIONSTR:-/tmp/flagent-ci.sqlite}"
    # :backend:run does not set the local hatch; empty admin password fails closed.
    export FLAGENT_ALLOW_INSECURE_DEFAULTS="${FLAGENT_ALLOW_INSECURE_DEFAULTS:-true}"
    ./gradlew :backend:run --no-daemon
  ) >"$LOG" 2>&1 &
  started=1
  # Cold macos runners compile :backend:run past 3 minutes.
  for _ in $(seq 1 240); do
    if curl -sf "$BASE/api/v1/health" >/dev/null; then
      break
    fi
    sleep 2
  done
fi

if ! curl -sf "$BASE/api/v1/health" >/dev/null; then
  echo "backend did not become healthy; see $LOG" >&2
  tail -n 80 "$LOG" >&2 || true
  exit 1
fi

code="$(curl -s -o /tmp/flagent-eval.json -w '%{http_code}' \
  -X POST "$BASE/api/v1/evaluation" \
  -H 'Content-Type: application/json' \
  -d '{"flagKey":"ci_sample_eval","entityID":"ci-user"}')"

if [ "$code" != "200" ]; then
  echo "evaluation returned HTTP $code" >&2
  cat /tmp/flagent-eval.json >&2 || true
  exit 1
fi

echo "evaluation HTTP $code"
if [ "$started" = "1" ] && [ "${FLAGENT_CI_KEEP_BACKEND:-}" != "1" ]; then
  pkill -f 'flagent.application.ApplicationKt' >/dev/null 2>&1 || true
fi
