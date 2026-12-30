# Unified project layout

This integration branch collects the reviewed Android demo and backend source alongside the existing documentation. It does not change Render settings or enable a deployment.

## Layout

- `android/` contains the complete Gradle Android project, including the app, wrapper and source-size check.
- `backend/` contains FastAPI, the catalogue worker, tests, data and migrations.
- `docs/` contains project documentation. Older branch-specific notes remain available.
- `.github/workflows/` contains repository automation and the new read-only build/test workflows.

## Android

Open `android/` in Android Studio and sync Gradle. From that directory run `./gradlew :app:testDebugUnitTest :app:assembleDebug` on macOS/Linux or `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug` on Windows. The debug APK is under `android/app/build/outputs/apk/debug/` from the repository root. The unified CI also exercises selected emulator tests.

## Backend

From `backend/`, create a virtual environment and install `requirements.txt`. Run `python -m pytest -q` for the regression suite. To start the local API run `python -m uvicorn main:app --reload`. Configure required environment variables locally and keep credentials out of Git. Live provider and database checks need separately authorized configuration.

## Integration sources

- Android: `integration/demo-motion-about` at `b61f537c1207efec3fdcbc724a85435e4a94aa50`.
- Backend: `jan-sahayak-backend` at `25b18bbefa97975ea6cde779319276c993fe91ae`.
- Documentation and existing automation: `main` at `ae13f78471958a7cde2fb0c6f31ca77d24aa80e1`.

The original branches remain available. Legacy branch-specific CI files remain on those branches; the unified build workflows run from the new directories. The existing scheduled catalogue workflows retain their pinned revisions and access policies. Draft Bihar pre-screen and privacy-policy PRs require separate review.

## Deployment boundary

No Render settings or production credentials are changed here. Before switching the service to the unified layout, verify its tracked branch, root directory, build/start commands, environment variables and migration procedure. Check scheduled workflow paths and pinned revisions separately before changing production automation.
