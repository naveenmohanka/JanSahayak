"""Deterministic evidence gates: the model cannot publish, set eligibility or invent dates."""
import re
import unicodedata
from datetime import date, datetime
from scripts.candidate_research import text_key
from scripts.application_directions import separate_steps
from scripts.enrich_catalogue import _trusted_https
from scripts.mp_scheme_evidence import native_identity, state_scope

FIELDS = {"description", "benefits", "eligibility", "documents", "application_steps"}
CATEGORIES = {"agriculture", "education", "health", "social_security", "housing",
              "energy", "employment", "financial_inclusion", "other"}
STATES = {"andhra pradesh", "arunachal pradesh", "assam", "bihar", "chhattisgarh",
          "goa", "gujarat", "haryana", "himachal pradesh", "jharkhand", "karnataka",
          "kerala", "madhya pradesh", "maharashtra", "manipur", "meghalaya", "mizoram",
          "nagaland", "odisha", "punjab", "rajasthan", "sikkim", "tamil nadu", "telangana",
          "tripura", "uttar pradesh", "uttarakhand", "west bengal", "delhi",
          "jammu and kashmir", "ladakh", "chandigarh", "puducherry", "lakshadweep",
          "andaman and nicobar islands", "dadra and nagar haveli and daman and diu"}

HINDI_STATE_NAMES = {
    "andhra pradesh": ("आंध्र प्रदेश", "आन्ध्र प्रदेश"),
    "arunachal pradesh": ("अरुणाचल प्रदेश",),
    "assam": ("असम", "आसाम"),
    "bihar": ("बिहार",),
    "chhattisgarh": ("छत्तीसगढ़",),
    "goa": ("गोवा",),
    "gujarat": ("गुजरात",),
    "haryana": ("हरियाणा",),
    "himachal pradesh": ("हिमाचल प्रदेश",),
    "jharkhand": ("झारखंड", "झारखण्ड"),
    "karnataka": ("कर्नाटक",),
    "kerala": ("केरल",),
    "madhya pradesh": ("मध्य प्रदेश", "मध्यप्रदेश"),
    "maharashtra": ("महाराष्ट्र",),
    "manipur": ("मणिपुर",),
    "meghalaya": ("मेघालय",),
    "mizoram": ("मिजोरम", "मिज़ोरम"),
    "nagaland": ("नागालैंड", "नागालैण्ड"),
    "odisha": ("ओडिशा", "उड़ीसा"),
    "punjab": ("पंजाब",),
    "rajasthan": ("राजस्थान",),
    "sikkim": ("सिक्किम",),
    "tamil nadu": ("तमिलनाडु", "तमिल नाडु"),
    "telangana": ("तेलंगाना",),
    "tripura": ("त्रिपुरा",),
    "uttar pradesh": ("उत्तर प्रदेश", "उत्तरप्रदेश"),
    "uttarakhand": ("उत्तराखंड", "उत्तराखण्ड"),
    "west bengal": ("पश्चिम बंगाल",),
    "delhi": ("दिल्ली",),
    "jammu and kashmir": ("जम्मू और कश्मीर", "जम्मू एवं कश्मीर", "जम्मू-कश्मीर", "जम्मू कश्मीर"),
    "ladakh": ("लद्दाख",),
    "chandigarh": ("चंडीगढ़",),
    "puducherry": ("पुदुचेरी", "पुडुचेरी"),
    "lakshadweep": ("लक्षद्वीप",),
    "andaman and nicobar islands": ("अंडमान और निकोबार द्वीप समूह", "अंडमान और निकोबार द्वीपसमूह",
                                    "अंडमान एवं निकोबार द्वीप समूह", "अंडमान एवं निकोबार द्वीपसमूह"),
    "dadra and nagar haveli and daman and diu": ("दादरा और नगर हवेली और दमन और दीव",
                                               "दादरा और नगर हवेली तथा दमन और दीव",
                                               "दादरा एवं नगर हवेली और दमन एवं दीव"),
}
HINDI_NATIONWIDE = (
    "देश भर", "देशभर", "सभी राज्य", "सभी राज्यों", "पूरे भारत", "भारत भर",
    "संपूर्ण भारत", "सम्पूर्ण भारत", "समस्त भारत", "पूरे देश", "संपूर्ण देश", "सम्पूर्ण देश",
)
# Gujarati official evidence is common for Gujarat schemes; retain English keys.
GUJARATI_STATE_NAMES = {"gujarat": ("ગુજરાત",)}
GUJARATI_NATIONWIDE = ("સમગ્ર ભારત", "સમગ્ર ભારતમાં", "તમામ રાજ્યો", "આખા ભારત", "દેશભરમાં")
REGIONAL_STATE_NAMES = {
    "maharashtra": ("महाराष्ट्र",), "goa": ("गोंय", "गोवा"),
    "tamil nadu": ("தமிழ்நாடு", "தமிழ் நாடு"), "kerala": ("കേരളം",),
    "karnataka": ("ಕರ್ನಾಟಕ",), "andhra pradesh": ("ఆంధ్రప్రదేశ్", "ఆంధ్ర ప్రదేశ్"),
    "telangana": ("తెలంగాణ",), "west bengal": ("পশ্চিমবঙ্গ", "পশ্চিম বঙ্গ"),
    "odisha": ("ଓଡ଼ିଶା", "ଓଡିଶା"), "punjab": ("ਪੰਜਾਬ",), "assam": ("অসম",),
    "tripura": ("ত্রিপুরা",), "manipur": ("মণিপুর",),
}
REGIONAL_KEYS = {unicodedata.normalize("NFC", alias): state
                 for state, names in REGIONAL_STATE_NAMES.items() for alias in names}


def regional_scope_contains(text, phrase):
    # Unicode letters and marks are part of names; reject partial words.
    text, phrase = unicodedata.normalize("NFC", text), unicodedata.normalize("NFC", phrase)
    for match in re.finditer(re.escape(phrase), text):
        before = text[match.start()-1] if match.start() else " "
        after = text[match.end()] if match.end() < len(text) else " "
        if all(unicodedata.category(c)[0] not in "LMN" and c not in "\u200c\u200d" for c in (before, after)):
            return True
    return False


HINDI_STATE_KEYS = {
    unicodedata.normalize("NFC", alias): state
    for state, names in HINDI_STATE_NAMES.items() for alias in names
}


def normalized(value):
    return " ".join(str(value).split()).casefold()


def state_key(value):
    key = unicodedata.normalize("NFC", normalized(value))
    if key in {"all", "all india", "pan india", "pan-india", "nationwide", "all states", "india"}:
        return "all"
    if key in HINDI_NATIONWIDE + GUJARATI_NATIONWIDE:
        return "all"
    for state, names in GUJARATI_STATE_NAMES.items():
        if key in names:
            return state
    return HINDI_STATE_KEYS.get(key, REGIONAL_KEYS.get(key, key))


def hindi_scope_contains(text, phrase):
    # Python's \w excludes Devanagari combining marks, which are part of a word.
    word = r"[\w\u0900-\u0963\u200c\u200d]"
    return re.search(r"(?<!" + word + ")" + re.escape(unicodedata.normalize("NFC", phrase))
                     + r"(?!" + word + ")", unicodedata.normalize("NFC", text)) is not None


def gujarati_scope_contains(text, phrase):
    # Combining marks and joined Gujarati letters are not word boundaries.
    word = r"[\w\u0a80-\u0aff\u200c\u200d]"
    return re.search(r"(?<!" + word + ")" + re.escape(unicodedata.normalize("NFC", phrase))
                     + r"(?!" + word + ")", unicodedata.normalize("NFC", text)) is not None


def state_in_scope(state, text):
    return state in STATES and (
        re.search(r"(?<!\w)" + re.escape(state) + r"(?!\w)", text)
        or any(hindi_scope_contains(text, alias) for alias in HINDI_STATE_NAMES[state])
        or any(gujarati_scope_contains(text, alias + suffix)
               for alias in GUJARATI_STATE_NAMES.get(state, ()) for suffix in ("", "ના", "ની", "નું", "માં"))
        or any(regional_scope_contains(text, alias) for alias in REGIONAL_STATE_NAMES.get(state, ()))
    )


def district_in_scope(district, text):
    # Never accept a substring such as Gaya inside a longer district name.
    district = normalized(district)
    return bool(district) and regional_scope_contains(text, district)


def quote(value, document, limit=500):
    if not isinstance(value, str) or len(value) > limit or len(value.strip()) < 8:
        return None
    return value.strip() if normalized(value) in normalized(document["text"]) else None


def quoted_facts(raw, document):
    result = {}
    for field in FIELDS:
        values = raw.get(field, [])
        if not isinstance(values, list):
            continue
        result[field] = list(dict.fromkeys(
            valid for item in values[:8] if (valid := quote(item, document))
        ))
    return result


def date_in_quote(value, evidence):
    if not value or not evidence:
        return None
    try:
        day = date.fromisoformat(value)
    except (ValueError, TypeError):
        return None
    # Normalize only Unicode decimal digits for date parsing, not quotation validation.
    evidence = "".join(str(unicodedata.decimal(c)) if c.isdecimal() else c for c in evidence)
    for raw in re.findall(r"\b(?:20\d{2}-\d{1,2}-\d{1,2}|\d{1,2}[./-]\d{1,2}[./-]20\d{2}|\d{1,2}\s+[A-Za-z]+\s+20\d{2})\b", evidence):
        for fmt in ("%Y-%m-%d", "%d/%m/%Y", "%d-%m-%Y", "%d.%m.%Y", "%d %B %Y", "%d %b %Y"):
            try:
                if datetime.strptime(raw, fmt).date() == day:
                    return day.isoformat()
            except ValueError:
                pass
    return None


def application_window(raw, document, today):
    if not isinstance(raw, dict):
        return None
    close = quote(raw.get("closing_evidence"), document)
    opened = quote(raw.get("opening_evidence"), document)
    rolling = quote(raw.get("rolling_evidence"), document)
    closes = date_in_quote(raw.get("closes_on"), close)
    opens = date_in_quote(raw.get("opens_on"), opened)
    if closes and re.search(r"last date|deadline|closing date|applications? clos|apply by|अंतिम तिथि|अन्तिम तिथि|છેલ્લી તારીખ|અંતિમ તારીખ|છેલ્લી તા\.", close, re.I):
        if not opened or not re.search(r"open|start|commenc|from|प्रारंभ|शुरू|શરૂ|પ્રારંભ", opened, re.I):
            opens = None
        if opens and opens > closes:
            return None
        return {"mode": "dated", "opens_on": opens, "closes_on": closes,
                "verified_on": today.isoformat(), "source_url": document["url"]}
    if rolling and re.search(r"throughout the year|round the year|at any time|any point of time|rolling application|year.round|किसी भी समय|पूरे वर्ष|વર્ષ દરમ્યાન સતત|વર્ષ દરમિયાન સતત|સમગ્ર વર્ષ દરમિયાન", rolling, re.I):
        return {"mode": "rolling", "verified_on": today.isoformat(), "source_url": document["url"]}
    return None


def identity_matches(name, text):
    if f" {name} " in f" {text_key(text)} ":
        return True
    generic = {"scheme", "program", "programme", "yojana", "योजना"}
    core = [token for token in name.split() if token not in generic]
    target = [token for token in text_key(text).split() if token not in generic]
    return len(core) >= 3 and any(target[i:i + len(core)] == core
                                  for i in range(len(target) - len(core) + 1))


def validate(candidate, document, raw, today, *, allow_partial=False):
    """Return only exact supported facts; incomplete candidates remain research records."""
    if not isinstance(raw, dict) or raw.get("kind") != "scheme":
        return None, "not_confirmed_scheme"
    name = text_key(candidate["canonical_name"])
    identity = quote(raw.get("identity"), document)
    # A listing with a passing mention is insufficient; require identity in the page heading or beginning.
    normal_identity = bool(name and identity and identity_matches(name, identity)
                           and identity_matches(name, document["heading"] + " " + document["text"][:1200]))
    native_match = native_identity(candidate, document, identity)
    from scripts.reviewed_source_identity import reviewed_identity
    if not (normal_identity or native_match or reviewed_identity(candidate, document, identity)):
        return None, "identity_not_grounded"
    raw_facts = raw.get("facts")
    facts = quoted_facts(raw_facts if isinstance(raw_facts, dict) else {}, document)
    facts = separate_steps(candidate, document, facts)
    if not allow_partial and not all(facts.get(field) for field in ("description", "benefits", "eligibility", "application_steps")):
        return None, "insufficient_core_evidence"
    scope = raw.get("geography")
    if not isinstance(scope, dict):
        return None, "scope_unknown"
    evidence = quote(scope.get("evidence"), document)
    states = scope.get("states")
    districts = scope.get("districts", [])
    level = scope.get("level")
    if (not evidence or level not in ("central", "state", "district")
            or not isinstance(states, list) or not 1 <= len(states) <= 36
            or not isinstance(districts, list) or len(districts) > 30
            or not all(isinstance(v, str) and len(v) <= 100 for v in states + districts)):
        return None, "scope_unknown"
    scope_text = normalized(evidence)
    states = list(dict.fromkeys(state_key(v) for v in states))
    if states == ["all"]:
        if level != "central" or not (
            re.search(r"\b(?:all india|across india|throughout india|all over india|nationwide|all states|entire country|across the country|throughout the country)\b", scope_text)
            or any(hindi_scope_contains(scope_text, phrase) for phrase in HINDI_NATIONWIDE)
            or any(gujarati_scope_contains(scope_text, phrase) for phrase in GUJARATI_NATIONWIDE)
        ):
            return None, "scope_unknown"
    elif not all(state_in_scope(v, scope_text) for v in states):
        if not (states == ["madhya pradesh"] and level == "state"
                and not districts and state_scope(candidate, document, evidence)):
            return None, "scope_unknown"
    # A matching name alone cannot move an HF lead to the wrong jurisdiction.
    meta = candidate.get("hf_import")
    if meta:
        from scripts.import_hf_bihar import dataset_scope
        expected = dataset_scope(meta.get("state_hint", "Bihar"))
        if (not expected or
                (expected == "Central" and level != "central") or
                (expected != "Central" and expected.casefold() not in states)):
            return None, "hf_scope_mismatch"
    if not all(district_in_scope(v, scope_text) for v in districts) or (level == "district" and not districts):
        return None, "scope_unknown"
    link = raw.get("application_url")
    allowed = {item["url"] for item in document["links"]} | {document["url"]}
    if not isinstance(link, str) or link not in allowed or not _trusted_https(link):
        link = None
    category = raw.get("category")
    category = category if category in CATEGORIES else "other"
    window = application_window(raw.get("window"), document, today)
    return {"description": " ".join(facts.get("description", []))[:2000],
            "benefits": facts.get("benefits", []), "eligibility_evidence": facts.get("eligibility", []),
            "required_documents": facts.get("documents", []),
            "application_steps": facts.get("application_steps", []),
            "government_level": level, "applicable_states": states,
            "applicable_districts": districts, "geographic_scope_known": True,
            "category": category, "official_information_url": document["url"],
            "official_application_url": link, "application_window": window,
            "application_deadline": window.get("closes_on") if window else None,
            "identity_evidence": identity, "geographic_evidence": evidence}, "validated"
