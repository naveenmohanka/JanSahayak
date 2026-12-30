# Automated eligibility evidence review

The daily evidence review scans a rotating bounded batch of public official HTTPS
HTML detail pages and PDF guidelines. It prioritizes active curated schemes without rules, and reserves
a separate batch for discovery listings. Duplicate URLs are fetched only once
within a run. Robots policy, per-host throttling, size limits and same-host
HTTPS redirects apply. Non-PDF office documents, shared index and budget URLs are not used
for rule proposals. PDF retrieval requires available Poppler and Linux prlimit;
scanned PDFs without extractable text remain manual.

Run from the backend root:

```sh
python -m scripts.extract_eligibility_review --feed directory.json --out eligibility-review.json
```

The default per-day budget is 8 curated URLs and 24 discovery URLs, with up to
four PDF slots reserved in each batch when available (within, not on top of, that budget). The
rotating selection is deterministic by calendar day for a stable feed; changing
feeds may shift the order. This is not a full daily rescan of every listing.

Artifacts contain exact visible evidence blocks from explicit eligibility headings
only when page title/H1 or the first two PDF pages identify exactly one target
scheme. PDF evidence cites the original page number, page text digest and PDF
byte digest; scanning is limited to the first 60 pages, 8 MiB PDF and 2 MiB text.
Subprocess limits bound CPU, memory and output. English and Hindi age and explicit
currency income comparisons may produce narrow candidate fragments. Complex
wording receives review tags; it is not evaluated or interpreted automatically. Each proposal has a source
URL, evidence quote, stable ID, fetched timestamp, page content digest and
NEEDS_REVIEW status. Unmatched, ambiguous, inaccessible and unsupported pages
are counted without guessing. No database or production eligibility code is
modified by this command.

A reviewer must confirm the official current source, identity, population,
jurisdiction, units, all/any logic, exceptions and omissions. Then, separately,
add the approved evidence-backed curated rules with regression tests. No
proposal is an eligibility verdict, and extraction never promotes a listing.
Exact patterns are intentionally conservative: scanned PDFs, tables, complex
conditional logic and unsupported languages still require manual verification.
PDF rule fragments come only from explicit eligibility headings on the same
physical page. When no such block is available, page-cited eligibility mentions
are labelled context-only; they cannot produce proposals. This is particularly
important for documents covering multiple sub-schemes. No evidence block
establishes all eligibility conditions on its own.
