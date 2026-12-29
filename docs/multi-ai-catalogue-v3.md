# Catalogue multi-AI router v3

The existing authenticated catalogue endpoint supports an opt-in five-route
backend, without changing Ask Mitra, source access, validation, duplicate
checking, publication rules, daily candidate limit, or the existing default
Gemini configuration. No new provider is enabled by deploying the code.

## Priority and limits

1. Gemini 4 Hydrogen (`gemini-4-hydrogen`)
2. Gemini 3.5 Flash-Lite (`gemini-3.5-flash-lite`)
3. Groq GPT-OSS 120B (`openai/gpt-oss-120b`)
4. Cloudflare GPT-OSS 120B (`@cf/openai/gpt-oss-120b`)
5. An individually evaluated, pinned OpenRouter `:free` model.

Extract uses the fixed order. Independent review prefers a different known
model family if available. A negative verdict, candidate rejection or ambiguous
transport error is not retried with another model to seek a favorable verdict.
All providers receive only public-source catalogue evidence, not Mitra profiles.
The router proactively observes conservative rolling 5/15 RPM caps for the two
confirmed Gemini models, respects Retry-After, checks model-specific Gemini quota evidence
before retrying another Gemini model, and pauses the entire Gemini provider when
quota scope is unknown or shared. Cooldowns are passed in safe allowlisted
metadata and checkpointed in the existing candidate records, preserving waits
across jobs/restarts. Requests are sequential and bounded, with no SDK retries
or OpenRouter paid fallback. Large documents may skip Groq's comparatively
small free token budget, never silently truncate evidence. For Groq extraction
from Devanagari sources, request-local sentence IDs allow the model to select
exact source quotes without retyping Hindi characters. The adapter resolves only
known IDs in factual-evidence fields to the original literal text. It never
fuzzy-matches quotes, changes geography or application data, or bypasses the
existing deterministic gates and independent reviewer. The original payload is
retained when markers would exceed the conservative free input budget.

## Secure staged activation

1. Verify each project's free/unbilled plan and production/development terms.
   Do not enable billing or auto top-ups. A key alone cannot prove free billing.
   Gemini: confirm Google AI Studio project billing and rate-limit dashboards.
2. Set **only** confirmed provider IDs in `SCHEME_AGENT_FREE_PROVIDERS`.
   Comma-separated IDs: `gemini,groq,cloudflare,openrouter`.
   Configure secrets via environment variables, never in source, workflow logs,
   AI prompts, or public chat:
   - `SCHEME_GEMINI_API_KEY` (dedicated to V3; leave existing `GEMINI_API_KEY` and Mitra settings unchanged)
   - `GROQ_API_KEY`
   - `CLOUDFLARE_ACCOUNT_ID`, `CLOUDFLARE_AI_TOKEN` (Workers AI permission)
   - `OPENROUTER_API_KEY`, `SCHEME_OPENROUTER_MODEL` (exact `:free` model ID).
3. From a secure backend environment with those credentials, run the bounded,
   synthetic English/Hindi extraction and adversarial review smoke test:
   `python -m scripts.evaluate_model_route --route gemini_hydrogen --confirm-free`.
   Repeat for `gemini_flash_lite`, `groq_gpt_oss`, `cloudflare_gpt_oss`,
   `openrouter_free`. Each smoke test uses at most six real requests and no DB
   writes. Gemini smoke tests pace calls conservatively according to the confirmed free
   per-minute limits. Gemini 4 Hydrogen uses LOW thinking for extraction and
   review; Flash-Lite uses MINIMAL extraction and LOW review. Both allow
   4096 review-output tokens including thinking. These settings reduce
   avoidable latency but cannot guarantee provider availability. The evaluator
   reports the language, exact failed step and timed request without exposing
   keys or source text. Evidence-gate failures also report missing core-field names. If a provider returns 503/504, stop rather than repeatedly
   consuming quota; wait for recovery or test another confirmed free provider.
   A failed or rate-limited route must not be marked tested. A smoke
   pass checks the API contract, not full real-world accuracy. Follow with a
   bounded labelled public-source comparison before enabling any route.
4. Add only successfully evaluated route IDs to
   `SCHEME_AGENT_TESTED_ROUTES` (comma separated). Set
   `SCHEME_AGENT_V3_ENABLED=true` only now. Without this flag legacy mode is
   unchanged; with it, no unconfirmed or untested provider is selected.
5. Verify production readiness, run a bounded catalogue batch, inspect
   `model_routes`, actual precision and published counts. Keep the 500-attempt
   daily cap. Zero cost depends on operator-confirmed account billing settings.
   Do not activate free credits which forbid actual deployed usage, rotate
   accounts to evade limits, or switch to paid plans.
6. To rollback, remove or set `SCHEME_AGENT_V3_ENABLED=false` (legacy route
   restored; prior legacy quotas and billing still apply).

Reporting includes each attempted route's successful responses, error kinds,
total processing time, extraction/verification responses, and actual verified
publications. Approval counts are not a measured model accuracy score;
ground truth is needed to assess accuracy.

Provider references:
- https://aistudio.google.com/docs/pricing
- https://aistudio.google.com/docs/rate-limits
- https://console.groq.com/docs/rate-limits
- https://developers.cloudflare.com/workers-ai/configuration/open-ai-compatibility/
- https://developers.cloudflare.com/workers-ai/platform/pricing/
- https://openrouter.ai/docs/guides/routing/model-variants/free

## Language-aware extraction

V3 prefers Groq for substantial English text and Gemini Helium for supported
Indian scripts when Helium is enabled and tested. Devanagari is a script, so
Hindi and Marathi may share the route. Mixed or uncertain text retains the
existing priority. Other tested routes remain available for provider failure.
Independent review retains its different-family preference and evidence gates.

Helium is opt-in with SCHEME_AGENT_ENABLE_HELIUM=true, a confirmed free Gemini
project and SCHEME_AGENT_TESTED_ROUTES including gemini_helium. For a local
evaluation set SCHEME_AGENT_ENABLE_HELIUM=true and run the existing evaluator
with --route gemini_helium --confirm-free. Confirm account-specific quota and
billing first. The conservative initial RPM cap is 5. Existing route summaries
include extraction script and elapsed time. These are operational measurements,
not labelled accuracy scores. Regional quality still needs representative
labelled evaluation before activation.
