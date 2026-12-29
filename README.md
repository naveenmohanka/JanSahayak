<div align="center">

# JanSahayak

### Government scheme discovery, eligibility guidance & AI assistance

JanSahayak helps people in India find government schemes, check the requirements and prepare an application in English or Hindi.

[![Download APK](https://img.shields.io/badge/Download-Android%20APK-086331?style=for-the-badge&logo=android&logoColor=white)](https://github.com/naveenmohanka/JanSahayak/releases/latest)
[![Source](https://img.shields.io/badge/Source-Android-24292f?style=for-the-badge&logo=github)](https://github.com/naveenmohanka/JanSahayak/tree/feature/mitra-ui-polish)
[![API health](https://img.shields.io/badge/Backend-Health-086331?style=for-the-badge)](https://jansahayak-backend-bxv9.onrender.com/health)

[Try the app](#download) · [What changed](#whats-new) · [Project architecture](#architecture) · [Scheme engine](#scheme-engine) · [Android files](#android-file-index) · [Backend files](docs/backend-files.md) · [Setup](#android-studio-setup) · [Team](#team)

</div>

> [!IMPORTANT]
> JanSahayak is an independent student project. A verified catalogue entry means the team found supporting evidence for the scheme. The responsible government department decides eligibility and approves applications. Confirm dates, documents and application links with that department.

## Download

Get the latest Android APK from the [GitHub Releases page](https://github.com/naveenmohanka/JanSahayak/releases/latest).

[Download JanSahayak 1.0.0 APK](https://github.com/naveenmohanka/JanSahayak/releases/download/v1.0.0/JanSahayak-1.0.0.apk)

The distributed APK is debug-signed for direct installation and testing. A production distribution needs a protected release signing key. Android may ask for permission to install an APK from your browser or file manager. Use the GitHub release link above and review the installer prompt.

**Looking for Mitra Live?** Version 1.0.0 is a debug-signed test APK. The preview features below live on separate Android branches. Check the [release notes](https://github.com/naveenmohanka/JanSahayak/releases) for the contents of each APK.

## What's new

| Preview | Try it | Source |
|---|---|---|
| **Mitra Live** | Open a fresh Ask Mitra chat. Select a voice to hear a sample, then tap **Start Live**. Use **Talk now** to interrupt a reply, or pause and end the session. | [Live controls](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraLive.kt) · [Voice selection](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraSpeech.kt) |
| **Life Event Assistant** | Choose starting college, having a baby, looking for work, starting a business, building a home or retirement. Browse local topic matches or draft an editable question. | [Topics and matching](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/LifeEvents.kt) |
| **Offline Mode** | In a new chat, open **Offline mode**. Use **Update from internet** once if the catalogue is empty. Search the saved copy and expand a record to read available benefits, requirements and documents. | [Offline guide](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraLocalGuide.kt) · [Public snapshot](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteCatalogueRepository.kt) |
| **Ask Mitra controls** | Switch between ENG and हिन्दी, open Family planner or Scheme chat, or use the New chat icon to start over. | [Chat header](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraHeader.kt) · [Actions](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantChrome.kt) |
| **Motion** | Find the floating Mitra button by its animated ring. Screen transitions reverse on Back. | [Orbit](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-mitra-motion/app/src/main/java/com/kiit/jansahayak/ui/components/MitraOrbit.kt) · [Transitions](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-mitra-motion/app/src/main/java/com/kiit/jansahayak/core/navigation/ScreenMotion.kt) |
| **Profile → About** | Read the app description and open the developers’ GitHub and LinkedIn profiles. | [Credits](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-about-developer-credits/app/src/main/java/com/kiit/jansahayak/features/profile/AboutScreen.kt) |
| **Official information** | Open a scheme’s information page separately from an application link. The civic branch also includes a Bihar discovery view. | [Official links](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-civic-ui-refresh/app/src/main/java/com/kiit/jansahayak/features/schemes/OfficialSchemeInformationLink.kt) · [Bihar discovery](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-civic-ui-refresh/app/src/main/java/com/kiit/jansahayak/features/schemes/BiharDiscoveryScreen.kt) |

### A student starting college

Open **Ask Mitra → Life events → Starting college**. The app searches the phone’s public catalogue for topics such as tuition and scholarships. **Draft in Ask Mitra** fills the input without sending it. Edit and send the question, supply the requested location details, then review the draft before confirming the search.

```mermaid
flowchart TD
    A["Ask Mitra"] --> B["Life events"]
    A --> C["Offline mode"]
    A --> D["Mitra Live"]
    B --> E["Local topic matches"]
    C --> E
    E --> F["Read saved details"]
    B --> G["Edit and send a draft"]
    D --> H["Consent and mic permission"]
    H --> I["Listen and send speech as text"]
    I --> J["Speak the next question"]
    J -->|More details needed| I
    G --> K["Review the search"]
    J -->|Draft ready| K
    K -->|User confirms| L["Online discovery"]
    classDef local fill:#def4e6,stroke:#216846,color:#113d2c
    class E,F local
```

**Voice and privacy.** Auto prefers an installed voice for the selected language and Indian locale, then compares quality and latency. If no suitable installed voice works, Android can fall back to its language default. Speech quality varies by device. Live uses turn-taking and requires connectivity. Recognized turns are sent automatically after consent. Review, leaving the screen or moving the app to the background stops automatic listening.

**Offline scope.** The guide reads the last validated public catalogue from disk, even after a restart. Its timestamp records the download time. It excludes archived records and does not assess personal eligibility. The full paginated catalogue, live guidance and updated application information require connectivity.

## Features

| Area | What you can do |
|---|---|
| Home | Search for schemes, browse the catalogue and navigate to profile, saved schemes and Mitra. |
| Scheme catalogue | Browse paginated records, search by name or need, filter by location and category, and inspect source and application status information when available. |
| Eligibility | Enter relevant details and review matching schemes and condition results. Missing evidence can remain unknown. |
| Schemes for me | Request recommendations using a profile and review the returned matches. |
| Ask Mitra | Ask questions in English or Hindi, type or use voice input, review the draft and explore guided follow-up actions. Hands-free mode requires consent. |
| Family Planner | Plan for family members, review suggested schemes and track self-reported application steps in the family workspace. |
| Private memory | Opt in to local encrypted Mitra memory, restore saved conversations or erase saved memory. |
| Profile & household | Maintain local profile and household information and manage saved schemes. |
| Document assistance | Review document checklists and, where supported, use local Latin and Devanagari text recognition for suggestions that require confirmation. |

Availability depends on the source data, backend response and device permissions. Scheme listings are not a promise of an open application window.

## Architecture

**The engine checks schemes in advance. The app searches them on demand.** The scheme engine runs on a schedule, reads official documents and updates a searchable list called the **catalogue**. That way, a person looking for help can search without waiting for the app to read government websites.

Imagine a student named Asha who wants help paying college fees. We’ll follow her search, then trace how a scholarship reaches the catalogue. Asha and the scholarship are examples.

```mermaid
flowchart TD
    subgraph Research["In the background"]
        S["Government pages and PDFs"] --> W["Scheme engine checks the evidence"]
        W -->|Verified records| DB[("Scheme catalogue")]
    end
    subgraph Search["When Asha uses the app"]
        U["Asha asks about college fees"] --> A["Android app and Mitra"]
        A -->|Confirmed search| B["Backend finds relevant schemes"]
        B --> R["Results and missing information"]
        A -->|Offline search| L["Read the last saved copy"]
    end
    DB -->|Scheme details| B
    classDef source fill:#e5f0ff,stroke:#315c91,color:#15365f
    classDef saved fill:#e0f5e8,stroke:#25724e,color:#103f2c
    class S,U source
    class DB,L,R saved
```

| Part | What it does for Asha |
|---|---|
| **Android app** | Shows screens, collects her answers, and opens information already saved on her phone. |
| **Mitra** | Helps turn her question into a search she can review. It can also explain results and suggest next steps. |
| **Backend** | Receives requests from the app. It checks location, topic, dates and available eligibility rules. |
| **Catalogue** | Holds scheme details and references to the official sources that support them. |
| **Scheme engine** | Looks for new evidence, checks claims and revisits older entries. It runs even when Asha’s phone is off. |

### What happens when Asha asks Mitra?

Asha opens **Life events → Starting college**. She can read local suggestions immediately if she has downloaded the catalogue. Choosing **Draft in Ask Mitra** puts a question in the text box. She decides when to send it.

```mermaid
sequenceDiagram
    actor A as Asha
    participant P as Android app
    participant B as Backend
    A->>P: Choose Starting college
    P-->>A: Show saved matches and a draft
    A->>P: Send the question
    P->>B: Ask Mitra to interpret the message
    B-->>P: Return the details understood so far
    P-->>A: Ask for missing location details
    A->>P: Supply details and confirm the search
    P->>B: Find schemes for this need and location
    B->>B: Check coverage, dates and eligibility rules
    B-->>P: Return results and unanswered conditions
    P-->>A: Show benefits, requirements and next steps
```

**If Mitra misses a detail,** the app can ask one question at a time. **If Asha loses internet access,** she can still search the saved public copy. A fresh personal search needs a connection.

### Three ways to find a scheme

| Asha wants to… | Where the app looks | What the result means |
|---|---|---|
| Read schemes without internet | **Offline mode** reads a copy saved from `GET /catalogue` | A topic match based on the last download. The saved time tells her how old the copy is. |
| Browse by name, location or category | The full catalogue requests one page at a time from `GET /v2/schemes` | A listing that matches the current filters. |
| Check which schemes may fit her situation | After confirmation, `POST /discover-schemes` sends her search details to the backend | Recommendations with the conditions that could be checked and the details still needed. |

<details>
<summary><strong>For developers</strong> · Follow a request from the screen to the database</summary>

The arrows show who calls whom. On the phone, repositories manage data access. On the server, the public API handles app requests and a separate internal API handles the worker’s evidence checks.

```mermaid
flowchart TD
    subgraph Phone["Android phone"]
        UI["Compose screen"] --> VM["ViewModel"]
        VM --> R["Repositories"]
        R --> L["Local files and Room"]
        R --> H["Retrofit client"]
        VM -->|Mitra turns| H
    end
    subgraph Server["FastAPI on Render"]
        H -->|HTTPS| API["Public API"]
        API --> D["Discovery and eligibility"]
        API --> M["Mitra service"]
        I["Internal scheme agent"]
    end
    W["Scheduled GitHub Actions worker"] -->|Evidence checks| I
    W -->|Write decisions| DB[("PostgreSQL")]
    D -->|Read catalogue| DB
    M --> AI["Configured AI providers"]
    I --> AI
```

| Layer | Responsibility | Code |
|---|---|---|
| Android UI | Jetpack Compose draws the current chat, review and result screens. The ViewModel keeps the draft and handles confirmation. | [Screen](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantScreen.kt) · [ViewModel](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantViewModel.kt) |
| Phone storage | Room stores household records and bookmarks. DataStore holds preferences. The public catalogue has its own file. Optional Mitra memory uses Android Keystore encryption. | [Room](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/local/JanSahayakDatabase.kt) · [Preferences](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/ProfilePreferencesRepository.kt) · [Public cache](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteCatalogueRepository.kt) · [Memory](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceStore.kt) |
| Network | Retrofit sends supported requests over HTTPS to the hosted service. The app checks the response before showing results. | [Mitra calls](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/remote/api/MitraAssistantApi.kt) · [Discovery repository](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteSchemeDiscoveryRepository.kt) |
| Backend | FastAPI on Render separates conversation turns, scheme discovery and catalogue browsing. | [API entry point](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/main.py) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/api/mitra.py) · [Catalogue routes](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/api/catalogue.py) |
| Matching | Discovery checks the topic and geographic coverage. The recommendation service evaluates eligibility and local availability separately. | [Discovery](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_discovery.py) · [Recommendations](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_recommendation.py) · [Eligibility](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/engine/eligibility_engine.py) |
| Catalogue storage | The server reads reviewed data from PostgreSQL when configured and supports a bundled catalogue. The scheduled worker has a separate write role. | [Loader](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_catalogue.py) · [Projection](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/autonomous_scheme_projection.py) |

Typed turns use `POST /mitra/interpret`. Live sends recognized speech as text after consent. The user still confirms the discovery request. Follow-up questions about results use `POST /mitra/guide`. Database credentials and model keys stay outside the Android app.

</details>

## Scheme engine

**How does a scholarship get into the app?** Suppose a dataset lists a “College Fee Scholarship”. That name gives the engine something to investigate. Before publishing it, the engine needs official evidence of what the scheme offers, who it covers and how to apply.

### 1. From a name to a verified record

Follow the numbered steps to see a successful check. The yellow boxes explain why a new entry might wait.

```mermaid
flowchart TD
    A["1. Save the name as a private lead"] --> B{"2. Can we use an official source?"}
    B -->|Yes| C["3. Read the page or PDF"]
    B -->|No| X["Keep it on the research list"]
    C --> D{"4. Do the facts have evidence?"}
    D -->|Yes| E{"5. Does a separate review agree?"}
    D -->|Still incomplete| Y["Save the reason for review"]
    E -->|No| Y
    E -->|Yes| F{"6. Is this a possible duplicate?"}
    F -->|Yes| Y
    F -->|No| G["Save verified facts and source links"]
    classDef wait fill:#fff2c7,stroke:#986b13,color:#493200
    classDef verified fill:#def4e6,stroke:#216846,color:#113d2c
    class X,Y wait
    class G verified
```

| Step | What happens to the example scholarship |
|---|---|
| **1. Collect** | A Hugging Face dataset supplies the name. The importer checks existing records before adding a private lead. |
| **2. Find a source** | The engine looks for an official page or PDF it has permission to read. A search result can point to a page, but a snippet alone cannot verify the scholarship. |
| **3. Read** | The engine looks for the exact scheme name and the state or district it covers. It can read labelled fields directly on supported pages or ask AI to extract passages. |
| **4. Check the facts** | The worker checks the quoted text against the source. It needs a description, benefits, eligibility conditions and application steps. It leaves unsupported deadlines or document requirements unknown. |
| **5. Review** | A separate verification request compares the proposed facts with the evidence. The reviewer can reject an unsupported claim even when all the fields are filled. |
| **6. Check duplicates** | The worker compares names, aliases and geographic coverage with verified records. If the scholarship passes, it stores the facts with their source references. |

### 2. What if the official page is incomplete?

Suppose the scholarship page explains the benefit and who can apply, but leaves out **how to apply**. The engine can follow a relevant guidance link on the same official website. It checks that both pages describe the same scholarship and area before combining their evidence.

```mermaid
flowchart TD
    A["Missing application steps"] --> B{"Is there a related official page?"}
    B -->|Yes| C{"Same scheme and area, with clear steps?"}
    B -->|No| P["Keep the new lead private"]
    C -->|No| P
    C -->|Yes| D["Combine the quotes and both sources"]
    D --> E["Send the complete evidence for review"]
    P --> F["Revisit when new evidence is available"]
    classDef wait fill:#fff2c7,stroke:#986b13,color:#493200
    class P,F wait
```

| Situation | What the engine saves | What Asha sees |
|---|---|---|
| A new scheme passes all checks | A verified entry and its evidence | It can appear in relevant searches once the catalogue serves it. |
| A new scheme lacks evidence or appears to be a duplicate | A private record with the reason | The lead stays off the public list. |
| The AI service times out or reaches a quota | Retry information and a waiting period where applicable | Existing listings remain available. A new entry may take longer to appear. |
| A previously verified scheme fails a refresh | The last successful verification and the latest attempt | Earlier details can remain visible. Application dates are checked separately. |

### 3. Why can a verified scholarship still say “unknown”?

**Verified** describes the information about a scheme. **Eligible** describes how a person meets its rules. **Open** describes when someone can apply. JanSahayak checks each question separately.

| Question | Example answer | Why |
|---|---|---|
| Is the scholarship verified? | **Yes** | The official page and guidance document support its core details. |
| Does Asha meet the rules? | **Unknown** | A required income value is missing, or a condition needs a person to review it. |
| Can she apply today? | **Unconfirmed** | The source gives no reliable application dates. She should check the department’s portal. |

After a confirmed closing date, a scheme remains **recently closed** for 30 days and then becomes **archived**. Personal discovery excludes upcoming, recently closed and archived schemes. Offline copies can be older than the server’s catalogue.

<details>
<summary><strong>For developers</strong> · How the worker selects, validates and stores records</summary>

| Stage | Implementation |
|---|---|
| Import | The [national importer](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/hf_national_catalogue.py) stages missing leads on qualifying workflow pushes. Scheduled batches use the persisted backlog. |
| Research | The [source finder](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/official_source_finder.py) matches official directories and PDF pages. [Tavily search](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/official_web_search.py) is optional. The [source policy](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/source_access.py) blocks automated myScheme access pending written authorization. Users can still visit the portal manually. |
| Selection | The [queue](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_queue.py) reserves some capacity for due refreshes. It balances first passes, retries, older leads and different publishers. Missing permitted URLs consume no AI research slot. |
| Extraction | [Labelled Madhya Pradesh fields](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/structured_mp_evidence.py) can supply a structured record. Other paths support [bounded repair](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/evidence_repair.py) and [two-source recovery](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/multi_source_evidence.py). Each page must pass its own [identity, scope and quotation checks](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_validation.py). |
| Decision | The [agent](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_agent.py) requests a separate verdict. The [writer](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_catalogue.py) checks duplicates before marking a record `VERIFIED_SCHEME`. Unresolved leads can stay `DISCOVERY_CANDIDATE` or enter `NEEDS_REVIEW`. |
| Follow-up | [Pending verification](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/pending_verification.py) mirrors Hugging Face records from `jansahayak.normalized_schemes` into the private `jansahayak.candidates` list under `hf_verification_backlog`. It records `pending` or `resolved` before and after each processing run. |
| Delivery | The [projection](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/autonomous_scheme_projection.py) accepts verified records from supported review engines with known geography. The [loader](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_catalogue.py) merges them with reviewed schemes by ID. The [lifecycle rules](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/engine/application_lifecycle.py) evaluate application dates at request time. |

```mermaid
flowchart TD
    N[("Verified normalized records")] --> V["Filtered pages via /v2/schemes"]
    N --> P["Select supported records with known coverage"]
    P --> C["Merge with reviewed catalogue"]
    C --> A["GET /catalogue"]
    A --> L["Public copy on the phone"]
    C --> D["POST /discover-schemes"]
    D --> E["Personal checks and missing details"]
```

The public catalogue returns `UNKNOWN` for individual eligibility. Discovery can return `MET`, `NOT_MET` or `UNKNOWN`. The projection marks extracted eligibility text for manual review. A published quote by itself cannot establish that Asha meets the condition.

</details>

<details>
<summary><strong>For developers</strong> · How the engine chooses an AI model</summary>

### Model routing

The [internal API](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/api/scheme_agent.py) uses a short-lived GitHub Actions identity token (OIDC) to check the worker’s identity. A readiness check runs before the batch starts. With V3 enabled, [route configuration](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_model_config.py) requires a configured provider, explicit free-tier selection and a tested route. The [language preference](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_language_routing.py) applies to extraction only. The selected model must be able to handle the document size.

| Stage | Preference among eligible routes |
|---|---|
| English extraction | Groq GPT-OSS 120B, then Gemini Hydrogen and Helium |
| Supported regional scripts | Gemini Helium, Hydrogen and Flash Lite, then remaining routes |
| Mixed or unknown text | Preserve configured order |
| Verification | Prefer a different known model family when possible |

The [router](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_model_router.py) tracks cooldowns and handles eligible failures. Cloudflare and a pinned OpenRouter free model are optional adapters. Enabled providers and quotas depend on deployment settings. Mitra conversations use their own service configuration.

</details>

### Schedule and results

**500 is the daily limit on attempts.** Each attempt can check a new lead or revisit an existing entry. Only some of those attempts add a new scheme.

| Workflow setting | Meaning |
|---|---|
| Daily windows in India | 04:00, 08:00, 13:00, 18:00 and 23:00 IST. The 04:00 window also schedules source discovery. GitHub may delay starts. |
| Batch | Up to 100 candidates per scheduled run, with a 25-minute analysis budget. Manual limits range from 1 to 100. Qualifying workflow pushes request 10. |
| Daily budget | Up to 500 attempts per Indian calendar day across scheduled, manual and push runs. Refreshes use capacity. Actual throughput depends on evidence, readiness, quotas and time. |
| Reports | Open [Autonomous scheme intelligence](https://github.com/naveenmohanka/JanSahayak/actions/workflows/autonomous-catalogue.yml), select a run and inspect its summary or the `autonomous-catalogue-report` artifact. Check `stop_reason` when a batch ends early. |

**Example run.** The engine processes 40 records. Eight become verified for the first time and two existing entries pass a refresh. The other 30 can include missing evidence, duplicates or interrupted checks.

| What you want to know | Report field | Example |
|---|---|---|
| How many records did the engine process? | `processed` | 40 |
| How many schemes became verified for the first time? | `newly_verified` | **8** |
| How many existing entries passed another check? | `verified_refreshes` | 2 |
| What share of attempts passed? | `published` divided by `processed` | 10 / 40 = **25%** |
| What share added a new verified scheme? | `newly_verified` divided by `processed` | 8 / 40 = **20%** |

If the engine processed zero records, neither rate is measurable. The private `hf_pending_total` counts outstanding Hugging Face leads across runs.

[Worker workflow](.github/workflows/autonomous-catalogue.yml) · [Backend file index](docs/backend-files.md) · [Database design](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/docs/postgres-catalogue.md) · [Evaluation guide](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/docs/ai-accuracy-evaluation.md)

## Repository and branch layout

This repository maintains separate branches for documentation/automation, Android and backend development. Select the correct branch before opening a project.

| Branch or ref | Purpose |
|---|---|
| [main](https://github.com/naveenmohanka/JanSahayak/tree/main) | Project README, documentation and central GitHub Actions workflows. |
| [release/v1.0.0](https://github.com/naveenmohanka/JanSahayak/tree/release/v1.0.0) | Android source used for the 1.0.0 APK. |
| [v1.0.0](https://github.com/naveenmohanka/JanSahayak/tree/v1.0.0) | Immutable release source snapshot for version 1.0.0. |
| [feature/android-civic-ui-refresh](https://github.com/naveenmohanka/JanSahayak/tree/feature/android-civic-ui-refresh) | Civic interface, official links and regional discovery. |
| [feature/android-mitra-motion](https://github.com/naveenmohanka/JanSahayak/tree/feature/android-mitra-motion) | Animated assistant button and forward/back transitions. |
| [feature/android-about-developer-credits](https://github.com/naveenmohanka/JanSahayak/tree/feature/android-about-developer-credits) | About screen and social links. |
| [feature/mitra-ui-polish](https://github.com/naveenmohanka/JanSahayak/tree/feature/mitra-ui-polish) | Mitra Live, life events, offline mode and chat controls. |
| [jan-sahayak-backend](https://github.com/naveenmohanka/JanSahayak/tree/jan-sahayak-backend) | FastAPI backend, catalogue services, scripts and Python tests. |

The `main` file view contains the project documentation and workflows. The Android Studio project lives in the Android branch or release tag. The backend source lives in its own branch. See the [release runbook](docs/ci-cd.md) and [team credits](docs/contributors.md).

## Project structure

### Android Studio project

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

Inside `features/`, `home/` owns the home screen and search, `schemes/` the catalogue and details, `eligibility/` the assessment form, `mitra/` chat, voice and family workspace, `documents/` document review, and `profile/`, `household/` and `saved/` personal data screens. `onboarding/` contains language and guest onboarding screens.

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

## Android file index

This map covers Git-tracked files from four Android development branches and the 1.0.0 release branch. It combines file paths for reference. Each branch is its own checkout. Local edits, Android Studio settings outside Git, generated builds and the unpublished `preview/android-ui` checkout are outside this map.

<!-- android-map:start -->

**247 distinct paths** in 31 groups. Includes 193 Kotlin files across the indexed Android branches.

| Key | Branch history | Indexed revision | Files |
|---|---|---|---:|
| Civic | [`feature/android-civic-ui-refresh`](https://github.com/naveenmohanka/JanSahayak/commits/feature/android-civic-ui-refresh) | [75662e6d](https://github.com/naveenmohanka/JanSahayak/tree/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68) | 228 |
| Mitra | [`feature/mitra-ui-polish`](https://github.com/naveenmohanka/JanSahayak/commits/feature/mitra-ui-polish) | [5599d6e2](https://github.com/naveenmohanka/JanSahayak/tree/5599d6e21e6d50e8b32534a828043cf8572fef71) | 231 |
| Motion | [`feature/android-mitra-motion`](https://github.com/naveenmohanka/JanSahayak/commits/feature/android-mitra-motion) | [d5b8e2a6](https://github.com/naveenmohanka/JanSahayak/tree/d5b8e2a62b3c2796744d4a7304a69e5b97217f05) | 232 |
| Release | [`release/v1.0.0`](https://github.com/naveenmohanka/JanSahayak/commits/release/v1.0.0) | [6d2617d5](https://github.com/naveenmohanka/JanSahayak/tree/6d2617d565eb26b7dc53ecc261f79e6bda6aeade) | 228 |
| About | [`feature/android-about-developer-credits`](https://github.com/naveenmohanka/JanSahayak/commits/feature/android-about-developer-credits) | [99a2a17d](https://github.com/naveenmohanka/JanSahayak/tree/99a2a17d944c1cfbfb3f3cf130b3132311660e0c) | 232 |

Expand a group to browse the files. **All** means the same file content across every snapshot. Separate links open different versions. A missing branch label means the path is absent there. Paths under the app package start at `app/src/main/java/com/kiit/jansahayak/`. Other paths start at the project root.

<details>
<summary><strong>Android device tests</strong> · 23 files</summary>

| File | Source |
|---|---|
| `app/src/androidTest/java/com/kiit/jansahayak/AboutScreenUiTest.kt` | [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/androidTest/java/com/kiit/jansahayak/AboutScreenUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CatalogueHeaderUiTest.kt` | [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/androidTest/java/com/kiit/jansahayak/CatalogueHeaderUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CivicAuditUiTest.kt` | [Civic / Mitra / Motion / Release](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/CivicAuditUiTest.kt) · [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/androidTest/java/com/kiit/jansahayak/CivicAuditUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CivicDirectoryUiTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/CivicDirectoryUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CivicHomeUiTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/CivicHomeUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CivicMitraUiTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/CivicMitraUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CivicOnboardingUiTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/CivicOnboardingUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CivicRecommendationsUiTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/CivicRecommendationsUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/CivicSchemesUiTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/CivicSchemesUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/EligibilityResultsUiTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/EligibilityResultsUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/ExampleInstrumentedTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/ExampleInstrumentedTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/FarmerProfilePersistenceTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/FarmerProfilePersistenceTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/GuestOnboardingPersistenceTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/GuestOnboardingPersistenceTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/HomeNavigationTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/HomeNavigationTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/MitraMotionTest.kt` | [Motion](https://github.com/naveenmohanka/JanSahayak/blob/d5b8e2a62b3c2796744d4a7304a69e5b97217f05/app/src/androidTest/java/com/kiit/jansahayak/MitraMotionTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/MitraPolishUiTest.kt` | [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/androidTest/java/com/kiit/jansahayak/MitraPolishUiTest.kt) · [Release](https://github.com/naveenmohanka/JanSahayak/blob/6d2617d565eb26b7dc53ecc261f79e6bda6aeade/app/src/androidTest/java/com/kiit/jansahayak/MitraPolishUiTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/PhysicalDeviceApiConnectivityTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/PhysicalDeviceApiConnectivityTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/PrivacySettingsIntentTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/PrivacySettingsIntentTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/PublicCatalogueConnectivityTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/PublicCatalogueConnectivityTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/Stage2LiveConnectivityTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/Stage2LiveConnectivityTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/core/navigation/ScreenMotionTest.kt` | [Motion](https://github.com/naveenmohanka/JanSahayak/blob/d5b8e2a62b3c2796744d4a7304a69e5b97217f05/app/src/androidTest/java/com/kiit/jansahayak/core/navigation/ScreenMotionTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/data/local/HouseholdPersistenceTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/data/local/HouseholdPersistenceTest.kt) |
| `app/src/androidTest/java/com/kiit/jansahayak/data/local/JanSahayakMigrationTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/androidTest/java/com/kiit/jansahayak/data/local/JanSahayakMigrationTest.kt) |

</details>

<details>
<summary><strong>App entry points</strong> · 2 files</summary>

| File | Source |
|---|---|
| `JanSahayakApplication.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/JanSahayakApplication.kt) |
| `MainActivity.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/MainActivity.kt) |

</details>

<details>
<summary><strong>Build, wrapper and project files</strong> · 12 files</summary>

| File | Source |
|---|---|
| `.gitignore` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/.gitignore) |
| `app/.gitignore` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/.gitignore) |
| `app/build.gradle.kts` | [Civic / Mitra / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/build.gradle.kts) · [Release](https://github.com/naveenmohanka/JanSahayak/blob/6d2617d565eb26b7dc53ecc261f79e6bda6aeade/app/build.gradle.kts) |
| `build.gradle.kts` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/build.gradle.kts) |
| `gradle.properties` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/gradle.properties) |
| `gradle/gradle-daemon-jvm.properties` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/gradle/gradle-daemon-jvm.properties) |
| `gradle/libs.versions.toml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/gradle/libs.versions.toml) |
| `gradle/wrapper/gradle-wrapper.jar` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/gradle/wrapper/gradle-wrapper.jar) |
| `gradle/wrapper/gradle-wrapper.properties` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/gradle/wrapper/gradle-wrapper.properties) |
| `gradlew` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/gradlew) |
| `gradlew.bat` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/gradlew.bat) |
| `settings.gradle.kts` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/settings.gradle.kts) |

</details>

<details>
<summary><strong>Checks</strong> · 1 file</summary>

| File | Source |
|---|---|
| `ci/check_android_file_size.py` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/ci/check_android_file_size.py) |

</details>

<details>
<summary><strong>Documentation</strong> · 1 file</summary>

| File | Source |
|---|---|
| `docs/stage2-integration.md` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/docs/stage2-integration.md) |

</details>

<details>
<summary><strong>GitHub Actions</strong> · 6 files</summary>

| File | Source |
|---|---|
| `.github/workflows/android-integration.yml` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/.github/workflows/android-integration.yml) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/.github/workflows/android-integration.yml) |
| `.github/workflows/android-preview-release.yml` | [Release](https://github.com/naveenmohanka/JanSahayak/blob/6d2617d565eb26b7dc53ecc261f79e6bda6aeade/.github/workflows/android-preview-release.yml) |
| `.github/workflows/android-runtime-tests.yml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/.github/workflows/android-runtime-tests.yml) |
| `.github/workflows/android-source-size.yml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/.github/workflows/android-source-size.yml) |
| `.github/workflows/android-v1-release.yml` | [Release](https://github.com/naveenmohanka/JanSahayak/blob/6d2617d565eb26b7dc53ecc261f79e6bda6aeade/.github/workflows/android-v1-release.yml) |
| `.github/workflows/official-scheme-links.yml` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/.github/workflows/official-scheme-links.yml) |

</details>

<details>
<summary><strong>JVM tests and fixtures</strong> · 20 files</summary>

| File | Source |
|---|---|
| `app/src/test/java/com/kiit/jansahayak/ApplicationLifecycleTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/ApplicationLifecycleTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/DiscoverSchemesDtoTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/DiscoverSchemesDtoTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/DiscoveryRepositoryTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/DiscoveryRepositoryTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/DocumentMatchTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/DocumentMatchTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/DtoTestFixtures.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/DtoTestFixtures.kt) |
| `app/src/test/java/com/kiit/jansahayak/EligibilityLanguageTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/EligibilityLanguageTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/ExampleUnitTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/ExampleUnitTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/FamilyMemberDraftTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/FamilyMemberDraftTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/MitraAssistantDraftTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/MitraAssistantDraftTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/MitraFeaturesTest.kt` | [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/test/java/com/kiit/jansahayak/MitraFeaturesTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/MitraGuideTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/MitraGuideTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/MitraHandsFreePolicyTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/MitraHandsFreePolicyTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/MitraVoiceDraftTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/MitraVoiceDraftTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/OfficialSchemeUrlsTest.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/OfficialSchemeUrlsTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/PublicCatalogueTest.kt` | [Civic / Motion / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/PublicCatalogueTest.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/test/java/com/kiit/jansahayak/PublicCatalogueTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/Stage2ContractTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/Stage2ContractTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/WorkspaceModelsTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/WorkspaceModelsTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/features/schemes/NormalizedEligibilityFormTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/features/schemes/NormalizedEligibilityFormTest.kt) |
| `app/src/test/java/com/kiit/jansahayak/features/schemes/ProfileRecommendationsTest.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/java/com/kiit/jansahayak/features/schemes/ProfileRecommendationsTest.kt) |
| `app/src/test/resources/stage2_discovery_fixture.json` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/test/resources/stage2_discovery_fixture.json) |

</details>

<details>
<summary><strong>Manifests and keep rules</strong> · 3 files</summary>

| File | Source |
|---|---|
| `app/src/debug/AndroidManifest.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/debug/AndroidManifest.xml) |
| `app/src/main/AndroidManifest.xml` | [Civic / Motion / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/AndroidManifest.xml) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/AndroidManifest.xml) |
| `app/src/main/keepRules/rules.keep` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/keepRules/rules.keep) |

</details>

<details>
<summary><strong>Resources</strong> · 28 files</summary>

| File | Source |
|---|---|
| `app/src/main/res/drawable-nodpi/home_village_hero.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/drawable-nodpi/home_village_hero.webp) |
| `app/src/main/res/drawable-nodpi/jansahayak_compact_logo.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/drawable-nodpi/jansahayak_compact_logo.webp) |
| `app/src/main/res/drawable-nodpi/jansahayak_launcher_foreground.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/drawable-nodpi/jansahayak_launcher_foreground.webp) |
| `app/src/main/res/drawable-nodpi/jansahayak_splash_logo.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/drawable-nodpi/jansahayak_splash_logo.webp) |
| `app/src/main/res/drawable/ic_launcher_background.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/drawable/ic_launcher_background.xml) |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/drawable/ic_launcher_foreground.xml) |
| `app/src/main/res/drawable/ic_social_github.xml` | [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/main/res/drawable/ic_social_github.xml) |
| `app/src/main/res/drawable/ic_social_linkedin.xml` | [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/main/res/drawable/ic_social_linkedin.xml) |
| `app/src/main/res/drawable/jansahayak_brand_mark.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/drawable/jansahayak_brand_mark.xml) |
| `app/src/main/res/mipmap-anydpi-v26/jansahayak_launcher.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-anydpi-v26/jansahayak_launcher.xml) |
| `app/src/main/res/mipmap-anydpi/ic_launcher.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-anydpi/ic_launcher.xml) |
| `app/src/main/res/mipmap-anydpi/ic_launcher_round.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-anydpi/ic_launcher_round.xml) |
| `app/src/main/res/mipmap-hdpi/ic_launcher.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-hdpi/ic_launcher.webp) |
| `app/src/main/res/mipmap-hdpi/ic_launcher_round.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-hdpi/ic_launcher_round.webp) |
| `app/src/main/res/mipmap-mdpi/ic_launcher.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-mdpi/ic_launcher.webp) |
| `app/src/main/res/mipmap-mdpi/ic_launcher_round.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-mdpi/ic_launcher_round.webp) |
| `app/src/main/res/mipmap-xhdpi/ic_launcher.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-xhdpi/ic_launcher.webp) |
| `app/src/main/res/mipmap-xhdpi/ic_launcher_round.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-xhdpi/ic_launcher_round.webp) |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-xxhdpi/ic_launcher.webp) |
| `app/src/main/res/mipmap-xxhdpi/ic_launcher_round.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-xxhdpi/ic_launcher_round.webp) |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp) |
| `app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.webp) |
| `app/src/main/res/values/brand_colors.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/values/brand_colors.xml) |
| `app/src/main/res/values/colors.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/values/colors.xml) |
| `app/src/main/res/values/strings.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/values/strings.xml) |
| `app/src/main/res/values/themes.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/values/themes.xml) |
| `app/src/main/res/xml/backup_rules.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/xml/backup_rules.xml) |
| `app/src/main/res/xml/data_extraction_rules.xml` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/res/xml/data_extraction_rules.xml) |

</details>

<details>
<summary><strong>Room schema history</strong> · 2 files</summary>

| File | Source |
|---|---|
| `app/schemas/com.kiit.jansahayak.data.local.JanSahayakDatabase/1.json` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/schemas/com.kiit.jansahayak.data.local.JanSahayakDatabase/1.json) |
| `app/schemas/com.kiit.jansahayak.data.local.JanSahayakDatabase/2.json` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/schemas/com.kiit.jansahayak.data.local.JanSahayakDatabase/2.json) |

</details>

<details>
<summary><strong>core / di</strong> · 1 file</summary>

| File | Source |
|---|---|
| `core/di/AppContainer.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/core/di/AppContainer.kt) |

</details>

<details>
<summary><strong>core / navigation</strong> · 4 files</summary>

| File | Source |
|---|---|
| `core/navigation/AppNavigation.kt` | [Civic](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/core/navigation/AppNavigation.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/core/navigation/AppNavigation.kt) · [Motion](https://github.com/naveenmohanka/JanSahayak/blob/d5b8e2a62b3c2796744d4a7304a69e5b97217f05/app/src/main/java/com/kiit/jansahayak/core/navigation/AppNavigation.kt) · [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/main/java/com/kiit/jansahayak/core/navigation/AppNavigation.kt) |
| `core/navigation/EligibilitySchemeRoutes.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/core/navigation/EligibilitySchemeRoutes.kt) |
| `core/navigation/Routes.kt` | [Civic / Mitra / Motion / Release](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/core/navigation/Routes.kt) · [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/main/java/com/kiit/jansahayak/core/navigation/Routes.kt) |
| `core/navigation/ScreenMotion.kt` | [Motion](https://github.com/naveenmohanka/JanSahayak/blob/d5b8e2a62b3c2796744d4a7304a69e5b97217f05/app/src/main/java/com/kiit/jansahayak/core/navigation/ScreenMotion.kt) |

</details>

<details>
<summary><strong>data</strong> · 1 file</summary>

| File | Source |
|---|---|
| `data/ProfileUiState.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/ProfileUiState.kt) |

</details>

<details>
<summary><strong>data / local</strong> · 6 files</summary>

| File | Source |
|---|---|
| `data/local/JanSahayakDatabase.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/local/JanSahayakDatabase.kt) |
| `data/local/dao/HouseholdDao.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/local/dao/HouseholdDao.kt) |
| `data/local/dao/SavedSchemesDao.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/local/dao/SavedSchemesDao.kt) |
| `data/local/entity/FamilyMemberEntity.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/local/entity/FamilyMemberEntity.kt) |
| `data/local/entity/HouseholdEntity.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/local/entity/HouseholdEntity.kt) |
| `data/local/entity/SavedSchemeEntity.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/local/entity/SavedSchemeEntity.kt) |

</details>

<details>
<summary><strong>data / mapper</strong> · 2 files</summary>

| File | Source |
|---|---|
| `data/mapper/SchemeRecommendationMapper.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/mapper/SchemeRecommendationMapper.kt) |
| `data/mapper/Stage2SchemeMapper.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/mapper/Stage2SchemeMapper.kt) |

</details>

<details>
<summary><strong>data / model</strong> · 6 files</summary>

| File | Source |
|---|---|
| `data/model/ApplicationLifecycle.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/model/ApplicationLifecycle.kt) |
| `data/model/FamilyMember.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/model/FamilyMember.kt) |
| `data/model/Household.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/model/Household.kt) |
| `data/model/OfficialSchemeUrls.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/model/OfficialSchemeUrls.kt) |
| `data/model/Scheme.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/model/Scheme.kt) |
| `data/model/SchemeAssessmentDetails.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/model/SchemeAssessmentDetails.kt) |

</details>

<details>
<summary><strong>data / remote</strong> · 17 files</summary>

| File | Source |
|---|---|
| `data/remote/api/JanSahayakApi.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/api/JanSahayakApi.kt) |
| `data/remote/api/MitraAssistantApi.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/api/MitraAssistantApi.kt) |
| `data/remote/api/NormalizedCatalogueApi.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/api/NormalizedCatalogueApi.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/data/remote/api/NormalizedCatalogueApi.kt) |
| `data/remote/api/SchemeCatalogueApi.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/api/SchemeCatalogueApi.kt) |
| `data/remote/dto/ApplicationLifecycleDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/ApplicationLifecycleDto.kt) |
| `data/remote/dto/BackendHealthDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/BackendHealthDto.kt) |
| `data/remote/dto/BiharDiscoveryDto.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/BiharDiscoveryDto.kt) |
| `data/remote/dto/DiscoverSchemesRequestDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/DiscoverSchemesRequestDto.kt) |
| `data/remote/dto/DiscoverSchemesResponseDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/DiscoverSchemesResponseDto.kt) |
| `data/remote/dto/FarmerProfileDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/FarmerProfileDto.kt) |
| `data/remote/dto/MitraChatRequestDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/MitraChatRequestDto.kt) |
| `data/remote/dto/MitraChatResponseDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/MitraChatResponseDto.kt) |
| `data/remote/dto/NormalizedCatalogueDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/NormalizedCatalogueDto.kt) |
| `data/remote/dto/ProfileRecommendationDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/ProfileRecommendationDto.kt) |
| `data/remote/dto/SchemeCatalogueDto.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/SchemeCatalogueDto.kt) |
| `data/remote/dto/Stage2SchemeDtos.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/dto/Stage2SchemeDtos.kt) |
| `data/remote/network/RetrofitClient.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/remote/network/RetrofitClient.kt) |

</details>

<details>
<summary><strong>data / repository</strong> · 9 files</summary>

| File | Source |
|---|---|
| `data/repository/HouseholdRepository.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/HouseholdRepository.kt) |
| `data/repository/MitraRepository.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/MitraRepository.kt) |
| `data/repository/NormalizedCatalogueRepository.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/NormalizedCatalogueRepository.kt) |
| `data/repository/ProfilePreferencesRepository.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/ProfilePreferencesRepository.kt) |
| `data/repository/RemoteCatalogueRepository.kt` | [Civic / Motion / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteCatalogueRepository.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteCatalogueRepository.kt) |
| `data/repository/RemoteSchemeDiscoveryRepository.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteSchemeDiscoveryRepository.kt) |
| `data/repository/SavedSchemesRepository.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/SavedSchemesRepository.kt) |
| `data/repository/SchemeDiscoveryRepository.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/SchemeDiscoveryRepository.kt) |
| `data/repository/SchemeRepository.kt` | [Civic / Motion / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/data/repository/SchemeRepository.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/data/repository/SchemeRepository.kt) |

</details>

<details>
<summary><strong>features / dashboard</strong> · 4 files</summary>

| File | Source |
|---|---|
| `features/dashboard/DashboardScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/dashboard/DashboardScreen.kt) |
| `features/dashboard/components/HouseholdCard.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/dashboard/components/HouseholdCard.kt) |
| `features/dashboard/components/StatCard.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/dashboard/components/StatCard.kt) |
| `features/dashboard/viewmodel/DashboardViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/dashboard/viewmodel/DashboardViewModel.kt) |

</details>

<details>
<summary><strong>features / documents</strong> · 4 files</summary>

| File | Source |
|---|---|
| `features/documents/DocumentAssistant.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/documents/DocumentAssistant.kt) |
| `features/documents/DocumentMatch.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/documents/DocumentMatch.kt) |
| `features/documents/DocumentReview.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/documents/DocumentReview.kt) |
| `features/documents/LocalDocumentReader.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/documents/LocalDocumentReader.kt) |

</details>

<details>
<summary><strong>features / eligibility</strong> · 12 files</summary>

| File | Source |
|---|---|
| `features/eligibility/EligibilityInputLabels.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityInputLabels.kt) |
| `features/eligibility/EligibilityResultUiState.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityResultUiState.kt) |
| `features/eligibility/EligibilityResultsScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityResultsScreen.kt) |
| `features/eligibility/EligibilityResultsViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityResultsViewModel.kt) |
| `features/eligibility/EligibilityScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityScreen.kt) |
| `features/eligibility/EligibilityUiState.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityUiState.kt) |
| `features/eligibility/EligibilityValidation.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityValidation.kt) |
| `features/eligibility/EligibilityViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityViewModel.kt) |
| `features/eligibility/components/DiscoveredSchemeCard.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/components/DiscoveredSchemeCard.kt) |
| `features/eligibility/components/EligibilityFormSections.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/components/EligibilityFormSections.kt) |
| `features/eligibility/components/FarmerProfileEditor.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/components/FarmerProfileEditor.kt) |
| `features/eligibility/components/SchemeAssessmentSection.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/eligibility/components/SchemeAssessmentSection.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/eligibility/components/SchemeAssessmentSection.kt) |

</details>

<details>
<summary><strong>features / home</strong> · 8 files</summary>

| File | Source |
|---|---|
| `features/home/HomeScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/HomeScreen.kt) |
| `features/home/HomeUiState.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/HomeUiState.kt) |
| `features/home/HomeViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/HomeViewModel.kt) |
| `features/home/components/EligibilitySection.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/components/EligibilitySection.kt) |
| `features/home/components/HomeBottomNavigation.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/components/HomeBottomNavigation.kt) |
| `features/home/components/HomeHeader.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/components/HomeHeader.kt) |
| `features/home/components/SearchSection.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/components/SearchSection.kt) |
| `features/home/components/TrendingSection.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/home/components/TrendingSection.kt) |

</details>

<details>
<summary><strong>features / household</strong> · 3 files</summary>

| File | Source |
|---|---|
| `features/household/HouseholdDialogComponents.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/household/HouseholdDialogComponents.kt) |
| `features/household/HouseholdProfileScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/household/HouseholdProfileScreen.kt) |
| `features/household/HouseholdViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/household/HouseholdViewModel.kt) |

</details>

<details>
<summary><strong>features / mitra</strong> · 31 files</summary>

| File | Source |
|---|---|
| `features/mitra/LifeEvents.kt` | [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/LifeEvents.kt) |
| `features/mitra/MitraAssistantChrome.kt` | [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantChrome.kt) · [Release](https://github.com/naveenmohanka/JanSahayak/blob/6d2617d565eb26b7dc53ecc261f79e6bda6aeade/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantChrome.kt) |
| `features/mitra/MitraAssistantComposer.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantComposer.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantComposer.kt) |
| `features/mitra/MitraAssistantGuide.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantGuide.kt) |
| `features/mitra/MitraAssistantGuideCards.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantGuideCards.kt) |
| `features/mitra/MitraAssistantModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantModel.kt) |
| `features/mitra/MitraAssistantReview.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantReview.kt) |
| `features/mitra/MitraAssistantScreen.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantScreen.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantScreen.kt) · [Release](https://github.com/naveenmohanka/JanSahayak/blob/6d2617d565eb26b7dc53ecc261f79e6bda6aeade/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantScreen.kt) |
| `features/mitra/MitraAssistantViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantViewModel.kt) |
| `features/mitra/MitraAssistantVoice.kt` | [Civic / Motion / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantVoice.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantVoice.kt) |
| `features/mitra/MitraChatArea.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraChatArea.kt) |
| `features/mitra/MitraContent.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraContent.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraContent.kt) |
| `features/mitra/MitraHeader.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraHeader.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraHeader.kt) · [Release](https://github.com/naveenmohanka/JanSahayak/blob/6d2617d565eb26b7dc53ecc261f79e6bda6aeade/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraHeader.kt) |
| `features/mitra/MitraInput.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraInput.kt) |
| `features/mitra/MitraLive.kt` | [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraLive.kt) |
| `features/mitra/MitraLocalGuide.kt` | [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraLocalGuide.kt) |
| `features/mitra/MitraRequestMapper.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraRequestMapper.kt) |
| `features/mitra/MitraSchemeSelector.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraSchemeSelector.kt) |
| `features/mitra/MitraScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraScreen.kt) |
| `features/mitra/MitraSpeech.kt` | [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraSpeech.kt) |
| `features/mitra/MitraUiState.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraUiState.kt) |
| `features/mitra/MitraViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraViewModel.kt) |
| `features/mitra/MitraVoiceAndSuggestions.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraVoiceAndSuggestions.kt) |
| `features/mitra/MitraVoiceController.kt` | [Civic / Motion / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraVoiceController.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraVoiceController.kt) |
| `features/mitra/components/MitraSymbol.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/components/MitraSymbol.kt) |
| `features/mitra/workspace/MitraWorkspace.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/MitraWorkspace.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/MitraWorkspace.kt) |
| `features/mitra/workspace/WorkspaceCards.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceCards.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceCards.kt) |
| `features/mitra/workspace/WorkspaceChrome.kt` | [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceChrome.kt) |
| `features/mitra/workspace/WorkspaceModels.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceModels.kt) |
| `features/mitra/workspace/WorkspaceStore.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceStore.kt) |
| `features/mitra/workspace/WorkspaceVoice.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceVoice.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceVoice.kt) |

</details>

<details>
<summary><strong>features / onboarding</strong> · 4 files</summary>

| File | Source |
|---|---|
| `features/onboarding/GuestOnboardingScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/onboarding/GuestOnboardingScreen.kt) |
| `features/onboarding/LanguageSelectionScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/onboarding/LanguageSelectionScreen.kt) |
| `features/onboarding/OnboardingComponents.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/onboarding/OnboardingComponents.kt) |
| `features/onboarding/UserInformationScreen.k.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/onboarding/UserInformationScreen.k.kt) |

</details>

<details>
<summary><strong>features / profile</strong> · 5 files</summary>

| File | Source |
|---|---|
| `features/profile/AboutScreen.kt` | [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/main/java/com/kiit/jansahayak/features/profile/AboutScreen.kt) |
| `features/profile/ProfileComponents.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/profile/ProfileComponents.kt) |
| `features/profile/ProfileDialogs.kt` | [Civic / Mitra / Motion / Release](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/profile/ProfileDialogs.kt) · [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/main/java/com/kiit/jansahayak/features/profile/ProfileDialogs.kt) |
| `features/profile/ProfileScreen.kt` | [Civic / Mitra / Motion / Release](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/profile/ProfileScreen.kt) · [About](https://github.com/naveenmohanka/JanSahayak/blob/99a2a17d944c1cfbfb3f3cf130b3132311660e0c/app/src/main/java/com/kiit/jansahayak/features/profile/ProfileScreen.kt) |
| `features/profile/ProfileViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/profile/ProfileViewModel.kt) |

</details>

<details>
<summary><strong>features / saved</strong> · 2 files</summary>

| File | Source |
|---|---|
| `features/saved/SavedSchemesScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/saved/SavedSchemesScreen.kt) |
| `features/saved/SavedViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/saved/SavedViewModel.kt) |

</details>

<details>
<summary><strong>features / schemes</strong> · 23 files</summary>

| File | Source |
|---|---|
| `features/schemes/ApplicationLifecycleBadge.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/ApplicationLifecycleBadge.kt) |
| `features/schemes/BiharDiscoveryScreen.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/BiharDiscoveryScreen.kt) |
| `features/schemes/CivicDisplayLabels.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/CivicDisplayLabels.kt) |
| `features/schemes/DailyDirectory.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/DailyDirectory.kt) |
| `features/schemes/DailyDirectoryContent.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/DailyDirectoryContent.kt) |
| `features/schemes/DailyDirectoryData.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/DailyDirectoryData.kt) |
| `features/schemes/NormalizedBrowseComponents.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedBrowseComponents.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedBrowseComponents.kt) |
| `features/schemes/NormalizedCatalogueScreen.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedCatalogueScreen.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedCatalogueScreen.kt) |
| `features/schemes/NormalizedEligibilityForm.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedEligibilityForm.kt) |
| `features/schemes/NormalizedSchemeDetail.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedSchemeDetail.kt) · [Mitra / Release](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedSchemeDetail.kt) |
| `features/schemes/OfficialPortalContent.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/OfficialPortalContent.kt) |
| `features/schemes/OfficialSchemeInformationLink.kt` | [Civic / Motion / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/OfficialSchemeInformationLink.kt) |
| `features/schemes/OfficialSchemePortalScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/OfficialSchemePortalScreen.kt) |
| `features/schemes/ProfileRecommendationForm.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/ProfileRecommendationForm.kt) |
| `features/schemes/ProfileRecommendationResults.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/ProfileRecommendationResults.kt) |
| `features/schemes/ProfileRecommendationsScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/ProfileRecommendationsScreen.kt) |
| `features/schemes/SchemeBrowseComponents.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/SchemeBrowseComponents.kt) |
| `features/schemes/SchemeDetailComponents.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/SchemeDetailComponents.kt) |
| `features/schemes/SchemeDetailScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/SchemeDetailScreen.kt) |
| `features/schemes/SchemeDetailViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/SchemeDetailViewModel.kt) |
| `features/schemes/SchemeResultItems.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/SchemeResultItems.kt) |
| `features/schemes/SchemesScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/SchemesScreen.kt) |
| `features/schemes/SchemesViewModel.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/schemes/SchemesViewModel.kt) |

</details>

<details>
<summary><strong>features / splash</strong> · 1 file</summary>

| File | Source |
|---|---|
| `features/splash/SplashScreen.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/features/splash/SplashScreen.kt) |

</details>

<details>
<summary><strong>ui / components</strong> · 3 files</summary>

| File | Source |
|---|---|
| `ui/components/CivicIcon.kt` | [Civic / Motion / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/ui/components/CivicIcon.kt) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/5599d6e21e6d50e8b32534a828043cf8572fef71/app/src/main/java/com/kiit/jansahayak/ui/components/CivicIcon.kt) |
| `ui/components/GlobalMitraButton.kt` | [Civic / Mitra / Release / About](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/ui/components/GlobalMitraButton.kt) · [Motion](https://github.com/naveenmohanka/JanSahayak/blob/d5b8e2a62b3c2796744d4a7304a69e5b97217f05/app/src/main/java/com/kiit/jansahayak/ui/components/GlobalMitraButton.kt) |
| `ui/components/MitraOrbit.kt` | [Motion](https://github.com/naveenmohanka/JanSahayak/blob/d5b8e2a62b3c2796744d4a7304a69e5b97217f05/app/src/main/java/com/kiit/jansahayak/ui/components/MitraOrbit.kt) |

</details>

<details>
<summary><strong>ui / theme</strong> · 3 files</summary>

| File | Source |
|---|---|
| `ui/theme/Color.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/ui/theme/Color.kt) |
| `ui/theme/Theme.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/ui/theme/Theme.kt) |
| `ui/theme/Type.kt` | [All](https://github.com/naveenmohanka/JanSahayak/blob/75662e6d1003bdfd792a7d7c403ab39a7a1f7c68/app/src/main/java/com/kiit/jansahayak/ui/theme/Type.kt) |

</details>

<!-- android-map:end -->

## Android Studio setup

### Requirements

- Android Studio with Kotlin/Gradle support and a compatible JDK. CI uses Java 25.
- Android SDK platform 37 and platform tools. The app's minimum Android API is 26.
- An Android device or emulator and internet access for Gradle dependencies and the hosted API.

### Open the Mitra preview

Use a separate folder to keep your current Android Studio checkout intact. This branch contains the Mitra preview. The motion and About changes have their own branches.

```powershell
git clone --branch feature/mitra-ui-polish --single-branch https://github.com/naveenmohanka/JanSahayak.git JanSahayak-Mitra
cd JanSahayak-Mitra
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Open the folder containing `settings.gradle.kts`, sync Gradle and choose **Run app**. To test offline reading, refresh the catalogue while connected, close the app, switch on airplane mode and reopen **Ask Mitra → Offline mode**. Check that the saved time, search and expandable details remain available.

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
| `SCHEME_AGENT_MODEL` | Model override for the single-provider scheme agent. |
| `SCHEME_AGENT_V3_ENABLED` | Opt into the multi-provider catalogue router. |
| `SCHEME_AGENT_FREE_PROVIDERS`, `SCHEME_AGENT_TESTED_ROUTES` | Restrict the router to explicitly selected providers and evaluated routes. |
| `SCHEME_GEMINI_API_KEY`, `GROQ_API_KEY` | Optional catalogue provider credentials, held server-side. |
| `TAVILY_API_KEY` | Optional search credential for the source discovery workflow. |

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
| GET | `/v2/schemes/bihar-discovery` | Bihar discovery directory |
| GET | `/v2/schemes/recommendation-fields` | Available recommendation fields |
| GET | `/v2/schemes/{canonical_id}` | Scheme details |
| POST | `/v2/schemes/{canonical_id}/eligibility` | Evaluate available eligibility evidence |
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

## Keeping this guide current

When a feature changes, update [What's new](#whats-new) with the user action, branch and implementation link. Keep the engine diagrams and schedule aligned with the backend revision pinned in the workflow. Document tested behavior separately from release availability.

The [source index workflow](.github/workflows/docs-index.yml) checks daily and can also run on demand. When a branch changes, download the **source-index-preview** artifact from the [workflow runs](https://github.com/naveenmohanka/JanSahayak/actions/workflows/docs-index.yml) to review the refreshed maps. The workflow has read-only repository access. A documentation PR publishes the changes.

On `main`, run `python ci/update_docs.py` with Python 3.12 and internet access. Review the diff and include both indexes in the documentation PR. Use `python ci/update_docs.py --check` to detect drift. The generator reads GitHub metadata for six branches and changes only the marked Android section and [backend file index](docs/backend-files.md). Add new Android branches to `ANDROID` in [the generator](ci/update_docs.py).

[Android changes](https://github.com/naveenmohanka/JanSahayak/commits/feature/mitra-ui-polish) · [Backend changes](https://github.com/naveenmohanka/JanSahayak/commits/jan-sahayak-backend) · [Project changes](https://github.com/naveenmohanka/JanSahayak/commits/main)

## Team

| Contributor | Contributions |
|---|---|
| [Naveen Mohanka](https://github.com/naveenmohanka) | Project integration, Android and backend development |
| [Mahi Jaiswal](https://github.com/MAHI-JAIS16) | FastAPI backend, scheme data and eligibility tests |
| [Muskan Ohdar](https://github.com/muskanohdar) | Android onboarding, UI, profile and local persistence |

See [original contribution links](docs/contributors.md) and the [GitHub contributors graph](https://github.com/naveenmohanka/JanSahayak/graphs/contributors).

---

<div align="center">

Built as a student project to make scheme information easier to explore.

[Download the app](https://github.com/naveenmohanka/JanSahayak/releases/latest) · [Report an issue](https://github.com/naveenmohanka/JanSahayak/issues)

</div>
