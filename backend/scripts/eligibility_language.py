"""Narrow Hindi eligibility fragments, Unicode-safe title/heading matching."""
import re
import unicodedata
from decimal import Decimal, InvalidOperation

from scripts.normalize_catalogue import normalize_text


def unicode_key(value):
    # Python's \w drops Devanagari combining marks. Keep letters, numbers,
    # and marks; normalize punctuation and whitespace without transliteration.
    chars = []
    for char in normalize_text(value).casefold():
        chars.append(char if unicodedata.category(char)[0] in "LNM" else " ")
    return " ".join("".join(chars).split())


def language_hint(text):
    hindi = bool(re.search(r"[\u0900-\u097f]", text))
    latin = bool(re.search(r"[A-Za-z]", text))
    return "mixed" if hindi and latin else "hi" if hindi else "en" if latin else "unknown"


def review_tags(text):
    """Highlight potentially complex wording, not interpret its logical meaning."""
    lower = " " + normalize_text(text).casefold() + " "
    groups = {
        "exception_or_relaxation": (r"\b(?:except|exemption|unless|relaxation)\b", ("अपवाद", "छूट", "को छोड़कर")),
        "conditional": (r"\b(?:if|subject to|provided that|depending on)\b", ("यदि", "अगर", "शर्त")),
        "alternative": (r"\b(?:either|or)\b", (" या ", " अथवा ")),
        "geographic_scope": (r"\b(?:district|state|domicile|resident)\b", ("जिला", "राज्य", "निवासी")),
    }
    return [tag for tag, (pattern, phrases) in groups.items()
            if re.search(pattern, lower) or any(phrase in lower for phrase in phrases)]


def _rule(field, operator, value):
    return {"field": field, "operator": operator, "value": value}


def _amount(number, scale):
    if "," in number and not re.fullmatch(r"\d{1,3}(?:,\d{3})+|\d{1,2}(?:,\d{2})*,\d{3}", number):
        return None
    if len(number) > 15:
        return None
    try:
        amount = Decimal(number.replace(",", "")) * {
            "लाख": 100000, "हजार": 1000, "हज़ार": 1000, None: 1,
        }[scale]
    except InvalidOperation:
        return None
    if not 0 < amount <= 1_000_000_000 or amount != amount.to_integral_value():
        return None
    return int(amount)


def parse_hindi_rules(text):
    """Full-block, explicit age and INR constraints only; all results remain proposals."""
    value = normalize_text(text).rstrip(".।")
    if not value or len(value) > 240:
        return []
    age = re.fullmatch(
        r"आवेदक की आयु (\d{1,3})\s*(?:से|[-–])\s*(\d{1,3}) वर्ष(?: के बीच)? होनी चाहिए", value
    )
    if age:
        low, high = map(int, age.groups())
        if 0 <= low <= high <= 120:
            return [_rule("age", "gte", low), _rule("age", "lte", high)]
    single = re.fullmatch(
        r"आवेदक की आयु (कम से कम|अधिकतम) (\d{1,3}) वर्ष होनी चाहिए", value
    )
    if single:
        phrase, number = single.groups()
        if 0 <= int(number) <= 120:
            return [_rule("age", "gte" if phrase == "कम से कम" else "lte", int(number))]
    income = re.fullmatch(
        r"(परिवार की वार्षिक आय|आवेदक की मासिक आय)\s*(₹|रु\.?)?\s*"
        r"(\d+(?:,\d+)*(?:\.\d{1,2})?)\s*(लाख|हजार|हज़ार)?\s*(रुपये|रुपए|रु\.?)?\s*"
        r"से (अधिक नहीं|कम) होनी चाहिए", value,
    )
    if income:
        field, prefix, digits, scale, suffix, limit = income.groups()
        if not (prefix or suffix):
            return []
        amount = _amount(digits, scale)
        if amount is not None:
            return [_rule("annual_family_income" if field == "परिवार की वार्षिक आय" else "monthly_income",
                          "lte" if limit == "अधिक नहीं" else "lt", amount)]
    return []
