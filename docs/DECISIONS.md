# Decisions

- 2026-12-12: Every build, test and screenshot runs in containers (maven:3.9.9-eclipse-temurin-21, ubuntu:24.04 with the distro gRPC packages, the official Playwright image). JDK 21 is on the PC but Maven and CMake are not; nothing was installed on the host.
- 2026-12-12: Compose project and image prefix `jcmp`, so cleanup matches exactly what this project made.
- 2026-12-12: The orbit engine is deliberately simple: circular Keplerian orbit, spherical rotating Earth, fixed invented elements (600 km, 97.8 deg, RAAN 40). Correctness against real ephemerides is out of scope. Window edges are refined by bisection and rounded inwards to whole seconds.
- 2026-12-12: One gRPC call, `Visibility`. The ground track for the map comes from the same call (`include_track`), so the contract stays at one call as `CLAUDE.md` asks.
- 2026-12-12: The planning day is fixed (2026-01-01T00:00:00Z, 24 h) and is also the engine's t = 0, so every run is reproducible.
- 2026-12-12: Greedy planning by priority then request id; each request takes the earliest free slot inside a window of its target. One satellite means one timeline, so no overlap between any two items.
- 2026-12-12: Spring Boot 3.4.1 (built-in structured JSON logging), Flyway for migrations (`V1__init.sql`), gRPC Java 1.68.2 generated from the shared `proto/` by the protobuf Maven plugin.
- 2026-12-12: The map page (`web/`) is served by the planner itself (`WEB_DIR`), so the cloud needs two images (engine, planner) as the spec says. Leaflet comes from the unpkg CDN with OpenStreetMap tiles.
- 2026-12-12: Integration tests (`*IT`) run in the maven image on the compose network against a separate database `planner_it`, so they never touch demo data.
- 2026-12-12: Requirements are traced by naming: code carries `REQ-nnn` comments, test case names start with `reqNNN` (JUnit, GoogleTest, Playwright, bash check). `scripts/trace.py` fails on a missing tag, missing test or failing test.
- 2026-12-12: Plan exports: local folder `EXPORT_DIR` on the PC, Azure Blob Storage container `plans` in the cloud (same `PlanExporter` interface, chosen by `EXPORT_BACKEND`).
- 2026-12-12: Azure: PostgreSQL Flexible Server is private (VNet-delegated subnet and private DNS zone). SKU `GP_Standard_D2ds_v4`, because `B_Standard_B1ms` is refused (SkuNotAvailable) in southeastasia for this subscription (same as earlier projects); the server lives only for the showcase window.
- 2026-12-12: Log Analytics retention is 30 days, the lowest the PerGB2018 SKU accepts; the workspace is destroyed with the group.
- 2026-12-12: Two Terraform applies: platform first, then container apps once the images are in ACR. Images are pulled with a user-assigned identity (AcrPull), ACR admin user off. The storage connection string and database password are Container Apps secrets.
- 2026-12-12: Engine ingress is internal HTTP/2 with insecure connections allowed; the planner calls `engine:80` over plaintext gRPC inside the environment.
