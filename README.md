<div align="center">

# JanSahayak

### Government scheme discovery, eligibility guidance & AI assistance

An Android-first student project that helps people explore government schemes, understand eligibility requirements and prepare for applications with **Mitra**.

[![Download APK](https://img.shields.io/badge/Download-Android%201.0.0-086331?style=for-the-badge&logo=android&logoColor=white)](https://github.com/naveenmohanka/JanSahayak/releases/latest)
[![Source](https://img.shields.io/badge/Source-GitHub-24292f?style=for-the-badge&logo=github)](https://github.com/naveenmohanka/JanSahayak)
[![API health](https://img.shields.io/badge/Backend-Health-086331?style=for-the-badge)](https://jansahayak-backend-bxv9.onrender.com/health)

[Features](#features) · [Architecture](#architecture) · [Project structure](#project-structure) · [Android setup](#android-studio-setup) · [Backend setup](#backend-setup) · [Team](#team)

</div>

---

## About

JanSahayak brings scheme discovery, profile-based recommendations and application guidance into one mobile interface. The app combines a Kotlin/Jetpack Compose client with a FastAPI backend, a scheme catalogue and evidence-based review workflows.

**Important** — JanSahayak is an independent student project. It is not a government portal and cannot approve applications. Eligibility results are guidance based on available information. Confirm requirements, dates and application status with the responsible government department.

## Download

Get the latest Android APK from the [GitHub Releases page](https://github.com/naveenmohanka/JanSahayak/releases/latest).

[Download JanSahayak 1.0.0 APK](https://github.com/naveenmohanka/JanSahayak/releases/download/v1.0.0/JanSahayak-1.0.0.apk)

The distributed APK is debug-signed for direct installation and testing. A production distribution needs a protected release signing key. Android may ask for permission to install an APK from your browser or file manager. Use the GitHub release link above and review the installer prompt.

## Features

| Area | What you can do |
|---|---|
| Home | Search for schemes, browse the catalogue and navigate to profile, saved schemes and Mitra. |
| Scheme catalogue | Browse paginated records, search by name or need, filter by location and category, and inspect source and application status information when available. |
| Eligibility | Enter relevant details and review matching schemes and condition results. Missing evidence can remain unknown. |
| Schemes for me | Request recommendations using a profile and review the returned matches. |
| Ask Mitra | Ask questions in English or Hindi, type or use voice input, review the draft and explore guided follow-up actions. Hands-free mode requires consent. |
| Family Planner | Plan for family members, review suggested schemes and track self-reported application steps in the dashboard. |
| Private memory | Opt in to local encrypted Mitra memory, restore saved conversations or erase saved memory. |
| Profile & household | Maintain local profile and household information and manage saved schemes. |
| Document assistance | Review document checklists and, where supported, use local text recognition for suggestions that require confirmation. |

Availability depends on the source data, backend response and device permissions. Scheme listings are not a promise of an open application window.

## Architecture

```mermaid
flowchart TD
    U[Android user] --> UI[Jetpack Compose screens]
    UI --> VM[ViewModels and UI state]
    VM --> R[Repositories]
    R --> L[Room / DataStore / encrypted Mitra memory]
    R --> API[Retrofit and OkHttp]
    API --> F[FastAPI backend on Render]
    F --> S[Catalogue, eligibility and search services]
    F --> M[Mitra guidance and AI integration]
    S --> DB[(PostgreSQL / Supabase catalogue)]
    M --> DB
    M --> G[Gemini when configured]
    W[GitHub Actions scheduled workflows] --> E[Source collection and review]
    E --> DB
```

The client sends requests to the backend over HTTPS. The backend reads catalogue data and evaluates available evidence. Scheduled workflows run collection and review jobs with bounded batches. Source access, provider limits and incomplete evidence can prevent a record from being published.

## Repository and branch layout

This repository maintains separate branches for documentation/automation, Android and backend development. Select the correct branch before opening a project.

| Branch or ref | Purpose |
|---|---|
| [main](https://github.com/naveenmohanka/JanSahayak/tree/main) | Project README, documentation and central GitHub Actions workflows. |
| [release/v1.0.0](https://github.com/naveenmohanka/JanSahayak/tree/release/v1.0.0) | Android source used for the 1.0.0 APK. |
| [v1.0.0](https://github.com/naveenmohanka/JanSahayak/tree/v1.0.0) | Immutable release source snapshot for version 1.0.0. |
| [feature/mitra-ui-polish](https://github.com/naveenmohanka/JanSahayak/tree/feature/mitra-ui-polish) | Android UI development branch. |
| [jan-sahayak-backend](https://github.com/naveenmohanka/JanSahayak/tree/jan-sahayak-backend) | FastAPI backend, catalogue services, scripts and Python tests. |

The `main` file view contains the project documentation and workflows. The Android Studio project lives in the Android branch or release tag. The backend source lives in its own branch. See the [release runbook](docs/ci-cd.md) and [team credits](docs/contributors.md).

## Project structure

### Android source · v1.0.0

```text
JanSahayak/
├── settings.gradle.kts          # Gradle modules and repositories
├── build.gradle.kts             # Root build configuration
├── gradle.properties           # Gradle settings
├── gradlew / gradlew.bat        # Gradle wrapper
├── gradle/libs.versions.toml     # Dependency and plugin versions
└── app/
    ├── build.gradle.kts         # Android config, versions and API URL
    ├── schemas/                 # Room schema exports
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/             # Icons, themes, strings and XML rules
        │   └── java/com/kiit/jansahayak/
        │       ├── MainActivity.kt
        │       ├── core/
        │       │   ├── di/      # Shared dependency setup
        │       │   └── navigation/ # Routes and navigation host
        │       ├── data/
        │       │   ├── local/   # Room database, DAOs and entities
        │       │   ├── model/   # App domain models
        │       │   ├── mapper/  # API-to-app model mapping
        │       │   ├── remote/  # Retrofit APIs, DTOs and HTTP client
        │       │   └── repository/ # Data access and persistence
        │       ├── features/   # Screens, state and ViewModels
        │       └── ui/         # Shared theme and components
        ├── test/               # JVM unit tests
        └── androidTest/        # Instrumented and Compose UI tests
```

Inside `features/`, `home/` owns the dashboard and search, `schemes/` the catalogue and details, `eligibility/` the assessment form, `mitra/` chat, voice and family workspace, `documents/` document review, and `profile/`, `household/` and `saved/` personal data screens. `onboarding/` contains language and guest onboarding screens.

### Backend · jan-sahayak-backend

```text
├── main.py                  # FastAPI app, health and discovery routes
├── requirements.txt         # Python dependencies
├── app/
│   ├── api/                 # Catalogue, Mitra and internal agent routes
│   ├── schemas/             # Pydantic request and response models
│   ├── engine/              # Eligibility, availability and lifecycle logic
│   └── services/            # Search, recommendations, evidence and Mitra
├── data/                    # Bundled scheme, alias and review data
├── db/                      # SQL, migrations and database CA material
├── scripts/                 # Collection, normalization and review workers
├── tests/                   # Python unit and API contract tests
├── evaluations/             # AI evaluation material
├── docs/                    # Backend design and operations notes
└── .github/workflows/       # Automation in the relevant branch
```

### How scheme ingestion works

1. Source collectors discover candidate records from supported sources.
2. Normalization and evidence review check identity, geography, available facts and application windows.
3. Approved records can be published to the catalogue through configured database access.
4. The API serves catalogue pages and eligibility results to the app. Records with insufficient evidence can remain in review.
5. Scheduled GitHub Actions run bounded jobs and produce reports for inspection. Workflow configuration controls pinned code revisions, permissions and limits.

See [autonomous scheme intelligence](.github/workflows/autonomous-catalogue.yml) and the [backend scripts](https://github.com/naveenmohanka/JanSahayak/tree/jan-sahayak-backend/scripts). The workflow pin can differ from the current backend branch tip. Source availability and AI provider budgets affect coverage.

## Android Studio setup

### Requirements

- Android Studio with Kotlin/Gradle support and a compatible JDK. CI uses Java 25.
- Android SDK platform 37 and platform tools. The app's minimum Android API is 26.
- An Android device or emulator and internet access for Gradle dependencies and the hosted API.

### Open the release source

```powershell
git clone --branch v1.0.0 --single-branch https://github.com/naveenmohanka/JanSahayak.git JanSahayak-1.0
cd JanSahayak-1.0
```

1. Open the cloned `JanSahayak-1.0` root in Android Studio, where `settings.gradle.kts` is located.
2. Install the requested SDK platform if prompted and allow Gradle sync to finish.
3. Select the `app` run configuration and an emulator or USB-connected device.
4. Run the app. The default debug build connects to the hosted Render backend.
5. Grant microphone permission only if you choose to use voice input.

To build from the terminal on Windows

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. On macOS/Linux use `./gradlew` instead of `.\gradlew.bat`.

### Connect to a local backend

For an Android emulator, run the FastAPI server on port 8000 and build with

```powershell
.\gradlew.bat :app:assembleDebug -PjanSahayakApiTarget=emulator
```

The emulator target uses `http://10.0.2.2:8000/`. A physical phone needs a reachable development server address and matching debug network configuration. The `device` target in `app/build.gradle.kts` contains a development IP that may need updating for your network. Release builds accept an HTTPS base URL ending in a slash through `janSahayakReleaseApiUrl`.

## Backend setup

Clone the backend branch separately

```powershell
git clone --branch jan-sahayak-backend --single-branch https://github.com/naveenmohanka/JanSahayak.git JanSahayak-backend
cd JanSahayak-backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Open [local API documentation](http://127.0.0.1:8000/docs) or [local health](http://127.0.0.1:8000/health). On macOS/Linux activate the virtual environment with `source .venv/bin/activate`.

### Configuration

| Variable | Purpose |
|---|---|
| `CATALOGUE_DATABASE_URL` | PostgreSQL connection for catalogue reads, where configured. |
| `CATALOGUE_INGEST_URL` | Restricted writer connection for authorized ingestion jobs. |
| `GEMINI_API_KEY` | Provider credential for AI features that require Gemini. |
| `MITRA_MODEL` | Model identifier for configured Mitra calls. |
| `SCHEME_AGENT_MODEL` | Optional model override for the scheme agent. |

Keep credentials in local environment variables or the deployment platform's secret store. Never commit database URLs, API keys, personal profiles or OTPs. Some features require a configured database or provider and may be unavailable in an unconfigured local environment. See [PostgreSQL notes](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/docs/postgres-catalogue.md).

Run the backend tests

```powershell
python -m pytest
```

## API overview

| Method | Route | Purpose |
|---|---|---|
| GET | `/health` | Service health and public revision information |
| GET | `/catalogue` | Public catalogue |
| POST | `/discover-schemes` | Profile and need-based discovery |
| GET | `/v2/schemes` | Paginated normalized catalogue |
| GET | `/v2/schemes/{id}` | Scheme details |
| POST | `/v2/schemes/{id}/eligibility` | Evaluate available eligibility evidence |
| POST | `/v2/schemes/recommendations` | Profile recommendations |
| POST | `/mitra/interpret` | Interpret a Mitra conversation turn |
| POST | `/mitra/guide` | Guided follow-up actions |
| POST | `/mitra/workspace` | Family planning guidance |
| POST | `/mitra/chat` | Scheme-context chat |

Explore the [hosted OpenAPI documentation](https://jansahayak-backend-bxv9.onrender.com/docs) for request schemas. Hosted availability can vary during cold starts.

## Testing and delivery

- [GitHub Actions](https://github.com/naveenmohanka/JanSahayak/actions) runs repository checks and configured Android/backend workflows.
- Android unit tests run with `:app:testDebugUnitTest`. Instrumented tests require a connected device or emulator and can be run with `:app:connectedDebugAndroidTest`.
- Backend tests cover API contracts, catalogue processing, eligibility, retrieval and Mitra behavior.
- [Release v1.0.0](https://github.com/naveenmohanka/JanSahayak/releases/tag/v1.0.0) contains the downloadable APK. The build is debug-signed for testing.
- [Release and CI/CD runbook](docs/ci-cd.md) describes branch roles, checks and deployment verification.

## Privacy and responsible use

Voice recognition may be processed by the device's speech provider. Search and assistant inputs may be sent to the backend or configured AI provider. Review text before sending and avoid entering Aadhaar numbers, bank details, passwords or OTPs. Private Mitra memory is opt-in and encrypted locally using Android Keystore. You can erase saved memory from the workspace.

## Team

| Contributor | Contributions |
|---|---|
| [Naveen Mohanka](https://github.com/naveenmohanka) | Project integration, Android and backend development |
| [Mahi Jaiswal](https://github.com/MAHI-JAIS16) | FastAPI backend, scheme data and eligibility tests |
| [Muskan](https://github.com/muskanohdar) | Android onboarding, UI, profile and local persistence |

See [original contribution links](docs/contributors.md) and the [GitHub contributors graph](https://github.com/naveenmohanka/JanSahayak/graphs/contributors).

---

<div align="center">

Built as a student project to make scheme information easier to explore.

[Download the app](https://github.com/naveenmohanka/JanSahayak/releases/latest) · [Report an issue](https://github.com/naveenmohanka/JanSahayak/issues)

</div>
