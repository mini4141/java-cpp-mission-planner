# AI usage

Claude Code wrote most of the code, scripts and documents in this repository from the written specification in `SPECS.md`.

How the output was reviewed and tested:

- Every behaviour has a test that runs in `scripts/test-all.sh`: GoogleTest for the propagator, JUnit 5 for the scheduler, an integration test of Java calling the C++ engine over gRPC, a plan-flow test on PostgreSQL, a Playwright check of the map and a traceability check.
- The traceability script fails when a requirement has no passing test, so generated code cannot silently drop a requirement.
- The proof folder holds output captured from the running system (local and Azure), not hand-written results.
- Cloud resources were created only from the Terraform in `infra/` and destroyed afterwards; `scripts/verify-destroyed.sh` checks nothing billable is left.
- Choices that were not obvious are written down in `docs/DECISIONS.md`.
