"""Exact source passages that guide extraction, never certify a claim."""
import re

CUES = {
    "description": re.compile(r"\b(?:objectives?|purpose|aims?|scheme provides|scheme aims|about the scheme|scheme overview)\b|उद्देश्य|મુખ્ય હેતુ|હેતુ", re.I),
    "benefits": re.compile(r"\b(?:benefits?|financial assistance|grant|stipend|pension|subsidy|scholarship|amount)\b|लाभ|सहायता राशि|अनुदान|લાભ|સહાય|மானியம்", re.I),
    "eligibility": re.compile(r"\b(?:eligibility|eligible|applicant must|applicants? should|qualify|criteria)\b|पात्रता|योग्यता|પાત્રતા|લાયકાત|தகுதி", re.I),
    "application_steps": re.compile(r"\b(?:how to apply|application (?:procedure|process|steps)|procedure for applying|apply online|submit|registration|application form|apply (?:at|through|via|by|in person)|applications? (?:must|should|shall) be (?:sent|filed|made))\b|आवेदन (?:की प्रक्रिया|करने की प्रक्रिया|कैसे करें|प्रक्रिया|करें|पत्र)|जमा करें|અરજી|விண்ணப்ப", re.I),
    "geography": re.compile(r"\b(?:residents? of|residents? in|reside in|domicil(?:e|ed)|jurisdiction|applicable (?:in|to)|eligible (?:in|residents)|across india|all india|throughout india|all over india|across the country|throughout the country|all states|nationwide|entire country|state sponsored|district residents?)\b|अधिकार क्षेत्र|राज्य प्रवर्तित योजना|निवासी|समस्त भारत|सभी राज्य|देश भर|રહેવાસી|તમામ રાજ્યો|மாநிலத்தில்|குடியிருப்பு", re.I),
}
MAX_HINTS_PER_FIELD = 2


def evidence_hints(text):
    """Choose small contiguous original excerpts around explicit evidence cues."""
    result = {}
    for field, pattern in CUES.items():
        hints = []
        end_previous = -1
        for match in pattern.finditer(text):
            if match.start() < end_previous:
                continue
            start = max(0, match.start() - 80)
            end = min(len(text), match.end() + 185)
            # Avoid splitting a word at the excerpt boundary. The excerpt
            # itself is still a literal substring, not reformatted evidence.
            if start and (space := text.find(" ", start, match.start())) != -1:
                start = space + 1
            if end < len(text) and (space := text.rfind(" ", match.end(), end)) != -1:
                end = space
            fragment = text[start:end].strip()
            if len(fragment) >= 8 and fragment not in hints:
                hints.append(fragment)
                end_previous = end
            if len(hints) >= MAX_HINTS_PER_FIELD:
                break
        if hints:
            result[field] = hints
    return result



def scoped_geography_hints(text, expected):
    """Prefer literal jurisdiction passages matching the lead's scope hint."""
    if not text or not isinstance(expected, str):
        return []
    from scripts.autonomous_validation import (state_in_scope, state_key, normalized,
        HINDI_NATIONWIDE, GUJARATI_NATIONWIDE, hindi_scope_contains, gujarati_scope_contains)
    state = state_key(expected)
    central = expected.casefold() == "central"
    matches = []
    if not central:
        # Prefer complete residence requirements over windows around a state
        # name, which can otherwise pick up an office address or a fragment.
        # These are hints only. The original source and reviewer remain gates.
        from scripts.grounded_recovery import scope_passage
        sentences = re.finditer(
            r"(?:^|(?<=[.!?।])\s+|\n+)([^.!?।\n]{8,450}[.।])(?=\s|$)", text
        )
        for match in sentences:
            sentence = match.group(1).strip()
            if not state_in_scope(state, normalized(sentence)):
                continue
            scope = scope_passage({"level": "state", "states": []}, [sentence])
            if scope and scope["states"] == [state] and sentence not in matches:
                matches.append(sentence)
            if len(matches) >= MAX_HINTS_PER_FIELD:
                return matches
    for cue in CUES["geography"].finditer(text):
        start, end = max(0, cue.start() - 160), min(len(text), cue.end() + 220)
        fragment = text[start:end].strip()
        normalized_fragment = normalized(fragment)
        if central:
            relevant = (re.search(r"\b(?:all india|across india|throughout india|all over india|nationwide|all states|entire country|across the country|throughout the country)\b", normalized_fragment)
                        or any(hindi_scope_contains(normalized_fragment, p) for p in HINDI_NATIONWIDE)
                        or any(gujarati_scope_contains(normalized_fragment, p) for p in GUJARATI_NATIONWIDE))
        else:
            relevant = state_in_scope(state, normalized_fragment)
        if relevant and len(fragment) >= 8 and not any(fragment in old or old in fragment for old in matches):
            matches.append(fragment)
        if len(matches) >= MAX_HINTS_PER_FIELD:
            break
    return matches

