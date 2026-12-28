# State handbook and export review

This offline tool groups state dataset leads by government publisher, and can extract scheme-labelled sections from an authorized local handbook PDF or ingest an official structured export. One document can supply candidate evidence for many schemes. It **never requests a government website**, invokes a model, connects to the database, changes eligibility, or publishes a scheme. The existing two-pass official-source verifier and reviewed publication checks remain unchanged.

## Run
Use the pinned SmartDuke CSV already used by the state importer; its SHA-256 is checked. Install backend dependencies and Poppler/prlimit for PDF mode. Run from the backend root:

    python -m scripts.state_handbook_review --state Gujarat --csv /path/Schemes.csv --out private-queue.json

Once an authorized official document is available:

    python -m scripts.state_handbook_review --state Gujarat --csv /path/Schemes.csv --pdf /path/handbook.pdf --source-url HTTPS_OFFICIAL_DOCUMENT_URL --source-date YYYY-MM-DD --out handbook-queue.json

Alternatively pass `--export /path/authorized-export.json` instead of `--pdf`. The JSON export is an array of records with string `id`, `title`, optional `official_url`, and `fields` containing literal source values keyed by `description`, `scope`, `eligibility`, `benefits`, `documents`, `form`, `department`, `application`, `link`, `office`, or `deadline`. Do not supply model-generated facts as official evidence. Record the source's real document date, not today's download date.

The output is a local, private research artifact: source batches, pending slugs, extracted fields, page or record locators, and document hash. Exact names and phonetic Gujarati-English suggestions are **not verified identity**, and matches may miss translated names. The parser is for text PDFs; a scanned PDF or layout mismatch may result in no detected sections. Check detected section counts and source pages before using the evidence. No auto-publishing from historic documents, no automatic requests to restricted or unapproved sources, no inferred deadlines. Use independent, current official corroboration and the existing validation/review-pack publication path. Keep the queue and source documents out of GitHub unless reuse is authorized.

## Initial Gujarat queue audit (2026-12-28)

- Pinned HF Gujarat rows: 636; existing manual review-pack entries: 23.
- Outside the review pack: 613; not a count of confirmed distinct active schemes.
- 555 have a trusted HTTPS government hint not on an explicit hold, but automated access is not approved by this report; 50 are on policy hold; 8 lack a trusted HTTPS hint.
- The largest hint groups include Mari Yojana (144) and state agriculture/industry portals. A hint may be a generic portal, not a scheme-detail page.
- The state WCD handbook was indexed in public search, but the PDF could not be downloaded in the execution environment. No actual handbook sections were parsed; no additional schemes verified or published. An authorized local PDF/export is the next input needed to test real cross-language coverage.
