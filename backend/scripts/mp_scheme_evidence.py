"""Narrow adapter for the public MP CM Helpline single-scheme records.

Do not infer eligibility from a publisher or translate claims. The official
record explicitly supplies the scheme-name and jurisdiction fields. Cross-
language identity still requires the autonomous model's independent review.
"""
import json
import re
from functools import lru_cache
from pathlib import Path
from urllib.parse import urlsplit, parse_qs

from scripts.candidate_research import text_key

DETAIL = re.compile(r"https://cmhelpline\.mp\.gov\.in/(?:KnowYourEntitleDetail\.aspx\?(?:status=ByVibhag&pointvalue=2&|status=ByText&pointvalue=1&)?Schemeid=|Schmedetail\.aspx\?Schemeid=)[1-9][0-9]{0,5}\Z")
GRID_DETAIL = re.compile(r"https://cmhelpline\.mp\.gov\.in/KnowYourEntitleDetail\.aspx\?status=ByText&pointvalue=1&Schemeid=[1-9][0-9]{0,5}\Z")
MANIFEST = Path(__file__).resolve().parents[1] / "data/mp_directory_links.json"
TITLE = re.compile(r"योजना का नाम\s+(.{2,180}?)\s+हितग्राही मूलक", re.DOTALL)
SCOPE = "अधिकार क्षेत्र राज्य प्रवर्तित योजना"


def approved_detail_id(url):
    if not isinstance(url, str) or not DETAIL.fullmatch(url):
        return None
    from scripts.import_hf_bihar import approved_candidate_source
    if not approved_candidate_source({"state_hint": "Madhya Pradesh"}, url):
        return None
    return parse_qs(urlsplit(url).query)["Schemeid"][0]


@lru_cache(maxsize=1)
def directory_links():
    data = json.loads(MANIFEST.read_text(encoding="utf-8"))
    if data.get("schema_version") != 1 or not isinstance(data.get("links"), dict):
        raise ValueError("Invalid MP directory link manifest")
    return data["links"]


def directory_detail_url(metadata):
    """Use only public grid links pinned for the exact HF slug and source ID."""
    if not isinstance(metadata, dict) or metadata.get("state_hint") != "Madhya Pradesh":
        return None
    slug = metadata.get("slug")
    original = metadata.get("application_url_hint")
    if not isinstance(slug, str) or not isinstance(original, str):
        return None
    item = directory_links().get(slug, {})
    target = item.get("url")
    if (item.get("hf_url") != original or not isinstance(target, str)
            or not GRID_DETAIL.fullmatch(target)):
        return None
    # The original may be a historic www variant. It is used for ID comparison
    # only, never fetched by this helper.
    canonical = original.replace("https://www.cmhelpline.mp.gov.in/", "https://cmhelpline.mp.gov.in/", 1)
    if not DETAIL.fullmatch(canonical):
        return None
    if parse_qs(urlsplit(canonical).query)["Schemeid"] != parse_qs(urlsplit(target).query)["Schemeid"]:
        return None
    return target if approved_detail_id(target) else None


def official_title(candidate, document):
    meta = candidate.get("hf_import") or {}
    url = document.get("url")
    if (meta.get("state_hint") != "Madhya Pradesh" or
            (meta.get("application_url_hint") != url and directory_detail_url(meta) != url)
            or not approved_detail_id(url)):
        return None
    text = document.get("text", "")[:4000]
    match = TITLE.search(text)
    if not match:
        return None
    title = " ".join(match.group(1).split())
    # Only a proper native name from the exact labelled field, not arbitrary prose.
    if not re.search(r"[\u0900-\u097f]", title) or not 8 <= len(title) <= 180:
        return None
    return title


def native_identity(candidate, document, identity):
    title = official_title(candidate, document)
    # Let the independent reviewer compare the original English candidate name
    # with this exact Hindi field; never permit a different quoted native title.
    return bool(title and identity and text_key(identity) == text_key(title))


def state_scope(candidate, document, evidence):
    if not official_title(candidate, document) or not evidence:
        return False
    text = " ".join(document.get("text", "").split())
    # This is an explicit scheme jurisdiction, NOT a residency assumption.
    # The exact quote must be the labelled jurisdiction, not unrelated text.
    return (text_key(evidence) == text_key(SCOPE) and
            ("मध्य प्रदेश सरकार" in text or "मध्य प्रदेश शासन की प्रमुख योजनाएं" in text))
