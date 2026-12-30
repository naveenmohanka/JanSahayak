-- One-time setup in the JanSahayak Supabase SQL Editor as database owner.
-- The final result contains two private passwords. Save them in a password
-- manager. Do not share results, screenshots or connection strings.
-- Existing roles cause the whole transaction to stop without rotating passwords.
BEGIN;
CREATE ROLE catalogue_reader LOGIN NOINHERIT;
CREATE ROLE catalogue_ingest LOGIN NOINHERIT;

GRANT USAGE ON SCHEMA jansahayak TO catalogue_reader, catalogue_ingest;
GRANT SELECT ON jansahayak.schemes TO catalogue_reader;
GRANT SELECT, INSERT, UPDATE ON jansahayak.candidates TO catalogue_ingest;
GRANT SELECT, INSERT ON jansahayak.collection_runs TO catalogue_ingest;

ALTER TABLE jansahayak.schemes ENABLE ROW LEVEL SECURITY;
ALTER TABLE jansahayak.candidates ENABLE ROW LEVEL SECURITY;
ALTER TABLE jansahayak.collection_runs ENABLE ROW LEVEL SECURITY;

CREATE POLICY catalogue_reader_select ON jansahayak.schemes
    FOR SELECT TO catalogue_reader USING (true);
CREATE POLICY importer_read_candidates ON jansahayak.candidates
    FOR SELECT TO catalogue_ingest USING (true);
CREATE POLICY importer_insert_candidates ON jansahayak.candidates
    FOR INSERT TO catalogue_ingest WITH CHECK (true);
CREATE POLICY importer_refresh_candidates ON jansahayak.candidates
    FOR UPDATE TO catalogue_ingest USING (true) WITH CHECK (true);
CREATE POLICY importer_read_runs ON jansahayak.collection_runs
    FOR SELECT TO catalogue_ingest USING (true);
CREATE POLICY importer_insert_runs ON jansahayak.collection_runs
    FOR INSERT TO catalogue_ingest WITH CHECK (true);

CREATE TEMP TABLE js_setup_logins ON COMMIT PRESERVE ROWS AS
SELECT role_name, replace(gen_random_uuid()::text || gen_random_uuid()::text, '-', '') AS generated_password
FROM (VALUES ('catalogue_reader'), ('catalogue_ingest')) AS roles(role_name);

DO $setup$
DECLARE
    login_row record;
BEGIN
    FOR login_row IN SELECT * FROM pg_temp.js_setup_logins LOOP
        EXECUTE format('ALTER ROLE %I PASSWORD %L', login_row.role_name, login_row.generated_password);
    END LOOP;
END;
$setup$;

-- Transfer the result through the current session only and clear the temporary rows.
COMMIT;
DELETE FROM pg_temp.js_setup_logins RETURNING role_name, generated_password;
