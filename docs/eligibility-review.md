# Automated eligibility evidence review

The daily evidence review scans a rotating bounded batch of public official HTTPS
detail pages. It prioritizes active curated schemes without rules, and reserves
a separate batch for discovery listings. Duplicate URLs are fetched only once
within a run. Robots policy, per-host throttling, size limits and same-host
HTTPS redirects apply. PDF, document, shared index and budget URLs are not used
for automatic rule proposals.

Run from the backend root:

```sh
python -m scripts.extract_eligibility_review --feed directory.json --out eligibility-review.json
```

The default per-day budget is 8 curated URLs and 24 discovery URLs. The
rotating selection is deterministic by calendar day for a stable feed; changing
feeds may shift the order. This is not a full daily rescan of every listing.

Artifacts contain exact visible evidence blocks from explicit eligibility headings
only when a page title or H1 identifies exactly one target scheme. They may
include narrow proposed age or income comparisons. Each proposal has a source
URL, evidence quote, stable ID, fetched timestamp, page content digest and
NEEDS_REVIEW status. Unmatched, ambiguous, inaccessible and unsupported pages
are counted without guessing. No database or production eligibility code is
modified by this command.

A reviewer must confirm the official current source, identity, population,
jurisdiction, units, all/any logic, exceptions and omissions. Then, separately,
add the approved evidence-backed curated rules with regression tests. No
proposal is an eligibility verdict, and extraction never promotes a listing.
HTML-only exact patterns are intentionally conservative: PDFs, tables,
conditional logic and most Hindi text require a separate reviewed adapter.
