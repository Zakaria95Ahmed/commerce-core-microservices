#!/usr/bin/env bash
set -euo pipefail

API_DOCS_URL="${1:-[http://127.0.0.1:8080/v3/api-docs](http://127.0.0.1:8080/v3/api-docs)}"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

node "$REPO_ROOT/scripts/openapi-util.mjs" check "$API_DOCS_URL" "$REPO_ROOT/contracts/openapi/openapi.json"