-- Apply as the database owner. Keep this schema outside public API schemas.
BEGIN;
CREATE SCHEMA IF NOT EXISTS jansahayak;
REVOKE ALL ON SCHEMA jansahayak FROM PUBLIC;

CREATE TABLE IF NOT EXISTS jansahayak.schemes (
    scheme_id text PRIMARY KEY,
    position integer NOT NULL CHECK (position >= 0),
    record jsonb NOT NULL CHECK (
        jsonb_typeof(record) = 'object' AND record ? 'scheme_id'
        AND record->>'scheme_id' IS NOT NULL AND record->>'scheme_id' = scheme_id
    ),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS jansahayak.candidates (
    source text NOT NULL,
    source_id text NOT NULL,
    record jsonb NOT NULL CHECK (jsonb_typeof(record) = 'object'),
    first_seen timestamptz NOT NULL DEFAULT now(),
    last_seen timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (source, source_id)
);

CREATE TABLE IF NOT EXISTS jansahayak.collection_runs (
    source text NOT NULL,
    collected_at timestamptz NOT NULL,
    item_count integer NOT NULL CHECK (item_count >= 0),
    error text,
    PRIMARY KEY (source, collected_at)
);
REVOKE ALL ON ALL TABLES IN SCHEMA jansahayak FROM PUBLIC;
COMMIT;
