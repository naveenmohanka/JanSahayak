"""Offline validation for the remaining Bihar snapshot review, independent of HF claims."""
import hashlib
import json
from datetime import date
from functools import lru_cache
from pathlib import Path
from urllib.parse import urlsplit

from scripts.enrich_catalogue import _trusted_https

DATA = Path(__file__).resolve().parents[1] / "data"
# Only this exact source review may be published. Change with a new evidence review.
REVIEW_SHA256 = "9b97c1589a9b98446c123be448d88d33249a4ff993cd1a7af57a1aa37f687b3b"
FOLLOWUP_SHA256 = "4a75463ae878bc669f3d660565452d0956fb5f3a3c695f0c0292c551ba809fdb"


def validate_sources(review):
    links = [review["source"], *review["additional_sources"]]
    if review["channel"] not in ("online", "offline") or bool(review["application"]) != (review["channel"] == "online"):
        raise ValueError("Application channel mismatch")
    if len(links) != len(set(links)):
        raise ValueError("Duplicate reference")
    if review["application"]:
        links.append(review["application"])
    for url in links:
        if not _trusted_https(url):
            raise ValueError("Expected secure government URL")
        parts = urlsplit(url)
        if (not (parts.hostname.endswith(".bihar.gov.in") or parts.hostname in
                 {"lakhisarai.nic.in", "www.pib.gov.in"})
                or "(s(" in parts.path.lower() or "%28s%28" in parts.path.lower()):
            raise ValueError("Unexpected department or temporary URL")
    window = review.get("application_window")
    if window is not None:
        expected = {"mode", "opens_on", "closes_on", "verified_on", "source_url"}
        if (set(window) != expected or window["mode"] != "dated"
                or window["source_url"] not in review["additional_sources"]
                or window["verified_on"] != review["reviewed_on"]):
            raise ValueError("Application window requires reviewed official notice")
        opens, checked, closes = (date.fromisoformat(window[k])
                                  for k in ("opens_on", "verified_on", "closes_on"))
        if not opens <= checked <= closes:
            raise ValueError("Window outside confirmed cycle")
    if review.get("government_level", "state") not in ("central", "state"):
        raise ValueError("Invalid level")


@lru_cache(maxsize=2)
def checked_pack(batch="remaining"):
    if batch not in ("remaining", "followup"):
        raise ValueError("Unknown checked pack")
    filename, digest = ("bihar_reviews_remaining.json", REVIEW_SHA256) if batch == "remaining" else (
        "bihar_reviews_followup.json", FOLLOWUP_SHA256)
    raw = (DATA / filename).read_text(encoding="utf-8")
    if hashlib.sha256(raw.encode()).hexdigest() != digest:
        raise ValueError("Review pack checksum mismatch")
    reviews = json.loads(raw)
    # Distinct benefits may share a gazette. Require separate locators for these.
    seen = set()
    for review in reviews:
        validate_sources(review)
        key = review["source"], review.get("locator") or review["title"]
        if key in seen:
            raise ValueError("Duplicate scheme evidence")
        seen.add(key)
    return {r["slug"]: r for r in reviews}


def batch_reviews(batch="remaining"):
    # Never return a mutable reference to the evidence used to validate input.
    from copy import deepcopy
    return deepcopy(list(checked_pack(batch).values()))
