# Bihar DBT pilot

The [registered scheme index](https://dbt.bihar.gov.in/wp/SchemeList.aspx)
is a discovery source. A registry update date is not an application deadline.
No eligibility, benefits, state scope or active status is inferred from a row.

## Access and reuse

The current Bihar source policy has no approved sources. Obtain and record
permission or applicable terms covering automated access and reuse of the
specific registry and each detail source. Record the evidence URL, review date,
allowed paths and exact URLs in `data/hf_bihar_source_policy.json`.
Robots and TLS checks remain in force. A public .gov.in page or Excel button
alone does not establish permission. The pilot returns `policy_hold` without
network requests or database writes while the registry is unapproved.

## Operation

From the backend root:

```sh
python -m scripts.import_bihar_dbt --collect
python -m scripts.import_bihar_dbt authorized-review.json
```

An authorized review JSON can be produced with `scripts.collect_bihar_dbt`.
For a reviewed source, `--collect --apply` stages candidates through the
restricted catalogue writer. The scheduled source-discovery window runs this
command. Repeated imports skip existing IDs to preserve review evidence.
The optional `--detail-links` file maps DBT codes to reviewed official detail
URLs. Only policy-approved links are accepted.

The official source finder searches explicitly approved detail URLs for matching
titles. The autonomous worker validates source identity, scope and evidence
before publication. Missing links remain pending. Neither this pilot nor the
registry alone verifies or publishes any scheme. Source approvals, database
access, and a successful live worker run are still required.
