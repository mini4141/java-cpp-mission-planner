# Proof index

Every artifact is captured by `scripts/capture-proof.sh` from the running system. Account ids, keys and the deployer IP are redacted in cloud output.

## Phase 1: local (Docker Compose)

| Artifact | What it proves |
|---|---|
| `phase1-local/screenshots/01-map.png` | Leaflet map with the satellite ground track and the 3 targets, before planning |
| `phase1-local/screenshots/02-plan.png` | After planning: 12 observations drawn on the track (colored by priority) and on the timeline inside the C++ visibility windows |
| `phase1-local/screenshots/03-ci.png` | GitHub Actions run list for `main`, green |
| `phase1-local/logs/visibility.txt` | Visibility windows of one target, computed by the C++ engine and returned through the planner |
| `phase1-local/logs/grpc-call.txt` | Engine log lines for each gRPC `Visibility` call made by the Java planner |
| `phase1-local/logs/plan.txt` | The plan: no overlaps, every item inside a window, 12 requests stored, plan read back from PostgreSQL |
| `phase1-local/logs/gtest.txt` | GoogleTest output for the propagator |
| `phase1-local/logs/junit.txt` | JUnit 5 output for the scheduler |
| `phase1-local/logs/integration.txt` | Integration tests: Java to C++ over gRPC, and the plan flow on PostgreSQL |
| `phase1-local/logs/traceability.txt` | `trace.sh` result: every requirement has code and a passing test |
| `phase1-local/logs/lifecycle/` | Generated requirements, design, test report and traceability matrix |
| `phase1-local/tests/` | JUnit and GoogleTest XML for every layer |

## Phase 2: cloud (Azure Container Apps, southeastasia, window 09:36 to 10:21 UTC)

| Artifact | What it proves |
|---|---|
| `phase2-cloud/screenshots/01-cloud-map.png` | The map page served by the planner container app on a public Azure URL |
| `phase2-cloud/screenshots/02-cloud-plan.png` | The plan computed in the cloud: Java on Container Apps calling the C++ engine app over gRPC, stored in the private PostgreSQL server |
| `phase2-cloud/logs/cloud-plan.txt` | Planning run against the cloud: 12 of 12 placed, no overlaps, every item inside a window, 12 requests and 12 plan items stored, export written to Blob Storage |
| `phase2-cloud/logs/cloud-visibility.txt` | Visibility windows of target 1 from the cloud engine (same values as locally) |
| `phase2-cloud/resources.txt` | Deployed resources, container apps (engine internal, planner public), private PostgreSQL, plan blobs in the `plans` container |
| `phase2-cloud/tests/playwright.xml` | The map check (`req005`) run against the cloud URL: passed |

## Phase 3: destroy

| Artifact | What it proves |
|---|---|
| `phase3-destroy/destroy.txt` | Terraform destroyed 19 resources |
| `phase3-destroy/verify-destroyed.txt` | Resource group gone; no Container App, environment, PostgreSQL server, registry, storage account or Log Analytics workspace; nothing tagged for the project; no managed resource group |
