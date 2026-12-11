# SPECS.md: Java and C++ Mission Planner

## 1. Summary

A mission planning prototype. Operators define ground targets and request observations. The C++ engine propagates a satellite orbit and returns the time windows in which each target is visible. The Java service picks a conflict-free set of observations (greedy by priority), stores the plan in PostgreSQL and serves it to a Leaflet page that draws the ground track, the targets and a timeline. A script produces the lifecycle documents with requirement traceability.

**Demo story:**
1. Start the stack and open the map page.
2. Add 3 targets and submit 12 observation requests.
3. Show the C++ visibility windows for one target.
4. Show the generated plan with no overlaps on the map and the timeline.
5. Run the traceability script and open the matrix.
6. Repeat on Azure Container Apps.

## 2. Requirement coverage matrix

Each row is a requirement found in the mapped jobs, in generic words (no company names). `Covered by` points to code or config. `Proof` points to a file in `proof/`.

| Requirement | Covered by | Proof |
|---|---|---|
| Java software design and development | `planner/` | `logs/junit.txt` |
| C++ programming | `engine/` | `logs/gtest.txt` |
| Orbit and visibility computation | `engine/src/propagator.cpp` | `logs/visibility.txt` |
| Service integration (Java calling C++ over gRPC) | `proto/`, `planner/client` | `logs/grpc-call.txt` |
| Observation planning logic | `planner/scheduler` | `screenshots/02-plan.png` |
| Data visualisation and graphical interface | `web/` | `screenshots/01-map.png` |
| Investigating software and integration issues | `docs/ISSUES.md`, integration test | `logs/integration.txt` |
| Space project lifecycle and documentation standards | `docs/lifecycle/`, `scripts/trace.sh` | `logs/traceability.txt` |
| Cloud technologies (containers, managed database, storage) | `infra/` | `phase2-cloud/resources.txt` |
| PostgreSQL persistence | `planner/repo` | `logs/junit.txt` |
| CI/CD | `.github/workflows` | `screenshots/03-ci.png` |

Mapped jobs (internal, kept out of the repo): 13. Headline items: Java, C++, cloud deployment, visualisation, lifecycle documentation.

## 3. Architecture

```mermaid
flowchart LR
  U[Operator] --> W[Leaflet map page]
  W --> PL[Java planner Spring Boot]
  PL -->|gRPC Visibility| EN[C++ orbit engine]
  PL --> PG[(PostgreSQL)]
  PL --> BL[(Blob exports)]
  TR[trace.sh] --> DOC[Lifecycle documents]
```

## 4. Repository layout

```
planner/        Java, Spring Boot
engine/         C++17, CMake, gRPC server
proto/          Protobuf
web/            Leaflet page
docs/lifecycle/ generated requirements, design, test report, matrix
infra/          Terraform
scripts/  tests/  proof/
```

## 5. Features (end-to-end)

### F1: Orbit engine
- C++ propagator from orbital elements; gRPC `Visibility(target, from, to)` returns windows.
- **Accept:** a known case returns the expected number of windows.

### F2: Targets and requests
- `POST /targets`, `POST /requests` with priority and duration; stored in PostgreSQL.
- **Accept:** 12 requests are stored.

### F3: Planning
- Greedy scheduler selects non-overlapping observations inside visibility windows by priority.
- **Accept:** the plan has no overlaps and every item lies in a window.

### F4: Map and timeline
- Leaflet page draws the ground track, targets and a plan timeline from `GET /plan`.
- **Accept:** the screenshot shows the track and the plan items.

### F5: Lifecycle documents
- `trace.sh` generates requirements, design and test report pages and a traceability matrix.
- **Accept:** every requirement ID maps to at least one passing test.

## 6. Data model

- `target(id, name, lat, lon)`
- `request(id, target_id, priority, duration_s)`
- `plan_item(id, request_id, start, end)`

## 7. Interfaces

- **REST:** `POST /targets`, `POST /requests`, `POST /plan`, `GET /plan`, `/actuator/health`
- **gRPC:** `Engine.Visibility`
- **Files:** `docs/lifecycle/*.md`

## 8. Test plan

| Layer | Test |
|---|---|
| Unit (C++) | GoogleTest for the propagator and the window finder |
| Unit (Java) | JUnit 5 for the scheduler |
| Integration | Java calls the C++ engine in a container |
| Visual | Playwright screenshot of the map |
| Traceability | `trace.sh` exits non-zero on an untested requirement |

## 9. Phase 1: Local

Docker Compose runs the engine, the planner, PostgreSQL and the web page. The C++ engine builds in a multi-stage Docker image so no C++ toolchain is needed on the PC.

- [ ] `tests/`: GoogleTest, JUnit, integration, traceability
- [ ] `logs/`: visibility windows, gRPC call, traceability
- [ ] `screenshots/01-map.png`, `02-plan.png`, `03-ci.png`

## 10. Phase 2: Cloud (Azure)

| Local | Azure |
|---|---|
| Compose services | Azure Container Apps (scale to zero) |
| PostgreSQL | Azure Database for PostgreSQL Flexible Server |
| local export folder | Blob Storage |
| local registry | ACR |

`scripts/deploy.sh`:
1. `terraform apply` creates the group, ACR, Container Apps environment, Postgres and storage.
2. Build and push the two images; create the container apps.
3. Run migrations and seed targets.
4. Submit the 12 requests, fetch the plan and take the map screenshot against the public URL.

- [ ] `screenshots/01-cloud-map.png`
- [ ] `logs/cloud-plan.txt`, `resources.txt`

## 11. Phase 3: Destroy

`destroy.sh` scales container apps to 0 and empties ACR and the storage container, then deletes the resource group. `verify-destroyed.sh` checks for no Container Apps, Postgres, storage account or ACR.

## 12. Out of scope

No real ephemerides, no attitude or power modelling, no ground station scheduling, no hardware.
