"""Exact source passages that guide extraction, never certify a claim."""
import re

CUES = {
    "description": re.compile(r"\b(?:objective|purpose|aim|scheme provides|scheme aims)\b|उद्देश्य|મુખ્ય હેતુ|હેતુ", re.I),
    "benefits": re.compile(r"\b(?:benefits?|financial assistance|grant|stipend|pension|subsidy|scholarship|amount)\b|लाभ|सहायता राशि|अनुदान|લાભ|સહાય|மானியம்", re.I),
    "eligibility": re.compile(r"\b(?:eligibility|eligible|applicant must|applicants? should|qualify|criteria)\b|पात्रता|योग्यता|પાત્રતા|લાયકાત|தகுதி", re.I),
    "application_steps": re.compile(r"\b(?:how to apply|application procedure|apply online|submit|registration|application form|apply at|apply through)\b|आवेदन प्रक्रिया|आवेदन करें|आवेदन पत्र|અરજી|விண்ணப்ப", re.I),
    "geography": re.compile(r"\b(?:residents? of|resident[s]? in|domicil(?:e|ed)|jurisdiction|applicable (?:in|to)|eligible (?:in|residents)|across india|all india|all states|nationwide|entire country|state sponsored|district residents?)\b|अधिकार क्षेत्र|राज्य प्रवर्तित योजना|निवासी|समस्त भारत|सभी राज्य|देश भर|રહેવાસી|તમામ રાજ્યો|மாநிலத்தில்|குடியிருப்பு", re.I),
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

