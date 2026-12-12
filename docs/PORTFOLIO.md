# Java and C++ Mission Planner

A satellite mission planning prototype: a C++ engine computes when a satellite can see a ground target, a Java service turns observation requests into a conflict-free plan, and a web map shows the result. It runs on a laptop with Docker Compose and on Azure Container Apps, and every requirement is traced to code and a passing test.

Source: https://github.com/mini4141/java-cpp-mission-planner

## The problem

Mission planners decide when a satellite can observe a ground target and which of many requested observations fit in a day. That needs three things working together: orbit mathematics (a native-code job), planning logic and persistence (a service job), and a picture an operator can check (a visual job). Space projects also need written lifecycle documents that stay in step with the code. This project builds a small version of all four and keeps the claims provable.

The one behaviour it proves: 12 observation requests over 3 targets become a plan with zero overlaps in which every observation lies inside a visibility window computed by the C++ engine, shown on a map and traced to written requirements.

## Architecture

```mermaid
flowchart LR
  U[Operator] --> W[Leaflet map page]
  W --> PL[Java planner Spring Boot]
  PL -->|gRPC Visibility| EN[C++ orbit engine]
  PL --> PG[(PostgreSQL)]
  PL --> BL[(Blob exports)]
  TR[trace.sh] --> DOC[Lifecycle documents]
```

- **C++ engine** (`engine/`, C++17, CMake): a circular Keplerian propagator on a rotating spherical Earth, a window finder that scans every 10 s and refines the edges by bisection, and a gRPC server with one call, `Visibility`. The orbit is invented and deliberately simple.
- **Java planner** (`planner/`, Java 21, Spring Boot 3): REST for targets, requests and plans; a gRPC client; Spring Data JPA over PostgreSQL with Flyway migrations; a greedy scheduler (priority first, earliest free slot inside a window); plan exports to a folder locally and to Blob Storage in the cloud.
- **Map page** (`web/`): Leaflet draws the ground track, the targets, the observations as colored stretches of track, and a timeline per target with the visibility windows behind the plan.
- **Lifecycle documents** (`scripts/trace.sh`): requirements, design, test report and a traceability matrix generated from `REQ-nnn` tags in code and `reqNNN` test names. It exits non-zero when a requirement has no passing test.

## Stack and requirements

| Requirement | Technology | Where | Proof |
|---|---|---|---|
| Java software design and development | Java 21, Spring Boot 3, JUnit 5 | `planner/` | `proof/phase1-local/logs/junit.txt` |
| C++ programming | C++17, CMake, GoogleTest | `engine/` | `proof/phase1-local/logs/gtest.txt` |
| Orbit and visibility computation | Keplerian propagator, bisection window finder | `engine/src/propagator.cpp` | `proof/phase1-local/logs/visibility.txt` |
| Service integration | gRPC, Protobuf (`proto/engine.proto`) | `EngineClient.java`, `server.cpp` | `proof/phase1-local/logs/grpc-call.txt` |
| Observation planning logic | Greedy scheduler | `Scheduler.java` | `proof/phase1-local/screenshots/02-plan.png` |
| Data visualisation and graphical interface | Leaflet | `web/index.html` | `proof/phase1-local/screenshots/01-map.png` |
| Investigating integration issues | Integration tests, issue log | `docs/ISSUES.md` | `proof/phase1-local/logs/integration.txt` |
| Lifecycle documentation | Generated documents, traceability matrix | `docs/lifecycle/`, `scripts/trace.sh` | `proof/phase1-local/logs/traceability.txt` |
| Cloud technologies | Azure Container Apps, ACR, PostgreSQL Flexible Server, Blob Storage, Log Analytics | `infra/` (Terraform) | `proof/phase2-cloud/resources.txt` |
| PostgreSQL persistence | Spring Data JPA, Flyway | `Repositories.java`, `V1__init.sql` | `proof/phase1-local/logs/junit.txt` |
| CI/CD | GitHub Actions, Docker | `.github/workflows/ci.yml` | `proof/phase1-local/screenshots/03-ci.png` |

## Screenshots

The map before planning, with the ground track and three targets:

![Map](../proof/phase1-local/screenshots/01-map.png)

After planning: 12 observations on the track (colored by priority) and on the timeline, each inside a visibility window:

![Plan](../proof/phase1-local/screenshots/02-plan.png)

The same page served from Azure Container Apps:

![Cloud plan](../proof/phase2-cloud/screenshots/02-cloud-plan.png)

CI is green on `main`:

![CI](../proof/phase1-local/screenshots/03-ci.png)

## What was hard

- **Window edges.** A fixed time step misses short passes and gives ragged edges. The engine scans every 10 s and refines each crossing by bisection, then rounds inwards to whole seconds so a planned item can never poke outside its window. The known-case test pins the model's own result (5 windows for the sample target) as a regression value, and the other tests check the physics (period, 90 degree elevation under the satellite).
- **gRPC inside Container Apps.** The planner reaches the engine by app name on port 80 over plaintext HTTP/2 inside the environment; the engine's ingress is internal, so it is never exposed.
- **A private database in a managed environment.** PostgreSQL has no public access: a delegated subnet and a private DNS zone, with the Container Apps environment in the same network. The cheapest SKU was refused in the chosen region, so a general-purpose one was used for the short showcase window.
- **Reproducible builds on Windows.** Nothing but Docker is installed: Maven, the C++ toolchain and Playwright all run in containers. Git Bash rewrites paths for Windows tools, which broke `docker cp` and a Python check until host paths were converted explicitly (`docs/ISSUES.md`).
- **Deleting the environment.** Removing the Container Apps environment took the longest part of the destroy; the scripts wait for it and then verify that nothing billable is left.

## Cloud cost

About 1 USD for a showcase window of about 45 minutes (09:36 to 10:21 UTC, plus a long environment delete): the Postgres Flexible Server (General Purpose D2ds v4) dominates, the Container Apps ran at 0.5 vCPU each, the registry is Basic and storage is one LRS account. Everything was created from Terraform and destroyed afterwards; `proof/phase3-destroy/verify-destroyed.txt` shows nothing billable remains.

## Reproduce

```bash
bash scripts/dev-up.sh        # local stack at http://localhost:8080
bash scripts/test-all.sh      # every local test layer
bash scripts/deploy.sh        # Azure (needs az login and Terraform)
bash scripts/capture-proof.sh phase2-cloud
bash scripts/destroy.sh && bash scripts/verify-destroyed.sh
```
