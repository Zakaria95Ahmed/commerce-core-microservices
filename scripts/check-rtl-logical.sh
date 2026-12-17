#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

PATTERN='(^|[^a-zA-Z0-9-])(ml|mr|pl|pr|left|right|text-left|text-right|border-l|border-r|rounded-l|rounded-r)-[a-zA-Z0-9\[\]\.\/]+'

if grep -rnE --include="*.html" --include="*.ts" --exclude="*.spec.ts" --exclude-dir="generated" \
  "$PATTERN" "$REPO_ROOT/frontend/apps" "$REPO_ROOT/frontend/libs/shared/ui" 2>/dev/null; then
  echo "[FAIL] Physical directional CSS classes found! Use logical RTL classes."
  exit 1
fi

echo "[PASS] RTL logical properties check passed (0 physical directional violations)."