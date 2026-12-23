# Backup and restore

Postgres holds flags, segments, users, and audit rows. SQLite is for a local jar only.

## Backup

```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=flagent
export DB_USER=flagent
export DB_PASSWORD='replace-with-the-db-password'
export BACKUP_DIR=/var/backups/flagent/db
./infrastructure/scripts/backup-database.sh
```

The script writes `flagent_TIMESTAMP.dump` with `pg_dump --format=custom`. Keep the file off the database volume.

## Restore

Create an empty database, then restore onto it:

```bash
export DB_PASSWORD='replace-with-the-db-password'
./infrastructure/scripts/restore-database.sh /var/backups/flagent/db/flagent_TIMESTAMP.dump
```

Start Flagent against that database. `GET /api/v1/flags` after login should list the flags from the backup. `GET /api/v1/ready` returns 200 only when the database answers `SELECT 1`.

A restore does not rotate `FLAGENT_JWT_AUTH_SECRET`. Tokens signed with the old secret stay valid until that secret changes.
