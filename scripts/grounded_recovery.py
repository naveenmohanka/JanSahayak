"""Repair omitted fields using literal passages on the same official page."""
import re

from scripts.autonomous_validation import (
    STATES, normalized, quoted_facts, state_in_scope, state_key,
)

# Only restore missing quotes. Never replace a conflicting value or infer a
# jurisdiction from the host, address, dataset, heading or publisher.
LOCAL = re.compile(
    r"\b(?:districts?|blocks?|wards?|villages?|municipalit(?:y|ies)|tehsils?|taluks?|"
    r"not|except|excluding|outside|non[- ]?residents?|or|unless|ineligible)\b"
    r"|जिल[ाेों]|प्रखंड|ग्राम|नहीं|अथवा|छोड़कर|(?:^|\s)या\s")
RESIDENCE = re.compile(
    r"\b(?:applicants?|candidates?|students?|beneficiar(?:y|ies)) (?:must|shall|should) "
    r"(?:be (?:a )?(?:permanent )?(?:residents? of|domiciled in)|reside in) (?P<place>[a-z ]+)"
)
HINDI = re.compile(
    r"(?:आवेदक|अभ्यर्थी|विद्यार्थी|छात्र|लाभार्थी) (?:को )?(?P<place>.+?)"
    r"(?: राज्य)? (?:का|की|के) (?:स्थायी |मूल )?निवासी (?:होना|होनी|होने) (?:चाहिए|अनिवार्य|आवश्यक)")
STEP_LABEL = re.compile(
    r"(?<!\w)(?:how to apply|application (?:procedure|process)|आवेदन (?:कैसे करें|की प्रक्रिया|प्रक्रिया))"
    r"\s*[:ः–-]\s*", re.I)
ACTION = re.compile(r"(?:submit|apply|register|visit|fill|send|upload)\b|जमा करें|आवेदन करें|पंजीकरण करें", re.I)


def scope_passage(scope, eligibility):
    if not isinstance(scope, dict) or scope.get("districts") or scope.get("evidence"):
        return None
    states = scope.get("states")
    if (scope.get("level") != "state" or not isinstance(states, list)
            or len(states) != 1 or not isinstance(states[0], str)):
        return None
    state = state_key(states[0])
    text = normalized(" ".join(eligibility))
    if state not in STATES or LOCAL.search(text):
        return None
    if any(state_in_scope(other, text) for other in STATES - {state}):
        return None
    for clause in eligibility:
        value = normalized(clause)
        match = RESIDENCE.search(value)
        if match and re.fullmatch(re.escape(state) + r"(?: state)?(?: and .+)?", match["place"].strip()):
            return clause
        match = HINDI.search(value)
        if match and state_key(match["place"]) == state:
            return clause
    return None


def labelled_steps(text):
    # One complete, explicitly labelled instruction. Don't fill from an
    # unlabelled contact link, a heading alone or a multi-scheme directory.
    labels = list(STEP_LABEL.finditer(text))
    if len(labels) != 1:
        return None
    match = re.match(r"[^.!?।\n]{20,450}[.।](?=\s|$)", text[labels[0].end():])
    if not match:
        return None
    step = match.group()
    if not ACTION.search(step) or re.search(r"\b(?:not|never|except|closed|unavailable)\b|नहीं|बंद", step, re.I):
        return None
    return step


def recover(raw, document):
    """Return a proposal only. The caller revalidates and runs full review."""
    fields = raw.get("facts")
    if not isinstance(fields, dict):
        return raw, []
    facts = quoted_facts(fields, document)
    if not all(facts.get(key) for key in ("description", "benefits", "eligibility")):
        return raw, []
    changed = []
    heading = document.get("heading", "").strip()
    if (not raw.get("identity") and len(heading.split()) >= 3
            and heading in document["text"][:1200]):
        raw = {**raw, "identity": heading}
        changed.append("identity")
    if not fields.get("application_steps"):
        step = labelled_steps(document["text"])
        if step:
            raw = {**raw, "facts": {**fields, "application_steps": [step]}}
            changed.append("application_steps")
    clause = scope_passage(raw.get("geography"), facts["eligibility"])
    if clause:
        raw = {**raw, "geography": {**raw["geography"], "evidence": clause}}
        changed.append("geography")
    return raw, changed
