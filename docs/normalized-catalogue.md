# Normalized catalogue

The normalized tables are additive. Existing `schemes`, `candidates`, `collection_runs`, and the Android-compatible `/catalogue` contract remain intact.

## Apply the migration

Apply `db/migrations/001_normalized_catalogue.sql` once in the Supabase SQL editor as the database owner, after the existing `db/catalogue.sql` and role setup. It creates normalized records, aliases, source provenance, immutable prior versions, run statistics, and indexes. The migration does not update or delete existing rows.

The migration enables row-level security. It grants the existing `catalogue_reader` read access to normalized scheme, alias, and source rows. The existing `catalogue_ingest` role gets the writes needed for normalization and version history. If either role does not exist, create it with the existing private role setup before applying this migration.

## Preview and apply

From the backend root, preview the current public feed:

```powershell
python -m scripts.normalize_catalogue --feed directory.json --out normalized-preview.json
```

Preview a collector report instead:

```powershell
python -m scripts.normalize_catalogue --report scheme-review.json --out normalized-preview.json
```

The preview writes no database data. It identifies same-name candidates for review and only merges names listed in `data/scheme_aliases.json`. Publishing location is provenance only; candidates have unknown eligibility geography until an official scheme source establishes it.

After reviewing the preview and applying the migration, set `CATALOGUE_INGEST_URL` only in a trusted backend environment. Enrich a bounded set of official pages and apply the accumulated feed:

```powershell
python -m scripts.enrich_catalogue --report directory.json --out enriched-directory.json --limit 20
python -m scripts.normalize_catalogue --feed enriched-directory.json --apply
```

The command upserts changed records, advances their version, stores the old JSON in `scheme_versions`, refreshes source sightings, and never deletes records missing from a run. It does not promote discovery candidates to `VERIFIED_SCHEME`.

## API

The existing `GET /catalogue` response is unchanged. The normalized API uses bounded pagination:

```http
GET /v2/schemes?limit=25&offset=0&q=scholarship&category=education&state=Bihar&government_level=central&classification=VERIFIED_SCHEME
GET /v2/schemes/PM-KISAN-001
```

If the normalized tables are unavailable, the new endpoints fall back to curated bundled records. Discovery candidates are not included in that fallback.

## Rollback

The change is additive. To roll back application behavior, revert the new API/normalizer code and stop the normalization job; existing APIs and the original tables continue to work. Leave the new tables in place so no normalized history is lost. Do not drop the tables as part of a routine code rollback. If the migration itself must be removed, first export the normalized rows and versions, then schedule a separately reviewed data-retention decision.


