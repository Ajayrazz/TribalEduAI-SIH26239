#!/usr/bin/env bash
# Nightly backup for the single-VM deployment (run from cron as a non-root deploy user).
#   - PostgreSQL logical dump (custom format) and a tarball of the object-storage volume
#   - files are written to $BACKUP_DIR, then copied off-host by the operator's chosen tool (e.g. rclone to another provider)
#   - keeps $RETENTION_DAYS days locally
# Restore procedure: docs/deployment/DEPLOYMENT-ARCHITECTURE.md §6. Encrypt off-host copies (e.g. age/gpg) — backups contain personal data.
set -euo pipefail
cd "$(dirname "$0")/../.."
BACKUP_DIR="${BACKUP_DIR:-/var/backups/tribaleduai}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
ENV_FILE="${ENV_FILE:-/etc/tribaleduai/.env}"
COMPOSE=(docker compose -f infra/docker-compose.yml -f infra/deploy/docker-compose.prod.yml --env-file "$ENV_FILE")
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
mkdir -p "$BACKUP_DIR"
umask 077

"${COMPOSE[@]}" exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$BACKUP_DIR/db-$STAMP.dump"
"${COMPOSE[@]}" exec -T object-storage sh -c 'tar -C /data -czf - .' > "$BACKUP_DIR/objects-$STAMP.tar.gz"
sha256sum "$BACKUP_DIR/db-$STAMP.dump" "$BACKUP_DIR/objects-$STAMP.tar.gz" > "$BACKUP_DIR/SHA256SUMS-$STAMP"

find "$BACKUP_DIR" -type f -mtime +"$RETENTION_DAYS" -name '*-*' -print -delete
echo "backup $STAMP complete"
