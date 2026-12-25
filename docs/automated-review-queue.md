# Daily review queue

The evidence review job remains separate from catalogue ingestion and eligibility activation. It consumes the last published public listing feed and bounded official HTML/PDF evidence. It builds a priority-sorted review artifact, plus a data-only state artifact for the next successful main run.

- P0: extracted evidence changed for a curated scheme.
- P1: curated title collision, curated eligibility evidence, or changed discovery evidence.
- P2: other exact title collisions, discovery evidence, or a curated page that needs rechecking.
- P3: new/changed/missing listing observations, index errors and other page rechecks.

Exact Unicode name matching preserves Hindi combining marks and includes curated titles and existing explicit alias names. A collision is not a duplicate identity determination; no merge, deletion, activation, or eligibility change occurs. The initial baseline is not counted as new listings. Listing metadata changes ignore the discovery first/seen timestamps. A failed fetch or unconfirmed title never replaces a previous successful evidence fingerprint. Evidence changes reflect extracted content, not confirmed official policy changes; bounded extraction may omit revisions. Source page monitoring reserves two of the existing eight curated fetch slots for rotating previously cited sources, including source-verified partial screens. The discovery budget is unchanged.

State stores the feed metadata snapshot, successful evidence hashes, and up to 500 change events during a 30-day review window, prioritized by urgency and recency. The artifact reports overflow. It does not contain user profiles, credentials, or private data. If the prior artifact is unavailable (first run or retention expiry), the next run creates a new baseline without asserting new or changed listings. Malformed or older snapshots fail rather than reset history.

Run locally with `python -m scripts.build_review_queue --feed directory.json --review eligibility-review.json --out review-queue.json --state-out review-state.json`; pass `--previous prior-review-state.json` on repeat. The daily workflow uploads both artifacts and prints counts. The previous eligibility-evidence artifact contains the actual extraction evidence. Review changes in official sources and use a separate Git-reviewed rule pack before activating eligibility rules.
