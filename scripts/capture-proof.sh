#!/usr/bin/env bash
# Capture proof for a phase: logs from real data flowing through the system, then screenshots.
#   scripts/capture-proof.sh phase1-local   (stack from dev-up.sh, test results from test-all.sh)
#   scripts/capture-proof.sh phase2-cloud   (endpoint from .local/cloud.env, written by deploy.sh)
source "$(dirname "${BASH_SOURCE[0]}")/lib.sh"
for c in python3 python; do "$c" -c '' 2>/dev/null && PY=$c && break; done
PHASE="${1:?phase1-local or phase2-cloud}"
P="proof/$PHASE"
mkdir -p "$P/logs" "$P/screenshots" "$P/tests"
pretty() { "$PY" -m json.tool; }

if [ "$PHASE" = "phase2-cloud" ]; then
  source .local/cloud.env   # BASE_URL
  INFIX=cloud-; export PW_NETWORK=bridge; SHOT_URL="$BASE_URL"
else
  INFIX=""; SHOT_URL=http://planner:8080
fi

# screenshots first: 01-map is taken before the planning run, 02-plan after it
echo "== screenshots"
if [ "$PHASE" = "phase2-cloud" ]; then JUNIT="$P/tests"; else JUNIT="$P/tests/playwright"; fi
bash scripts/playwright.sh app "$SHOT_URL" "$ROOT/$P/screenshots" "$INFIX" "$ROOT/$JUNIT"
echo "== visibility windows of target 1 (C++ engine, via the planner's gRPC call)"
{
  echo "\$ GET $BASE_URL/targets"; curl -sf "$BASE_URL/targets" | pretty
  echo; echo "\$ GET $BASE_URL/targets/1/visibility   (windows computed by the C++ engine)"
  curl -sf "$BASE_URL/targets/1/visibility" | pretty
} > "$P/logs/${INFIX}visibility.txt"

echo "== plan: submit the planning run and fetch it"
{
  echo "\$ POST $BASE_URL/plan"
  curl -sf -X POST "$BASE_URL/plan" | "$PY" -c "
import json, sys
p = json.load(sys.stdin)
print('horizon', p['horizonStart'], 'to', p['horizonEnd'])
print(len(p['items']), 'observations planned, rejected requests:', p['rejected'] or 'none')
print('export:', p['export'])
prev = None
for i in p['items']:
    gap = '' if prev is None else ('  OK no overlap' if prev <= i['start'] else '  OVERLAP')
    print(f\"  {i['start']} .. {i['end']}  {i['target']:<8} priority {i['priority']}  request {i['requestId']}{gap}\")
    prev = i['end']
inside = all(any(w['start'] <= i['start'] and i['end'] <= w['end'] for w in p['windows'][str(i['targetId'])]) for i in p['items'])
print('every item inside a visibility window:', inside)
"
  echo; echo "\$ GET $BASE_URL/plan (read back from PostgreSQL)"
  curl -sf "$BASE_URL/plan" | "$PY" -c "import json,sys; p=json.load(sys.stdin); print(len(p['items']), 'plan items stored')"
  echo; echo "\$ GET $BASE_URL/requests"; curl -sf "$BASE_URL/requests" | "$PY" -c "import json,sys; print(len(json.load(sys.stdin)), 'requests stored')"
} > "$P/logs/${INFIX}plan.txt"
cat "$P/logs/${INFIX}plan.txt" | head -8

if [ "$PHASE" = "phase1-local" ]; then
  echo "== service logs and test results"
  docker compose logs --no-color engine | grep -E '"visibility"|listening' | tail -12 > "$P/logs/grpc-call.txt"
  docker compose logs --no-color planner | grep -E 'planned [0-9]+ of' | tail -3 | sed 's/^[^|]*| //' >> "$P/logs/grpc-call.txt"
  R=.local/test-results
  cp "$R"/junit-unit/*.txt "$P/logs/junit.txt" 2>/dev/null || true
  cp "$R"/engine/gtest.txt "$P/logs/gtest.txt"
  cat "$R"/junit-it/*.txt > "$P/logs/integration.txt" 2>/dev/null || true
  for d in engine junit-unit junit-it playwright trace; do mkdir -p "$P/tests/$d"; cp "$R/$d"/*.xml "$P/tests/$d/" 2>/dev/null || true; done
  bash scripts/trace.sh > "$P/logs/traceability.txt"
  cp docs/lifecycle/*.md "$P/logs/" 2>/dev/null && mkdir -p "$P/logs/lifecycle" && mv "$P"/logs/{requirements,design,test-report,traceability}.md "$P/logs/lifecycle/"
else
  source scripts/cloud-lib.sh; az_check
  echo "== deployed resources and plan export"
  {
    echo "# Resources in rg-java-cpp-mission-planner (az resource list), ids redacted"
    az resource list -g "$RG" --subscription "$SUB" --query "[].{name:name,type:type,location:location}" -o table | tr -d '\r' | redact
    echo; echo "# Container apps"
    az containerapp list -g "$RG" --subscription "$SUB" --query "[].{name:name,state:properties.runningStatus,ingress:properties.configuration.ingress.external,transport:properties.configuration.ingress.transport,image:properties.template.containers[0].image}" -o table | tr -d '\r' | redact
    echo; echo "# PostgreSQL Flexible Server (private)"
    az postgres flexible-server list -g "$RG" --subscription "$SUB" --query "[].{name:name,sku:sku.name,state:state,version:version,publicAccess:network.publicNetworkAccess}" -o table | tr -d '\r' | redact
    echo; echo "# Plan exports in Blob Storage (container plans)"
    SA="$(out storage_account)"
    KEY="$(az storage account keys list -g "$RG" --subscription "$SUB" -n "$SA" --query '[0].value' -o tsv | tr -d '\r')"
    az storage blob list --account-name "$SA" --account-key "$KEY" -c plans --query "[].{blob:name,bytes:properties.contentLength}" -o table | tr -d '\r' | redact
  } > "$P/resources.txt"
  cat "$P/resources.txt"
  mkdir -p "$P/tests"
fi

echo "capture done: $P"
