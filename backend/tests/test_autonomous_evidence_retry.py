"""Evidence-aware retries must improve scheduling, never weaken verification."""
from datetime import datetime, timedelta, timezone
from unittest import TestCase
from unittest.mock import patch

from scripts import autonomous_catalogue as engine
from scripts import autonomous_queue as queue
from scripts.candidate_research import candidate_urls, source_fingerprints
from scripts.evidence_repair import EXTRACTION_REVISION

NOW = datetime(2026, 12, 29, 10, tzinfo=timezone.utc)
PRIMARY = "https://example.gov.in/scheme/one"
DETAIL = "https://example.gov.in/details/actual"


def ref(url=DETAIL, match="exact_link_title"):
    return {"url": url, "source_type": "scheme_detail", "evidence": {
        "verification": "research_lead_only", "match": match}}


def row(identifier="DISC-a", url=PRIMARY, **extra):
    return {"canonical_id": identifier, "canonical_name": "Example Student Support Scheme",
            "classification": "NEEDS_REVIEW", "official_information_url": url,
            "source_references": [], **extra}


def attempted(stamp=NOW - timedelta(days=1), result="insufficient_core_evidence", **extra):
    candidate = row()
    return {**candidate, "source_references": [ref()], "analysis": {
        "engine": engine.ENGINE, "result": result, "last_attempt": stamp.isoformat(),
        "source_url_fingerprints": source_fingerprints(candidate),
        "extraction_revision": EXTRACTION_REVISION, **extra}}


class FakeDB:
    def __init__(self, rows):
        self.rows = rows

    def execute(self, *args):
        return self

    def fetchall(self):
        return [(r,) for r in self.rows]


class TestEvidenceRetry(TestCase):
    def selected(self, records, limit=100):
        stats = {}
        with patch.object(queue, "datetime") as clock:
            clock.now.return_value = NOW
            clock.fromisoformat.side_effect = datetime.fromisoformat
            selected = engine.select_queue(FakeDB(records), limit, stats)
        return selected, stats

    def test_new_exact_official_source_can_retry_next_day_and_runs_first(self):
        candidate = attempted()
        selected, stats = self.selected([candidate])
        self.assertEqual(selected, [candidate])
        self.assertEqual(stats["new_evidence_retry_due"], 1)
        self.assertEqual(stats["selected_new_evidence_retry"], 1)
        self.assertEqual(candidate_urls(candidate), [DETAIL, PRIMARY])

    def test_same_india_day_retry_never_counts_twice(self):
        candidate = attempted(NOW - timedelta(hours=1))
        selected, stats = self.selected([candidate])
        self.assertEqual(selected, [])
        self.assertEqual(stats["attempted_today"], 1)

    def test_no_retry_for_unchanged_or_non_exact_sources(self):
        previous = source_fingerprints(row(source_references=[ref()]))
        variants = [
            attempted(source_url_fingerprints=previous),
            {**attempted(), "source_references": [ref(match="fuzzy_title")]},
            {**attempted(), "source_references": [ref("https://myscheme.gov.in/schemes/example")]},
            {**attempted(), "source_references": []},
            attempted(source_url_fingerprints=None),
        ]
        for candidate in variants:
            with self.subTest(candidate=candidate):
                self.assertEqual(self.selected([candidate])[0], [])

    def test_verified_review_provider_and_duplicate_cooldowns_are_preserved(self):
        for reason in ("provider_unavailable", "independent_review_rejected",
                       "possible_duplicate", "agent_request_rejected", "closed"):
            with self.subTest(reason=reason):
                self.assertEqual(self.selected([attempted(result=reason)])[0], [])
        self.assertEqual(self.selected([{**attempted(), "classification": "VERIFIED_SCHEME"}])[0], [])

    def test_explicit_provider_pause_overrides_new_source(self):
        paused = row("DISC-paused", analysis={
            "engine": engine.ENGINE, "last_attempt": NOW.isoformat(), "result": "provider_unavailable",
            "diagnostics": {"provider_failure": {"kind": "rate_limited", "stop_batch": True}}})
        selected, stats = self.selected([attempted(), paused])
        self.assertEqual(selected, [])
        self.assertEqual(stats["budget_stop_reason"], "provider_cooldown")

    def test_snapshot_persists_and_prevents_repeat_acceleration(self):
        candidate = attempted()
        updated = engine.apply_result(candidate, None, "insufficient_core_evidence", None, [],
                                      NOW.date(), (NOW - timedelta(days=1)).isoformat())
        self.assertEqual(updated["analysis"]["source_url_fingerprints"], source_fingerprints(candidate))
        self.assertEqual(self.selected([updated])[0], [])

    def test_daily_cap_preserved_with_new_source(self):
        rows = [row(f"DISC-{i}", analysis={"engine": engine.ENGINE,
                    "last_attempt": NOW.isoformat()}) for i in range(500)]
        selected, stats = self.selected(rows + [attempted()])
        self.assertEqual(selected, [])
        self.assertEqual(stats["budget_stop_reason"], "daily_cap")

    def test_exact_pdf_title_qualifies_but_only_when_policy_allows_it(self):
        candidate = {**attempted(), "source_references": [ref(match="exact_pdf_title")]}
        self.assertEqual(self.selected([candidate])[0], [candidate])
        self.assertEqual(candidate_urls(candidate)[0], DETAIL)

