"""Recover an omitted state from an explicit scheme jurisdiction label."""
import re

from scripts.autonomous_validation import (
    HINDI_STATE_NAMES, REGIONAL_STATE_NAMES, GUJARATI_STATE_NAMES, STATES,
    normalized, quoted_facts, state_key,
)
from scripts.grounded_recovery import LOCAL

# Bare "State" can describe an office address, so it is deliberately excluded.
LABEL = re.compile(
    r"(?<!\w)(?:applicable states?|states? of implementation|"
    r"scheme jurisdiction|योजना का कार्यक्षेत्र|योजना का क्षेत्र)\s*[:：]\s*", re.I
)
RESTRICTION = re.compile(
    r"\b(?:except|excluding|only in|limited to|restricted to|not applicable)\b"
    r"|केवल|सिर्फ|छोड़कर|नहीं", re.I
)


def labelled_scope(candidate, document, raw):
    """Return a proposal for the normal validator and reviewer to check."""
    if not isinstance(raw, dict) or raw.get("kind") != "scheme":
        return None
    scope = raw.get("geography") or {}
    if (not isinstance(scope, dict) or scope.get("level") not in (None, "unknown", "state")
            or scope.get("districts") or scope.get("evidence")):
        return None
    states = scope.get("states") or []
    if not isinstance(states, list) or len(states) > 1:
        return None
    if states and not isinstance(states[0], str):
        return None
    fields = raw.get("facts")
    if not isinstance(fields, dict):
        return None
    eligibility = " ".join(quoted_facts(fields, document).get("eligibility", []))
    if not eligibility or LOCAL.search(normalized(eligibility)):
        return None
    text = document.get("text", "")
    matches = list(LABEL.finditer(text))
    # Multiple labelled sections can belong to different schemes.
    if len(matches) != 1:
        return None
    label = matches[0]
    if re.search(r"\b(?:not|no|excluded|ineligible)\s*$",
                 text[max(0, label.start() - 40):label.start()], re.I):
        return None
    aliases = {}
    for state in STATES:
        for alias in (state, *HINDI_STATE_NAMES.get(state, ()),
                      *GUJARATI_STATE_NAMES.get(state, ()),
                      *REGIONAL_STATE_NAMES.get(state, ())):
            aliases[normalized(alias)] = state
    tail = text[label.end():]
    for alias in sorted(aliases, key=len, reverse=True):
        match = re.match(re.escape(alias) + r"(?:[ \t]+state)?[ \t]*(?:[.।](?=\s|$)|(?=\n|$))",
                         tail, re.I)
        if not match:
            continue
        if RESTRICTION.search(tail[match.end():match.end() + 100]):
            return None
        state = aliases[alias]
        if states and state_key(states[0]) != state:
            return None
        # Do not widen a locally restricted eligibility statement.
        evidence = text[label.start():label.end() + match.end()].strip()
        if LOCAL.search(normalized(evidence)):
            return None
        return {**raw, "geography": {"level": "state", "states": [state],
                                     "districts": [], "evidence": evidence}}
    return None
