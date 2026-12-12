#!/usr/bin/env bash
# REQ-006 check: trace.py must fail on an untested requirement and pass once every requirement has a test.
# Writes a JUnit XML to $1/trace.xml.
set -uo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ROOT_W="$ROOT"; command -v cygpath >/dev/null && ROOT_W="$(cygpath -m "$ROOT")"
OUT="${1:?output folder}"; mkdir -p "$OUT"
for c in python3 python; do "$c" -c '' 2>/dev/null && PY=$c && break; done
T="$(mktemp -d)"; command -v cygpath >/dev/null && T="$(cygpath -m "$T")"; trap 'rm -rf "$T"' EXIT
mkdir -p "$T/src" "$T/results"
printf 'id,text\nREQ-001,first\nREQ-002,second\n' > "$T/reqs.csv"
printf '// REQ-001\n// REQ-002\n' > "$T/src/a.txt"
cat > "$T/results/a.xml" <<'XML'
<testsuite><testcase name="req001_works"/></testsuite>
XML
run() { TRACE_ROOT="$T" SRC_DIRS=src REQS_FILE="$T/reqs.csv" RESULTS_DIR="$T/results" OUT_DIR="$T/out" "$PY" "$ROOT_W/scripts/trace.py"; }

fail=0; cases=""
if run >"$T/first.log" 2>&1; then r1=fail; else r1=pass; fi
grep -q "REQ-002: no test" "$T/first.log" || r1=fail
echo "untested requirement -> trace.py exit non-zero: $r1"
cat > "$T/results/a.xml" <<'XML'
<testsuite><testcase name="req001_works"/><testcase name="req002_works"/></testsuite>
XML
if run >"$T/second.log" 2>&1; then r2=pass; else r2=fail; fi
echo "every requirement tested -> trace.py exit zero: $r2"
mk() { if [ "$2" = pass ]; then echo "<testcase classname=\"trace\" name=\"$1\"/>"; else fail=1; echo "<testcase classname=\"trace\" name=\"$1\"><failure message=\"check failed\"/></testcase>"; fi; }
{
  echo '<testsuite name="trace">'
  mk req006_trace_fails_on_an_untested_requirement "$r1"
  mk req006_trace_passes_when_every_requirement_is_tested "$r2"
  echo '</testsuite>'
} > "$OUT/trace.xml"
exit $fail
