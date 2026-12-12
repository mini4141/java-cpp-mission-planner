> Cloud window started 2026-12-12T09:36:22Z (first Azure resource); hard limit 2 h. Destroyed and verified 2026-12-12T10:21Z (about 45 min alive plus a 25 min environment delete).

# Progress

## Baseline (before the project was built, 2026-12-12)

- Free space on C: 37.51 GB; Docker WSL disk `docker_data.vhdx` 11.51 GB
- `docker system df`: 3 images (2.842 GB), 3 containers, 10 volumes, build cache 0
- Containers: roblox-trend-analytics-postgres-1, casebook-embeddings, casebook-vector-db
- Networks: bridge, casebook_default, host, kind, none, roblox-trend-analytics_default
- kind clusters: none. Caches: npm-cache 1928 MB, `.m2` 424 MB

## Coverage matrix (SPECS section 2)

- [x] Java software design and development: `planner/`, `logs/junit.txt`
- [x] C++ programming: `engine/`, `logs/gtest.txt`
- [x] Orbit and visibility computation: `engine/src/propagator.cpp`, `logs/visibility.txt`
- [x] Service integration (Java calling C++ over gRPC): `proto/`, `planner/.../EngineClient.java`, `logs/grpc-call.txt`
- [x] Observation planning logic: `planner/.../Scheduler.java`, `screenshots/02-plan.png`
- [x] Data visualisation and graphical interface: `web/`, `screenshots/01-map.png`
- [x] Investigating software and integration issues: `docs/ISSUES.md`, `logs/integration.txt`
- [x] Space project lifecycle and documentation standards: `docs/lifecycle/`, `scripts/trace.sh`, `logs/traceability.txt`
- [x] Cloud technologies (containers, managed database, storage): `infra/`, `phase2-cloud/resources.txt`
- [x] PostgreSQL persistence: `planner/.../Repositories.java`, `logs/junit.txt`
- [x] CI/CD: `.github/workflows`, `screenshots/03-ci.png`

## Phase 0: scaffold

- [x] Layout, README, PROGRESS, DECISIONS, `.gitignore`, `.gitattributes`, `.env.example`, CI workflow

## Phase 1: local (SPECS section 9)

- [x] `tests/`: GoogleTest, JUnit, integration, traceability (`scripts/test-all.sh` green)
- [x] `logs/`: visibility windows, gRPC call, traceability
- [x] `screenshots/01-map.png`, `02-plan.png`, `03-ci.png`
- [x] CI green on `main`

## Phase 2: cloud (SPECS section 10)

- [x] `screenshots/01-cloud-map.png`
- [x] `logs/cloud-plan.txt`, `resources.txt`

## Phase 3: destroy (SPECS section 11)

- [x] `destroy.sh`, `verify-destroyed.sh` exit 0, output in `proof/phase3-destroy/`

## Phase 4: write-up

- [x] `docs/PORTFOLIO.md`, `README.md`, everything pushed

## Disk and cleanup

- [ ] Cleanup done and disk check recorded
