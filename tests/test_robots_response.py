from unittest.mock import patch
from io import BytesIO

from scripts.enrich_catalogue import robots_policy


def test_robots_accepts_utf8_bom():
    robots_policy.cache_clear()
    try:
        with patch("scripts.enrich_catalogue._open_official", return_value=BytesIO(b"\xef\xbb\xbfUser-agent: *\nDisallow: /private\n")) as fetch:
            policy = robots_policy("https://example.gov.in")
        assert policy.can_fetch("JanSahayakCatalogue", "https://example.gov.in/public")
        assert not policy.can_fetch("JanSahayakCatalogue", "https://example.gov.in/private")
        assert fetch.call_args.kwargs["timeout"] == 15
    finally:
        robots_policy.cache_clear()


def test_robots_rejects_html_challenge():
    robots_policy.cache_clear()
    try:
        with patch("scripts.enrich_catalogue._open_official", return_value=BytesIO(b"<html>Access denied</html>")):
            assert robots_policy("https://example.gov.in") is False
    finally:
        robots_policy.cache_clear()
