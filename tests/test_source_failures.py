from pathlib import Path
import sys
from urllib.error import HTTPError, URLError
import socket
import ssl


sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from collect_indexes import classify_failure
from regional_indexes import RAJ_INTEGRATED, regional_rows


def test_classifies_timeout_and_tls_failures():
    assert classify_failure(TimeoutError("slow")) == "timeout"
    assert classify_failure(ssl.SSLError("certificate")) == "tls_error"
    assert classify_failure(URLError(socket.timeout("slow"))) == "timeout"


def test_classifies_http_rate_limit_and_unavailability():
    limited = HTTPError("https://example.gov", 429, "slow down", {}, None)
    missing = HTTPError("https://example.gov", 503, "offline", {}, None)
    assert classify_failure(limited) == "rate_limited"
    assert classify_failure(missing) == "unavailable"


def test_classifies_changed_html_and_parse_errors():
    assert classify_failure(ValueError("No recognized scheme rows")) == "changed_html"
    assert classify_failure(ValueError("Invalid field value")) == "parsing_failure"
    assert classify_failure(UnicodeDecodeError("utf-8", bytes([255]), 0, 1, "invalid")) == "parsing_failure"


def test_classifies_redirect_as_unavailable():
    assert classify_failure(ValueError("Unexpected redirect")) == "unavailable"

def test_parses_official_rajasthan_jan_aadhaar_scheme_table():
    html = """
    <table>
      <tr><td>S.No</td><td>Department Name</td><td>Scheme Name</td></tr>
      <tr><td>1</td><td>AGRICULTURE DEPARTMENT</td><td>Establishment Of Vermi Compost Unit</td></tr>
    </table>
    """
    rows = regional_rows(RAJ_INTEGRATED, html)
    assert len(rows) == 1
    assert rows[0]["name"] == "Establishment Of Vermi Compost Unit"
    assert rows[0]["department"] == "AGRICULTURE DEPARTMENT"
