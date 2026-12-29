# Backend source index

[Engine walkthrough](../README.md#scheme-engine) · [Backend history](https://github.com/naveenmohanka/JanSahayak/commits/jan-sahayak-backend) · [Snapshot 4fe0a90e](https://github.com/naveenmohanka/JanSahayak/tree/4fe0a90eab92540ba014a169c47ed13cdd698a9c)

This index follows the backend development branch. The scheduled worker uses the revision pinned in [its workflow](../.github/workflows/autonomous-catalogue.yml). Run `python ci/update_docs.py` on `main` to refresh both indexes.

**214 distinct paths** in 13 groups. Includes source code, scripts, data, migrations, workflows and tests.

<details>
<summary><strong>.github</strong> · 6 files</summary>

| File | Source |
|---|---|
| `.github/workflows/ai-accuracy.yml` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/.github/workflows/ai-accuracy.yml) |
| `.github/workflows/backend-tests.yml` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/.github/workflows/backend-tests.yml) |
| `.github/workflows/bihar-dbt.yml` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/.github/workflows/bihar-dbt.yml) |
| `.github/workflows/catalogue-load.yml` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/.github/workflows/catalogue-load.yml) |
| `.github/workflows/catalogue-postgres.yml` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/.github/workflows/catalogue-postgres.yml) |
| `.github/workflows/source-policy-preflight.yml` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/.github/workflows/source-policy-preflight.yml) |

</details>

<details>
<summary><strong>Entry point and configuration</strong> · 4 files</summary>

| File | Source |
|---|---|
| `.gitignore` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/.gitignore) |
| `catalogue_tls.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/catalogue_tls.py) |
| `main.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/main.py) |
| `requirements.txt` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/requirements.txt) |

</details>

<details>
<summary><strong>app</strong> · 1 file</summary>

| File | Source |
|---|---|
| `app/__init__.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/__init__.py) |

</details>

<details>
<summary><strong>app/api</strong> · 4 files</summary>

| File | Source |
|---|---|
| `app/api/catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/api/catalogue.py) |
| `app/api/demo_otp.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/api/demo_otp.py) |
| `app/api/mitra.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/api/mitra.py) |
| `app/api/scheme_agent.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/api/scheme_agent.py) |

</details>

<details>
<summary><strong>app/engine</strong> · 4 files</summary>

| File | Source |
|---|---|
| `app/engine/__init__.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/engine/__init__.py) |
| `app/engine/application_lifecycle.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/engine/application_lifecycle.py) |
| `app/engine/availability_engine.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/engine/availability_engine.py) |
| `app/engine/eligibility_engine.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/engine/eligibility_engine.py) |

</details>

<details>
<summary><strong>app/schemas</strong> · 10 files</summary>

| File | Source |
|---|---|
| `app/schemas/__init__.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/__init__.py) |
| `app/schemas/application_lifecycle.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/application_lifecycle.py) |
| `app/schemas/farmer_profile.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/farmer_profile.py) |
| `app/schemas/mitra.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/mitra.py) |
| `app/schemas/mitra_assistant.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/mitra_assistant.py) |
| `app/schemas/mitra_guide.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/mitra_guide.py) |
| `app/schemas/mitra_workspace.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/mitra_workspace.py) |
| `app/schemas/normalized_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/normalized_catalogue.py) |
| `app/schemas/response.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/response.py) |
| `app/schemas/scheme.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/schemas/scheme.py) |

</details>

<details>
<summary><strong>app/services</strong> · 27 files</summary>

| File | Source |
|---|---|
| `app/services/__init__.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/__init__.py) |
| `app/services/autonomous_scheme_projection.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/autonomous_scheme_projection.py) |
| `app/services/bihar_discovery.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/bihar_discovery.py) |
| `app/services/eligibility_service.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/eligibility_service.py) |
| `app/services/mitra_assistant_service.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/mitra_assistant_service.py) |
| `app/services/mitra_evidence.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/mitra_evidence.py) |
| `app/services/mitra_guide.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/mitra_guide.py) |
| `app/services/mitra_planner.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/mitra_planner.py) |
| `app/services/mitra_service.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/mitra_service.py) |
| `app/services/mitra_workspace.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/mitra_workspace.py) |
| `app/services/normalized_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/normalized_catalogue.py) |
| `app/services/profile_recommendations.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/profile_recommendations.py) |
| `app/services/reviewed_application_windows.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/reviewed_application_windows.py) |
| `app/services/reviewed_documents.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/reviewed_documents.py) |
| `app/services/reviewed_eligibility.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/reviewed_eligibility.py) |
| `app/services/scheme_agent_auth.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_agent_auth.py) |
| `app/services/scheme_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_catalogue.py) |
| `app/services/scheme_discovery.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_discovery.py) |
| `app/services/scheme_language_routing.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_language_routing.py) |
| `app/services/scheme_model_adapters.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_model_adapters.py) |
| `app/services/scheme_model_config.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_model_config.py) |
| `app/services/scheme_model_router.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_model_router.py) |
| `app/services/scheme_quote_refs.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_quote_refs.py) |
| `app/services/scheme_recommendation.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_recommendation.py) |
| `app/services/scheme_source_context.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/scheme_source_context.py) |
| `app/services/search_vectors.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/search_vectors.py) |
| `app/services/smart_search.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/app/services/smart_search.py) |

</details>

<details>
<summary><strong>data</strong> · 16 files</summary>

| File | Source |
|---|---|
| `data/application_windows.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/application_windows.json) |
| `data/bihar_identity_matches.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/bihar_identity_matches.json) |
| `data/bihar_review_holds.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/bihar_review_holds.json) |
| `data/bihar_reviews.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/bihar_reviews.json) |
| `data/bihar_reviews_followup.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/bihar_reviews_followup.json) |
| `data/bihar_reviews_remaining.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/bihar_reviews_remaining.json) |
| `data/hf_bihar_directory.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/hf_bihar_directory.json) |
| `data/hf_bihar_source_policy.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/hf_bihar_source_policy.json) |
| `data/hf_gujarat_reviews.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/hf_gujarat_reviews.json) |
| `data/hf_gujarat_source_policy.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/hf_gujarat_source_policy.json) |
| `data/hf_national_source_policy.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/hf_national_source_policy.json) |
| `data/official_source_directories.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/official_source_directories.json) |
| `data/reviewed_eligibility.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/reviewed_eligibility.json) |
| `data/scheme_aliases.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/scheme_aliases.json) |
| `data/schemes.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/schemes.json) |
| `data/source_preflight_registry.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/data/source_preflight_registry.json) |

</details>

<details>
<summary><strong>db</strong> · 5 files</summary>

| File | Source |
|---|---|
| `db/catalogue.sql` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/db/catalogue.sql) |
| `db/migrations/001_normalized_catalogue.sql` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/db/migrations/001_normalized_catalogue.sql) |
| `db/supabase-prod-ca.NOTICE` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/db/supabase-prod-ca.NOTICE) |
| `db/supabase-prod-ca.pem` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/db/supabase-prod-ca.pem) |
| `db/supabase_access.sql` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/db/supabase_access.sql) |

</details>

<details>
<summary><strong>docs</strong> · 20 files</summary>

| File | Source |
|---|---|
| `docs/ai-accuracy-evaluation.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/ai-accuracy-evaluation.md) |
| `docs/application-lifecycle.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/application-lifecycle.md) |
| `docs/automated-review-queue.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/automated-review-queue.md) |
| `docs/autonomous-candidate-recovery-2026-12-27.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/autonomous-candidate-recovery-2026-12-27.md) |
| `docs/autonomous-provider-resilience-2026-12-27.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/autonomous-provider-resilience-2026-12-27.md) |
| `docs/bihar-scheme-source-inventory.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/bihar-scheme-source-inventory.md) |
| `docs/catalogue-load-testing.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/catalogue-load-testing.md) |
| `docs/demo-sms-otp.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/demo-sms-otp.md) |
| `docs/discovery-source-recovery-2026-12-27.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/discovery-source-recovery-2026-12-27.md) |
| `docs/district-source-recovery.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/district-source-recovery.md) |
| `docs/eligibility-review.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/eligibility-review.md) |
| `docs/gujarat-hf-catalogue.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/gujarat-hf-catalogue.md) |
| `docs/hf-bihar-import.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/hf-bihar-import.md) |
| `docs/multi-ai-catalogue-v3.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/multi-ai-catalogue-v3.md) |
| `docs/normalized-catalogue.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/normalized-catalogue.md) |
| `docs/pmfby_bihar_rabi_2026_27_verification.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/pmfby_bihar_rabi_2026_27_verification.md) |
| `docs/postgres-catalogue.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/postgres-catalogue.md) |
| `docs/reviewed-eligibility.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/reviewed-eligibility.md) |
| `docs/scheme-catalogue-sources.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/scheme-catalogue-sources.md) |
| `docs/state-handbook-review.md` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/docs/state-handbook-review.md) |

</details>

<details>
<summary><strong>evaluations</strong> · 1 file</summary>

| File | Source |
|---|---|
| `evaluations/search_cases.json` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/evaluations/search_cases.json) |

</details>

<details>
<summary><strong>scripts</strong> · 50 files</summary>

| File | Source |
|---|---|
| `scripts/agent_retry_policy.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/agent_retry_policy.py) |
| `scripts/ai_route_state.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/ai_route_state.py) |
| `scripts/autonomous_agent.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/autonomous_agent.py) |
| `scripts/autonomous_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/autonomous_catalogue.py) |
| `scripts/autonomous_queue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/autonomous_queue.py) |
| `scripts/autonomous_research.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/autonomous_research.py) |
| `scripts/autonomous_validation.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/autonomous_validation.py) |
| `scripts/bihar_document_followup.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/bihar_document_followup.py) |
| `scripts/bihar_remaining.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/bihar_remaining.py) |
| `scripts/build_review_queue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/build_review_queue.py) |
| `scripts/candidate_research.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/candidate_research.py) |
| `scripts/collect_bihar_dbt.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/collect_bihar_dbt.py) |
| `scripts/collect_indexes.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/collect_indexes.py) |
| `scripts/district_portals.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/district_portals.py) |
| `scripts/eligibility_language.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/eligibility_language.py) |
| `scripts/enrich_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/enrich_catalogue.py) |
| `scripts/evaluate_ai.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/evaluate_ai.py) |
| `scripts/evaluate_model_route.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/evaluate_model_route.py) |
| `scripts/evidence_gap_report.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/evidence_gap_report.py) |
| `scripts/evidence_hints.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/evidence_hints.py) |
| `scripts/evidence_repair.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/evidence_repair.py) |
| `scripts/extract_eligibility_review.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/extract_eligibility_review.py) |
| `scripts/handbook_title_matching.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/handbook_title_matching.py) |
| `scripts/hf_national_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/hf_national_catalogue.py) |
| `scripts/hf_state_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/hf_state_catalogue.py) |
| `scripts/import_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/import_catalogue.py) |
| `scripts/import_hf_bihar.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/import_hf_bihar.py) |
| `scripts/legacy_handbook_layout.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/legacy_handbook_layout.py) |
| `scripts/lifecycle_review.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/lifecycle_review.py) |
| `scripts/load_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/load_catalogue.py) |
| `scripts/mp_scheme_evidence.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/mp_scheme_evidence.py) |
| `scripts/multi_source_evidence.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/multi_source_evidence.py) |
| `scripts/national_budget.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/national_budget.py) |
| `scripts/normalize_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/normalize_catalogue.py) |
| `scripts/official_pdf_review.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/official_pdf_review.py) |
| `scripts/official_source_finder.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/official_source_finder.py) |
| `scripts/official_web_search.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/official_web_search.py) |
| `scripts/pdf_evidence.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/pdf_evidence.py) |
| `scripts/pending_verification.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/pending_verification.py) |
| `scripts/public_directory.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/public_directory.py) |
| `scripts/publish_bihar_reviews.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/publish_bihar_reviews.py) |
| `scripts/refresh_application_windows.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/refresh_application_windows.py) |
| `scripts/regional_indexes.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/regional_indexes.py) |
| `scripts/reviewed_source_search.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/reviewed_source_search.py) |
| `scripts/source_access.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/source_access.py) |
| `scripts/source_policy_preflight.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/source_policy_preflight.py) |
| `scripts/source_title_index.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/source_title_index.py) |
| `scripts/stage_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/stage_catalogue.py) |
| `scripts/state_handbook_review.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/state_handbook_review.py) |
| `scripts/structured_mp_evidence.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/scripts/structured_mp_evidence.py) |

</details>

<details>
<summary><strong>tests</strong> · 66 files</summary>

| File | Source |
|---|---|
| `tests/test_ai_evaluation.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_ai_evaluation.py) |
| `tests/test_api_contract.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_api_contract.py) |
| `tests/test_application_lifecycle.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_application_lifecycle.py) |
| `tests/test_application_refresh.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_application_refresh.py) |
| `tests/test_autonomous_agent_resilience.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_autonomous_agent_resilience.py) |
| `tests/test_autonomous_daily_budget.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_autonomous_daily_budget.py) |
| `tests/test_autonomous_evidence_retry.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_autonomous_evidence_retry.py) |
| `tests/test_autonomous_scheme_engine.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_autonomous_scheme_engine.py) |
| `tests/test_availability.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_availability.py) |
| `tests/test_bihar_discovery.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_bihar_discovery.py) |
| `tests/test_bihar_followup.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_bihar_followup.py) |
| `tests/test_bihar_remaining.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_bihar_remaining.py) |
| `tests/test_candidate_recovery.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_candidate_recovery.py) |
| `tests/test_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_catalogue.py) |
| `tests/test_curated_evidence_rules.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_curated_evidence_rules.py) |
| `tests/test_demo_otp.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_demo_otp.py) |
| `tests/test_discovery.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_discovery.py) |
| `tests/test_discovery_source_policy.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_discovery_source_policy.py) |
| `tests/test_district_source_recovery.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_district_source_recovery.py) |
| `tests/test_eligibility.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_eligibility.py) |
| `tests/test_eligibility_review.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_eligibility_review.py) |
| `tests/test_eligibility_service.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_eligibility_service.py) |
| `tests/test_enrich_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_enrich_catalogue.py) |
| `tests/test_evidence_guided_recovery.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_evidence_guided_recovery.py) |
| `tests/test_grouped_eligibility.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_grouped_eligibility.py) |
| `tests/test_hf_backlog_postgres.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_hf_backlog_postgres.py) |
| `tests/test_hf_first_pass.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_hf_first_pass.py) |
| `tests/test_hf_national_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_hf_national_catalogue.py) |
| `tests/test_hf_state_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_hf_state_catalogue.py) |
| `tests/test_hybrid_search.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_hybrid_search.py) |
| `tests/test_import_hf_bihar.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_import_hf_bihar.py) |
| `tests/test_legacy_handbook_layout.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_legacy_handbook_layout.py) |
| `tests/test_mitra_api_integration.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_mitra_api_integration.py) |
| `tests/test_mitra_assistant.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_mitra_assistant.py) |
| `tests/test_mitra_farmer_profile.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_mitra_farmer_profile.py) |
| `tests/test_mitra_guide.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_mitra_guide.py) |
| `tests/test_mitra_retry.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_mitra_retry.py) |
| `tests/test_mitra_workspace.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_mitra_workspace.py) |
| `tests/test_multi_model_api.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_multi_model_api.py) |
| `tests/test_multi_model_router.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_multi_model_router.py) |
| `tests/test_nationwide_scope_aliases.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_nationwide_scope_aliases.py) |
| `tests/test_normalize_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_normalize_catalogue.py) |
| `tests/test_normalized_api.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_normalized_api.py) |
| `tests/test_official_web_search.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_official_web_search.py) |
| `tests/test_pdf_hindi_review.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_pdf_hindi_review.py) |
| `tests/test_profile_recommendations.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_profile_recommendations.py) |
| `tests/test_public_catalogue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_public_catalogue.py) |
| `tests/test_publish_bihar_reviews.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_publish_bihar_reviews.py) |
| `tests/test_recommendation.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_recommendation.py) |
| `tests/test_release_revision.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_release_revision.py) |
| `tests/test_review_queue.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_review_queue.py) |
| `tests/test_reviewed_documents.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_reviewed_documents.py) |
| `tests/test_reviewed_eligibility.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_reviewed_eligibility.py) |
| `tests/test_robots_response.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_robots_response.py) |
| `tests/test_scheme_language_routing.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_scheme_language_routing.py) |
| `tests/test_scheme_quote_refs.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_scheme_quote_refs.py) |
| `tests/test_scheme_source_context.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_scheme_source_context.py) |
| `tests/test_scope_diagnostics.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_scope_diagnostics.py) |
| `tests/test_scoped_geography_hints.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_scoped_geography_hints.py) |
| `tests/test_smart_retrieval.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_smart_retrieval.py) |
| `tests/test_source_expansion.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_source_expansion.py) |
| `tests/test_source_failures.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_source_failures.py) |
| `tests/test_source_intelligence.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_source_intelligence.py) |
| `tests/test_state_handbook_review.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_state_handbook_review.py) |
| `tests/test_structured_mp_evidence.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_structured_mp_evidence.py) |
| `tests/test_transient_batch_resume.py` | [Open](https://github.com/naveenmohanka/JanSahayak/blob/4fe0a90eab92540ba014a169c47ed13cdd698a9c/tests/test_transient_batch_resume.py) |

</details>
