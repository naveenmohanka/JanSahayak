from scripts.normalize_catalogue import (
    _candidate_rows,
    name_key,
    normalize_catalogue,
    normalize_text,
    persist_records,
    stable_content_hash,
)


def curated_scheme():
    return {
        "scheme_id": "PM-KISAN-001",
        "name": "Pradhan Mantri Kisan Samman Nidhi (PM-KISAN)",
        "status": "active",
        "government_level": "central",
        "applicable_states": ["all"],
        "applicable_districts": None,
        "issue_categories": ["agriculture"],
        "description": "Income support for farmer families.",
        "benefits": [],
        "eligibility_criteria": [],
        "eligibility_rule_groups": [],
        "required_documents": [],
        "source_references": [],
        "official_source": "https://pmkisan.gov.in/",
        "application_url": None,
        "last_verified": "2026-12-01",
    }


def candidate(name, source, source_id, publisher="District Portal, Bihar", url=None):
    return (source, {
        "name": name,
        "source_id": source_id,
        "publisher": publisher,
        "listed_url": url or source,
        "first": "2026-12-01",
        "seen": "2026-12-25",
    })


def test_unicode_and_whitespace_normalization():
    assert normalize_text("  PM\u00a0 Kisan  ") == "PM Kisan"
    assert name_key("ＰＭ—ＫＩＳＡＮ") == "pm kisan"


def test_known_alias_links_to_curated_record_and_preserves_sources():
    rows = [candidate("PM Kisan", "https://bihar.gov.in/schemes", "a1")]
    aliases = {
        "aliases": [{
            "canonical_id": "PM-KISAN-001",
            "canonical_name": curated_scheme()["name"],
            "aliases": ["PM Kisan", "PM-KISAN"],
            "evidence_url": "https://pmkisan.gov.in/",
        }]
    }
    records, duplicates, stats = normalize_catalogue(rows, [curated_scheme()], aliases)
    assert len(records) == 1
    assert records[0]["canonical_id"] == "PM-KISAN-001"
    assert records[0]["classification"] == "VERIFIED_SCHEME"
    assert len(records[0]["source_references"]) == 2
    assert records[0]["applicable_states"] == ["all"]
    assert stats["alias_groups_matched"] == 1
    assert duplicates == []


def test_same_name_from_different_sources_is_flagged_but_not_merged():
    rows = [
        candidate("Mahila Sahayata Yojana", "https://bihar.gov.in/a", "a1"),
        candidate("Mahila Sahayata Yojana", "https://rajasthan.gov.in/b", "b2"),
    ]
    records, duplicates, stats = normalize_catalogue(rows, [], {"aliases": []})
    assert len(records) == 2
    assert len(duplicates) == 1
    assert duplicates[0]["automatic_merge"] is False
    assert stats["possible_duplicate_groups"] == 1


def test_publisher_location_is_not_eligibility_scope():
    rows = [candidate("District Farmer Support", "https://banka.nic.in/schemes/", "d1")]
    records, _, _ = normalize_catalogue(rows, [], {"aliases": []})
    assert records[0]["applicable_states"] == []
    assert records[0]["applicable_districts"] == []
    evidence = records[0]["source_references"][0]["evidence"]
    assert evidence["publishing_authority"] == "District Portal, Bihar"
    assert evidence["publisher_scope_is_not_eligibility_scope"] is True


def test_budget_and_administrative_services_are_separated():
    rows = [
        candidate("Aspirational District Programme", "https://www.indiabudget.gov.in/doc/eb/stat.pdf", "budget"),
        candidate("Certificate of Residence", "https://rtsc.chd.gov.in/index.php/notified_service", "svc"),
    ]
    records, _, _ = normalize_catalogue(rows, [], {"aliases": []})
    by_name = {item["canonical_name"]: item["classification"] for item in records}
    assert by_name["Aspirational District Programme"] == "BUDGET_PROGRAMME"
    assert by_name["Certificate of Residence"] == "ADMINISTRATIVE_SERVICE"


def test_freshness_does_not_create_a_content_version():
    base = {
        "canonical_id": "D-1",
        "canonical_name": "Test Scheme",
        "freshness_at": "2026-12-25",
        "source_references": [{
            "url": "https://example.gov.in/scheme",
            "first_seen_at": "2026-12-01",
            "last_seen_at": "2026-12-25",
            "evidence": {"first_seen": "2026-12-01", "last_seen": "2026-12-25"},
        }],
    }
    newer = {
        **base,
        "freshness_at": "2026-12-26",
        "source_references": [{
            **base["source_references"][0],
            "last_seen_at": "2026-12-26",
            "evidence": {"first_seen": "2026-12-01", "last_seen": "2026-12-26"},
        }],
    }
    assert stable_content_hash(base) == stable_content_hash(newer)


class _Result:
    def __init__(self, row=None):
        self.row = row

    def fetchone(self):
        return self.row

    def fetchall(self):
        return self.row


class _MemoryDB:
    def __init__(self):
        self.records = {}
        self.runs = 0
        self.normalized_writes = 0
        self.freshness_updates = 0
        self.deletes = 0

    def transaction(self):
        return self

    def pipeline(self):
        return self

    def __enter__(self):
        return self

    def __exit__(self, *_):
        return False

    def execute(self, sql, params=()):
        if "INSERT INTO jansahayak.normalization_runs" in sql:
            self.runs += 1
            return _Result((self.runs,))
        if "SELECT canonical_id, content_hash, version, record" in sql:
            return _Result([(k, *self.records[k]) for k in params[0] if k in self.records])
        if "INSERT INTO jansahayak.normalized_schemes" in sql:
            self.normalized_writes += 1
            self.records[params[0]] = (params[9], params[10], params[8])
        if "UPDATE jansahayak.normalized_schemes" in sql:
            self.freshness_updates += 1
            self.records[params[2]] = (
                self.records[params[2]][0],
                self.records[params[2]][1],
                params[0],
            )
        if "DELETE" in sql.upper():
            self.deletes += 1
        return _Result()


def test_database_import_is_idempotent_and_never_deletes_missing_records():
    rows = [candidate("Example Scheme", "https://dept.gov.in/schemes", "same-id")]
    records, duplicates, stats = normalize_catalogue(rows, [], {"aliases": []})
    db = _MemoryDB()
    first = persist_records(records, duplicates, stats, db)
    newer_rows = [candidate("Example Scheme", "https://dept.gov.in/schemes", "same-id")]
    newer_rows[0][1]["seen"] = "2026-12-26"
    newer, newer_duplicates, newer_stats = normalize_catalogue(
        newer_rows, [], {"aliases": []}
    )
    second = persist_records(newer, newer_duplicates, newer_stats, db)
    assert first["created"] == 1
    assert second["unchanged"] == 1
    assert db.normalized_writes == 1
    assert db.freshness_updates == 1
    assert db.deletes == 0
    assert len(db.records) == 1


def test_feed_failure_summaries_are_preserved_for_recovery_reporting():
    rows, failures = _candidate_rows(feed={
        "items": [{"id": "1", "source": "https://dept.gov.in", "name": "A"}],
        "source_failures": [{"source": "https://broken.gov.in", "failure_types": ["timeout"]}],
    })
    assert len(rows) == 1
    assert failures == [{"source": "https://broken.gov.in", "failure_types": ["timeout"]}]


