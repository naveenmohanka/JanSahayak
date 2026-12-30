from copy import deepcopy
from unittest import TestCase
from unittest.mock import patch

from scripts import official_source_finder as finder
from scripts.autonomous_research import SourceAccessError
from scripts.candidate_research import text_key
from scripts.evidence_gap_report import evidence_gap, summarize_gaps
from scripts.source_title_index import TitleIndex, contains_title
from scripts.source_policy_preflight import probe

NAME = "Example Student Assistance Scheme"
PDF = "https://education.goa.gov.in/wp-content/uploads/2024/11/examples.pdf"
SEED = {"scope": "Goa", "url": PDF, "kind": "pdf"}
ROW = {"canonical_id": "DISC-example", "canonical_name": NAME,
       "classification": "NEEDS_REVIEW", "alternate_names": ["मुख्यमंत्री कन्या विकास योजना"],
       "hf_import": {"state_hint": "Goa"}, "source_references": []}


def item(url, *, policy=None, status="reuse_reviewed"):
    from urllib.parse import urlsplit
    origin = "https://" + urlsplit(url).hostname
    return {"scope": "Goa", "target_url": url, "policy_url": policy or origin + "/copyright/",
            "terms_url": origin + "/terms/", "kind": "directory", "review_status": status}


def registry(*sources):
    return {"schema_version": 1, "reviewed_on": "2026-12-28", "sources": list(sources)}


class TestSourceExpansion(TestCase):
    def test_title_index_equivalent_to_previous_whole_title_rules(self):
        rows = [ROW, {"canonical_id": "DISC-other", "canonical_name": "Example Farmer Benefit Scheme"},
                {"canonical_id": "DISC-short", "canonical_name": "Small Scheme"}]
        for value in (NAME, "Download " + NAME + " now", "Example Student Assistance Schemes",
                      "मुख्यमंत्री कन्या विकास योजना विवरण", "मुख्यमंत्री काना विकास योजना",
                      "Example Farmer Benefit Scheme and " + NAME, "Small Scheme", "unrelated"):
            expected = {r["canonical_id"] for r in rows if any(
                contains_title(text_key(value), n) for n in
                [r["canonical_name"], *r.get("alternate_names", [])])}
            self.assertEqual(TitleIndex(rows).match(value), expected)

    def test_exact_pdf_seed_matches_original_page_without_html_request(self):
        def forbid(*args):
            raise AssertionError("No HTML request required")
        def pdf(url, allowed):
            self.assertEqual(url, PDF)
            self.assertTrue(allowed(PDF))
            return PDF, ("unrelated title", NAME + " eligibility evidence", NAME + " further text")
        found, stats = finder.match_directory(SEED, [ROW], read=forbid, read_pdf=pdf)
        self.assertEqual(stats, {"pdfs_read": 1})
        self.assertEqual(found["DISC-example"][PDF]["page"], 2)
        changes = finder.attach_matches([ROW], found)
        self.assertEqual(changes[0]["classification"], "NEEDS_REVIEW")
        self.assertEqual(changes[0]["source_references"][0]["evidence"]["verification"], "research_lead_only")

    def test_pdf_seed_permission_and_redirect_fail_closed(self):
        with self.assertRaises(SourceAccessError):
            finder.match_directory({**SEED, "url": "https://www.myscheme.gov.in/schemes/one.pdf"},
                                   [ROW], read_pdf=lambda *a: self.fail("source must not be requested"))
        with self.assertRaises(ValueError):
            finder.match_directory(SEED, [ROW], read_pdf=lambda *a: (
                "https://education.goa.gov.in/other.pdf", (NAME,)))

    def test_preflight_only_exact_policy_reviewed_same_host_targets(self):
        urls = []
        def check(url):
            urls.append(url)
            return url.endswith("/schemes/")
        target = "https://www.goa.gov.in/government/schemes/"
        denied = "https://www.goa.gov.in/government/other/"
        report = probe(registry(item(target), item(denied),
                       item("https://www.myscheme.gov.in/schemes/"),
                       item("https://education.goa.gov.in/schemes/", policy="https://www.goa.gov.in/copyright/"),
                       item("https://unknown.gov.in/one", status="pending"),
                       item("https://www.goa.gov.in/one?unreviewed=1")), allowed=check)
        self.assertEqual(urls, [target, denied])
        self.assertEqual(report["passed_robots_gate"], 1)
        self.assertEqual(report["results"][2]["result"], "explicit_policy_hold")
        self.assertTrue(all(not r["automatic_source_approved"] for r in report["results"]))
        self.assertEqual((report["content_requests"], report["database_writes"], report["schemes_published"]), (0, 0, 0))

    def test_gap_report_never_stores_model_text_and_counts_missing_quotes(self):
        doc = {"text": NAME + " Eligible Bihar residents can apply at the official office."}
        raw = {"kind": "scheme", "identity": NAME, "facts": {
            "description": [NAME], "benefits": ["made up claim"],
            "eligibility": ["Eligible Bihar residents can apply at the official office."]},
            "geography": {"level": "state", "states": ["Bihar"], "evidence": "made up quote"}}
        gap = evidence_gap("scope_unknown", raw, doc)
        self.assertEqual(gap["missing_core"], ["benefits", "application_steps"])
        self.assertTrue(gap["identity_quote_grounded"])
        self.assertFalse(gap["scope_quote_grounded"])
        self.assertNotIn("made up", str(gap))
        self.assertEqual(summarize_gaps([{"analysis": {"diagnostics": {"validation_gaps": [gap]}}}]),
                         {"source_attempts_with_gap": 1, "reason:scope_unknown": 1,
                          "missing:benefits": 1, "missing:application_steps": 1,
                          "scope_quote_absent_or_unsupported": 1,
                          "scope_issue:missing_or_ungrounded_quote": 1})

    def test_preflight_rejects_unbounded_registries(self):
        with self.assertRaises(ValueError):
            probe(registry(*[item("https://www.goa.gov.in/schemes/")] * 13),
                  allowed=lambda url: self.fail("must not probe over-budget registry"))
