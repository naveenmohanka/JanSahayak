# Repository layout

Work in `android/` for the Android project and `backend/` for FastAPI. See [setup and CI](docs/monorepo-integration.md). Submit focused PRs to `main` after the unified layout is adopted.

# Contributing to JanSahayak

JanSahayak helps people find government schemes, understand the conditions and check the official source. A student can find a relevant scholarship while their eligibility is still **unknown**. Keeping that distinction clear takes work across the catalogue, the API and the Android app.

[Team contributions](#team-contributions) · [Scheme engine fixes](#scheme-engine-fixes) · [Making a change](#making-a-change) · [Pull request checklist](#pull-request-checklist)

## Team contributions

### [Naveen Mohanka](https://github.com/naveenmohanka) · System integration and AI

Naveen led the end-to-end integration of the Android app with the FastAPI backend and built the Scheme Finder engine. The engine turns official evidence into catalogue records. Ask Mitra uses those records to answer questions and point users to the original sources.

| Area | Contribution | Selected work |
|---|---|---|
| Android and backend integration | Connected profile answers, discovery requests and API responses to Android results. Added nationwide browsing, filters, pagination, official links and offline access to public records. | [Android integration][pr6] · [Catalogue explorer][pr54] |
| API design | Added the public `GET /catalogue` endpoint so the app can refresh its catalogue without sending a profile. Kept personal eligibility and availability assessments out of the shared response. | [Public catalogue API][pr8] |
| LLM integration | Set up separate large language model calls for extraction and review. Added routing by writing system, provider cooldowns and limits on fallback attempts. Review prefers a different model family when available. | [Model routing][pr143] · [Language routing][pr147] |
| Retrieval-augmented generation (RAG) | Grounded Mitra's answers in retrieved scheme records and official citations. Rechecked selected schemes against the current search before answering follow-up questions. | [Grounded answers][pr82] · [Mitra guidance][pr85] |
| Semantic search | Combined keyword and alias matching with optional vector similarity. Kept local search available when a model provider was unavailable. | [Hybrid retrieval][pr86] |
| Scheme Finder engine | Staged Hugging Face leads, matched them to permitted government pages and PDFs, and checked quoted facts, jurisdiction and duplicates before publication. Tracked unresolved leads for another pass. | [Source discovery][pr133] · [Verification backlog][pr157] |

### [Mahi Jaiswal](https://github.com/MAHI-JAIS16) · FastAPI backend and scheme data

Mahi built the backend foundation that turns a scheme record and a user's answers into a structured recommendation.

- **Service architecture.** Established the [FastAPI application, schemas and services][mahi-api] for catalogue loading, scheme discovery, eligibility evaluation and recommendations.
- **Scheme data.** Developed the [government scheme catalogue][mahi-catalogue] and [validation and recommendation logic][mahi-data] that the API uses to read and evaluate records.
- **Android response contract.** Defined [response fields and tests][mahi-contract] so Android could consume scheme details and recommendation results consistently.
- **Eligibility and Mitra.** Extended [farmer profile evaluation, grouped conditions, local availability and Mitra integration][mahi-mitra]. Added [discovery tests][mahi-tests] covering how schemes match a user's circumstances.

### [Muskan Ohdar](https://github.com/muskanohdar) · Android application and local storage

Muskan developed the Android screens and the on-device storage that lets users return to their profiles, households and saved schemes.

- **Onboarding and navigation.** Built the [welcome, language selection and user information flow][muskan-start] and connected it to Android navigation.
- **User interface.** Improved the [home, search, schemes and Mitra screens][muskan-ui] and implemented [profile and eligibility result screens][muskan-api] with their ViewModels and API state.
- **Local persistence.** Connected the screens to [local repositories][muskan-storage] that store households and saved schemes in Room and profile preferences in DataStore.
- **Reliability.** Fixed [household persistence issues][muskan-tests] and updated tests for database migrations and API connectivity on physical devices.

The [original contribution records](docs/contributors.md) link to the team's early work. The links above point to individual commits and merged pull requests.

## Scheme engine fixes

Naveen worked through the following failures in the verification pipeline. Each row links to the change that addressed it.

| What went wrong | How Naveen addressed it |
|---|---|
| A Hindi eligibility quote changed from `अध्ययनरत` to `अध्यनरत` during extraction. The exact-text check rejected it. | [Assigned sentence IDs to Devanagari passages][pr146] for Groq extraction. The worker resolves each ID to the original sentence before validating it. |
| A scheme mentioned a state in Hindi, but the worker could miss its geographic scope. | [Mapped Hindi state and union territory names][pr91] to canonical names while requiring the quoted source to support the claimed location. |
| The first official page identified the scheme but omitted a required field. | [Added targeted re-extraction][pr141] and [linked-page recovery][pr133]. A second page must refer to the same scheme and jurisdiction. Each field keeps its source. |
| A lead had no permitted official URL. | [Kept unresolved leads in a private backlog][pr157] and prioritized leads with usable sources. Source access remains a coverage constraint. |
| Rate limits and temporary provider outages interrupted batches. | [Tracked daily attempts and provider cooldowns][pr131]. For eligible temporary failures, [saved progress before a bounded wait][pr177] and resumed only when time remained. |
| A failed refresh could unset a scheme's verified status. | [Preserved the last verified facts, date and evidence hash][pr91] while recording the failed attempt separately. |

See the [full engine workflow](README.md#scheme-engine) and a [recorded decision trace](README.md#decision-trace) for the checks behind publication.

## Making a change

Start a small branch from the target below. The Android app and backend have separate source branches. Keep documentation and shared workflows on `main`.

| Change | Pull request target | Run from that checkout |
|---|---|---|
| Project documentation or shared workflows | [`main`](https://github.com/naveenmohanka/JanSahayak/tree/main) | `python -m unittest discover -s ci -p "test_*.py" -v` |
| FastAPI, catalogue, retrieval or scheme verification | [`jan-sahayak-backend`](https://github.com/naveenmohanka/JanSahayak/tree/jan-sahayak-backend) | `python -m pytest -q` |
| Android integration | [`integration/api-persistence`](https://github.com/naveenmohanka/JanSahayak/tree/integration/api-persistence) | `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` |

For persistence changes, run `.\gradlew.bat :app:connectedDebugAndroidTest` with an emulator or device. For setup and branch-specific checks, see the [Android guide](README.md#android-studio-setup), [backend guide](README.md#backend-setup) and [CI runbook](docs/ci-cd.md).

### Reporting a scheme error

Open an [issue](https://github.com/naveenmohanka/JanSahayak/issues/new) with the scheme name or ID, state, affected field, current value and official URL. Include the supporting passage or PDF page and the date you checked it. If the source leaves a question unanswered, say which fact remains unknown.

### Pull request checklist

- [ ] Describe the problem, the change and how a reviewer can reproduce the result.
- [ ] Link the permitted official evidence for each changed scheme fact. Treat datasets and search snippets as leads.
- [ ] Keep source verification, application dates and personal eligibility separate. Test missing evidence and unknown answers.
- [ ] Add a regression test for a bug fix. List the commands you ran, their results and any checks still pending.
- [ ] Remove credentials, personal documents, phone numbers and private profile data from examples, logs and screenshots.

[pr6]: https://github.com/naveenmohanka/JanSahayak/pull/6
[pr8]: https://github.com/naveenmohanka/JanSahayak/pull/8
[pr54]: https://github.com/naveenmohanka/JanSahayak/pull/54
[pr82]: https://github.com/naveenmohanka/JanSahayak/pull/82
[pr85]: https://github.com/naveenmohanka/JanSahayak/pull/85
[pr86]: https://github.com/naveenmohanka/JanSahayak/pull/86
[pr91]: https://github.com/naveenmohanka/JanSahayak/pull/91
[pr131]: https://github.com/naveenmohanka/JanSahayak/pull/131
[pr133]: https://github.com/naveenmohanka/JanSahayak/pull/133
[pr141]: https://github.com/naveenmohanka/JanSahayak/pull/141
[pr143]: https://github.com/naveenmohanka/JanSahayak/pull/143
[pr146]: https://github.com/naveenmohanka/JanSahayak/pull/146
[pr147]: https://github.com/naveenmohanka/JanSahayak/pull/147
[pr157]: https://github.com/naveenmohanka/JanSahayak/pull/157
[pr177]: https://github.com/naveenmohanka/JanSahayak/pull/177
[mahi-api]: https://github.com/naveenmohanka/JanSahayak/commit/22eb07a922916281a92510970679acd7f4ed63f3
[mahi-catalogue]: https://github.com/naveenmohanka/JanSahayak/commit/2a62570e9de7a271d7d04fa78e05214f575d6f14
[mahi-data]: https://github.com/naveenmohanka/JanSahayak/commit/4d0645e46f3986263fcb6bba60e0f9798831ed29
[mahi-contract]: https://github.com/naveenmohanka/JanSahayak/commit/fc99676c67224a76a2ae858341f23273dc87dffc
[mahi-mitra]: https://github.com/naveenmohanka/JanSahayak/commit/b13c549cbd4bce9c044b4f048de9a7c84b7fcb0e
[mahi-tests]: https://github.com/naveenmohanka/JanSahayak/commit/bfc26369f139fb4e101597719c3f944b13a637b7
[muskan-start]: https://github.com/naveenmohanka/JanSahayak/commit/71133d4ff6a0620293e5b71389d4af5a82ccb6e2
[muskan-ui]: https://github.com/naveenmohanka/JanSahayak/commit/b823b88f8b7a50809de224054a57f3e846acc9a8
[muskan-api]: https://github.com/naveenmohanka/JanSahayak/commit/6c591390ec83a422e3a6207b8b50a9cb98eb0b79
[muskan-storage]: https://github.com/naveenmohanka/JanSahayak/commit/fad6d25856bf3fd49070848e6456fbcdf635465c
[muskan-tests]: https://github.com/naveenmohanka/JanSahayak/commit/98d03652bd3dd2cb5f956fca2e6ef01686f49ea7
