# Issues found while building

Short log of integration problems and how they were investigated.

| # | Symptom | Cause | Fix |
|---|---|---|---|
| 1 | `scripts/test-all.sh`: JUnit reports missing, trace check failed on both cases | Git Bash passes `/c/...` and `/tmp/...` paths unchanged to Windows tools when `MSYS_NO_PATHCONV=1` is set (needed for container paths) | Convert host paths with `cygpath -m` (`winpath`) for `docker cp` targets and for the Windows Python in `tests/test_trace.sh` |
| 2 | Known-case window test had no value to compare with | A visibility count has no closed form once Earth rotation is included | Pinned the model's own result (5 windows for the sample target) as a regression value; the other engine tests check the physics (period, 90 degree elevation under the satellite, windows above the mask) |
| 3 | `deploy.sh` stopped waiting for the planner URL after 5 minutes although the app had started (migrations applied, health UP when checked right after) | First DNS and ingress warm-up of a new Container Apps environment can outlast the wait loop | Wait up to 8 minutes; the remaining steps (seed, capture) ran by hand once and succeeded |
| 4 | Planner needed a way to reach the C++ engine inside Container Apps | Ingress is HTTP/2 only; TLS between apps is not needed inside the environment | Engine ingress internal, HTTP/2, insecure connections allowed; planner calls `engine:80` over plaintext gRPC (worked first time) |
| 5 | `destroy.sh` ran for about 25 minutes | Deleting the Container Apps environment is slow (about 20 minutes) | Nothing to fix; destroy waits for it and `verify-destroyed.sh` confirms the group is gone |
