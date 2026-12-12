#!/usr/bin/env bash
# Every local test layer. Everything builds and runs in containers (no JDK, Maven or C++ toolchain needed on the PC).
# Results land in $TEST_OUT (default .local/test-results); exits non-zero on any failure.
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
OUT="${TEST_OUT:-.local/test-results}"
case "$OUT" in /*|?:*) ;; *) OUT="$ROOT/$OUT" ;; esac
export TEST_OUT="$OUT"   # trace.py reads the results from here
rm -rf "$OUT"; mkdir -p "$OUT"
fail=0
step() { echo; echo "== $*"; }

step "traceability check (trace.py fails on an untested requirement)"
bash tests/test_trace.sh "$OUT/trace" || fail=1

step "C++ engine: GoogleTest"
docker build -q -f engine/Dockerfile --target test-report --output "type=local,dest=$(winpath "$OUT/engine")" . || fail=1

step "Java planner: JUnit 5 unit tests"
docker build -q -f planner/Dockerfile --target dev -t jcmp/planner-dev:local . >/dev/null
docker rm -f jcmp-unit >/dev/null 2>&1 || true
docker run --name jcmp-unit jcmp/planner-dev:local mvn -B -q test || fail=1
docker cp jcmp-unit:/src/planner/target/surefire-reports "$(winpath "$OUT/junit-unit")" || fail=1
docker rm jcmp-unit >/dev/null

step "Integration: Java calls the C++ engine over gRPC, plan flow on PostgreSQL"
docker compose up -d --build --wait postgres engine || fail=1
docker rm -f jcmp-it >/dev/null 2>&1 || true
docker run --name jcmp-it --network jcmp_default -e ENGINE_ADDR=engine:50051 \
  -e DB_URL=jdbc:postgresql://postgres:5432/planner_it -e DB_PASSWORD=planner \
  jcmp/planner-dev:local mvn -B -q -Pit test-compile failsafe:integration-test failsafe:verify || fail=1
docker cp jcmp-it:/src/planner/target/failsafe-reports "$(winpath "$OUT/junit-it")" || fail=1
docker rm jcmp-it >/dev/null

step "Visual: Playwright against the running stack (map page)"
docker compose up -d --build --wait || fail=1
bash scripts/seed.sh "http://localhost:8080" || fail=1
bash scripts/playwright.sh app http://planner:8080 "$OUT/web" "" "$OUT/playwright" || fail=1

step "Traceability matrix and lifecycle documents"
bash scripts/trace.sh || fail=1

docker compose down -v --remove-orphans >/dev/null 2>&1 || true
echo; [ "$fail" = 0 ] && echo "ALL TEST LAYERS PASSED" || echo "TEST FAILURES (see above)"
exit $fail
