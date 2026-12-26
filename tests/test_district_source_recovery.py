from datetime import datetime, timezone
from io import BytesIO
from pathlib import Path
import sys

import pytest

# Collector is also invoked directly as a standalone script by GitHub Actions.
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import collect_indexes as collector
from public_directory import build, public_url
from scripts.district_portals import same_publisher, allowed_index_response
from scripts.extract_eligibility_review import targets
from scripts.build_review_queue import build_queue


SHIMOGA = "https://shimoga.nic.in/en/schemes/"
UMARIA = "https://umaria.mp.gov.in/schemes/"
CHURA = "https://churachandpur.nic.in/schemes/"
SURAT = "https://surat.nic.in/schemes/"


def card(title, url, label):
    return f'<div class="schemeItem"><h2>{title}</h2><a href="{url}">{label}</a></div>'


def index(body):
    return f"<main><h1>Schemes</h1>{body}</main>"


def parse(source, body):
    parser = collector.Index(source)
    parser.feed(body)
    parser.close()
    return parser


@pytest.mark.parametrize("source,detail,label", [
    (SHIMOGA, "https://shivamogga.nic.in/en/scheme/anila-yojane/", "View Details"),
    (UMARIA, "https://umaria.nic.in/en/scheme/pensions/", "विवरण देखें"),
    (CHURA, "https://churachandpur.nic.in/scheme/cmht/", "View All"),
])
def test_variant_card_and_verified_alias(source, detail, label):
    result = parse(source, index(card("Example Scheme", detail, label)))
    assert len(result.items) == 1
    assert next(iter(result.items.values()))["listed_url"] == detail
    assert public_url(source, detail) == detail
    assert not result.explicit_empty


def test_unapproved_host_and_navigation_cannot_become_candidates():
    body = card("Untrusted", "https://other.gov.in/scheme/fake/", "View Details")
    assert not parse(SHIMOGA, index(body)).items
    assert not same_publisher(SHIMOGA, "https://shivamogga.nic.in.evil.example/scheme/fake/")
    assert not same_publisher(SHIMOGA, "https://user@shivamogga.nic.in/scheme/fake/")
    assert not allowed_index_response(SHIMOGA, SHIMOGA, "https://shivamogga.nic.in/other/")
    assert allowed_index_response(SHIMOGA, SHIMOGA, "https://shivamogga.nic.in/en/schemes/")
    assert not parse(CHURA, card("Navigation", "/scheme/cmht/", "View All")).items


def test_empty_marker_requires_scheme_heading_and_paragraph():
    marker = "<p>Sorry, there is no Scheme.<p>"
    assert parse(SURAT, index(marker)).explicit_empty
    assert not parse(SURAT, "<footer>" + marker + "</footer>").explicit_empty
    assert not parse(SURAT, "<main><h1>Error</h1>" + marker + "</main>").explicit_empty
    assert not parse(SURAT, index("<script>Sorry, there is no Scheme.</script>")).explicit_empty


class FakeResponse(BytesIO):
    def __init__(self, html, url):
        super().__init__(html.encode())
        self.url = url


def test_collect_explicit_empty_and_unknown_markup_are_distinct(monkeypatch):
    monkeypatch.setattr(collector, "urlopen", lambda url, **kwargs:
                        FakeResponse(index("<p>Sorry, there is no Scheme.<p>"), url))
    report = collector.collect_source(SURAT)
    assert report["count"] == 0
    assert report["source_status"] == "explicit_empty_index"
    assert "error" not in report
    monkeypatch.setattr(collector, "urlopen", lambda url, **kwargs:
                        FakeResponse(index("<p>Unexpected layout</p>"), url))
    report = collector.collect_source(SURAT)
    assert report["failure_types"] == ["changed_html"]


def test_public_feed_keeps_candidate_count_and_separate_empty_index_count():
    now = datetime.now(timezone.utc).isoformat()
    detail = "https://shivamogga.nic.in/en/scheme/anila-yojane/"
    report = {"source": SHIMOGA, "collected_at": now, "count": 1,
              "candidates": [{"source_id": "one", "name": "Example Scheme", "listed_url": detail}]}
    empty = {"source": SURAT, "collected_at": now, "count": 0,
             "source_status": "explicit_empty_index", "candidates": []}
    feed = build([report, empty], [])
    assert feed["successful"] == 1
    assert feed["readable_indexes"] == 2
    assert feed["explicit_empty_sources"] == [SURAT]
    assert feed["source_failures"] == []
    assert feed["items"][0]["url"] == detail
    _, discovery = targets(feed, [])
    assert detail in discovery
    review = {"status": "REVIEW_ONLY", "day": now[:10], "stats": {"auto_activated": 0}, "pages": []}
    queue, _ = build_queue(feed, review, [], {})
    assert queue["stats"]["tasks_by_kind"]["INDEX_EMPTY"] == 1
    assert queue["stats"]["auto_activated"] == 0


def test_importer_accepts_only_explicit_empty_state():
    from unittest.mock import MagicMock
    from scripts.import_catalogue import ingest

    report = {"source": SURAT, "collected_at": "2026-12-26T03:00:00Z",
              "count": 0, "candidates": [], "source_status": "explicit_empty_index"}
    db = MagicMock()
    assert ingest(db, [report]) == 0
    assert db.execute.call_args.args[1] == (SURAT, report["collected_at"], 0, None)
    assert db.cursor.return_value.__enter__.return_value.executemany.call_args.args[1] == []
    with pytest.raises(ValueError):
        ingest(db, [{**report, "source_status": None}])
    with pytest.raises(ValueError):
        ingest(db, [{**report, "error": "fetch failed"}])
