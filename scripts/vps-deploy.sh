#!/usr/bin/env bash
set -euo pipefail

# One-command Production VPS Deploy Script (Supports --tls for automatic Caddy HTTPS)
MODE="${1:---tls}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
ENV_FILE="$REPO_ROOT/deploy/.env"

if ! command -v docker >/dev/null 2>&1; then
  echo "[FAIL] Docker is not installed. Install Docker Engine & Compose plugin first." >&2
  exit 1
fi

if [ ! -f "$ENV_FILE" ]; then
  echo "[FAIL] Missing $ENV_FILE. Copy deploy/.env.example -> deploy/.env and configure real secrets." >&2
  exit 1
fi

if grep -q "CHANGE_ME" "$ENV_FILE"; then
  echo "[FAIL] Placeholder 'CHANGE_ME' detected in $ENV_FILE! Replace all default passwords/secrets before deploying." >&2
  exit 1
fi

# Pre-deploy safety backup if PostgreSQL container is already running
if docker ps --format '{{.Names}}' | grep -qx "ecommerce-postgres"; then
  echo "[INFO] Running pre-deploy backup before upgrading stack..."
  set -a
  # shellcheck disable=SC1090
  source "$ENV_FILE"
  set +a
  bash "$SCRIPT_DIR/backup-db-media.sh" "ecommerce-postgres" "${DB_NAME:-ecommerce}" "${DB_USERNAME:-ecommerce}" "ecommerce-backend"
fi

COMPOSE_ARGS=(-f "$REPO_ROOT/deploy/docker-compose.prod.yml" --env-file "$ENV_FILE")
if [ "$MODE" = "--tls" ]; then
  COMPOSE_ARGS+=(-f "$REPO_ROOT/deploy/docker-compose.vps-https.yml")
  echo "[INFO] Deploying in VPS HTTPS mode (Caddy automatic Let's Encrypt TLS)..."
else
  echo "[INFO] Deploying in HTTP Edge mode (Nginx port 80)..."
fi

docker compose "${COMPOSE_ARGS[@]}" up -d --build --remove-orphans

echo "[INFO] Waiting for backend readiness probe inside container..."
for i in $(seq 1 40); do
  if docker exec ecommerce-backend wget -qO- http://127.0.0.1:8080/actuator/health/readiness 2>/dev/null | grep -q '"status":"UP"'; then
    echo "[PASS] Backend is UP & Healthy!"
    docker compose "${COMPOSE_ARGS[@]}" ps
    exit 0
  fi
  sleep 3
done

echo "[FAIL] Backend did not become healthy within timeout. Inspect logs with: docker logs ecommerce-backend" >&2
exit 1