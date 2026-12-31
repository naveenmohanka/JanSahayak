# Odisha reviewed starter catalogue

This batch stages Subhadra Yojana, MAMATA-PMMVY and Madhu Babu Pension
Yojana using manually reviewed government sources. Each record links its
department's page or guideline and identifies the department. Information is
paraphrased. The Subhadra guidelines are from 2024 and the pension compilation
contains amendments, including a January 2025 payment notification. Check
subsequent notices before making individual decisions.

The WCD and SSEPD websites display a CC BY 4.0 notice. WCD's website policy
also asks for permission for reproduction and excludes third-party material.
This batch uses factual summaries with attribution and links. It does not
enable automated requests to either department or reproduce document text.

MAMATA-PMMVY is Odisha's joint implementation, distinct from the national
PMMVY entry. Eligibility is assessed manually. The catalogue does not assert
that intake is open or that a user qualifies. The application portal link
for Subhadra is informational and does not establish current intake.

## Publish

From the backend directory, run `python -m scripts.publish_odisha_reviewed`
for an offline validation. After review and merge, an authorized maintainer
can run **Publish reviewed Odisha schemes** on main. The workflow requires
the existing `CATALOGUE_INGEST_URL` secret and writes only the three reviewed
IDs under the catalogue lock. Existing records and possible verified
duplicates are skipped. An ID collision aborts publication. Inspect the
workflow report and verify the deployed API's Odisha filter afterward.
The pack is published to the normalized database catalogue only. The app will
show the records after publication and a successful API refresh. The bundled
fallback does not include this pack. No database write occurs on push or pull request.
