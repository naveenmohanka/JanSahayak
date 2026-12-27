"""Small shared HTTP error contract for the catalogue worker (no credentials)."""
import math
from datetime import datetime, timezone
from email.utils import parsedate_to_datetime

ERROR_HEADER = "X-Scheme-Agent-Error"
STATUS_HEADER = "X-Scheme-Agent-Provider-Status"
MAX_RETRY_WAIT = 20
MAX_ATTEMPTS = 2
RETRYABLE = {"busy", "rate_limited", "transient"}
FATAL = {"authorization", "configuration", "oidc_unavailable"}
KNOWN_KINDS = RETRYABLE | FATAL | {
    "request_rejected", "invalid_response", "transport_unknown", "unexpected_http",
}


def retry_after_seconds(value, now=None):
    if not isinstance(value, str) or not value.strip() or len(value) > 100:
        return None
    value = value.strip()
    try:
        if value.isascii() and value.isdigit():
            return min(int(value), 365 * 86400)
        target = parsedate_to_datetime(value)
        if target.tzinfo is None:
            return None
        return max(0, min(365 * 86400, math.ceil(
            (target - (now or datetime.now(timezone.utc))).total_seconds())))
    except (TypeError, ValueError, OverflowError):
        return None


def provider_status(value):
    try:
        number = int(value)
    except (TypeError, ValueError):
        return None
    return number if 100 <= number <= 599 else None


def http_failure_kind(status, header=None):
    # Respect explicit backend classification only for matching HTTP status.
    allowed = {
        "busy": {429}, "rate_limited": {429}, "transient": {502, 503, 504},
        "authorization": {401, 403}, "configuration": {503},
        "request_rejected": {400, 413, 422}, "invalid_response": {502},
    }
    if header in allowed and status in allowed[header]:
        return header
    if status in (401, 403):
        return "authorization"
    if status == 429:
        return "rate_limited"  # older server cannot distinguish quota from busy
    if status in (400, 413, 422):
        return "request_rejected"
    if status in (500, 502, 503, 504):
        return "transient"  # backward compatible during a rolling deployment
    return "unexpected_http"
