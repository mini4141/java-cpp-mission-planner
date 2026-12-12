# Issues found while building

Short log of integration problems and how they were investigated.

| # | Symptom | Cause | Fix |
|---|---|---|---|
| 1 | `scripts/test-all.sh`: JUnit reports missing, trace check failed on both cases | Git Bash passes `/c/...` and `/tmp/...` paths unchanged to Windows tools when `MSYS_NO_PATHCONV=1` is set (needed for container paths) | Convert host paths with `cygpath -m` (`winpath`) for `docker cp` targets and for the Windows Python in `tests/test_trace.sh` |
| 2 | Known-case window test had no value to compare with | A visibility count has no closed form once Earth rotation is included | Pinned the model's own result (5 windows for the sample target) as a regression value; the other engine tests check the physics (period, 90 degree elevation under the satellite, windows above the mask) |
