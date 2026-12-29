<div align="center">

# JanSahayak

**Government scheme discovery for India, with an evidence trail from official source to Android screen.**

[![Release](https://img.shields.io/badge/Android-v1.0.0-08634F?style=flat-square&logo=android&logoColor=white)](https://github.com/naveenmohanka/JanSahayak/releases/tag/v1.0.0)
[![Backend](https://img.shields.io/badge/Backend-regression%20tests-24529A?style=flat-square&logo=githubactions&logoColor=white)](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512671151)
[![Catalogue](https://img.shields.io/badge/Engine-run%20history-16424B?style=flat-square&logo=githubactions&logoColor=white)](https://github.com/naveenmohanka/JanSahayak/actions/workflows/autonomous-catalogue.yml)
[![API](https://img.shields.io/badge/FastAPI-OpenAPI-08634F?style=flat-square&logo=fastapi&logoColor=white)](https://jansahayak-backend-bxv9.onrender.com/docs)

[At a glance](#at-a-glance) · [Current status](#current-status) · [System map](#architecture) · [Scheme engine](#scheme-engine) · [Decision trace](#decision-trace) · [Benchmarks](#evaluation) · [App demo](#features) · [Build](#android-studio-setup) · [Files](#android-file-index)

</div>

A government directory might name a scholarship without saying who qualifies, whether applications are open or where to apply. JanSahayak checks those claims against official evidence in the background. People can search by need and location, review eligibility conditions and ask **Mitra** for help in English or Hindi.

> **Example need:** *"Main Bihar ka student hoon, college fees ke liye financial help chahiye."*

## At a glance

```mermaid
flowchart TD
    A["Scheme leads<br/>Import names and source hints"] --> B{"Permitted official source?<br/>Check access and scope"}
    B -->|Yes| C["AI extracts claims<br/>Capture facts with exact quotes"]
    B -->|No| H["Hold or retry<br/>Keep unsupported leads private"]
    C --> D{"Validate evidence<br/>Check identity, scope and fields"}
    D -->|Fail| H
    D -->|Pass| R{"Review verdict<br/>Check claims against source"}
    R -->|No| H
    R -->|Yes| U{"Possible duplicate?<br/>Compare names and scope"}
    U -->|Yes| H
    U -->|No| DB[("Verified catalogue<br/>Store facts and citations")]
    DB --> API["FastAPI<br/>Serve reviewed records"]
    API --> APP["Android and Mitra<br/>Show results and sources"]
    classDef src fill:#e7f0ff,stroke:#477bc2,color:#133466
    classDef check fill:#e2f5ed,stroke:#278367,color:#114536
    classDef hold fill:#fff1d9,stroke:#ba812b,color:#603700
    classDef db fill:#103338,stroke:#278367,color:#f5fffc
    class A,C,API,APP src
    class B,D,R,U check
    class H hold
    class DB db
```

**Three independent decisions drive a result.** The catalogue worker verifies what the source says. The eligibility engine evaluates rules against a profile. The lifecycle engine checks dates. A scheme can be **verified**, **open** and still have **unknown personal eligibility**. [See the regression test](#decision-trace).

```mermaid
flowchart LR
    S["Official evidence"] --> V{"Verification<br/>What does the source say?"}
    T["Application dates"] --> L{"Lifecycle<br/>Is it open?"}
    P["User profile"] --> E{"Eligibility<br/>Do the rules match?"}
    V --> O["Result shown to the user<br/>Three separate answers"]
    L --> O
    E --> O
    classDef src fill:#e7f0ff,stroke:#477bc2,color:#133466
    classDef check fill:#e2f5ed,stroke:#278367,color:#114536
    classDef hold fill:#fff1d9,stroke:#ba812b,color:#603700
    classDef db fill:#103338,stroke:#278367,color:#f5fffc
    class S,T,P src
    class V,L,E check
    class O db
```

| Evidence from recorded runs | Result | Scope |
|---|---:|---|
| [National import](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512945376/job/162462997066) | **4,693** | Candidate identities in the input snapshot |
| [Multilingual retrieval](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512671170) | **18 / 18** | At least one relevant result in the top three on a small offline evaluation |
| [Backend regression suite](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512671151) | **575 passed** | 3 skipped, plus 10 passing subtests |

## Current status

At the [29 December 2026 import checkpoint](#import-and-identity):

| Snapshot state | Records | Share |
|---|---:|---:|
| Previously verified | 154 | 3.3% |
| Awaiting verification | 70 | 1.5% |
| Needs a permitted source | 4,469 | 95.2% |

**We would rather show "unknown" than guess.** Source coverage is the largest constraint, and it is the next thing to improve. The results above do not measure the factual accuracy of published schemes.

[Download test APK](https://github.com/naveenmohanka/JanSahayak/releases/download/v1.0.0/JanSahayak-1.0.0.apk) · [Mitra preview source](https://github.com/naveenmohanka/JanSahayak/tree/feature/mitra-ui-polish) · [API health](https://jansahayak-backend-bxv9.onrender.com/health)

> [!NOTE]
> JanSahayak is an independent student project. The responsible department makes the final decision on each application. The published APK and Android preview branches have [different feature sets](#whats-new).

## Architecture

### Two paths through one catalogue

```mermaid
flowchart LR
    A["Android app<br/>Collect needs and show results"] <--> B["FastAPI on Render<br/>Serve catalogue and Mitra requests"]
    B <--> C["Matching and retrieval<br/>Filter by location and rank schemes"]
    C <--> DB[("PostgreSQL catalogue<br/>Store verified facts and sources")]
    W["Scheduled research<br/>Fetch permitted official evidence"] --> V{"Evidence and review<br/>Validate claims before publishing"}
    V -->|Approved| DB
    classDef read fill:#e7f0ff,stroke:#477bc2,color:#133466
    classDef write fill:#e2f5ed,stroke:#278367,color:#114536
    classDef db fill:#103338,stroke:#278367,color:#f5fffc
    class A,B,C read
    class W,V write
    class DB db
```

**Read path.** The app sends a search or personal assessment request to FastAPI over HTTPS. The server filters the existing catalogue and ranks results or evaluates the supplied profile. Offline mode reads a previously validated public copy directly from the phone.

**Write path.** A scheduled GitHub Actions worker collects documents and updates records. It calls a private research API on Render using a short-lived OpenID Connect token. The ingestion role writes the decisions. The phone never receives database passwords or AI provider keys.

| Boundary | Implementation | Responsibility |
|---|---|---|
| Android | [Compose](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/core/navigation/AppNavigation.kt) · [AppContainer](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/core/di/AppContainer.kt) · [Retrofit](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/remote/network/RetrofitClient.kt) | Screen state, requests, response validation and local storage |
| Public API | [FastAPI](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/main.py) · [Catalogue](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/api/catalogue.py) · [Mitra](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/api/mitra.py) | Separate routes for browsing, profile matching and conversation |
| Research API | [Authorization](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_agent_auth.py) · [Agent](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/api/scheme_agent.py) | Checks issuer, audience, repository, branch, workflow and event before model access |
| Data | [Migration](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/db/migrations/001_normalized_catalogue.sql) · [Writer](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/normalize_catalogue.py) · [Reader](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_catalogue.py) | Current records, previous versions, sources, aliases and review history |

## Intelligence and automation

JanSahayak combines source-grounded AI, deterministic checks and profile-based retrieval. The capabilities below describe the documented implementation and its boundaries.

| Capability | Role in JanSahayak | Implementation |
|---|---|---|
| Agentic AI | A bounded worker coordinates source discovery, extraction, validation, review and publication. Failed proposals retain a reason for follow-up. | [Worker](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_agent.py) |
| Multi-Agent Systems | Extraction and review use separate model calls. The router prefers a different model family for review when available; independent autonomous agents are not established. | [Model router](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_model_router.py) |
| RAG-style grounding | The worker retrieves permitted official text and supplies it to the model for evidence-backed extraction and review. This is a source-grounded workflow. | [Source research](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_research.py) |
| Multimodal AI | Mitra supports speech interaction and document text recognition through separate Android components. A unified multimodal model is not established. | [Voice](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraSpeech.kt) · [OCR](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/documents/LocalDocumentReader.kt) |
| Semantic Search | Search ranks candidates using weighted terms and aliases, with optional vector similarity and reranking. | [Search](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/smart_search.py) · [Vectors](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/search_vectors.py) |
| Automated Data Pipelines | Scheduled jobs stage leads, check evidence, publish approved records and retain pending work and versions. | [Catalogue supervisor](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_catalogue.py) |
| Explainable AI | Results expose source evidence and available conditions. Missing facts and unverified dates remain unknown. | [Evidence validation](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_validation.py) |
| Personalized Intelligence | Discovery uses location and need. Structured eligibility rules can assess a supplied profile where available; extracted text may require manual review. | [Recommendations](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_recommendation.py) |

## Scheme engine

The [workflow](.github/workflows/autonomous-catalogue.yml) pins the worker to [backend revision `4fe0a90`](https://github.com/naveenmohanka/JanSahayak/commit/4fe0a90eab92540ba014a169c47ed13cdd698a9c). The stages below follow the nationwide Hugging Face import through the autonomous review path. Curated schemes and reviewed regional records can also enter the public catalogue.

### How a lead earns a place in the catalogue

```mermaid
flowchart TD
    S1["01 · Stage HF snapshot<br/>Check digest and stable IDs<br/>Stage new leads for review"] --> S2["02 · Find permitted source<br/>Match titles in directories<br/>Screen URLs and scope"]
    S2 --> S3["03 · Schedule attempt<br/>Balance new leads and retries<br/>Check daily budget"]
    S3 --> S4["04 · Fetch official evidence<br/>Check access and redirects<br/>Read HTML or PDF text"]
    S4 --> S5["05 · Extract and classify<br/>Capture topic and identity<br/>Collect facts with quotes"]
    S5 --> S6["06 · Validate claims<br/>Match quotes to source text<br/>Check scope and core fields"]
    S6 --> S7{"07 · Review<br/>Request an explicit verdict"}
    S7 -->|Yes| S8{"08 · Check duplicates<br/>Compare names and scope"}
    S8 -->|Clear| S9[("09 · Serve verified records<br/>Store sources and versions<br/>Expose public API results")]
    S7 -->|No| H["Private pending queue<br/>Record why review failed"]
    S8 -->|Possible duplicate| H
    S1 -.-> C1["Repeat import<br/>Skip existing IDs<br/>Keep HF data as hints"]
    S2 -.-> C2["No permitted URL<br/>Keep lead private<br/>Skip AI processing"]
    S3 -.-> C3["Budget exhausted<br/>Defer remaining work<br/>Resume when eligible"]
    S4 -.-> C4["Source blocked<br/>Try another permitted URL<br/>Stay within attempt limit"]
    S5 -.-> C5["Unconfirmed scheme<br/>Hold non-scheme or unknown results"]
    S6 -.-> C6["Missing evidence<br/>Try targeted repair<br/>Check linked official pages"]
    S7 -.-> C7["No approval<br/>Hold rejected claims<br/>Retry temporary failures"]
    S8 -.-> C8["Possible duplicate<br/>Hold the new record<br/>Preserve prior verified facts"]
    S9 -.-> C9["Publication boundary<br/>Check dates and personal eligibility separately"]
    classDef src fill:#e7f0ff,stroke:#477bc2,color:#133466
    classDef check fill:#e2f5ed,stroke:#278367,color:#114536
    classDef hold fill:#fff1d9,stroke:#ba812b,color:#603700
    classDef db fill:#103338,stroke:#278367,color:#f5fffc
    class S1,S2,S3,S4 src
    class S5,S6,S7,S8 check
    class S9 db
    class H,C1,C2,C3,C4,C5,C6,C7,C8,C9 hold
```

**Processing details and exceptions**

| Stage | Processing | Control |
|---|---|---|
| 01 · Stage snapshot | Check CSV digest, slug, name and scope hint. Insert missing canonical IDs as `NEEDS_REVIEW`. | Skip existing IDs. Keep HF claims and URLs as research hints. |
| 02 · Find source | Match titles against directories and PDFs. Screen optional search results by scope and URL. | Without a permitted URL, keep the lead private and spend no AI slot. |
| 03 · Schedule | Mix first passes, retries and verified refreshes. Check provider readiness and remaining budget. | Defer work at the 500-attempt daily ceiling across runs. |
| 04 · Fetch | Check access, robots rules and redirects. Parse HTML or relevant PDF pages. | Try another permitted source within the three-attempt limit. |
| 05 · Extract | Read labelled fields or request structured AI output. Capture kind, topic, identity, scope and quotes. | A non-scheme or unknown kind cannot pass validation. |
| 06 · Validate | Match source text, identity and geography. Require four core fields before review. | Try targeted repair or compatible linked official pages. |
| 07 · Review | Send the document and proposed facts for a separate verdict. Require explicit approval. | Hold rejected claims. Defer or retry temporary provider failures. |
| 08 · Persist | Compare aliases, geographic scope and detail IDs. Retain references and version changes. | Hold possible duplicates. Preserve prior facts if a verified refresh fails. |
| 09 · Serve | Serve public records through FastAPI. Android validates responses and caches public data. | Verification, application dates and personal eligibility remain separate. |


[01 Import](#import-and-identity) · [02–04 Research](#source-discovery-and-fetch) · [05–07 AI and validation](#extraction-and-verification) · [08 Storage](#publication-and-recovery) · [09 Delivery](#retrieval-and-android-delivery)

### Import and identity

The input is [SmartDuke Technologies’ *Indian Government Schemes 2025*](https://huggingface.co/datasets/smartduketech/indian-government-schemes-2025/tree/a1bbf7b20778f4e82ed35e09b187bf4fd86a1a29). The [importer](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/import_hf_bihar.py) records the publisher’s CC BY 4.0 declaration, revision, file digest and attribution. It checks `Schemes.csv` against a pinned SHA-256 digest before processing rows.

| Input | Transformation | Stored result |
|---|---|---|
| `slug`, `name`, `state` | Reject invalid or duplicate slugs, missing names and unsupported scope hints. Derive a stable ID from the source and slug. | `canonical_id`, `canonical_name`, `hf_import.state_hint` |
| Original and application URLs | Preserve as hints for the source policy to evaluate. | `hf_import.original_url`, `hf_import.application_url_hint` |
| Description, benefits, eligibility, documents and application process | Retain dataset claims separately from official evidence. | `hf_import.claims` |
| Existing ID | Skip it during national staging, including previously attempted records. | Prior results and retry state survive re-import. |

The [national staging job](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/hf_national_catalogue.py) inserts missing IDs as `NEEDS_REVIEW`. Confirmed geographic coverage, public benefits and application dates start empty. A state hint helps locate evidence. Only official text can establish coverage. The importer runs on qualifying workflow pushes. Scheduled reviews consume the stored backlog.

**Import checkpoint · 29 December 2026.** In [run 52512945376](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512945376/job/162462997066), all 4,693 IDs were already present. Replaying the import inserted zero new leads and conferred zero approvals.

| Snapshot state | Records | Next action |
|---|---:|---|
| Needs a permitted source | 4,469 | Continue official source discovery |
| Passed the source URL check, awaiting verification | 70 | Schedule when due and within budget |
| Previously verified | 154 | Recheck when due |

**The largest constraint here was source coverage.** About 95.2% of the snapshot still needed a permitted source. More model capacity alone cannot advance those leads. The figures describe the import checkpoint. Current app counts also depend on other catalogue sources, filters and refresh time.

### Source discovery and fetch

`official_information_url` identifies a page about a scheme. `official_application_url` points to an application channel when the evidence supports one. A listing or an Apply button by itself cannot prove that enrolment is open.

```mermaid
flowchart TD
    H["HF name, aliases and state hint"] --> D["Match titles in reviewed directories and PDFs"]
    H --> T["Optional Tavily title search"]
    D --> U["Collect known detail URLs"]
    T --> U
    U --> P{"Approved for this scope?"}
    P -->|No| X["Keep private for source review"]
    P -->|Yes| Q["Select due records within the daily budget"]
    Q --> G{"HTTPS, robots and redirect checks pass?"}
    G -->|No| R["Try another permitted source or defer"]
    G -->|Yes| M{"Response type"}
    M -->|HTML| A["Extract heading, main text and ranked links"]
    M -->|PDF| B["Find title and evidence pages"]
    M -->|Other| R
    A --> E["Document with final URL and source text"]
    B --> E
    classDef hold fill:#fff1d9,stroke:#99621a,color:#593400
    classDef ok fill:#def4e6,stroke:#216846,color:#113d2c
    class X,R hold
    class E ok
```

1. **Find links.** The [source finder](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/official_source_finder.py) compares scheme titles with directory labels and PDF text. Optional [web search](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/official_web_search.py) rotates through up to 25 leads per invocation. A search hit can supply a research URL. Snippets cannot populate verified fields.
2. **Check scope.** [Candidate selection](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/candidate_research.py) collects known detail references and URL hints. The worker applies [Bihar](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/data/hf_bihar_source_policy.json), [Gujarat](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/data/hf_gujarat_source_policy.json) or [national](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/data/hf_national_source_policy.json) policy. The [access policy](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/source_access.py) holds automated myScheme requests pending written permission. Users can open the portal manually.
3. **Fetch safely.** [Research](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_research.py) checks the requested URL, robots policy, redirects and final URL. It reads at most 2 MB of HTML or 8 MB of PDF data. The agent tries up to **three source URLs per candidate**. It cannot invent a follow-up URL outside the page’s recorded links.
4. **Build the document.** HTML extraction favours a substantial main section containing the title. [PDF parsing](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/pdf_evidence.py) examines up to 120 pages with `pdftotext` and preserves a page reference when available. Optional discovery OCR covers up to three damaged pages. Research rejects text shorter than 100 characters and retains at most 24,000 characters and 25 links before model-specific limits.
5. **Compare the original claims.** The worker compares the HF claims with the fetched text after case and whitespace normalization. `text_present`, `not_exactly_matched` and `missing` are diagnostics. Official quotations drive the decision.

### Extraction and verification

The model proposes a **document kind** and a **topic**. The worker owns the **publication state**. For example, `kind=scheme` and `category=education` can still produce `NEEDS_REVIEW` if the source never states who qualifies.

```mermaid
flowchart TD
    S["Fetched document and candidate name"] --> MP{"Supported labelled MP record?"}
    MP -->|Valid structured fields| V["Validate against original text"]
    MP -->|Absent or invalid| E["AI extract with evidence hints"]
    E --> K{"kind = scheme?"}
    K -->|No| H["Hold with a reason code"]
    K -->|Yes| V
    V -->|Unsupported identity| H
    V -->|Repairable gap| R["Targeted re-extraction or linked evidence"]
    R -->|Still incomplete| H
    R -->|Revalidated| J["Separate verification request"]
    V -->|Pass| J
    J -->|Rejected| H
    J -->|Service failure| T["Retry within budget or defer"]
    J -->|Explicit approval| D{"Duplicate identity and scope?"}
    D -->|Possible duplicate| H
    D -->|Clear| P["Persist VERIFIED_SCHEME and citations"]
    classDef ok fill:#def4e6,stroke:#216846,color:#113d2c
    classDef hold fill:#fff1d9,stroke:#99621a,color:#593400
    class P ok
    class H,T hold
```

**Extraction contract.** The [internal API](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/api/scheme_agent.py) treats source text as untrusted data. Its extraction prompt requests JSON with exact quotations in the source language. The [validator](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_validation.py) checks the returned values against the original document. [Structured Madhya Pradesh extraction](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/structured_mp_evidence.py) can skip the first model call when validated labelled fields are available. It still requires a verification verdict.

**Example model output.** This excerpt comes from the [synthetic student scheme fixture](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/tests/test_autonomous_scheme_engine.py). The worker compares the proposed evidence quotes against `document.text` before considering them for storage.

```json
{
  "kind": "scheme",
  "identity": "Example Student Assistance Scheme",
  "category": "education",
  "facts": {
    "description": ["Financial assistance for college students."],
    "benefits": ["Financial assistance for college students."],
    "eligibility": ["Applicants must be enrolled in college."],
    "documents": ["Identity proof and admission receipt required."],
    "application_steps": ["Submit application through the official office."]
  },
  "geography": {
    "level": "state",
    "states": ["Bihar"],
    "districts": [],
    "evidence": "Eligible applicants are residents of Bihar."
  }
}
```

The extraction vocabulary is `scheme`, `non_scheme` or `unknown`. A positive classification still needs the checks below. For instance, the residency quote above supports Bihar. Changing the state array to Punjab while retaining the same quote fails the scope check.

| Proposed field | What the worker checks | Failure or fallback |
|---|---|---|
| `kind` and `identity` | Accept `scheme` only. Check the quoted name against the candidate and the heading or opening text, with a supported native-title path. | `not_confirmed_scheme` or `identity_not_grounded` |
| `facts` | Keep source-backed quotations of 8–500 characters after normalized matching. Require **description, benefits, eligibility and application steps**. | `insufficient_core_evidence` |
| `geography` | Require explicit central, state or district evidence. Check the claimed locations against the quotation. A publisher’s location cannot establish jurisdiction. | `scope_unknown` |
| `category` | Map to the accepted topic list, including agriculture, education, health and housing. | Unsupported topics fall back to `other`. |
| Documents and URLs | Keep supported document text. Accept a trusted HTTPS application URL only if it is the source itself or appears among its links. | Empty document list or null link |
| `window` | Match the date and its meaning in the same quotation. Validate date order. Rolling enrolment needs explicit wording. | Unknown dates stay unknown. A launch year cannot become a deadline. |

**Recovery.** With a grounded identity and a recoverable gap, [repair](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/evidence_repair.py) can request a fresh extraction with specific feedback. For missing core fields, [two-source recovery](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/multi_source_evidence.py) requires a relevant link on the same host, matching identity and jurisdiction, compatible windows and a second source that actually fills a gap. Each page must support its own claims. The worker preserves the URL behind each supplied field.

**Verdict.** The [agent](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_agent.py) submits the proposed facts and evidence to a separate reviewer prompt. Only an explicit `{"approved":true}` advances to duplicate checking. A negative verdict stops that proposal. A service outage follows the retry path.

### Model routing

```mermaid
sequenceDiagram
    participant W as Actions worker
    participant A as Internal API
    participant R as Model router
    participant M as Provider
    W->>A: GET /ready with GitHub identity token
    A-->>W: Authorization and readiness
    W->>A: POST /analyze with stage extract
    A->>R: Filter tested routes by input size and script
    R->>M: Request structured claims
    alt Eligible provider failure
        M-->>R: Rate limit or transient failure
        R->>R: Check cooldown and time budget
        R->>M: Try another available route
    end
    M-->>R: Structured extraction
    R-->>A: Claims and attempt history
    A-->>W: Claims and route diagnostics
    W->>W: Check quotations, scope and dates
    W->>A: POST /analyze with stage verify
    A->>R: Prefer a different known model family
    R->>M: Review evidence and proposed claims
    M-->>R: Reviewer verdict
    R-->>A: Verdict and attempt history
    A-->>W: Decision and retry metadata
```

The diagram shows successful V3 extraction with an optional retry. If no suitable route remains, the worker records the failure. The [configuration](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_model_config.py) requires provider credentials, explicit free-tier selection and an evaluated route. The single-provider path remains available when V3 is off. Mitra chat has separate configuration.

| Stage | Preference among available routes |
|---|---|
| English extraction | Groq GPT-OSS 120B, then Gemini Hydrogen and Helium |
| Supported regional scripts | Gemini Helium, Hydrogen, then Flash Lite |
| Mixed or uncertain script | Preserve the configured order |
| Verification | Prefer a different known model family when one fits. A second call can use the same model. |

[Script detection](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_language_routing.py) distinguishes writing systems. Devanagari can represent multiple languages. For Groq extraction, [request-local quotation IDs](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_quote_refs.py) let the adapter recover exact Devanagari passages before validation. [Adapters](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_model_adapters.py) also support Cloudflare and a pinned OpenRouter free route when configured.

The [router](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_model_router.py) budgets 68 seconds per routing pass and at most 55 seconds per provider call. It skips cooling routes. A rate limit with no model-specific scope can pause multiple routes on that provider. Adding more model names cannot guarantee more independent quota.

### Publication and recovery

The [supervisor](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_catalogue.py) checks canonical names, aliases, compatible geographic scope and supported Madhya Pradesh detail IDs. It excludes the record itself from duplicate comparison.

```mermaid
stateDiagram-v2
    [*] --> NEEDS_REVIEW : Stage new HF identity
    NEEDS_REVIEW --> NEEDS_REVIEW : Missing evidence or possible duplicate
    NEEDS_REVIEW --> VERIFIED_SCHEME : Validation, approval and deduplication pass
    VERIFIED_SCHEME --> VERIFIED_SCHEME : Successful refresh updates evidence
    VERIFIED_SCHEME --> VERIFIED_SCHEME : Failed refresh keeps prior facts
```

**PostgreSQL write contract**

| Table in `jansahayak` | Write behaviour |
|---|---|
| `normalized_schemes` | Store the current record, classification, analysis and content hash. On approval, retain `AI_SOURCE_CHECKED`, the verification date, last success and a digest of the evidence text. |
| `scheme_versions` | Save the previous version before a substantive update. Repeated content can update analysis without incrementing the version. |
| `scheme_sources` and `scheme_aliases` | Retain citations and alternate names. Evidence can include a PDF page and separate URLs for fields from a second source. |
| `normalization_runs` | Track persistence runs and their counts. |
| `candidates` | Mirror HF follow-up under `hf_verification_backlog` with `pending` or `resolved` status. This is a private work list in the same database. |

[Persistence](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/normalize_catalogue.py) takes a PostgreSQL transaction-level advisory lock to serialize catalogue writers. The current supervisor processes one record at a time and commits each completed record. An interruption can therefore leave a partially completed run without losing earlier checkpoints. [Backlog synchronization](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/pending_verification.py) runs before and after processing.

### Schedule and results

| Control | Behaviour at the pinned revision |
|---|---|
| [Scheduled workflow](.github/workflows/autonomous-catalogue.yml) | Primary runs at 04:00, 08:00, 13:00, 18:00 and 23:00 IST. Backup checks at 05:47, 09:47, 14:47, 19:47 and 23:24 IST fill missed attempts within the same daily cap. Source discovery is scheduled at 04:00. Qualifying workflow pushes can stage the national snapshot. |
| [Daily budget](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/autonomous_queue.py) | At most 100 candidates per scheduled batch and 500 attempts per Indian calendar day across triggers. Manual batches accept 1–100. Workflow pushes request 10. Analysis has a 25-minute budget. |
| Selection | Reserve space for refreshes, prioritize source-ready first passes, then balance evidence quality, age, retries and publisher diversity. Leads without a permitted URL do not spend a research slot. |
| Rechecks | Normal delays are 7 days for unverified records and 14 days for verified refreshes. Fresh evidence or a qualifying extraction revision can accelerate eligible later-day retries. Retryable provider failures use a separate delay. |
| Failure containment | Readiness failure stops the run. Provider stop flags, consecutive or total failures, retry limits and time remaining can end a batch early. Inspect `stop_reason` and `deferred`. |

### Retrieval and Android delivery

```mermaid
flowchart TD
    N[("Verified normalized records")] --> V["GET /v2/schemes"]
    V --> F["Filter by location, category and window"]
    F --> R["Rank and paginate"]
    R --> B["Android full catalogue"]
    N --> P["Project supported records with known scope"]
    P --> C["Merge with reviewed schemes by ID"]
    C --> A["GET /catalogue"]
    A --> O["Validate and save a public copy"]
    O --> L["Offline search and life events"]
    C --> D["POST /discover-schemes"]
    D --> E["Match location and need, then evaluate rules"]
    E --> M["Personal results and Mitra follow-ups"]
```

**Full catalogue.** The [Android repository](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/NormalizedCatalogueRepository.kt) requests pages of 30 verified records. A non-empty query selects smart search. [Server-side ranking](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/smart_search.py) applies filters before scoring up to 5,000 candidates and exposes `search_truncated` if the pool exceeds the cap. Exact names receive priority. The scorer combines weighted terms and aliases with optional [vector similarity](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/search_vectors.py). A second pass can reorder up to ten non-exact candidates. The reranker can only select IDs from its shortlist. Without vectors, the service can use intent expansion or local relevance.

**Public copy.** The [projection](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/autonomous_scheme_projection.py) maps supported verified records with known geographic scope to the app’s scheme format. The [loader](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_catalogue.py) combines these with reviewed records and supports a bundled catalogue. [Android](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteCatalogueRepository.kt) checks counts, unique IDs, active status and the absence of personal assessments before caching. Offline mode reads this public file without a network request. A newly verified item can take a refresh to appear on a phone.

**Personal discovery.** [Discovery](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_discovery.py) matches active schemes by state, district and issue. The [recommendation service](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/scheme_recommendation.py) evaluates [personal rules](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/engine/eligibility_engine.py) and [local availability](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/engine/availability_engine.py) separately. Automatically extracted criteria remain manual-review text. The worker clears executable conditions and rule groups on autonomous approval.

**Application dates.** The [lifecycle engine](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/engine/application_lifecycle.py) checks evidence at request time. A known deadline passes through `RECENTLY_CLOSED` for 30 days after closing, then `ARCHIVED`. Upcoming, recently closed and archived schemes are excluded from active recommendations. Missing or stale evidence can produce `UNVERIFIED` even when the scheme itself is verified.

```mermaid
flowchart TD
    Q["Request for a scheme"] --> A{"Date evidence<br/>present and fresh?"}
    A -->|Missing or stale| U["Can become UNVERIFIED"]
    A -->|Yes| B{"Where is today<br/>in the window?"}
    B -->|Before opening| N["Upcoming"]
    B -->|Inside window| O["OPEN"]
    B -->|Closed within 30 days| C["RECENTLY_CLOSED"]
    B -->|Closed longer ago| R["ARCHIVED"]
    N --> X["Excluded from active recommendations"]
    C --> X
    R --> X
    classDef src fill:#e7f0ff,stroke:#477bc2,color:#133466
    classDef check fill:#e2f5ed,stroke:#278367,color:#114536
    classDef hold fill:#fff1d9,stroke:#ba812b,color:#603700
    classDef db fill:#103338,stroke:#278367,color:#f5fffc
    class Q src
    class A,B,O check
    class U,N,C,R,X hold
```

## Decision trace

### One recorded workflow run

[Actions run 52512945376](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512945376/job/162462997066) executed a 10-record push batch on 29 December 2026. This excerpt shows the approved record’s route history. It shows provider call durations, excluding fetch, validation and database time.

```json
{
  "id": "DISC-56A0DE5123A368C31187C277",
  "result": "approved",
  "diagnostics": {
    "route_events": [
      {"stage": "extract", "route": "gemini_flash_lite", "family": "gemini", "kind": "ok", "elapsed_ms": 2175, "script": "devanagari"},
      {"stage": "verify", "route": "gemini_flash_lite", "family": "gemini", "kind": "ok", "elapsed_ms": 1113}
    ]
  }
}
```

The same model handled both prompts on this record. The batch logged **nine successful extraction calls** and **one newly verified scheme**. A successful model call says the adapter returned a usable response. The worker still checks the claims.

| Recorded outcome | Count | What to investigate |
|---|---:|---|
| `scope_unknown` | 4 | Locate explicit coverage in the source. |
| `identity_not_grounded` | 2 | Check the title match and selected page. |
| `insufficient_core_evidence` | 1 | Locate missing benefits, criteria or instructions. |
| `provider_unavailable` | 1 | Inspect the route event and retry delay. |
| `source_or_provider_unavailable` | 1 | Inspect source diagnostics before assigning a cause. |
| `approved` | 1 | Inspect the transition to distinguish a new entry from a refresh. |

The run had **1 new verification, 0 approved refreshes and 10 processed**. Its approval rate (`published / processed`) and new publication yield (`newly_verified / processed`) were both 10%. The rates diverge when refreshes succeed. Neither is defined for a zero-record run. This small batch cannot establish long-term accuracy or throughput.

### Reproduce the decision boundary

The [engine fixture](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/tests/test_autonomous_scheme_engine.py) uses a synthetic student assistance scheme. It supplies a known document and model output, so reviewers can change one claim at a time without provider keys or a production database. This fixture is separate from the run above.

| Test input on the fixture date | Expected result |
|---|---|
| Source states Bihar residency, college enrolment and an explicit closing date | Validated state `bihar` and deadline `2027-01-31` |
| Replace the quoted benefit with an invented ₹100,000 payment | Reject the unsupported benefit. The required core evidence is incomplete. |
| Change the claimed state to Punjab while leaving the Bihar quote intact | Reject the geographic claim. |
| Change only the closing year to 2028 | Discard the unsupported application window. Valid core facts remain usable. |
| Return a negative reviewer verdict after successful extraction | Record `independent_review_rejected`. |
| Approve the grounded record and evaluate it with an empty profile | `VERIFIED_SCHEME`, application window `OPEN` on the fixture date, personal eligibility `UNKNOWN`. |
| Fail the next refresh | Preserve the previous facts and last successful verification date. |

From the [backend checkout](#backend-setup), run the focused tests below. They use local fixtures and mocked provider responses.

```bash
python -m pytest -q tests/test_hf_national_catalogue.py tests/test_autonomous_scheme_engine.py tests/test_multi_model_router.py tests/test_autonomous_daily_budget.py
```

## Evaluation

All measurements below come from GitHub Actions at [`4fe0a90`](https://github.com/naveenmohanka/JanSahayak/commit/4fe0a90eab92540ba014a169c47ed13cdd698a9c). The tests measure different parts of the system.

| Run | Result | Interpretation |
|---|---|---|
| [Backend regression](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512671151/job/162462088856) | 575 passed, 3 skipped, 10 passing subtests | Recorded pytest result for the pinned backend. |
| [Retrieval](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512671170/job/162462088648) | Hit@3 **1.0000**, recall@3 **0.9815**, mean reciprocal rank **0.9722** | Local fallback on [18 labelled queries](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/evaluations/search_cases.json) across English (7), Hindi (5) and Hinglish (6). This evaluates ranking only. |
| [Load benchmark](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512671308/job/162462088960) | Median **416.09 ms**, p95 **550.14 ms** | 5,000 synthetic records, four workers and eight in-process requests. Excludes HTTP, database and Gemini latency. |
| [Ranking cap](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512671308/job/162462088960) | 6,000 inputs, 5,000 ranked, `truncated=true` | Confirms the cap. A match outside the selected pool can be missed. |

[Search evaluation method](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/docs/ai-accuracy-evaluation.md) · [Load test method](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/docs/catalogue-load-testing.md) · [PostgreSQL integration run](https://github.com/naveenmohanka/JanSahayak/actions/runs/52512458386)

## Features

### Demo walkthrough

```mermaid
flowchart LR
    subgraph Online["With internet"]
        A["GET /catalogue"] --> B["Validate response"] --> C[("Saved public copy")]
    end
    subgraph Offline["Without internet"]
        D["Open Offline mode"] --> E["Search and expand records"] --> F["Check the saved time"]
    end
    C --> D
    classDef src fill:#e7f0ff,stroke:#477bc2,color:#133466
    classDef check fill:#e2f5ed,stroke:#278367,color:#114536
    classDef hold fill:#fff1d9,stroke:#ba812b,color:#603700
    classDef db fill:#103338,stroke:#278367,color:#f5fffc
    class A,B,D,E,F src
    class C db
```

Use the [Mitra preview](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantScreen.kt) for this walkthrough. The public catalogue must have loaded at least once for the offline step.

| Action | What to observe | Engineering detail |
|---|---|---|
| Open **Ask Mitra → Life events → Starting college** | Local topic matches appear. Choose **Draft in Ask Mitra** and edit the question before sending. | [Topic matching](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/LifeEvents.kt) runs locally. A life event does not establish eligibility. |
| Supply state, district and need | Review the search, confirm it and inspect returned conditions. | [Mitra intake](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantViewModel.kt) can fall back to guided questions. The app sends a separate discovery request after confirmation. |
| Inspect a scheme | Review the benefit, required documents, dates and source where available. Compare results or ask for application steps. | [Result mapping](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/RemoteSchemeDiscoveryRepository.kt) and [guidance](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/app/services/mitra_guide.py) separate the discovery result from conversational follow-up. |
| Start a new chat and open **Mitra Live** | Preview a voice, consent to hands-free mode, then use **Talk now** to interrupt. | [Voice state](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantVoice.kt) controls listening, playback and turn-taking. Review and backgrounding stop automatic listening. |
| Refresh **Offline mode**, close the app and enable airplane mode | Reopen the public copy, search and expand a record. Check the saved time. | [Offline guide](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraLocalGuide.kt) reads the validated file. Fresh guidance, remote searches and updated deadlines require connectivity. |

```mermaid
sequenceDiagram
    actor U as Citizen
    participant A as Android
    participant M as Mitra API
    participant S as Discovery API
    U->>A: Type a need or consent to live voice
    A->>M: POST /mitra/interpret
    M-->>A: Draft and next required field
    A-->>U: Review the completed search
    U->>A: Confirm
    A->>S: POST /discover-schemes
    S-->>A: Recommendations, conditions and gaps
    A-->>U: Show results and sources
    U->>A: Ask about a result
    A->>M: POST /mitra/guide
    M-->>A: Guidance for the selected results
```

### Android components

| Capability | Implementation |
|---|---|
| Discovery | [Home](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/home/HomeScreen.kt), [catalogue filters](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/schemes/NormalizedCatalogueScreen.kt), [eligibility form](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/eligibility/EligibilityScreen.kt) and [profile recommendations](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/schemes/ProfileRecommendationsScreen.kt) serve different search intents. |
| Household and planning | [Family Planner](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/MitraWorkspace.kt) helps compare options by household member and track self-reported steps. [Room](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/local/JanSahayakDatabase.kt) stores household and bookmark data. [DataStore](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/data/repository/ProfilePreferencesRepository.kt) holds preferences. |
| Documents | [Local text recognition](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/documents/LocalDocumentReader.kt) uses ML Kit for Latin and Devanagari. Suggestions require confirmation. |
| Voice | [Voice selection](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraSpeech.kt) prioritizes the selected language and Indian locale, then quality and latency. Available voices depend on the Android speech engine. |
| Conversation memory | [Workspace storage](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/workspace/WorkspaceStore.kt) encrypts opt-in local memory with an Android Keystore key. Users can restore or clear it. |

## Download

[JanSahayak 1.0.0 APK](https://github.com/naveenmohanka/JanSahayak/releases/download/v1.0.0/JanSahayak-1.0.0.apk) · [Release history](https://github.com/naveenmohanka/JanSahayak/releases) · [Tagged source](https://github.com/naveenmohanka/JanSahayak/tree/v1.0.0)

Version 1.0.0 is debug-signed for direct testing. Review the installer prompt and download from the project release page. Production distribution requires protected release signing.

## What's new

The preview work spans separate branches. Choose the checkout that contains the feature you want to inspect. The release tag fixes the source of the downloadable APK.

| Preview branch | Changes | Implementation |
|---|---|---|
| [Mitra UI](https://github.com/naveenmohanka/JanSahayak/tree/feature/mitra-ui-polish) | Mitra Live, six life events, offline reading, ENG / हिन्दी controls and a New chat icon | [Live](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraLive.kt) · [Chat controls](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraAssistantChrome.kt) · [Header](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/features/mitra/MitraHeader.kt) |
| [Motion](https://github.com/naveenmohanka/JanSahayak/tree/feature/android-mitra-motion) | Animated ring around Ask Mitra and coordinated forward and back navigation | [Orbit](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-mitra-motion/app/src/main/java/com/kiit/jansahayak/ui/components/MitraOrbit.kt) · [Transitions](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-mitra-motion/app/src/main/java/com/kiit/jansahayak/core/navigation/ScreenMotion.kt) |
| [Profile and About](https://github.com/naveenmohanka/JanSahayak/tree/feature/android-about-developer-credits) | Separate About screen with GitHub and LinkedIn links for the team | [Developer credits](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-about-developer-credits/app/src/main/java/com/kiit/jansahayak/features/profile/AboutScreen.kt) |
| [Civic UI](https://github.com/naveenmohanka/JanSahayak/tree/feature/android-civic-ui-refresh) | Official information links and a Bihar discovery directory | [Official links](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-civic-ui-refresh/app/src/main/java/com/kiit/jansahayak/features/schemes/OfficialSchemeInformationLink.kt) · [Regional view](https://github.com/naveenmohanka/JanSahayak/blob/feature/android-civic-ui-refresh/app/src/main/java/com/kiit/jansahayak/features/schemes/BiharDiscoveryScreen.kt) |

## Privacy and responsible use

- The app can send questions, search criteria and profile details to the backend. Configured AI services may process assistant requests. Keep Aadhaar numbers, bank details, passwords and OTPs out of chat.
- Voice mode requires consent. The device’s speech service may process audio online. Hands-free mode automatically sends recognized turns until interrupted or paused.
- The offline catalogue contains public records. Saved copies can go out of date. Confirm deadlines, availability and application requirements with the department.
- For automated source collection, the project respects its source policy and robots checks. A portal that users can visit manually may be unavailable to the worker.

## Repository and branch layout

| Checkout | What to open |
|---|---|
| [main](https://github.com/naveenmohanka/JanSahayak/tree/main) | README, source indexes, release verification and centrally scheduled workflows |
| [Android release](https://github.com/naveenmohanka/JanSahayak/tree/release/v1.0.0) or a [preview branch](#whats-new) | Android Studio project root containing `settings.gradle.kts` |
| [jan-sahayak-backend](https://github.com/naveenmohanka/JanSahayak/tree/jan-sahayak-backend) | Python service, SQL, source policies, workers, fixtures and tests |

## Project structure

| Start here | Follow the implementation |
|---|---|
| [Android entry point](https://github.com/naveenmohanka/JanSahayak/blob/feature/mitra-ui-polish/app/src/main/java/com/kiit/jansahayak/MainActivity.kt) | `core/navigation` → `features` → `data/repository` → `data/remote` or `data/local` |
| [Backend entry point](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/main.py) | `app/api` and `app/schemas` → `app/services` → `app/engine` and the database |
| [Scheduled ingestion](.github/workflows/autonomous-catalogue.yml) | `scripts` → internal scheme agent → evidence checks → `db` |
| [Backend file index](docs/backend-files.md) | Expand directories to inspect the committed schemas, services, data, migrations and regression suites. |
| [Android file index](#android-file-index) | Compare the exact file versions across the four previews and release branch. |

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

<details>
<summary><strong>Build the 1.0.0 release source or connect to a local API</strong></summary>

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

</details>

## Backend setup

Use a separate checkout and Python 3.12, matching backend CI.

```powershell
git clone --branch jan-sahayak-backend --single-branch https://github.com/naveenmohanka/JanSahayak.git JanSahayak-backend
cd JanSahayak-backend
python -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m uvicorn main:app --host 127.0.0.1 --port 8000
```

Open [local API documentation](http://127.0.0.1:8000/docs) or [local health](http://127.0.0.1:8000/health). On macOS/Linux activate the virtual environment with `source .venv/bin/activate`.

<details>
<summary><strong>Server and workflow configuration</strong></summary>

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

</details>

Run the backend tests in the activated environment.

```powershell
python -m pytest
```

## API overview

The public API exposes these routes. The worker’s authenticated `/internal/scheme-agent/ready` and `/internal/scheme-agent/analyze` routes stay outside the public schema.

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

| Layer | How to verify it |
|---|---|
| Android | [Preview build](https://github.com/naveenmohanka/JanSahayak/actions/runs/52531286370) ran debug unit tests and built debug, release and instrumentation APKs. Run `.\gradlew.bat :app:connectedDebugAndroidTest` with an emulator or device for runtime checks. |
| Agent | Run the [decision tests](#reproduce-the-decision-boundary), [quote reference tests](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/tests/test_scheme_quote_refs.py) and [route tests](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/tests/test_multi_model_router.py). The [route evaluator](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/scripts/evaluate_model_route.py) is a separate opt-in live provider test. |
| Catalogue | [PostgreSQL checks](https://github.com/naveenmohanka/JanSahayak/blob/jan-sahayak-backend/.github/workflows/catalogue-postgres.yml) exercise the database path. The [operations runbook](docs/ci-cd.md) describes release verification and deployment checks. |
| Operations | Open [Autonomous scheme intelligence](https://github.com/naveenmohanka/JanSahayak/actions/workflows/autonomous-catalogue.yml) and inspect the run summary. The `autonomous-catalogue-report` artifact contains decisions. The source discovery report covers URL matches. |

## Keeping this guide current

Update the feature table with each preview and record measured results against a specific run. When the worker revision changes, compare the two architecture diagrams and the operating limits with the pinned source.

The [source index workflow](.github/workflows/docs-index.yml) checks six branch snapshots daily and on demand. If they change, it prepares a **source-index-preview** artifact for review. It has read-only repository access. Publish index changes through a documentation PR.

From `main` with Python 3.12 and internet access, run `python ci/update_docs.py` to refresh the Android section and [backend index](docs/backend-files.md). Run `python ci/update_docs.py --check` to detect drift. Register additional Android branches in [the generator](ci/update_docs.py).

## Team

| Contributor | Contributions |
|---|---|
| [Naveen Mohanka](https://github.com/naveenmohanka) | Project integration, Android and backend development |
| [Mahi Jaiswal](https://github.com/MAHI-JAIS16) | FastAPI backend, scheme data and eligibility tests |
| [Muskan Ohdar](https://github.com/muskanohdar) | Android onboarding, UI, profile and local persistence |

See [original contribution links](docs/contributors.md) and the [GitHub contributors graph](https://github.com/naveenmohanka/JanSahayak/graphs/contributors).

## Android file index

This map covers tracked files in four Android preview branches and the 1.0.0 release branch. Each checkout has its own file set. Local edits, generated builds and unpublished branches are excluded.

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

---

<div align="center">

Built as a student project to make scheme information easier to explore.

[Download the app](https://github.com/naveenmohanka/JanSahayak/releases/latest) · [Report an issue](https://github.com/naveenmohanka/JanSahayak/issues)

</div>