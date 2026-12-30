"""Narrow adapter for the public MP CM Helpline single-scheme records.

Do not infer eligibility from a publisher or translate claims. The official
record explicitly supplies the scheme-name and jurisdiction fields. Cross-
language identity still requires the autonomous model's independent review.
"""
import re
from urllib.parse import urlsplit, parse_qs

from scripts.candidate_research import text_key

DETAIL = re.compile(r"https://cmhelpline\.mp\.gov\.in/(?:KnowYourEntitleDetail\.aspx\?(?:status=ByVibhag&pointvalue=2&)?Schemeid=|Schmedetail\.aspx\?Schemeid=)[1-9][0-9]{0,5}\Z")
TITLE = re.compile(r"योजना का नाम\s+(.{2,180}?)\s+हितग्राही मूलक", re.DOTALL)
SCOPE = "अधिकार क्षेत्र राज्य प्रवर्तित योजना"


def approved_detail_id(url):
    if not isinstance(url, str) or not DETAIL.fullmatch(url):
        return None
    from scripts.import_hf_bihar import approved_candidate_source
    if not approved_candidate_source({"state_hint": "Madhya Pradesh"}, url):
        return None
    return parse_qs(urlsplit(url).query)["Schemeid"][0]


def official_title(candidate, document):
    meta = candidate.get("hf_import") or {}
    url = document.get("url")
    if (meta.get("state_hint") != "Madhya Pradesh" or
            meta.get("application_url_hint") != url or not approved_detail_id(url)):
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
