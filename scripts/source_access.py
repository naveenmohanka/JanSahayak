"""Shared source policy and observable HTTP requests. TLS verification stays enabled."""
from contextvars import ContextVar
from datetime import datetime, timezone
from urllib.error import HTTPError
from urllib.parse import urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener
from urllib.robotparser import RobotFileParser

if __package__:
    from .bihar_source_policy import block_reason as bihar_block_reason
else:
    from bihar_source_policy import block_reason as bihar_block_reason

USER_AGENT = "JanSahayakCatalogue/1.0 (+public-scheme-discovery)"
POLICY_HOLDS = {
    "myscheme.gov.in": "myScheme automated access requires written authorization",
    "sje.gujarat.gov.in": "Gujarat SJE copyright policy requires prior permission; no automated acquisition",
    "dbtbharat.gov.in": "DBT Bharat reproduction permission not established; use an authorized export",
}
http_trace = ContextVar("source_http_trace", default=None)


def now():
    return datetime.now(timezone.utc).isoformat()


def automation_block_reason(url):
    host = (urlsplit(url).hostname or "").casefold().rstrip(".")
    for domain, reason in POLICY_HOLDS.items():
        if host == domain or host.endswith("." + domain):
            return reason
    return bihar_block_reason(url)


def require_access(url):
    reason = automation_block_reason(url)
    if reason:
        raise PermissionError(reason)


class PolicyRedirect(HTTPRedirectHandler):
    def __init__(self, same_origin=False):
        self.same_origin = same_origin

    def redirect_request(self, req, fp, code, msg, headers, newurl):
        require_access(newurl)
        target = urlsplit(newurl)
        if target.scheme != "https" or target.username or target.password:
            raise PermissionError("Unsafe source redirect")
        if self.same_origin and target.netloc != urlsplit(req.full_url).netloc:
            raise PermissionError("Cross-origin robots redirect")
        return super().redirect_request(req, fp, code, msg, headers, newurl)


def guarded_open(url, timeout, *, same_origin=False):
    req = Request(url, headers={"User-Agent": USER_AGENT}) if isinstance(url, str) else url
    require_access(req.full_url)
    entry = dict(requested_url=req.full_url, started_at=now(), http_status=None,
                 timeout_seconds=timeout)
    trace = http_trace.get()
    if trace is not None:
        trace.append(entry)
    try:
        response = build_opener(PolicyRedirect(same_origin)).open(req, timeout=timeout)
        entry.update(http_status=response.getcode(), final_url=response.geturl())
        return response
    except (OSError, ValueError, EOFError) as exc:
        entry.update(exception=type(exc).__name__, error=str(exc))
        if isinstance(exc, HTTPError):
            entry.update(http_status=exc.code, final_url=exc.geturl())
        raise
    finally:
        entry["finished_at"] = now()


def check_robots(url):
    """No fresh priority index request if robots cannot be checked or disallows it."""
    parts = urlsplit(url)
    origin = f"{parts.scheme}://{parts.netloc}"
    try:
        with guarded_open(origin + "/robots.txt", timeout=5, same_origin=True) as response:
            data = response.read(65537)
        if len(data) > 65536:
            raise ValueError("robots.txt exceeds size limit")
        parser = RobotFileParser()
        parser.parse(data.decode("utf-8", errors="strict").splitlines())
    except HTTPError as exc:
        if exc.code == 404:
            return
        raise PermissionError(f"robots.txt unavailable: {type(exc).__name__}: {exc}") from exc
    except (OSError, ValueError, EOFError) as exc:
        raise PermissionError(f"robots.txt unavailable: {type(exc).__name__}: {exc}") from exc
    if not parser.can_fetch(USER_AGENT, url):
        raise PermissionError("robots.txt disallows source")
