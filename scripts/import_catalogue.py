"""Import a collector report or bootstrap an empty curated catalogue."""
import argparse
import json
import os
from pathlib import Path

import psycopg
from psycopg.types.json import Jsonb

from catalogue_tls import connect, safe_reason


def seed(db):
    from app.services.scheme_catalogue import load_bundled_schemes

    records = load_bundled_schemes()
    if not records:
        raise ValueError("Cannot bootstrap from an empty bundle")
    db.execute("LOCK TABLE jansahayak.schemes IN SHARE ROW EXCLUSIVE MODE")
    if db.execute("SELECT 1 FROM jansahayak.schemes LIMIT 1").fetchone():
        raise ValueError("Catalogue already populated. Seed cancelled.")
    with db.cursor() as cursor:
        cursor.executemany(
            "INSERT INTO jansahayak.schemes (scheme_id, position, record) VALUES (%s,%s,%s)",
            [(item.scheme_id, i, Jsonb(item.model_dump(mode="json")))
             for i, item in enumerate(records)],
        )
    return len(records)


def ingest(db, reports):
    if not isinstance(reports, list) or not reports:
        raise ValueError("Expected a list of collector results")
    count = 0
    for report in reports:
        source = report["source"]
        timestamp = report["collected_at"]
        rows = report.get("candidates", [])
        if not isinstance(rows, list) or len(rows) != report["count"]:
            raise ValueError("Report count mismatch")
        explicit_empty = report.get("source_status") == "explicit_empty_index"
        if explicit_empty:
            if rows or report.get("error") or "candidates" not in report:
                raise ValueError("Invalid explicit empty-index report")
        elif bool(rows) == bool(report.get("error")):
            raise ValueError("Expected candidates, an explicit empty index, or a source error")
        db.execute(
            """INSERT INTO jansahayak.collection_runs
               (source, collected_at, item_count, error) VALUES (%s,%s,%s,%s)
               ON CONFLICT (source, collected_at) DO NOTHING""",
            (source, timestamp, len(rows), report.get("error")),
        )
        seen = set()
        batch = []
        for row in rows:
            key = row["source_id"]
            if not key or key in seen or not row["name"].strip():
                raise ValueError("Missing name or invalid candidate ID")
            seen.add(key)
            batch.append((source, key, Jsonb(row), timestamp, timestamp))
        with db.cursor() as cursor:
            cursor.executemany(
                """INSERT INTO jansahayak.candidates AS c
                   (source, source_id, record, first_seen, last_seen)
                   VALUES (%s,%s,%s,%s,%s)
                   ON CONFLICT (source, source_id) DO UPDATE
                   SET record = EXCLUDED.record, last_seen = EXCLUDED.last_seen
                   WHERE c.last_seen < EXCLUDED.last_seen""",
                batch,
            )
        count += len(rows)
    return count


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--seed", action="store_true")
    mode.add_argument("--report", type=Path)
    args = parser.parse_args()
    variable = "CATALOGUE_ADMIN_URL" if args.seed else "CATALOGUE_INGEST_URL"
    try:
        with connect(os.environ[variable], timeout=10) as db:
            if args.seed:
                count = seed(db)
            else:
                reports = json.loads(args.report.read_text(encoding="utf-8"))
                count = ingest(db, reports)
    except psycopg.Error as exc:
        # Do not include connection strings, usernames or raw server messages in CI.
        reason = safe_reason(exc)
        raise SystemExit(
            f"Catalogue import failed ({reason}, SQLSTATE {exc.sqlstate or 'unavailable'})"
        ) from None
    print(f"Committed batch with {count} input records")


if __name__ == "__main__":
    main()
