# CI/CD and release runbook

## Branch roles and merge gates

| Branch | Role | Recommended required checks |
|---|---|---|
| `main` | Project documentation and centrally triggered release verification | `repository-check` |
| `integration/api-persistence` | Android integration base | `build`, `persistence` (when both checks are observed on an incoming PR) |
| `jan-sahayak-backend` | Live backend production branch | `pytest` |

Require pull requests, block force pushes and deletions, and require successful applicable checks before merging. Do not require post-deployment verification as a pre-deployment check; it needs the deployment to finish. Consider requiring an independent review when an available teammate can provide it. Do not claim protection is enabled until verified in GitHub settings.

## Continuous integration

- Android PRs target `integration/api-persistence`. The Android workflow builds debug and release APKs, compiles instrumentation tests, publishes a debug APK artifact, and runs unit tests and a hosted protocol check. The runtime workflow runs emulator persistence, migration, connectivity and UI tests. A debug APK is not a signed production distribution.
- Backend PRs target `jan-sahayak-backend`, and pytest runs for PRs and updates to that branch.
- Project-level changes to `main` run the release verifier unit tests.
- GitHub Actions jobs use read-only repository access; no production secrets or signing keys are required by these checks.

## Continuous deployment

The existing Render service is linked to `jan-sahayak-backend`. Its preferred Auto-Deploy setting is **After CI Checks Pass**, not On Commit. Verify the actual setting in Render before relying on it. The GitHub Actions workflow `Verify live backend release` starts after a successful backend push CI run. It polls the existing HTTPS endpoint, verifies the exact Render Git SHA and checks the health, public catalogue and OpenAPI contract. A newer branch head supersedes an obsolete automatic verification. The job is independent of the CI gate so GitHub's pre-deploy checks never wait for a deployment that has not started.

On GitHub Actions, the same verifier may be manually run from the default branch. Provide the expected full commit SHA for exact-revision verification; leave it empty for a read-only availability/contract check. No API keys, deployment hooks, paid plans, or credentials are stored or changed by these workflows.

If the verification fails: compare the expected commit to Render deployment history, inspect the build/start/health logs, fix the cause in a PR, and redeploy only after successful CI. Use the Render dashboard to recover a prior known-good deployment if necessary. Don't accidentally deploy the Android or README branch. An Android application distribution (signing, physical-device testing, Play release) remains a separate release step.

## Remaining release gates

Track the actual application PR [#6](https://github.com/naveenmohanka/JanSahayak/pull/6), catalogue source validation [#9](https://github.com/naveenmohanka/JanSahayak/issues/9), and physical device, real provider and privacy readiness [#10](https://github.com/naveenmohanka/JanSahayak/issues/10).
