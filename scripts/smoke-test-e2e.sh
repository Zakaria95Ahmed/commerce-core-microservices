#!/usr/bin/env bash
set -euo pipefail

API_BASE="${1:-[http://127.0.0.1:8080](http://127.0.0.1:8080)}"
STOREFRONT_URL="${2:-[http://127.0.0.1:4200](http://127.0.0.1:4200)}"
ADMIN_URL="${3:-[http://127.0.0.1:4300](http://127.0.0.1:4300)}"

echo "[1/5] Checking Backend Health..."
curl -fsS "$API_BASE/actuator/health" | grep -q '"status":"UP"'

echo "[2/5] Checking Public Payment Providers (COD default)..."
curl -fsS "$API_BASE/api/v1/payments/providers/public" | grep -q '"code":"COD"'

echo "[3/5] Checking OpenAPI Zero-Drift..."
bash "$(dirname "$0")/check-openapi-drift.sh" "$API_BASE/v3/api-docs"

echo "[4/5] Checking Storefront HTTP 200..."
curl -fsS -o /dev/null "$STOREFRONT_URL"

echo "[5/5] Checking Admin Portal HTTP 200 + noindex..."
curl -fsS "$ADMIN_URL" | grep -q 'noindex'

echo "[PASS] End-to-End Smoke Test Passed!"