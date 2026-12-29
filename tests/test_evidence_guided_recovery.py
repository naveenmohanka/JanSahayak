"""Regression tests for guided recovery and bounded next-day rechecks."""
from copy import deepcopy
from datetime import datetime, timedelta, timezone
from unittest import TestCase
from unittest.mock import patch

from scripts.autonomous_agent import analyze
from scripts.autonomous_catalogue import apply_result, select_queue, ENGINE
from scripts import autonomous_queue
from scripts.evidence_hints import evidence_hints
from scripts.evidence_repair import EXTRACTION_REVISION, model_document, repair_summary

NAME = "Example Student Assistance Scheme"
URL = "https://example.gov.in/scheme/student"
NOW = datetime(2026, 12, 29, 9, tzinfo=timezone.utc)
QUOTES = {
    "description": "The objective is to support students who cannot afford school.",
    "benefits": "The benefit provides a scholarship of 500 rupees per month.",
    "eligibility": "Eligible applicants must be residents of Bihar and attend school.",
    "application_steps": "Submit the application form at the local welfare office."
}
DOC = {"url": URL, "heading": NAME, "text": NAME + ". " + " ".join(QUOTES.values()), "links": []}
ROW = {"canonical_id": "DISC-student", "canonical_name": NAME, "classification": "NEEDS_REVIEW",
       "official_information_url": URL, "source_references": []}
RAW = {"kind": "scheme", "identity": NAME, "facts": {field: [value] for field, value in QUOTES.items()},
       "geography": {"level": "state", "states": ["Bihar"], "evidence": QUOTES["eligibility"]}}


def previous(identifier, *, stamp=NOW-timedelta(days=1), reason="scope_unknown", revision="old"):
    return {**ROW, "canonical_id": identifier, "analysis": {
        "engine": ENGINE, "last_attempt": stamp.isoformat(), "result": reason,
        "extraction_revision": revision}}


class DB:
    def __init__(self, rows):
        self.rows = rows
    def execute(self, *args):
        return self
    def fetchall(self):
        return [(row,) for row in self.rows]


class EvidenceRecoveryTests(TestCase):
    def pair(self, first, second, *, approved=True, allowance=1):
        calls, diagnostics = [], {"_repair_allowance": allowance}
        def model(stage, name, document, claims=None):
            calls.append(stage)
            if stage == "verify":
                self.assertIs(document, DOC)
                self.assertNotIn("validation_feedback", document)
                return {"approved": approved}
            self.assertIn("evidence_hints", document)
            if len(calls) == 1:
                self.assertNotIn("validation_feedback", document)
                return first
            self.assertIn("validation_feedback", document)
            return second
        result = analyze(ROW, NOW.date(), fetch=lambda _: DOC, model=model, diagnostics=diagnostics)
        return result, calls, diagnostics

    def test_hints_are_exact_bounded_original_excerpts(self):
        hints = evidence_hints(DOC["text"])
        self.assertEqual(set(hints), set(QUOTES) | {"geography"})
        self.assertTrue(all(quote in DOC["text"] for items in hints.values() for quote in items))
        self.assertTrue(all(len(items) <= 2 for items in hints.values()))
        self.assertTrue(all(len(quote) <= 400 for items in hints.values() for quote in items))

    def test_scope_failure_recovered_only_after_full_validation_and_independent_review(self):
        first = deepcopy(RAW)
        first["geography"] = {"level": "unknown", "states": [], "evidence": ""}
        (facts, reason, doc), calls, diagnostics = self.pair(first, RAW)
        self.assertEqual(calls, ["extract", "extract", "verify"])
        self.assertEqual(reason, "approved")
        self.assertEqual(facts["geographic_evidence"], QUOTES["eligibility"])
        self.assertEqual(diagnostics["repair_reason"], "scope_unknown")
        self.assertEqual(diagnostics["repair_result"], "validated")
        record = apply_result(ROW, facts, reason, doc, [], NOW.date(), NOW.isoformat(), diagnostics)
        self.assertEqual(repair_summary([record], 8)["repair_approved"], 1)

    def test_missing_core_quote_can_be_recovered_but_not_invented(self):
        first = deepcopy(RAW)
        first["facts"]["application_steps"] = []
        (facts, reason, _), calls, diagnostics = self.pair(first, RAW)
        self.assertEqual(reason, "approved")
        self.assertEqual(facts["application_steps"], [QUOTES["application_steps"]])
        self.assertEqual(calls, ["extract", "extract", "verify"])
        invalid = deepcopy(RAW)
        invalid["facts"]["application_steps"] = ["Make up a payment instruction."]
        (facts, reason, _), calls, _ = self.pair(first, invalid)
        self.assertIsNone(facts)
        self.assertEqual(reason, "insufficient_core_evidence")
        self.assertEqual(calls, ["extract", "extract"])

    def test_repair_does_not_bypass_independent_reviewer(self):
        first = deepcopy(RAW)
        first["geography"] = {"level": "unknown", "states": [], "evidence": ""}
        (facts, reason, _), calls, diagnostics = self.pair(first, RAW, approved=False)
        self.assertIsNone(facts)
        self.assertEqual(reason, "independent_review_rejected")
        self.assertEqual(calls, ["extract", "extract", "verify"])

    def test_no_repair_for_ungrounded_identity_or_zero_budget(self):
        bad = deepcopy(RAW)
        bad["identity"] = "Completely different scheme"
        (facts, reason, _), calls, diag = self.pair(bad, RAW)
        self.assertEqual(reason, "identity_not_grounded")
        self.assertEqual(calls, ["extract"])
        self.assertFalse(diag.get("repair_attempted"))
        bad = deepcopy(RAW)
        bad["facts"]["benefits"] = []
        (facts, reason, _), calls, diag = self.pair(bad, RAW, allowance=0)
        self.assertEqual(calls, ["extract"])
        self.assertFalse(diag.get("repair_attempted"))

    def test_identity_and_scope_mismatch_still_reject_repaired_claim(self):
        first = deepcopy(RAW)
        first["geography"] = {"level": "unknown", "states": [], "evidence": ""}
        bad = deepcopy(RAW)
        bad["geography"]["states"] = ["Punjab"]
        (facts, reason, _), calls, diag = self.pair(first, bad)
        self.assertIsNone(facts)
        self.assertEqual(reason, "scope_unknown")
        self.assertNotIn("verify", calls)

    def test_payload_limit_preserves_original_document(self):
        huge = {"text": "x" * 45000}
        self.assertIs(model_document(huge, NAME, {"geography": ["a phrase"]}, {"reason":"scope_unknown"}), huge)

    def selected(self, rows, limit=100):
        stats = {}
        with patch.object(autonomous_queue, "datetime") as clock:
            clock.now.return_value = NOW
            clock.fromisoformat.side_effect = datetime.fromisoformat
            chosen = select_queue(DB(rows), limit, stats)
        return chosen, stats

    def test_previous_day_gap_one_time_revision_retry(self):
        old = previous("DISC-old")
        selected, stats = self.selected([old])
        self.assertEqual(selected, [old])
        self.assertEqual(stats["selected_revision_retry"], 1)
        record = apply_result(old, None, "scope_unknown", None, [], NOW.date(),
                              (NOW-timedelta(days=1)).isoformat())
        self.assertEqual(record["analysis"]["extraction_revision"], EXTRACTION_REVISION)
        self.assertEqual(self.selected([record])[0], [])

    def test_same_day_provider_rejection_and_policy_hold_never_accelerate(self):
        rows = [previous("DISC-today", stamp=NOW-timedelta(hours=1)),
                previous("DISC-provider", reason="provider_unavailable"),
                previous("DISC-review", reason="independent_review_rejected"),
                {**previous("DISC-held"), "official_information_url":"https://myscheme.gov.in/schemes/a"}]
        self.assertEqual(self.selected(rows)[0], [])

    def test_revision_retry_cap_and_new_candidates_preserved(self):
        old = [previous(f"DISC-old-{i}") for i in range(30)]
        new = [{**ROW, "canonical_id":f"DISC-new-{i}", "canonical_name":f"Fresh Scheme {i}"} for i in range(100)]
        chosen, stats = self.selected(old + new)
        self.assertEqual(len(chosen), 100)
        self.assertEqual(stats["selected_revision_retry"], 10)
        self.assertEqual(sum(r["canonical_id"].startswith("DISC-new") for r in chosen), 90)

    def test_core_fields_rank_above_supplementary_metadata(self):
        base = [{**ROW,"canonical_id":f"DISC-a-{i}","canonical_name":f"Other Scheme {i}"} for i in range(4)]
        complete = {**ROW,"canonical_id":"DISC-complete","official_information_url":"https://other.gov.in/complete",
                    "description":"description","benefits":["benefit"],"eligibility_evidence":["eligible"],
                    "application_steps":["apply"]}
        incomplete = {**ROW,"canonical_id":"DISC-incomplete","official_information_url":"https://third.gov.in/other",
                    "description":"description","benefits":["benefit"],"eligibility_evidence":["eligible"],
                    "required_documents":["identity"],"official_application_url":"https://third.gov.in/apply"}
        chosen, _ = self.selected(base+[complete,incomplete], limit=1)
        self.assertEqual(chosen,[complete])


    def test_grounded_scope_quote_can_repair_without_keyword_hints(self):
        first = deepcopy(RAW)
        first["geography"] = {"level": "unknown", "states": [],
                              "evidence": QUOTES["eligibility"]}
        calls, diagnostics = [], {"_repair_allowance": 1}
        def model(stage, name, document, claims=None):
            calls.append(stage)
            if stage == "verify":
                self.assertIs(document, DOC)
                return {"approved": True}
            if len(calls) == 1:
                return first
            self.assertIn("validation_feedback", document)
            self.assertIn("jurisdiction", document["validation_feedback"]["instruction"])
            return RAW
        with patch("scripts.evidence_repair.evidence_hints", return_value={}):
            _, reason, _ = analyze(ROW, NOW.date(), fetch=lambda _: DOC,
                                   model=model, diagnostics=diagnostics)
        self.assertEqual(reason, "approved")
        self.assertEqual(calls, ["extract", "extract", "verify"])
        self.assertTrue(diagnostics["repair_attempted"])

    def test_ungrounded_scope_without_hints_does_not_retry(self):
        from scripts.evidence_repair import promising_gap
        gap = {"reason": "scope_unknown", "identity_quote_grounded": True,
               "scope_quote_grounded": False}
        self.assertFalse(promising_gap(gap, {}))
