"""Offline validation for the remaining Bihar snapshot review, independent of HF claims."""
import hashlib
import json
from functools import lru_cache
from pathlib import Path
from urllib.parse import urlsplit

from scripts.enrich_catalogue import _trusted_https

DATA = Path(__file__).resolve().parents[1] / "data"
# Only this exact source review may be published. Change with a new evidence review.
REVIEW_SHA256 = "9b97c1589a9b98446c123be448d88d33249a4ff993cd1a7af57a1aa37f687b3b"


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
    if review.get("government_level", "state") not in ("central", "state"):
        raise ValueError("Invalid level")


@lru_cache(maxsize=1)
def checked_pack():
    raw = (DATA / "bihar_reviews_remaining.json").read_text(encoding="utf-8")
    if hashlib.sha256(raw.encode()).hexdigest() != REVIEW_SHA256:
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


def batch_reviews():
    # Never return a mutable reference to the evidence used to validate input.
    from copy import deepcopy
    return deepcopy(list(checked_pack().values()))
