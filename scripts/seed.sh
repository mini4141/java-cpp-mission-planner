#!/usr/bin/env bash
# Demo data: 3 targets and 12 observation requests (skipped when targets already exist).
set -euo pipefail
BASE="${1:-http://localhost:8080}"
post() { curl -sf -X POST "$BASE/$1" -H 'Content-Type: application/json' -d "$2" >/dev/null; }

if [ "$(curl -sf "$BASE/targets" | tr -cd '{' | wc -c)" -gt 0 ]; then echo "seed: targets exist, skipping"; exit 0; fi
post targets '{"name":"Alpha","lat":48.0,"lon":2.0}'
post targets '{"name":"Bravo","lat":35.0,"lon":-100.0}'
post targets '{"name":"Charlie","lat":-33.0,"lon":151.0}'
for i in $(seq 0 11); do
  post requests "{\"targetId\":$((1 + i % 3)),\"priority\":$((1 + i % 5)),\"durationS\":$((60 + 20 * (i % 4)))}"
done
echo "seed: 3 targets, 12 requests"
