# Source-verified partial eligibility packs

The daily evidence extraction workflow remains review-only. It cannot write or activate rules. The version-controlled `data/reviewed_eligibility.json` is the separate rule review boundary. A pack records the exact curated scheme identity, government HTTPS source, verification date, source section, paraphrased evidence, explicit Boolean conditions, and unresolved verification requirements.

## Workflow

1. Examine official evidence and current scheme scope, including exceptions; do not use discovery listings or extracted snippets as the sole basis.
2. Add a source-linked pack only for an active curated scheme without existing rules. Use questions with explicit Boolean answers, not identity numbers, and only necessary conditions valid across the scheme's scope.
3. Leave a mandatory manual check for omitted or variable requirements. All Boolean answers matching still returns UNKNOWN, not ELIGIBLE. A confirmed failed condition produces NOT_ELIGIBLE for the screened rule; the official authority makes the final decision.
4. Run CI and review the Git diff before merging. Source changes or a scope mismatch require a new review. Removing a pack disables its screen on the next delivery; no database migration is needed.
5. Live smoke-test both detail and recommendation endpoints. The database's original records are unchanged; matching active normalized rows are hydrated at read time, never overwritten.

Initial packs: PMAY-U 2.0 (house ownership and previous allotment), PMKVY 4.0 (nationality and possession of valid Aadhaar; no Aadhaar number), Bihar KYP (matriculation). Age, income, geography/vertical and other requirements are not guessed. These are partial screens, not completed or government-approved eligibility determinations. No automatic promotion of discovery candidates is implemented.
