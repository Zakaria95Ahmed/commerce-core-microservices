#!/usr/bin/env bash
set -euo pipefail

CONTAINER_NAME="${1:-ecommerce-postgres}"
DB_NAME="${2:-ecommerce}"
DB_USER="${3:-ecommerce}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
STAMP="$(date -u +%Y%m%d-%H%M%SZ)"
TARGET_DIR="$REPO_ROOT/backups/$STAMP"

mkdir -p "$TARGET_DIR"

echo "[1/3] Dumping PostgreSQL database '$DB_NAME'..."
docker exec "$CONTAINER_NAME" pg_dump -U "$DB_USER" -d "$DB_NAME" -Fc > "$TARGET_DIR/database.dump"

echo "[2/3] Archiving media storage..."
if [ -d "$REPO_ROOT/backend/storage/media" ]; then
  tar -czf "$TARGET_DIR/media.tar.gz" -C "$REPO_ROOT/backend/storage" media
fi

echo "[3/3] Generating SHA-256 manifest..."
(cd "$TARGET_DIR" && sha256sum * > SHA256SUMS.txt)
echo "[OK] Backup complete: $TARGET_DIR"