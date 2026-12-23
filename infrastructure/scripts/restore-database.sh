#!/bin/bash
# Restore a Flagent pg_dump custom-format file onto an empty database.
set -euo pipefail

DB_HOST=${DB_HOST:-localhost}
DB_PORT=${DB_PORT:-5432}
DB_NAME=${DB_NAME:-flagent}
DB_USER=${DB_USER:-flagent}
DB_PASSWORD=${DB_PASSWORD:-}
BACKUP_FILE=${1:-}

if [ -z "$DB_PASSWORD" ]; then
  echo "DB_PASSWORD is required" >&2
  exit 1
fi
if [ -z "$BACKUP_FILE" ] || [ ! -f "$BACKUP_FILE" ]; then
  echo "Usage: DB_PASSWORD=... $0 /path/to/flagent_TIMESTAMP.dump" >&2
  exit 1
fi

echo "[$(date -Iseconds)] Restoring $BACKUP_FILE into $DB_NAME..."
PGPASSWORD="$DB_PASSWORD" pg_restore \
  -h "$DB_HOST" \
  -p "$DB_PORT" \
  -U "$DB_USER" \
  -d "$DB_NAME" \
  --clean \
  --if-exists \
  --no-owner \
  "$BACKUP_FILE"

echo "[$(date -Iseconds)] Restore completed"
