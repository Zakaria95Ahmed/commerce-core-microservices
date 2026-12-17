#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$REPO_ROOT"

echo "[1/4] Backend Maven Verify..."
mvn -B -f backend/pom.xml verify

echo "[2/4] Frontend Nx Unit Tests..."
(cd frontend && npx nx run-many -t test -p ui,i18n,platform-auth,platform-http,storefront,admin --skip-nx-cache)

echo "[3/4] Frontend Production Builds..."
(cd frontend && npx nx run-many -t build -p storefront,admin --skip-nx-cache)

echo "[4/4] RTL Logical Properties Verification..."
bash scripts/check-rtl-logical.sh

echo "[PASS] ALL VERIFICATION GATES SUCCEEDED!"