"""PostgreSQL integration check, enabled by the catalogue CI workflow."""
import os
import unittest

from scripts.pending_verification import pending_count, sync_pending


@unittest.skipUnless(os.getenv("HF_BACKLOG_TEST_DATABASE"), "PostgreSQL fixture not configured")
class BacklogPostgresTests(unittest.TestCase):
    def test_private_backlog_tracks_resolution_idempotently(self):
        import psycopg
        with psycopg.connect(os.environ["HF_BACKLOG_TEST_DATABASE"]) as db:
            with db.transaction(force_rollback=True):
                db.execute("SET LOCAL ROLE catalogue_ingest")
                db.execute("""
                    INSERT INTO jansahayak.normalized_schemes
                        (canonical_id, canonical_name, normalized_name, classification, record, content_hash)
                    VALUES ('DISC-BACKLOG-TEST', 'Test scheme', 'test scheme', 'NEEDS_REVIEW',
                            '{"hf_import":{"slug":"test","state_hint":"Bihar"}}'::jsonb, 'test')
                """)
                before = pending_count(db)
                sync_pending(db)
                self.assertEqual(pending_count(db), before + 1)
                self.assertEqual(sync_pending(db), 0)
                db.execute("""UPDATE jansahayak.normalized_schemes
                              SET classification = 'VERIFIED_SCHEME'
                              WHERE canonical_id = 'DISC-BACKLOG-TEST'""")
                sync_pending(db)
                self.assertEqual(pending_count(db), before)
