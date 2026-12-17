#!/usr/bin/env bash
set -euo pipefail

BACKUP_DIR="${1:?Usage: ./scripts/restore-db-media.sh <backup_dir> [container] [db] [user]}"
CONTAINER_NAME="${2:-ecommerce-postgres}"
DB_NAME="${3:-ecommerce}"
DB_USER="${4:-ecommerce}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

echo "[1/3] Verifying SHA-256 checksums..."
(cd "$BACKUP_DIR" && sha256sum -c SHA256SUMS.txt)

echo "[2/3] Restoring PostgreSQL database '$DB_NAME'..."
docker exec -i "$CONTAINER_NAME" pg_restore -U "$DB_USER" -d "$DB_NAME" --clean --if-exists --no-owner < "$BACKUP_DIR/database.dump"

if [ -f "$BACKUP_DIR/media.tar.gz" ]; then
  echo "[3/3] Restoring media files..."
  mkdir -p "$REPO_ROOT/backend/storage"
  tar -xzf "$BACKUP_DIR/media.tar.gz" -C "$REPO_ROOT/backend/storage"
fi

docker exec "$CONTAINER_NAME" psql -U "$DB_USER" -d "$DB_NAME" -c \
  "SELECT count(*) AS migrated_schemas FROM information_schema.schemata WHERE schema_name IN ('identity','catalog','ordering','payment','customer','reporting');"
echo "[PASS] Restore drill completed successfully."