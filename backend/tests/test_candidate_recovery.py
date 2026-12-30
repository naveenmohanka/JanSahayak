from copy import deepcopy
from datetime import date, datetime, timezone, timedelta

import pytest

from scripts.autonomous_agent import analyze, MAX_SOURCE_ATTEMPTS
from scripts.autonomous_catalogue import select_queue
from scripts.autonomous_research import html_document, MAX_TEXT, MAX_LINK_CHARS
from scripts.candidate_research import candidate_urls, title_in
from tests.test_autonomous_scheme_engine import CANDIDATE, DOC, RAW, NAME, TODAY, URL


def test_navigation_does_not_hide_scheme_evidence_or_candidate_link():
    nav = " ".join(f'<a href="/scheme/unrelated-{n}">Unrelated scheme {n}</a>'
                   for n in range(650))
    html = (f'<html><head><title>District portal</title></head><nav>{nav}</nav>'
            f'<main><h1>{NAME}</h1><p>{DOC["text"]}</p>'
            '<a href="/files/guidelines.pdf">Scheme guidelines</a>'
            '<a href="https://example.gov.in/details/support">Read more</a>'
            '<script>Invented fake benefit</script></main></html>')
    text, heading, links = html_document(html, URL, NAME)
    assert len(text) < MAX_TEXT
    assert DOC["text"] in text and NAME in heading
    assert "Invented fake benefit" not in text and "Unrelated scheme" not in text
    assert links[0]["url"] == "https://example.gov.in/files/guidelines.pdf"
    assert links[0]["research_hint"] is True
    assert all(not link["research_hint"] for link in links
               if "Unrelated scheme" in link["label"])


def test_title_matching_preserves_marks_and_word_boundaries():
    assert title_in("मुख्यमंत्री कन्या योजना विवरण", "मुख्यमंत्री कन्या योजना")
    assert not title_in("मुख्यमंत्री काना योजना विवरण", "मुख्यमंत्री कन्या योजना")
    assert not title_in("Example Student Assistance Schemes", NAME)
    assert title_in("Download: Example Student Assistance Scheme (PDF)", NAME)


def test_exact_title_anchor_kept_even_without_generic_hint_word():
    _, _, links = html_document(f'<p><a href="/details/one">मुख्यमंत्री कन्या विकास</a></p>',
                                URL, "मुख्यमंत्री कन्या विकास")
    assert links == [{"label": "मुख्यमंत्री कन्या विकास",
                      "url": "https://example.gov.in/details/one", "research_hint": True}]


def test_missing_evidence_recovers_from_exact_official_follow_without_merging():
    follow = "https://example.gov.in/files/guidelines.pdf"
    first = {**DOC, "text": NAME + " See latest guidelines.", "links": [
        {"label": "Scheme guidelines", "url": follow, "research_hint": True}]}
    second = {**DOC, "url": follow}
    seen, stages = [], []
    def fetch(url):
        seen.append(url)
        return first if url == URL else second
    def model(stage, name, document, claims=None):
        stages.append(stage)
        if stage == "verify":
            assert document is second
            return {"approved": True}
        return deepcopy(RAW)
    facts, reason, source = analyze(CANDIDATE, TODAY, fetch=fetch, model=model)
    assert reason == "approved" and facts["official_information_url"] == follow
    assert source is second and seen == [URL, follow]
    assert stages == ["extract", "extract", "verify"]


def test_evidence_split_between_pages_stays_unverified():
    follow = "https://example.gov.in/files/guideline.pdf"
    first = {**DOC, "text": DOC["text"].replace(RAW["facts"]["application_steps"][0], ""),
             "links": [{"url": follow, "research_hint": True}]}
    second = {**DOC, "url": follow, "text": DOC["text"].replace(RAW["facts"]["benefits"][0], "")}
    def model(stage, *args):
        assert stage == "extract"
        return RAW
    assert analyze(CANDIDATE, TODAY, fetch=lambda url: first if url == URL else second,
                   model=model)[0] is None


def test_bounded_recovery_does_not_guess_urls_or_revisit():
    urls = [URL] + [f"https://example.gov.in/file/{i}" for i in range(5)]
    seen = []
    def fetch(url):
        seen.append(url)
        return {**DOC, "url": url, "text": NAME + " Not enough evidence.",
                "links": [{"url": x, "research_hint": True} for x in urls]}
    def model(stage, *args):
        assert stage == "extract"
        return {"kind": "unknown", "follow_url": "https://example.gov.in/never-linked"}
    assert analyze(CANDIDATE, TODAY, fetch=fetch, model=model)[0] is None
    assert seen == urls[:MAX_SOURCE_ATTEMPTS]


def test_unavailable_primary_uses_only_recorded_permitted_detail_source():
    alternative = "https://example.gov.in/secondary"
    row = {**CANDIDATE, "source_references": [
        {"source_type": "discovery_index", "url": "https://example.gov.in/index"},
        {"source_type": "scheme_detail", "url": "https://www.myscheme.gov.in/scheme/blocked"},
        {"source_type": "scheme_detail", "url": alternative}]}
    assert candidate_urls(row) == [URL, alternative]
    seen = []
    def fetch(url):
        seen.append(url)
        if url == URL:
            raise TimeoutError("timed out")
        assert url == alternative
        return {**DOC, "url": alternative}
    def model(stage, *args):
        return RAW if stage == "extract" else {"approved": True}
    assert analyze(row, TODAY, fetch=fetch, model=model)[1] == "approved"
    assert seen == [URL, alternative]


def test_reviewer_rejection_ends_recovery():
    follow = "https://example.gov.in/guidelines"
    doc = {**DOC, "links": [{"url": follow, "research_hint": True}]}
    seen = []
    def fetch(url):
        seen.append(url)
        return doc
    assert analyze(CANDIDATE, TODAY, fetch=fetch,
                   model=lambda stage, *args: RAW if stage == "extract" else {"approved": False})[1] == "independent_review_rejected"
    assert seen == [URL]


class FakeDB:
    def __init__(self, rows):
        self.rows = rows
    def execute(self, *args):
        return self
    def fetchall(self):
        return [(row,) for row in self.rows]


def row(identifier, host, title=None, **extra):
    return {**CANDIDATE, "canonical_id": identifier, "canonical_name": title or identifier,
            "official_information_url": f"https://{host}/scheme/{identifier}",
            **extra}


def test_queue_prioritizes_evidence_variety_and_reserves_oldest():
    records = [
        row("A-old", "a.gov.in"),
        row("B-old", "b.gov.in"),
        row("C-better", "c.gov.in", benefits=["unverified"], application_steps=["unverified"]),
        row("D-better", "c.gov.in", benefits=["unverified"], description="unverified"),
        row("E-other", "d.gov.in", application_steps=["unverified"]),
        row("F-blocked", "www.myscheme.gov.in"),
        row("G-placeholder", "f.gov.in", "Scheme Title – 2 will appear here"),
        row("H-recent", "g.gov.in", analysis={"last_attempt": datetime.now(timezone.utc).isoformat()}),
        row("I-refresh", "h.gov.in", classification="VERIFIED_SCHEME"),
    ]
    stats = {}
    selected = select_queue(FakeDB(records), 5, stats)
    ids = [r["canonical_id"] for r in selected]
    assert len(ids) == 5 and ids[0] == "I-refresh"
    assert "C-better" in ids and "E-other" in ids and "A-old" in ids
    assert not set(ids) & {"F-blocked", "G-placeholder", "H-recent"}
    assert stats["placeholder_title"] == stats["no_permitted_source"] == stats["cooldown"] == 1
    assert stats["selected_refresh"] == stats["selected_oldest"] == 1
    assert all(r["classification"] != "VERIFIED_SCHEME" for r in selected[1:])


def test_queue_fills_with_same_host_when_no_diversity_possible():
    records = [row(str(index), "one.gov.in") for index in range(7)]
    assert len(select_queue(FakeDB(records), 5)) == 5

def test_recorded_detail_precedes_known_index():
    detail = "https://example.gov.in/scheme/detail"
    row = {**CANDIDATE, "source_references": [
        {"source_type": "discovery_index", "url": URL},
        {"source_type": "scheme_detail", "url": detail}]}
    assert candidate_urls(row) == [detail, URL]


def test_link_budget_keeps_full_urls_not_truncated():
    hrefs = [f"https://example.gov.in/scheme/{i}/" + "a" * 1800 for i in range(25)]
    html = "".join(f'<a href="{url}">Official scheme guidelines</a>' for url in hrefs)
    _, _, links = html_document(html, URL, NAME)
    assert 1 <= len(links) < len(hrefs)
    assert all(link["url"] in hrefs for link in links)
    assert sum(len(link["url"]) + len(link["label"]) + 80 for link in links) <= MAX_LINK_CHARS


def test_parser_rejects_excessive_nesting():
    with pytest.raises(ValueError, match="nesting"):
        html_document("<div>" * 513, URL, NAME)


def test_blocked_primary_with_permitted_detail_never_fetches_blocked_host():
    detail = "https://example.gov.in/details/actual"
    row = {**CANDIDATE, "official_information_url": "https://www.myscheme.gov.in/schemes/example",
           "source_references": [{"source_type": "scheme_detail", "url": detail}]}
    def fetch(url):
        assert url == detail
        return {**DOC, "url": detail}
    def model(stage, *args):
        return RAW if stage == "extract" else {"approved": True}
    assert analyze(row, TODAY, fetch=fetch, model=model)[1] == "approved"

def test_run_reports_new_verifications_separately_from_refreshes(monkeypatch):
    from scripts import autonomous_catalogue as engine
    from scripts.autonomous_validation import validate
    facts, _ = validate(CANDIDATE, DOC, RAW, TODAY)
    fresh = deepcopy(CANDIDATE)
    refresh = {**CANDIDATE, "canonical_id": "DISC-REFRESH",
               "canonical_name": "Separate old scheme", "classification": "VERIFIED_SCHEME"}
    def select(db, limit, diagnostics):
        diagnostics["records_examined"] = 2
        return [fresh, refresh]
    def process(candidate, today, retry_allowance=None, repair_allowance=0):
        # Different candidate name avoids duplicate identity in the fake refresh.
        return candidate, facts, "approved", DOC, {}
    class DB(FakeDB):
        def commit(self):
            pass
    monkeypatch.setattr(engine, "select_queue", select)
    monkeypatch.setattr(engine, "process", process)
    monkeypatch.setattr(engine, "persist_records", lambda *args: None)
    report = engine.run(DB([]), 10, 60)
    assert report["newly_verified"] == report["verified_refreshes"] == 1
    assert report["published"] == 2
    assert report["queue_stats"]["records_examined"] == 2


def test_queue_reserves_approved_hf_candidates_without_enabling_blocked_sources():
    from scripts.hf_national_catalogue import national_leads
    from tests.test_hf_national_catalogue import row as hf_row
    candidates = national_leads([hf_row("ready", "Madhya Pradesh"), hf_row("blocked", "Gujarat")])
    ready = next(r for r in candidates if r["hf_import"]["slug"] == "ready")
    ready["hf_import"]["application_url_hint"] = "https://cmhelpline.mp.gov.in/Schmedetail.aspx?Schemeid=373"
    records = [row(str(i), "a.gov.in", benefits=["more evidence"], application_steps=["steps"]) for i in range(15)]
    stats = {}
    selected = select_queue(FakeDB(records + candidates), 6, stats)
    assert ready in selected and len(selected) == 6
    assert stats["hf_source_ready"] == 1
    assert stats["no_permitted_source"] == 1
    assert stats["selected_hf_priority"] == 1

