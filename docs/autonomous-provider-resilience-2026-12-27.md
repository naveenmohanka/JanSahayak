# Catalogue agent: bounded transient retries and safe diagnostics

## Production evidence (before this patch)

Autonomous [scheduled run 52095810945](https://github.com/naveenmohanka/JanSahayak/actions/runs/52095810945)
completed successfully on the existing pinned backend commit `779636b8`. Its
worker reported 100 queued, 82 processed, 22 approved, 18 deferred and three
`provider_unavailable` outcomes. The live current catalogue after the run was
59, versus 37 before it. This is the existing deployed worker's result, not
the new candidate selection or resilience changes.

The owner authorized a **read-only** inspection of the JanSahayak Render runtime
logs. Matching sanitized messages:

| UTC timestamp, 2026-12-27 | Stage | Exception | Provider HTTP status |
|---|---|---|---:|
| 10:38:03.694948593 | verify | ClientError | 429 |
| 10:40:07.615038727 | extract | ServerError | 503 |
| 10:43:48.279366723 | extract | ServerError | 503 |
| 10:46:26.999194835 | extract | ServerError | 503 |

These establish that the backend observed provider 503 and 429 responses.
They do not identify the provider's internal cause or remaining daily quota.
The previous worker retried only 429 (fixed three-second delay), discarded error
categories, and stopped after three cumulative provider failures. The deployed
backend also converted non-429 provider errors into generic HTTP 502.

## Fix

- Authenticated backend returns allowlisted failure kind and upstream HTTP
  status. A genuine provider 503 becomes transient, exhausted rate limit stays
  429, busy semaphore is separately identified, provider configuration errors
  and candidate-specific request rejects stay distinct. No provider response
  body, token, API key, or user/scheme payload is logged.
- Set Google SDK HTTP timeout to 70 seconds and SDK attempts to one, so the
  worker owns the retry policy instead of stacking SDK and worker retries.
- Worker retries an explicit transient error or busy/rate-limit HTTP response
  once, honoring a numeric or HTTP-date Retry-After. For a delay over 20 seconds,
  do not retry or shorten it; stop the batch and retain the delay. Ambiguous
  transport timeouts, invalid responses and permanent request/configuration
  errors are not replayed.
- Stop immediately on unresolved rate limit, authorization/configuration/OIDC
  failure, or a long server cooldown; stop after three consecutive or six total
  failed provider calls at the candidate level. Separate bounded retry allowance
  per run (3–20; depends on batch limit), including retries that succeed. Existing
  maximum batch size, single worker, original time budget and independent
  verification are unchanged. Time budget remains checked between candidates.
- Retryable failed candidate attempts become eligible again after at least 24
  hours (or a longer Retry-After). Other cooldowns and classification gates stay
  intact. Preserve verified facts and dates on failures.
- Persist structured per-candidate diagnostic metadata and report stop reason,
  retries, recovered calls, final failure kinds, source failure host/type/status,
  and readiness failure even when the worker exits before connecting to DB.
- Legacy backend responses remain supported: generic 502/503 are treated as a
  single bounded transient retry; unknown 429 conservatively stops if the retry
  fails. Full classification requires deployment of the new backend first.

## Rollout

Stacked on PR #94 (source policy) and #95 (candidate recovery). Review/merge those
first. The new PR targets the backend branch for normal CI. After approval,
deploy the integrated backend on Render, then update main autonomous workflow
checkout pin and observe a 10-candidate run. Do not change provider/API quotas,
models, auth, secrets, batch limits, or validation to force approvals. Real
provider availability and approval changes cannot be verified through mocked
tests; 503 might still persist. No deployment or workflow mutation was made here.
