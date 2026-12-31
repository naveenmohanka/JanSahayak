"""Extract explicitly labelled facts from reviewed MP CM Helpline detail records.

This is a narrow fast path. All records still pass the standard evidence gates
and independent model review. Missing or ambiguous fields use normal research.
"""
import re

from scripts.mp_scheme_evidence import official_title, state_scope, SCOPE

# HTML text extraction separates table cells with whitespace.
LABELS = {
    "description": r"योजना का (?:उद्देश्य|उद्येश्य)",
    "eligibility": r"लाभार्थी के लिए आवश्यक शर्ते\s*/\s*लाभार्थी चयन प्रक्रिया",
    "application_steps": r"आवेदन प्रक्रिया",
    "benefits": r"अनुदान\s*/\s*ऋण\s*/\s*वित्तीय सहायता\s*/\s*पेंशन\s*/\s*लाभ की राशि",
}
BOUNDARIES = (
    *LABELS.values(),
    r"लाभार्थी वर्ग", r"योजना का क्षेत्र", r"आवेदन/संपर्क/पंजीयन/प्रशिक्षण कहाँ करें",
    r"पदभिहित अधिकारी", r"समय सीमा", r"आवेदन शुल्क", r"अपील",
    r"हितग्राहियों को राशि के भुगतान की प्रक्रिया", r"ऑनलाइन आवेदन हेतु लिंक",
)


def labelled_value(text, label):
    matches = list(re.finditer(label, text))
    if len(matches) != 1:
        return None
    tail = text[matches[0].end():]
    boundary = re.search("|".join("(?:%s)" % p for p in BOUNDARIES), tail)
    if not boundary:
        return None
    value = tail[:boundary.start()].strip(" \t\r\n|:")
    value = " ".join(value.split())
    if not 8 <= len(value) <= 500 or not re.search(r"[\u0900-\u097f]", value):
        return None
    if re.fullmatch(r"[?\s.\-]+|(?:निरंक|उपलब्ध नहीं|लागू नहीं)", value):
        return None
    return value


def structured_record(candidate, document):
    title = official_title(candidate, document)
    if not title or not state_scope(candidate, document, SCOPE):
        return None
    text = document.get("text", "")
    if SCOPE not in " ".join(text.split()):
        return None
    facts = {field: labelled_value(text, label) for field, label in LABELS.items()}
    if not all(facts.values()):
        return None
    return {
        "kind": "scheme", "identity": title,
        "facts": {field: [value] for field, value in facts.items()},
        "geography": {"level": "state", "states": ["Madhya Pradesh"],
                      "districts": [], "evidence": SCOPE},
        "category": "other", "application_url": None, "window": {},
    }

def eligible_source(candidate):
    from scripts.mp_scheme_evidence import approved_detail_id, directory_detail_url
    meta = candidate.get("hf_import") or {}
    return (meta.get("state_hint") == "Madhya Pradesh"
            and bool(approved_detail_id(meta.get("application_url_hint")) or directory_detail_url(meta)))


def restore_geography(candidate, document, raw):
    """Use the official labelled jurisdiction when extraction omitted it."""
    from scripts.autonomous_validation import normalized, state_key, quoted_facts, STATES, state_in_scope
    from scripts.grounded_recovery import LOCAL
    if not isinstance(raw, dict) or raw.get("kind") != "scheme":
        return None
    scope = raw.get("geography")
    if scope is None:
        scope = {}
    if not isinstance(scope, dict) or scope.get("evidence") or scope.get("districts"):
        return None
    states = scope.get("states") or []
    if (scope.get("level") not in (None, "unknown", "state") or not isinstance(states, list)
            or (states and (len(states) != 1 or not isinstance(states[0], str)
                            or state_key(states[0]) != "madhya pradesh"))):
        return None
    if not state_scope(candidate, document, SCOPE):
        return None
    if normalized(document.get("text", "")).count(normalized(SCOPE)) != 1:
        return None
    fields = raw.get("facts")
    if not isinstance(fields, dict):
        return None
    eligibility = normalized(" ".join(quoted_facts(fields, document).get("eligibility", [])))
    if not eligibility or LOCAL.search(eligibility) or any(
            state_in_scope(state, eligibility) for state in STATES if state != "madhya pradesh"):
        return None
    return {**raw, "geography": {"level": "state", "states": ["Madhya Pradesh"],
                                 "districts": [], "evidence": SCOPE}}


def revision_retry(candidate, previous):
    return (eligible_source(candidate)
            and previous.get("result") in ("scope_unknown", "insufficient_core_evidence")
            and previous.get("structured_mp_revision") != "mp-labelled-v1")
