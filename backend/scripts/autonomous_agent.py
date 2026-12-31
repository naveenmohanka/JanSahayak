"""Adaptive agent: research, extract, follow bounded official links, independently verify."""
import json
import os
import time
import subprocess
from http.client import HTTPException as HTTPTransportError
from urllib.parse import urlencode
from urllib.request import Request, urlopen
from urllib.error import HTTPError

from scripts.ai_route_state import request_headers, observe_route
from scripts.autonomous_research import research
from scripts.autonomous_validation import validate
from scripts.evidence_repair import extract_with_repair
from scripts.source_access import automation_block_reason
from scripts.candidate_research import candidate_urls, permitted_url
from scripts.agent_retry_policy import (ERROR_HEADER, STATUS_HEADER, MAX_ATTEMPTS,
    MAX_RETRY_WAIT, RETRYABLE, FATAL, KNOWN_KINDS, http_failure_kind,
    provider_status, retry_after_seconds)
from urllib.error import URLError
import ssl

MAX_SOURCE_ATTEMPTS = 3

ENDPOINT = "https://jansahayak-backend-bxv9.onrender.com/internal/scheme-agent/analyze"
AUDIENCE = "jansahayak-catalogue-agent"


def oidc_token():
    url = os.environ["ACTIONS_ID_TOKEN_REQUEST_URL"]
    token = os.environ["ACTIONS_ID_TOKEN_REQUEST_TOKEN"]
    separator = "&" if "?" in url else "?"
    req = Request(url + separator + urlencode({"audience": AUDIENCE}),
                  headers={"Authorization": "Bearer " + token})
    with urlopen(req, timeout=12) as response:
        return json.load(response)["value"]


class AgentUnavailable(RuntimeError):
    """Safe diagnostic metadata; do not include headers, URLs, token or model text."""
    def __init__(self, kind, stage, attempts=0, http_status=None,
                 upstream_status=None, retry_after=None):
        self.kind = kind
        self.stage = stage
        self.attempts = attempts
        self.http_status = http_status
        self.upstream_status = upstream_status
        self.retry_after = retry_after
        super().__init__(f"Catalogue agent {stage}: {kind}")

    @property
    def stop_batch(self):
        return (self.kind in FATAL or self.kind == "rate_limited"
                or (self.retry_after is not None and self.retry_after > MAX_RETRY_WAIT))

    def diagnostic(self):
        return {"kind": self.kind if self.kind in KNOWN_KINDS else "unexpected_http",
                "stage": self.stage, "attempts": self.attempts,
                "http_status": self.http_status, "provider_status": self.upstream_status,
                "retry_after_seconds": self.retry_after, "stop_batch": self.stop_batch}


def agent_request(stage, endpoint, data=None, timeout=90, diagnostics=None):
    for attempt in range(1, MAX_ATTEMPTS + 1):
        try:
            token = oidc_token()
        except (HTTPError, OSError, ValueError, KeyError) as error:
            status = error.code if isinstance(error, HTTPError) else None
            raise AgentUnavailable("oidc_unavailable", stage, attempt - 1,
                                   http_status=status) from None
        request = Request(endpoint, data=data, headers={
            "Content-Type": "application/json", "Authorization": "Bearer " + token,
            **request_headers(stage, diagnostics)})
        try:
            with urlopen(request, timeout=timeout) as response:
                observe_route(getattr(response, "headers", None), stage, diagnostics)
                result = json.load(response)
                if not isinstance(result, dict):
                    raise ValueError("Expected agent JSON object")
                if attempt > 1 and diagnostics is not None:
                    diagnostics["recovered_provider_calls"] = diagnostics.get("recovered_provider_calls", 0) + 1
                return result
        except HTTPError as error:
            headers = error.headers or {}
            observe_route(headers, stage, diagnostics)
            kind = http_failure_kind(error.code, headers.get(ERROR_HEADER))
            wait = retry_after_seconds(headers.get("Retry-After"))
            failure = AgentUnavailable(kind, stage, attempt, error.code,
                                       provider_status(headers.get(STATUS_HEADER)), wait)
            remaining = diagnostics.get("_retry_allowance") if diagnostics is not None else None
            can_retry = (kind in RETRYABLE and attempt < MAX_ATTEMPTS
                         and (wait is None or wait <= MAX_RETRY_WAIT)
                         and (remaining is None or remaining > 0))
            if diagnostics is not None:
                diagnostics.setdefault("provider_events", []).append(
                    {**failure.diagnostic(), "retry_scheduled": can_retry})
            # One bounded retry: honor Retry-After; never shorten a long cooldown.
            if not can_retry:
                raise failure from None
            if remaining is not None:
                diagnostics["_retry_allowance"] = remaining - 1
            time.sleep(max(3, wait or 0))
        except (OSError, EOFError, HTTPTransportError):
            # The provider may already have accepted a timed-out request.
            raise AgentUnavailable("transport_unknown", stage, attempt) from None
        except (ValueError, KeyError, TypeError):
            raise AgentUnavailable("invalid_response", stage, attempt) from None
    raise AgentUnavailable("unexpected_http", stage, MAX_ATTEMPTS)


def verify_access():
    endpoint = ENDPOINT.rsplit("/", 1)[0] + "/ready"
    try:
        result = agent_request("ready", endpoint, timeout=50)
    except AgentUnavailable as error:
        # Readiness is a read-only HTTP GET, so a cold-start transport timeout
        # can safely be retried once. Never retry ambiguous model POSTs.
        if error.kind != "transport_unknown":
            raise
        time.sleep(3)
        result = agent_request("ready", endpoint, timeout=50)
    if result.get("ready") is not True:
        raise AgentUnavailable("configuration", "ready", 1)


def ask(stage, name, document, claims=None, diagnostics=None):
    data = json.dumps({"stage": stage, "candidate_name": name, "document": document,
                       "claims": claims}, ensure_ascii=False).encode()
    return agent_request(stage, ENDPOINT, data, diagnostics=diagnostics)


def source_failure(error, url):
    reason = error.reason if isinstance(error, URLError) and not isinstance(error, HTTPError) else error
    status = error.code if isinstance(error, HTTPError) else None
    if isinstance(error, HTTPError):
        kind = "http_error"
    elif isinstance(reason, TimeoutError):
        kind = "timeout"
    elif isinstance(reason, ssl.SSLError):
        kind = "tls_error"
    elif isinstance(reason, PermissionError):
        kind = "policy_blocked"
    elif isinstance(reason, ValueError):
        kind = "source_format_error"
    else:
        kind = "source_unavailable"
    from urllib.parse import urlsplit
    result = {"kind": kind, "host": urlsplit(url).hostname, "http_status": status,
              "exception": type(reason).__name__}
    from scripts.autonomous_research import SourceAccessError
    if isinstance(reason, SourceAccessError):
        result["policy_reason"] = reason.code
    return result


def analyze(candidate, today, fetch=None, model=None, diagnostics=None):
    """Bounded recovery; independently review tightly linked, grounded sources."""
    name = candidate["canonical_name"]
    initial = candidate.get("official_information_url")
    if not isinstance(initial, str) and not candidate_urls(candidate):
        return None, "no_official_source", None
    queue = candidate_urls(candidate)
    if not queue:
        reason = ("source_policy_blocked" if isinstance(initial, str)
                  and automation_block_reason(initial) else "no_official_source")
        return None, reason, None
    hf_metadata = candidate.get("hf_import")
    if hf_metadata:
        from scripts.import_hf_bihar import approved_candidate_source, compare_claims
        approved_source = lambda url: approved_candidate_source(hf_metadata, url)
        if not any(approved_source(url) for url in queue):
            return None, "source_policy_blocked", None
    elif candidate.get("bihar_dbt_import"):
        from scripts.import_hf_bihar import approved_source
        if not any(approved_source(url) for url in queue):
            return None, "source_policy_blocked", None
    restricted = bool(hf_metadata or candidate.get("bihar_dbt_import"))
    fetch = fetch or (lambda url: research(url, candidate_name=name,
                      **({"allowed_url": approved_source} if restricted else {})))
    model = model or (lambda stage, name, document, claims=None:
                      ask(stage, name, document, claims, diagnostics))
    seen = set()
    attempts = 0
    document, reason = None, "source_or_provider_unavailable"
    blocked_follow = False
    partials = []
    while queue and attempts < MAX_SOURCE_ATTEMPTS:
        url = queue.pop(0)
        if url in seen or not permitted_url(url) or (restricted and not approved_source(url)):
            continue
        seen.add(url)
        attempts += 1
        try:
            current = fetch(url)
        except (OSError, ValueError, EOFError, subprocess.SubprocessError) as error:
            if diagnostics is not None:
                diagnostics.setdefault("source_failures", []).append(source_failure(error, url))
            continue
        # The fetch implementation already enforces trusted redirects and robots.
        if not permitted_url(current.get("url")) or (restricted and not approved_source(current.get("url"))):
            blocked_follow = True
            continue
        from scripts.mp_scheme_evidence import official_title
        native_title = official_title(candidate, current)
        if native_title:
            # Make the source's actual labelled title prominent to the model.
            current = {**current, "heading": native_title}
        document = current
        if hf_metadata and diagnostics is not None:
            diagnostics["hf_claim_comparison"] = compare_claims(hf_metadata, current)
        blocked_follow = False
        from scripts.structured_mp_evidence import structured_record
        raw = structured_record(candidate, document)
        facts, reason = validate(candidate, document, raw, today) if raw else (None, None)
        if facts:
            if diagnostics is not None:
                diagnostics["structured_source_used"] = True
        else:
            raw, facts, reason = extract_with_repair(candidate, document, today, model, diagnostics, validate)
        if facts:
            proposed = {**facts, "window_evidence": raw.get("window")}
            verdict = model("verify", name, document, proposed)
            if not isinstance(verdict, dict) or verdict.get("approved") is not True:
                return None, "independent_review_rejected", document
            return facts, "approved", document
        # Only recover genuinely missing core facts. Each source independently
        # passes the identity, geographic-scope and exact-quotation gates.
        if reason == "insufficient_core_evidence":
            partial, _ = validate(candidate, document, raw, today, allow_partial=True)
            if partial:
                from scripts.multi_source_evidence import combine
                current_partial = (partial, document, raw)
                for prior in partials:
                    result = combine(name, prior, current_partial)
                    if not result:
                        continue
                    merged, proposed, pack, evidence = result
                    verdict = model("verify", name, pack, proposed)
                    if isinstance(verdict, dict) and verdict.get("approved") is True:
                        if diagnostics is not None:
                            diagnostics["multi_source_recovery"] = True
                        return merged, "approved", evidence
                    return None, "independent_review_rejected", document
                partials.append(current_partial)
        links = {link["url"]: link for link in document["links"]}
        follow = raw.get("follow_url") if isinstance(raw, dict) else None
        if isinstance(follow, str) and follow in links and follow != document["url"]:
            if automation_block_reason(follow):
                blocked_follow = True
            elif permitted_url(follow):
                queue.insert(0, follow)
        # A model can overlook a title-specific guideline or a detail link.
        # Only page-derived, candidate-related hints are eligible for fallback.
        queue.extend(link["url"] for link in links.values()
                     if link.get("research_hint") is True and permitted_url(link["url"])
                     and link["url"] != document["url"])
        seen.add(document["url"])
    if blocked_follow and not queue:
        return None, "source_policy_blocked", document
    return None, reason, document

