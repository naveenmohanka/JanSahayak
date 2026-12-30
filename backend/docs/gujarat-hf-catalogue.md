# Gujarat catalogue expansion

The pinned SmartDuke Technologies Indian Government Schemes 2025 CSV is treated
as a lead index (uploader declares CC BY 4.0), not a current official authority.
The snapshot contains 636 Gujarat rows. State hints and raw field claims remain
private candidate metadata. The import deduplicates existing canonical IDs and
potential name aliases without replacing prior attempts or verified facts.
Unverified scope is never used as public eligibility evidence.

Run offline: `python -m scripts.hf_state_catalogue --state Gujarat --csv /path/to/Schemes.csv`.
Production uses the pinned CSV checksum, the restricted catalogue_ingest role,
and the checked-in review pack. Staging and publication occur in one transaction;
the existing persistence layer writes in batches of at most 100. Re-running is
idempotent. No mobile update is needed for catalogue content.

The initial reviews are independent summaries of Gujarat WCD initiative pages
checked 2026-12-28. Each includes scheme-specific official information, source
attribution, geographic restrictions and practical application guidance. An
unlisted document checklist remains unknown; no document requirement or deadline
is inferred from dataset text. None of these reviews verifies a currently open
application window; personal eligibility stays manual. Doodh Sanjivani spelling
variants are reviewed aliases, not separate verified benefits.

## Source policy

- myScheme URLs from the dataset are user navigation only. Automated requests
  remain blocked, including previously saved URLs.
- Gujarat WCD and Mari Yojana source automation is not approved: access terms
  and/or robots policy have not been established. No automated calls are enabled.
- Gujarat SJE publishes a copyright policy requiring prior permission; it is
  expressly held from automated access. Policy:
  https://sje.gujarat.gov.in/ (Copyright Policy). Do not link its scheme pages in
  the reviewed pack without permission.
- The Gujarat exact-host/path allowlist is initially empty. Future approved
  entries need reviewed permission evidence; runtime robots and TLS checks
  remain mandatory. The candidate scheduler will use allowed hints without
  restaging. No unapproved URL or provider call is scheduled for HF leads.

Remaining work: independent verification of other distinct leads, conflict
resolution and refreshed source evidence. This is not a claim that 636 schemes
are verified, unique or currently accepting applications.

## Second review batch (2026-12-28)

15 additional reviewed catalogue records: eight construction-worker welfare
programme entries, three education/insurance entries, and four distinct
manufacturing MSME incentive components under the 2022 Aatmanirbhar Gujarat
policy. Industrial components are not claimed as separate parent programmes.
The first eight records are retained unchanged on re-publication.

Evidence: the Gujarat BOCW Welfare Board's scheme sheets and official scheme
index, government UMANG scheme detail (corroborated by the board index), the
2025 CAG audit of construction-worker welfare (historical coverage, not current
meal prices), MYSY and KCG official student instructions, the state assembly's
2026 report, and the Industries Commissionerate's programme brochure and
application forms. Draft SGST/EPF guidelines are explicitly provisional; the
current final claim checklist and application window have not been verified.
The Vidhyadeep accident-insurance amount uses the newer assembly report, not
the previous state handbook's historical amount.

A useful next research index is the Gujarat WCD-hosted cross-department scheme
handbook (2023). It includes benefit, eligibility, documents and implementing
office fields, but is a historical document and is not sufficient alone for
current-scheme verification. No new automated portal fetches are authorized
by this batch. In particular, no link to DD News is published because its
hyperlink policy requires advance permission. Inaccessible source PDFs and
unclear or inconsistent current rules are left pending instead of being
published with guesses.
