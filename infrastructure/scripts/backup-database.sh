#!/bin/bash
# Postgres backup for Flagent. Writes a pg_dump custom-format file.
set -euo pipefail

DB_HOST=${DB_HOST:-localhost}
DB_PORT=${DB_PORT:-5432}
DB_NAME=${DB_NAME:-flagent}
DB_USER=${DB_USER:-flagent}
DB_PASSWORD=${DB_PASSWORD:-}
BACKUP_DIR=${BACKUP_DIR:-/var/backups/flagent/db}
RETENTION_DAYS=${RETENTION_DAYS:-30}
S3_BUCKET=${S3_BUCKET:-}

if [ -z "$DB_PASSWORD" ]; then
  echo "DB_PASSWORD is required" >&2
  exit 1
fi

mkdir -p "$BACKUP_DIR"
TIMESTAMP=$(date +%Y%m%d_%H%M%S)
BACKUP_FILE="$BACKUP_DIR/flagent_${TIMESTAMP}.dump"

echo "[$(date -Iseconds)] Starting database backup..."

PGPASSWORD="$DB_PASSWORD" pg_dump \
  -h "$DB_HOST" \
  -p "$DB_PORT" \
  -U "$DB_USER" \
  -d "$DB_NAME" \
  --format=custom \
  --file="$BACKUP_FILE"

if [ -s "$BACKUP_FILE" ]; then
  SIZE=$(du -h "$BACKUP_FILE" | cut -f1)
  echo "[$(date -Iseconds)] Backup created successfully: $SIZE"
  echo "$(date -Iseconds),BACKUP,SUCCESS,${BACKUP_FILE},${SIZE}" >> "$BACKUP_DIR/../backup-audit.log"
else
  echo "[$(date -Iseconds)] ERROR: Backup failed!"
  echo "$(date -Iseconds),BACKUP,FAILED,${BACKUP_FILE}," >> "$BACKUP_DIR/../backup-audit.log"
  exit 1
fi

echo "[$(date -Iseconds)] Cleaning up backups older than $RETENTION_DAYS days..."
find "$BACKUP_DIR" -name "flagent_*.dump" -mtime +"$RETENTION_DAYS" -delete

if [ -n "$S3_BUCKET" ]; then
  echo "[$(date -Iseconds)] Uploading to S3: s3://$S3_BUCKET/backups/"
  aws s3 cp "$BACKUP_FILE" "s3://$S3_BUCKET/backups/" || {
    echo "[$(date -Iseconds)] WARNING: S3 upload failed"
  }
fi

echo "[$(date -Iseconds)] Backup completed successfully"
echo "$BACKUP_FILE"
