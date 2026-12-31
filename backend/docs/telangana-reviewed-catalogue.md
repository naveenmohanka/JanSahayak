# Telangana reviewed starter catalogue

The four state schemes in this batch are Rythu Bharosa, Rythu Bima,
Gruha Jyothi and Rajiv Aarogyasri. The Government of Telangana's
[2026 Socio Economic Outlook](https://www.telangana.gov.in/wp-content/uploads/2026/08/Socio-Economic-Outlook-2026.pdf)
is the source for the programme descriptions. Section 5.8 covers the
agriculture programmes, section 8.2 covers Gruha Jyothi, and the health
chapter covers Rajiv Aarogyasri. The catalogue links the source and
paraphrases its facts.

The [state portal copyright policy](https://www.telangana.gov.in/website-policies/copyright-policy/)
describes attributed reuse of site material, with exceptions for third-party
content. The page also displays multiple policy categories, and the terms
page could not be verified. This batch uses independently worded factual
summaries of the state report. It grants no permission for automated crawling.
No Telangana source is enabled for the automated collector.

Programme existence does not establish that applications are open. The
records have no claimed application window, online application URL, fixed
document checklist or automatic eligibility decision. Users are directed
to the relevant department for current instructions. Review these details
against current notifications before extending the pack.

## Publication

The bundled catalogue is available for local fallback. A database-backed
deployment needs the reviewed records in the normalized catalogue too.
From the backend directory, validate without connecting to a database:

    python -m scripts.publish_telangana_reviewed
    python -m pytest -q tests/test_publish_telangana_reviewed.py

After review and merge, an authorized maintainer can run the
**Publish reviewed Telangana schemes** workflow on main. It requires the
existing `CATALOGUE_INGEST_URL` secret and writes only the four reviewed IDs.
It serializes writes with the catalogue lock, checks the database role,
skips existing identities and possible verified duplicates, and aborts on
ID collisions. It does not replace existing records. Review the published and
skipped IDs in the workflow log and verify the app's Telangana filter against
the deployed API. No publication occurs on push.
