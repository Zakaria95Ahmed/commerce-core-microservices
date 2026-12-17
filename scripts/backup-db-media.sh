#!/usr/bin/env bash
set -euo pipefail

DB_CONTAINER="${1:-ecommerce-postgres}"
DB_NAME="${2:-ecommerce}"
DB_USER="${3:-ecommerce}"
BACKEND_CONTAINER="${4:-ecommerce-backend}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
STAMP="$(date -u +%Y%m%d-%H%M%SZ)"
TARGET_DIR="$REPO_ROOT/backups/$STAMP"

mkdir -p "$TARGET_DIR"

echo "[1/4] Dumping PostgreSQL 17 database '$DB_NAME' from '$DB_CONTAINER'..."
docker exec "$DB_CONTAINER" pg_dump -U "$DB_USER" -d "$DB_NAME" -Fc > "$TARGET_DIR/database.dump"

echo "[2/4] Archiving media storage..."
if docker ps --format '{{.Names}}' | grep -qx "$BACKEND_CONTAINER"; then
  docker exec "$BACKEND_CONTAINER" tar -czf - -C /app/storage media > "$TARGET_DIR/media.tar.gz"
elif [ -d "$REPO_ROOT/backend/storage/media" ]; then
  tar -czf "$TARGET_DIR/media.tar.gz" -C "$REPO_ROOT/backend/storage" media
else
  echo "[INFO] No media directory found; skipping media archive."
fi

echo "[3/4] Generating SHA-256 checksums manifest..."
(cd "$TARGET_DIR" && sha256sum * > SHA256SUMS.txt)

echo "[4/4] Pruning backups older than ${RETENTION_DAYS} days..."
find "$REPO_ROOT/backups" -mindepth 1 -maxdepth 1 -type d -mtime +"$RETENTION_DAYS" -exec rm -rf {} + || true

echo "[OK] Backup complete: $TARGET_DIR"