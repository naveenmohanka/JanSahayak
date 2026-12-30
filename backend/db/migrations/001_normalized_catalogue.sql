-- Additive normalized catalogue. Existing schemes/candidates remain authoritative and untouched.
BEGIN;

CREATE TABLE IF NOT EXISTS jansahayak.normalized_schemes (
    canonical_id text PRIMARY KEY,
    canonical_name text NOT NULL,
    normalized_name text NOT NULL,
    classification text NOT NULL CHECK (classification IN (
        'VERIFIED_SCHEME', 'DISCOVERY_CANDIDATE', 'BUDGET_PROGRAMME',
        'ADMINISTRATIVE_SERVICE', 'EXPIRED', 'NEEDS_REVIEW'
    )),
    government_level text NOT NULL DEFAULT 'unknown' CHECK (government_level IN (
        'central', 'state', 'union_territory', 'district', 'unknown'
    )),
    category text,
    applicable_states jsonb NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(applicable_states) = 'array'),
    applicable_districts jsonb NOT NULL DEFAULT '[]'::jsonb CHECK (jsonb_typeof(applicable_districts) = 'array'),
    record jsonb NOT NULL CHECK (jsonb_typeof(record) = 'object'),
    content_hash text NOT NULL,
    version integer NOT NULL DEFAULT 1 CHECK (version > 0),
    last_seen_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    search_vector tsvector GENERATED ALWAYS AS (
        to_tsvector('simple', coalesce(canonical_name, '') || ' ' ||
                    coalesce(record->>'description', '') || ' ' ||
                    coalesce(record->>'ministry', '') || ' ' ||
                    coalesce(record->>'category', ''))
    ) STORED
);

CREATE TABLE IF NOT EXISTS jansahayak.scheme_aliases (
    normalized_alias text PRIMARY KEY,
    alias text NOT NULL,
    canonical_id text NOT NULL REFERENCES jansahayak.normalized_schemes(canonical_id) ON DELETE RESTRICT,
    alias_type text NOT NULL CHECK (alias_type IN ('official', 'acronym', 'alternate', 'observed')),
    evidence jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(evidence) = 'object'),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS jansahayak.scheme_sources (
    source_ref_id text PRIMARY KEY,
    canonical_id text NOT NULL REFERENCES jansahayak.normalized_schemes(canonical_id) ON DELETE RESTRICT,
    source_url text NOT NULL,
    source_name text NOT NULL,
    source_type text NOT NULL DEFAULT 'official_information',
    evidence jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(evidence) = 'object'),
    first_seen_at timestamptz NOT NULL DEFAULT now(),
    last_seen_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (canonical_id, source_url)
);

CREATE TABLE IF NOT EXISTS jansahayak.scheme_versions (
    canonical_id text NOT NULL REFERENCES jansahayak.normalized_schemes(canonical_id) ON DELETE RESTRICT,
    version integer NOT NULL CHECK (version > 0),
    content_hash text NOT NULL,
    record jsonb NOT NULL CHECK (jsonb_typeof(record) = 'object'),
    changed_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (canonical_id, version)
);

CREATE TABLE IF NOT EXISTS jansahayak.normalization_runs (
    run_id bigserial PRIMARY KEY,
    started_at timestamptz NOT NULL DEFAULT now(),
    finished_at timestamptz,
    dry_run boolean NOT NULL,
    input_count integer NOT NULL DEFAULT 0 CHECK (input_count >= 0),
    created_count integer NOT NULL DEFAULT 0 CHECK (created_count >= 0),
    updated_count integer NOT NULL DEFAULT 0 CHECK (updated_count >= 0),
    unchanged_count integer NOT NULL DEFAULT 0 CHECK (unchanged_count >= 0),
    duplicate_groups integer NOT NULL DEFAULT 0 CHECK (duplicate_groups >= 0),
    failure_summary jsonb NOT NULL DEFAULT '{}'::jsonb CHECK (jsonb_typeof(failure_summary) = 'object')
);

CREATE INDEX IF NOT EXISTS normalized_schemes_status_name_idx
    ON jansahayak.normalized_schemes (classification, normalized_name);
CREATE INDEX IF NOT EXISTS normalized_schemes_category_idx
    ON jansahayak.normalized_schemes (category, classification);
CREATE INDEX IF NOT EXISTS normalized_schemes_state_gin_idx
    ON jansahayak.normalized_schemes USING gin (applicable_states jsonb_path_ops);
CREATE INDEX IF NOT EXISTS normalized_schemes_district_gin_idx
    ON jansahayak.normalized_schemes USING gin (applicable_districts jsonb_path_ops);
CREATE INDEX IF NOT EXISTS normalized_schemes_search_gin_idx
    ON jansahayak.normalized_schemes USING gin (search_vector);
CREATE INDEX IF NOT EXISTS scheme_aliases_canonical_idx
    ON jansahayak.scheme_aliases (canonical_id);
CREATE INDEX IF NOT EXISTS scheme_sources_canonical_idx
    ON jansahayak.scheme_sources (canonical_id, last_seen_at DESC);
CREATE INDEX IF NOT EXISTS scheme_versions_changed_idx
    ON jansahayak.scheme_versions (canonical_id, changed_at DESC);

REVOKE ALL ON TABLE jansahayak.normalized_schemes, jansahayak.scheme_aliases,
    jansahayak.scheme_sources, jansahayak.scheme_versions,
    jansahayak.normalization_runs FROM PUBLIC;

ALTER TABLE jansahayak.normalized_schemes ENABLE ROW LEVEL SECURITY;
ALTER TABLE jansahayak.scheme_aliases ENABLE ROW LEVEL SECURITY;
ALTER TABLE jansahayak.scheme_sources ENABLE ROW LEVEL SECURITY;
ALTER TABLE jansahayak.scheme_versions ENABLE ROW LEVEL SECURITY;
ALTER TABLE jansahayak.normalization_runs ENABLE ROW LEVEL SECURITY;

DO $permissions$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'catalogue_reader') THEN
        EXECUTE 'GRANT SELECT ON jansahayak.normalized_schemes, jansahayak.scheme_aliases, jansahayak.scheme_sources TO catalogue_reader';
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='normalized_schemes' AND policyname='normalized_catalogue_reader') THEN
            EXECUTE 'CREATE POLICY normalized_catalogue_reader ON jansahayak.normalized_schemes FOR SELECT TO catalogue_reader USING (true)';
        END IF;
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='scheme_aliases' AND policyname='normalized_alias_reader') THEN
            EXECUTE 'CREATE POLICY normalized_alias_reader ON jansahayak.scheme_aliases FOR SELECT TO catalogue_reader USING (true)';
        END IF;
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='scheme_sources' AND policyname='normalized_source_reader') THEN
            EXECUTE 'CREATE POLICY normalized_source_reader ON jansahayak.scheme_sources FOR SELECT TO catalogue_reader USING (true)';
        END IF;
    END IF;
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'catalogue_ingest') THEN
        EXECUTE 'GRANT SELECT, INSERT, UPDATE ON jansahayak.normalized_schemes, jansahayak.scheme_aliases, jansahayak.scheme_sources, jansahayak.scheme_versions TO catalogue_ingest';
        EXECUTE 'GRANT SELECT, INSERT, UPDATE ON jansahayak.normalization_runs TO catalogue_ingest';
        EXECUTE 'GRANT USAGE, SELECT ON SEQUENCE jansahayak.normalization_runs_run_id_seq TO catalogue_ingest';
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='normalized_schemes' AND policyname='normalized_catalogue_ingest') THEN
            EXECUTE 'CREATE POLICY normalized_catalogue_ingest ON jansahayak.normalized_schemes FOR ALL TO catalogue_ingest USING (true) WITH CHECK (true)';
        END IF;
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='scheme_aliases' AND policyname='normalized_alias_ingest') THEN
            EXECUTE 'CREATE POLICY normalized_alias_ingest ON jansahayak.scheme_aliases FOR ALL TO catalogue_ingest USING (true) WITH CHECK (true)';
        END IF;
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='scheme_sources' AND policyname='normalized_source_ingest') THEN
            EXECUTE 'CREATE POLICY normalized_source_ingest ON jansahayak.scheme_sources FOR ALL TO catalogue_ingest USING (true) WITH CHECK (true)';
        END IF;
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='scheme_versions' AND policyname='normalized_version_ingest') THEN
            EXECUTE 'CREATE POLICY normalized_version_ingest ON jansahayak.scheme_versions FOR ALL TO catalogue_ingest USING (true) WITH CHECK (true)';
        END IF;
        IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE schemaname='jansahayak' AND tablename='normalization_runs' AND policyname='normalization_run_ingest') THEN
            EXECUTE 'CREATE POLICY normalization_run_ingest ON jansahayak.normalization_runs FOR ALL TO catalogue_ingest USING (true) WITH CHECK (true)';
        END IF;
    END IF;
END
$permissions$;

COMMIT;


