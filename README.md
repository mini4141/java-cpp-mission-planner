# Java and C++ Mission Planner

[![ci](https://github.com/mini4141/java-cpp-mission-planner/actions/workflows/ci.yml/badge.svg)](https://github.com/mini4141/java-cpp-mission-planner/actions/workflows/ci.yml)

A satellite mission planning prototype. A C++ engine propagates an orbit and returns the time windows in which a ground target is visible, a Java Spring Boot service turns observation requests into a conflict-free plan stored in PostgreSQL, and a Leaflet page draws the ground track, the targets and the plan. A script generates lifecycle documents with requirement traceability. It runs locally with Docker Compose and on Azure Container Apps.

```mermaid
flowchart LR
  U[Operator] --> W[Leaflet map page]
  W --> PL[Java planner Spring Boot]
  PL -->|gRPC Visibility| EN[C++ orbit engine]
  PL --> PG[(PostgreSQL)]
  PL --> BL[(Plan exports)]
  TR[trace.sh] --> DOC[Lifecycle documents]
```

The orbit model is deliberately simple (circular orbit, spherical Earth, invented elements); see `docs/DECISIONS.md`.

## Quickstart

Needs Docker Desktop and Git Bash (or any POSIX shell). Nothing else is installed: builds run in containers.

```bash
bash scripts/dev-up.sh      # engine, planner + map page, PostgreSQL, demo data; open http://localhost:8080
bash scripts/test-all.sh    # GoogleTest, JUnit, gRPC integration, Playwright, traceability
bash scripts/dev-down.sh    # stop and remove the stack
```

Click "Plan observations" on the page, or `curl -X POST localhost:8080/plan`.

## REST and gRPC

`POST /targets`, `POST /requests`, `POST /plan`, `GET /plan`, `GET /targets/{id}/visibility`, `GET /track`, `/actuator/health`; gRPC `Engine.Visibility` (`proto/engine.proto`).

## Deploy and destroy (Azure)

```bash
bash scripts/deploy.sh                   # Terraform, images to ACR, container apps, demo data
bash scripts/capture-proof.sh phase2-cloud
bash scripts/destroy.sh && bash scripts/verify-destroyed.sh
```

Needs `az login`, Terraform and Docker. Everything is in `rg-java-cpp-mission-planner` and costs about a dollar for the showcase window.

## More

- Proof of every phase: [`proof/README.md`](proof/README.md)
- Technical write-up: [`docs/PORTFOLIO.md`](docs/PORTFOLIO.md)
- Lifecycle documents: [`docs/lifecycle/`](docs/lifecycle/)
- Decisions: [`docs/DECISIONS.md`](docs/DECISIONS.md), issues: [`docs/ISSUES.md`](docs/ISSUES.md)
