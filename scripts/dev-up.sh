#!/usr/bin/env bash
# Start the stack (engine, planner with the map page, PostgreSQL) and load demo data.
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
docker compose up -d --build --wait
bash scripts/seed.sh "$BASE_URL"
echo "map page: $BASE_URL"
