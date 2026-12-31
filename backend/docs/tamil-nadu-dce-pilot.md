# Tamil Nadu DCE scholarship pilot

The [Directorate of Collegiate Education scholarship directory](https://tndce.tn.gov.in/Home/scholarship)
is a scoped research source. The [website policy](https://tndce.tn.gov.in/Home/privacy_policies)
permits accurate, attributed reproduction and excludes third-party material.
The [terms](https://tndce.tn.gov.in/Home/terms_conditions) distinguish external content.
The robots endpoint returned 404 during review. Runtime checks still enforce
robots, HTTPS, exact URL scope, throttling, and redirect restrictions.

The directory contained 16 table rows on review. Three named DCE as provider.
The pilot accepts only those provider labels, matches complete normalized titles,
and isolates the matching row before extraction. Provider attribution is a
screening hint, not proof of ownership. Exclude third-party rows and review any
separately copyrighted documents before adding other sources.

The existing source finder attaches a research link to matching Tamil Nadu
candidates. The normal evidence and reviewer gates decide publication. The
directory does not establish a current application window or required documents
for every scheme. Missing fields remain unknown. No live database writes or
deployment were performed during this pilot.

## One-time reviewed import

The import uses the pinned DCE row extract in
`data/tamil_nadu_dce_evidence.json`. Its full-page digest records the official
response fetched through the guarded reader on the review date. The import
checks the extract digest and matches every claim to the reviewed row. It does
not fetch the site from GitHub Actions. The default CLI mode still checks the
live source and its access rules. Re-review the source and update the evidence
and digest before importing additional or changed rows.
