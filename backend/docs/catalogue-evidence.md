# Catalogue evidence pack

The manual audit checks published claims, not whether the application window
is open. The retrieval challenge evaluates ranking, not user eligibility.

## Generate evidence

Run the **Catalogue evidence pack** workflow in GitHub Actions. It uses the
public JanSahayak API (no API or database secrets) and the versioned bundled
catalogue for retrieval. Download the catalogue-evidence artifact.

- `scheme-audit.csv`: up to 20 public verified records, prioritized for Bihar
  student schemes and then diverse state/category records. Missing claims are
  Unknown. For each eligibility, benefits, documents, dates and link column,
  check the official source and enter correct, wrong or unknown in the
  corresponding judgment column. Leave unreviewed cells blank. Add notes with
  exact discrepancies. This deliberate sample is not representative of India.
- `catalogue-snapshot.json`: count and time returned by the public API. The
  API may serve its bundled fallback when the database is unavailable; this
  is not a direct production database count.
- `retrieval-labels.json`: 40 synthetic English, Hindi, Hinglish and typo
  questions, including irrelevant requests; no real user data. Set relevant
  to canonical scheme IDs you consider appropriate for each query, or [] if
  none should be returned. null means unlabelled, not a negative example.
- `retrieval-results.json`: observed top three IDs and names for all queries.
  Positive-case hit/recall/MRR and negative-case accuracy are calculated only
  after labels exist; until then they are null. A result is not eligibility.

From the backend directory, after filling judgments and labels:

```sh
python -m scripts.catalogue_audit report scheme-audit.csv
python -m scripts.retrieval_challenge --cases retrieval-labels.json --output scored.json
```

The report exits non-zero for wrong audit fields or unsafe retrieval records,
respectively. Neither tool publishes, deletes, nor changes scheme records.
