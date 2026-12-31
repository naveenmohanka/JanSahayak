"""Repair omitted fields using literal passages on the same official page."""
import re

from scripts.candidate_research import text_key
from scripts.autonomous_validation import (
    STATES, normalized, quote, quoted_facts, state_in_scope, state_key,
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
    r"(?<!\w)(?:how to apply|application (?:procedure|process|steps)|procedure for applying|"
    r"आवेदन (?:कैसे करें|की प्रक्रिया|प्रक्रिया|करने की प्रक्रिया)|અરજી કરવાની પ્રક્રિયા)"
    r"(?:\s*[:ः–-]\s*|[ \t]*\n\s*)", re.I)
ACTION = re.compile(r"(?:submit|apply|register|visit|fill|send|upload)\b|जमा करें|आवेदन करें|पंजीकरण करें|અરજી કરો|રજૂ કરો", re.I)


def scope_passage(scope, eligibility):
    if not isinstance(scope, dict) or scope.get("districts") or scope.get("evidence"):
        return None
    states = scope.get("states", [])
    level = scope.get("level")
    if not isinstance(states, list) or level not in (None, "unknown", "state"):
        return None
    text = normalized(" ".join(eligibility))
    if LOCAL.search(text):
        return None
    locations = [state for state in STATES if state_in_scope(state, text)]
    if len(locations) != 1:
        return None
    state = locations[0]
    if states and (len(states) != 1 or not isinstance(states[0], str) or state_key(states[0]) != state):
        return None
    for clause in eligibility:
        value = normalized(clause).rstrip(".।")
        # An omitted state requires a standalone residence requirement.
        # Compound clauses still go to the model for disambiguation.
        match = RESIDENCE.search(value) if states else RESIDENCE.fullmatch(value)
        suffix = r"(?: state)?(?: and .+)?" if states else r"(?: state)?"
        if match and re.fullmatch(re.escape(state) + suffix, match["place"].strip()):
            return {"level": "state", "states": [state], "districts": [], "evidence": clause}
        match = HINDI.search(value) if states else HINDI.fullmatch(value)
        if match and state_key(match["place"]) == state:
            return {"level": "state", "states": [state], "districts": [], "evidence": clause}
    return None


def full_sentence(clause, text):
    # A quoted prefix could omit an exception or a second state.
    clause = normalized(clause)
    return (clause.endswith((".", "।")) and text.count(clause) == 1 and
            (text.startswith(clause) or any(end + clause in text for end in (". ", "। ", ": "))))


def embedded_residence_scope(scope, eligibility, document):
    """Recover a missing scope from a complete sentence in grounded eligibility."""
    if scope is not None and (
        not isinstance(scope, dict) or scope.get("level") not in (None, "unknown")
        or scope.get("states") or scope.get("districts") or scope.get("evidence")
    ):
        return None
    text = normalized(" ".join(eligibility))
    if LOCAL.search(text):
        return None
    proposals = []
    for clause in eligibility:
        for match in re.finditer(r"(?:^|(?<=[.।])\s+)([^.।\n]{8,450}[.।])(?=\s|$)", clause):
            sentence = match.group(1).strip()
            proposal = scope_passage({"level": "unknown", "states": []}, [sentence])
            if proposal and full_sentence(sentence, normalized(document["text"])):
                proposals.append(proposal)
    if not proposals:
        return None
    states = {p["states"][0] for p in proposals}
    mentioned = {state for state in STATES if state_in_scope(state, text)}
    return proposals[0] if len(states) == 1 and mentioned == states else None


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
    if not ACTION.search(step) or re.search(r"\b(?:not|never|except|closed|unavailable)\b|नहीं|बंद|નથી|નહીં|બંધ", step, re.I):
        return None
    return step


def grounded_scope(scope, eligibility, document):
    """Repair shape only when a literal residence clause agrees with the model."""
    if scope is None:
        scope = {"level": "unknown", "states": [], "districts": [], "evidence": ""}
    if not isinstance(scope, dict):
        return None
    evidence = quote(scope.get("evidence"), document)
    if not evidence:
        # Do not replace an asserted but unverified quote. A missing scope
        # can be recovered only from a complete residence sentence.
        return scope_passage(scope, eligibility)
    if scope.get("level") != "state" or scope.get("districts") not in (None, []):
        return None
    states = scope.get("states")
    if isinstance(states, str):
        states = [states]
    if states is None:
        states = []
    # A nonempty quote can be an office address, an exception or a fragment.
    # Only reuse a complete eligibility sentence containing that same quote.
    if not isinstance(states, list):
        return None
    for clause in eligibility:
        if normalized(evidence) not in normalized(clause):
            continue
        # Require an unambiguous standalone residence sentence even if
        # the model supplied a state. Check the other clauses for conflicts.
        proposal = scope_passage({"level": "state", "states": []}, [clause])
        if not proposal:
            continue
        if states and (len(states) != 1 or not isinstance(states[0], str)
                       or state_key(states[0]) != proposal["states"][0]):
            continue
        if not scope_passage({"level": "state", "states": proposal["states"]}, eligibility):
            continue
        if (isinstance(scope.get("states"), list) and states and scope.get("districts", []) == []
                and normalized(evidence) == normalized(clause)):
            return None
        return proposal
    return None


def expanded_title(name, heading, identity, document):
    """Accept an omitted parenthetical initialism only with the exact full title."""
    if not isinstance(identity, str) or not quote(identity, document):
        return False
    title = text_key(heading)
    if title != text_key(name) or not quote(heading, {"text": document["text"][:1200]}):
        return False
    match = re.fullmatch(r"(.+?)\s*\(([A-Z]{3,12})\)", heading)
    if not match or text_key(match[1]) != text_key(identity):
        return False
    words = text_key(match[1]).split()
    return len(words) >= 3 and "".join(w[0] for w in words).upper() == match[2]


def recover(raw, document, name):
    """Return a proposal only. The caller revalidates and runs full review."""
    fields = raw.get("facts")
    if not isinstance(fields, dict):
        return raw, []
    facts = quoted_facts(fields, document)
    changed = []
    heading = document.get("heading", "").strip()
    if ((not raw.get("identity") and len(heading.split()) >= 3
         and text_key(heading) == text_key(name) and heading in document["text"][:1200])
            or expanded_title(name, heading, raw.get("identity"), document)):
        raw = {**raw, "identity": heading}
        changed.append("identity")
    if not fields.get("application_steps") and all(facts.get(k) for k in ("description", "benefits", "eligibility")):
        step = labelled_steps(document["text"])
        if step:
            raw = {**raw, "facts": {**fields, "application_steps": [step]}}
            changed.append("application_steps")
    scope = grounded_scope(raw.get("geography", {}), facts.get("eligibility", []), document)
    if not scope:
        scope = embedded_residence_scope(raw.get("geography"), facts.get("eligibility", []), document)
    if scope and full_sentence(scope["evidence"], normalized(document["text"])):
        raw = {**raw, "geography": scope}
        changed.append("geography")
    return raw, changed
