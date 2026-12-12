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

## Phase 2: cloud (Azure Container Apps)

See the table at the end of this file once the cloud run is captured.

## Phase 3: destroy

See the table at the end of this file once the cloud run is destroyed.
