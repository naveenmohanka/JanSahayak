"""Adaptive agent: research, extract, follow one official link, independently verify."""
import json
import os
import time
from urllib.parse import urlencode
from urllib.request import Request, urlopen
from urllib.error import HTTPError

from scripts.autonomous_research import research
from scripts.autonomous_validation import validate
from scripts.source_access import automation_block_reason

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


def analyze(candidate, today, fetch=research, model=ask):
    name = candidate["canonical_name"]
    url = candidate.get("official_information_url")
    if not isinstance(url, str):
        return None, "no_official_source", None
    if automation_block_reason(url):
        return None, "source_policy_blocked", None
    document = fetch(url)
    raw = model("extract", name, document)
    facts, reason = validate(candidate, document, raw, today)
    if not facts and isinstance(raw, dict):
        follow = raw.get("follow_url")
        links = {link["url"] for link in document["links"]}
        if isinstance(follow, str) and follow in links and follow != document["url"]:
            if automation_block_reason(follow):
                return None, "source_policy_blocked", document
            document = fetch(follow)
            raw = model("extract", name, document)
            facts, reason = validate(candidate, document, raw, today)
    if not facts:
        return None, reason, document
    # The second call sees only supported facts plus the exact date evidence.
    proposed = {**facts, "window_evidence": raw.get("window")}
    verdict = model("verify", name, document, proposed)
    if not isinstance(verdict, dict) or verdict.get("approved") is not True:
        return None, "independent_review_rejected", document
    return facts, "approved", document
