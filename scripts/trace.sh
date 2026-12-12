#!/usr/bin/env bash
# REQ-006: generate docs/lifecycle/*.md and fail when a requirement has no passing test.
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
for c in python3 python; do "$c" -c '' 2>/dev/null && PY=$c && break; done
"$PY" scripts/trace.py
