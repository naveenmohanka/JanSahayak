"""Maintain a private, separate HF verification list in the existing candidates table.

The source namespace is reserved for this worker. The normalized catalogue is
authoritative. Resolved entries are retained for audit and excluded from pending.
"""
SOURCE = "hf_verification_backlog"


def sync_pending(db):
    result = db.execute("""
        INSERT INTO jansahayak.candidates AS backlog (source, source_id, record)
        SELECT %s, canonical_id,
               jsonb_build_object(
                   'canonical_id', canonical_id,
                   'canonical_name', canonical_name,
                   'status', CASE WHEN classification = 'VERIFIED_SCHEME'
                                  THEN 'resolved' ELSE 'pending' END,
                   'reason', coalesce(record #>> '{analysis,result}', 'not_yet_checked'),
                   'last_attempt', record #>> '{analysis,last_attempt}',
                   'state_hint', record #>> '{hf_import,state_hint}',
                   'dataset_slug', record #>> '{hf_import,slug}',
                   'official_information_url', record->>'official_information_url'
               )
        FROM jansahayak.normalized_schemes
        WHERE record ? 'hf_import'
          AND classification IN ('DISCOVERY_CANDIDATE', 'NEEDS_REVIEW', 'VERIFIED_SCHEME')
        ON CONFLICT (source, source_id) DO UPDATE
        SET record = EXCLUDED.record, last_seen = now()
        WHERE backlog.record IS DISTINCT FROM EXCLUDED.record
    """, (SOURCE,))
    return result.rowcount


def pending_count(db):
    return db.execute("""
        SELECT count(*) FROM jansahayak.candidates
        WHERE source = %s AND record->>'status' = 'pending'
    """, (SOURCE,)).fetchone()[0]
