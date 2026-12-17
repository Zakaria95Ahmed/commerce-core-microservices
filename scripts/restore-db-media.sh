#!/usr/bin/env bash
set -euo pipefail

BACKUP_DIR="${1:?Usage: ./scripts/restore-db-media.sh <backup_dir> [db_container] [db_name] [db_user] [backend_container]}"
DB_CONTAINER="${2:-ecommerce-postgres}"
DB_NAME="${3:-ecommerce}"
DB_USER="${4:-ecommerce}"
BACKEND_CONTAINER="${5:-ecommerce-backend}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

echo "[1/4] Verifying SHA-256 checksums..."
(cd "$BACKUP_DIR" && sha256sum -c SHA256SUMS.txt)

echo "[2/4] Restoring PostgreSQL 17 database '$DB_NAME'..."
docker exec -i "$DB_CONTAINER" pg_restore -U "$DB_USER" -d "$DB_NAME" --clean --if-exists --no-owner < "$BACKUP_DIR/database.dump"

if [ -f "$BACKUP_DIR/media.tar.gz" ]; then
  echo "[3/4] Restoring media files..."
  if docker ps --format '{{.Names}}' | grep -qx "$BACKEND_CONTAINER"; then
    docker exec -i "$BACKEND_CONTAINER" tar -xzf - -C /app/storage < "$BACKUP_DIR/media.tar.gz"
  else
    mkdir -p "$REPO_ROOT/backend/storage"
    tar -xzf "$BACKUP_DIR/media.tar.gz" -C "$REPO_ROOT/backend/storage"
  fi
fi

echo "[4/4] Verifying restored schemas & P1/P2 tables..."
docker exec "$DB_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -c "
  SELECT count(*) AS migrated_schemas
  FROM information_schema.schemata
  WHERE schema_name IN ('identity','catalog','media','inventory','customer','ordering','payment','promotion','notification','erp','currency','settings','support','reporting','audit');
"
docker exec "$DB_CONTAINER" psql -U "$DB_USER" -d "$DB_NAME" -c "
  SELECT
    (SELECT count(*) FROM catalog.product_review) AS reviews,
    (SELECT count(*) FROM customer.customer_wishlist) AS wishlists,
    (SELECT count(*) FROM ordering.shipping_zone) AS shipping_zones,
    (SELECT count(*) FROM ordering.shipping_carrier) AS shipping_carriers;
"

echo "[PASS] Restore drill completed successfully."