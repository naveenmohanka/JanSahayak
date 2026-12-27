"""Adaptive agent: research, extract, follow bounded official links, independently verify."""
import json
import os
import time
import subprocess
from urllib.parse import urlencode
from urllib.request import Request, urlopen
from urllib.error import HTTPError

from scripts.autonomous_research import research
from scripts.autonomous_validation import validate
from scripts.source_access import automation_block_reason
from scripts.candidate_research import candidate_urls, permitted_url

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


def verify_access():
    request = Request(ENDPOINT.rsplit("/", 1)[0] + "/ready",
                      headers={"Authorization": "Bearer " + oidc_token()})
    with urlopen(request, timeout=25) as response:
        if json.load(response).get("ready") is not True:
            raise RuntimeError("Catalogue agent not ready")


class AgentUnavailable(RuntimeError):
    pass


def ask(stage, name, document, claims=None):
    data = json.dumps({"stage": stage, "candidate_name": name, "document": document,
                       "claims": claims}, ensure_ascii=False).encode()
    for attempt in range(2):
        request = Request(ENDPOINT, data=data, headers={
            "Content-Type": "application/json", "Authorization": "Bearer " + oidc_token()})
        try:
            with urlopen(request, timeout=90) as response:
                return json.load(response)
        except HTTPError as error:
            if error.code != 429 or attempt:
                raise AgentUnavailable("Provider request failed") from None
            time.sleep(3)
        except (OSError, ValueError, KeyError):
            raise AgentUnavailable("Provider response unavailable") from None
    raise AgentUnavailable("Agent unavailable")


def analyze(candidate, today, fetch=None, model=ask):
    """Bounded single-document recovery. Never combine separate scheme sources."""
    name = candidate["canonical_name"]
    initial = candidate.get("official_information_url")
    if not isinstance(initial, str) and not candidate_urls(candidate):
        return None, "no_official_source", None
    queue = candidate_urls(candidate)
    if not queue:
        reason = ("source_policy_blocked" if isinstance(initial, str)
                  and automation_block_reason(initial) else "no_official_source")
        return None, reason, None
    fetch = fetch or (lambda url: research(url, candidate_name=name))
    seen = set()
    attempts = 0
    document, reason = None, "source_or_provider_unavailable"
    blocked_follow = False
    while queue and attempts < MAX_SOURCE_ATTEMPTS:
        url = queue.pop(0)
        if url in seen or not permitted_url(url):
            continue
        seen.add(url)
        attempts += 1
        try:
            current = fetch(url)
        except (OSError, ValueError, EOFError, subprocess.SubprocessError):
            continue
        # The fetch implementation already enforces trusted redirects and robots.
        if not permitted_url(current.get("url")):
            blocked_follow = True
            continue
        document = current
        blocked_follow = False
        raw = model("extract", name, document)
        facts, reason = validate(candidate, document, raw, today)
        if facts:
            proposed = {**facts, "window_evidence": raw.get("window")}
            verdict = model("verify", name, document, proposed)
            if not isinstance(verdict, dict) or verdict.get("approved") is not True:
                return None, "independent_review_rejected", document
            return facts, "approved", document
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
