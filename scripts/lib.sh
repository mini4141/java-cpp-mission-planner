#!/usr/bin/env bash
# Shared helpers. Source from other scripts.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
export ROOT
cd "$ROOT"
[ -f .env ] || cp .env.example .env
export COMPOSE_PROJECT_NAME=jcmp
export MSYS_NO_PATHCONV=1   # keep container paths like /out untouched under Git Bash
BASE_URL="${BASE_URL:-http://localhost:8080}"

wait_http() { # url, tries (2 s apart)
  for _ in $(seq 1 "${2:-90}"); do curl -sf -o /dev/null "$1" && return 0; sleep 2; done
  echo "timeout waiting for $1" >&2; return 1
}
# Path for a Windows tool (docker bind mounts) when running under Git Bash.
winpath() { if command -v cygpath >/dev/null; then cygpath -m "$1"; else echo "$1"; fi; }
