# Autonomous candidate recovery: evidence-first queue and bounded follow-up

## Observed bottleneck

A read-only public catalogue snapshot on December 27, 2026 while the scheduled
[autonomous run 52095810945](https://github.com/naveenmohanka/JanSahayak/actions/runs/52095810945)
was still in progress showed 45 current schemes, up from the previously confirmed
37. The snapshot was paginated while records were changing: 1,575 candidate
records were reported on the first page; 1,574 distinct candidate IDs were
collected, plus 33 NEEDS_REVIEW rows. Of the 1,574 candidate rows, 1,554 had
a scheme-detail reference, 20 had only an index reference, 40 contained
application steps, none had required documents populated, and none contained
both benefits and eligibility evidence. These are not verified schemes.

The old priority score required both benefits and eligibility evidence, so that
signal did not distinguish any of these candidates. The old HTML research pass
also truncated text and links in document order (including long menus), and
only followed one link selected by the model. These are concrete pipeline
limitations, not proof of the cause of every previous rejection.

## Change

- Prefer individually populated information fields and direct, permitted detail
  references as queue signals. Keep a portion for old candidates, reserve
  verified refreshes, retain cooldowns, and diversify publishers and titles.
  Report newly verified records separately from successful refreshes (neither
  count is itself the number currently open for applications).
- Do not spend AI calls on exact placeholder titles or candidates with no
  permitted source. Report skips; do not delete or reclassify these records.
- Prioritize a substantial candidate-related main HTML region when available.
  Rank actual candidate-title and relevant main-content guideline links above
  navigation. Preserve original visible words and complete source URLs. Bound
  document nesting and link payloads.
- Try at most **three distinct official source requests per candidate** (instead
  of two). Use recorded official detail references or real links from fetched
  pages; never generate URLs. Maintain the existing TLS, robots and source-hold
  checks from PR #94.
- Each candidate must still satisfy the original deterministic quote, identity,
  geography and core-evidence gates on **one document**, followed by independent
  AI approval. Do not combine partial evidence across pages; a reviewer rejection
  stops the attempt. No changes to validation, duplicate policy, dates or
  historical/active status, eligibility rules, database schema or provider limits.

## Read-only queue replay (not a live approval test)

The public API does not expose private analysis timestamps. To isolate scheduling
priority, replay was performed with all timestamps treated as due, on 1,604
unique DISC-prefixed unverified IDs from the public snapshot. No scheme URLs
were fetched in the replay and no model calls or database writes were made.

| Batch | Old priority: records with application steps | New priority: records with application steps | Old/new distinct hosts |
|---|---:|---:|---:|
| 10 | 0 | 8 | 10 / 10 |
| 100 | 6 | 10 | 64 / 83 |

29 exact placeholder titles were skipped in the replay. The evidence signals are
not proof of correctness and may change after a real fetch. Actual queue due
dates, provider budget, source permission, content and approval yields will
differ. Up to three requests can increase model usage and wall time for difficult
candidates; existing batch and provider circuit-breaker settings remain unchanged.

## Rollout

This change depends on PR #94 (source access controls). Review the recovery
diff separately, merge #94 first, then review/rebase this PR if necessary.
Only after approval update main's autonomous checkout pin to the integrated
backend commit, perform a bounded 10-candidate run, and measure outcome
categories and user-visible verified/current counts before expanding the batch.
No production merge, deployment, workflow pin change, or model calls are part of
this patch.
