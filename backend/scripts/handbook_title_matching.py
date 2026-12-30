"""Bilingual title hints, not identity verification or a translation service."""
import re
from collections import Counter
from difflib import SequenceMatcher
from scripts.legacy_handbook_layout import skeleton

# Distinctive domain concepts. Match Gujarati and English words/phrases via
# the same phonetic key, with generic assistance/scheme terms excluded.
CONCEPTS = {
    "widow": ("વિધવા", "widow"), "pension": ("પેન્શન", "pension"),
    "scholarship": ("શિષ્યવૃત્તિ", "scholarship"),
    "student": ("વિદ્યાર્થી", "વિદ્યાર્થીઓ", "student"), "school": ("શાળા", "school"),
    "hostel": ("છાત્રાલય", "હોસ્ટેલ", "hostel"), "girls": ("કન્યા", "દીકરી", "girl"),
    "women": ("મહિલા", "સ્ત્રી", "women", "female"), "marriage": ("લગ્ન", "marriage", "wedding"),
    "remarriage": ("પુનઃ લગ્ન", "remarriage"), "disability": ("દિવ્યાંગ", "disabled", "divyang", "disability"),
    "blind": ("અંધ", "blind"), "insurance": ("વીમા", "insurance", "vima"),
    "accident": ("અકસ્મ ત", "અકસ્માત", "accident"),
    "death": ("મૃત્યુ", "મરણ", "death", "marnotar"), "funeral": ("અંત્યેષ્ઠી", "funeral", "antyeshthi"),
    "housing": ("આવાસ", "મકાન", "housing", "house"), "electricity": ("વીજ", "વીજળી", "electricity", "electrification"),
    "wells": ("કૂવા", "well"), "pump": ("પંપ", "pump"), "solar": ("સોલાર", "સૌર", "solar"),
    "fisheries": ("માછલી", "મત્સ્ય", "માછીમાર", "fish"), "prawn": ("ઝીંગા", "prawn", "shrimp"),
    "pond": ("તળાવ", "pond"), "boat": ("બોટ", "હોડી", "boat"), "net": ("જાળ", "net"),
    "rope": ("રોપ", "દોરડું", "rope"), "motor": ("મોટર", "motor", "engine", "એન્જિન"),
    "cattle": ("પશુ", "ગાય", "cattle", "livestock"), "dairy": ("દૂધ", "દૂધઘર", "milk", "dairy"),
    "goat": ("બકરી", "બકરા", "goat"), "shed": ("શેડ", "shed"), "fodder": ("ઘાસચારો", "fodder"),
    "tractor": ("ટ્રેક્ટર", "tractor"), "thresher": ("થ્રેશર", "thresher"), "irrigation": ("સિંચાઈ", "irrigation"),
    "seed": ("બીજ", "seed"), "farming": ("ખેતી", "કૃષિ", "farmer", "farming", "agriculture"),
    "training": ("તાલીમ", "training", "coaching"), "exam": ("પરીક્ષા", "exam"),
    "foreign": ("વિદેશ", "foreign", "abroad", "overseas"), "pilot": ("પાયલોટ", "pilot"),
    "education": ("શિક્ષણ", "શૈક્ષણિક", "education", "study"), "loan": ("લોન", "ધિરાણ", "loan"),
    "interest": ("વ્યાજ", "interest"), "vehicle": ("વાહન", "vehicle"), "bus": ("બસ", "bus"),
    "transport": ("મુસાફરી", "પ્રવાસ", "transport", "travel"), "pass": ("પાસ", "pass"),
    "health": ("આરોગ્ય", "health", "medical", "તબીબી"), "hospital": ("હોસ્પિટલ", "hospital"),
    "nutrition": ("પોષણ", "nutrition"), "maternity": ("માતૃત્વ", "પ્રસૂતિ", "maternity", "pregnancy"),
    "children": ("બાળક", "બાળકો", "child"), "labour": ("શ્રમિક", "મજૂર", "labour", "worker", "shramik"),
    "construction": ("બાંધકામ", "construction"), "employment": ("રોજગાર", "employment"),
    "unemployment": ("બેરોજગાર", "unemployment"), "sports": ("રમત", "sports"),
    "dance": ("નૃત્ય", "dance", "garba", "ગરબા"), "award": ("એવોર્ડ", "પારિતોષિક", "award", "prize"),
    "competition": ("સ્પર્ધા", "competition"), "art": ("કલા", "art", "artist"),
    "exhibition": ("પ્રદર્શન", "exhibition"), "cluster": ("ક્લસ્ટર", "cluster"),
    "toolkit": ("સાધન", "ટૂલકિટ", "toolkit", "equipment"), "cottage": ("કુટીર", "cottage"),
    "rural": ("ગ્રામ્ય", "ગ્રામ", "rural"), "potter": ("કુંભાર", "માટીકામ", "potter", "pottery"),
    "handloom": ("હાથશાળ", "handloom"), "textile": ("કાપડ", "textile"),
    "handicraft": ("હસ્તકલા", "handicraft"), "industry": ("ઉદ્યોગ", "industry", "industrial"),
    "sc": ("અનુસૂચિત જાતિ", "scheduled caste"), "st": ("અનુસૂચિત જનજાતિ", "scheduled tribe", "tribal"),
    "obc": ("પછાત વર્ગ", "backward class", "obc"), "minority": ("લઘુમતી", "minority"),
    "community": ("સમૂહ", "group", "community"), "equipment": ("યંત્ર", "equipment", "machinery"),
    "market": ("બજાર", "market"), "storage": ("ગોડાઉન", "godown", "storage"),
    "horticulture": ("બાગાયત", "horticulture"), "garden": ("બગીચા", "garden"),
    "drip": ("ટપક", "drip"), "sprinkler": ("ફુવારા", "sprinkler"), "seedling": ("રોપા", "seedling"),
    "fruit": ("ફળ", "fruit"), "vegetable": ("શાકભાજી", "vegetable"),
    "talent": ("પ્રતિભા", "talent"), "religious": ("તીર્થ", "pilgrimage", "tirth"),
    "green": ("ગ્રીન", "green"), "migrant": ("સ્થળાંતર", "migrant"),
    "low_income": ("નિરાધાર", "નબળા", "destitute", "poor", "low income"),
}
CONCEPT_KEYS = {tag: tuple((phrase, skeleton(phrase)) for phrase in terms) for tag, terms in CONCEPTS.items()}
GENERIC = re.compile(r"\b(?:scheme|yojana|yojna|sahay|assistance|aid|government|gujarat|subsidy|program|programme|shri|dr|of|for|the|and)\b", re.I)
GUJ_GENERIC = ("યોજના", "સહાય", "આર્થિક સહાય", "ગુજરાત", "સરકાર", "માટે", "શ્રી")
GUJ_SUFFIXES = sorted((skeleton(x) for x in GUJ_GENERIC), key=len, reverse=True)


def distinctive(value):
    value = GENERIC.sub(" ", value)
    key = skeleton(value)
    # Only remove trailing generic Gujarati words; no arbitrary in-title removal.
    while True:
        new = next((key[:-len(s)] for s in GUJ_SUFFIXES if key.endswith(s) and len(key) > len(s) + 3), key)
        if new == key:
            return key
        key = new


def concepts(value):
    key = skeleton(value)
    gujarati = any("\u0a80" <= c <= "\u0aff" for c in value)
    result = set()
    for tag, terms in CONCEPT_KEYS.items():
        for term, alias in terms:
            if gujarati and any("\u0a80" <= c <= "\u0aff" for c in term):
                # Very short phonetic substrings produce too many accidental matches.
                if len(alias) >= 3 and alias in key:
                    result.add(tag)
                    break
            elif not gujarati and term.isascii() and re.search(r"\b" + re.escape(term) + r"\w*\b", value, re.I):
                result.add(tag)
                break
    return result


def build_index(rows, reviews):
    aliases = {r["slug"]: [r["name"]] for r in rows}
    for review in reviews:
        if review["slug"] in aliases:
            aliases[review["slug"]].extend([review["title"], *review.get("aliases", [])])
    index = [(slug, [(skeleton(n), distinctive(n)) for n in names],
              set().union(*(concepts(n) for n in names))) for slug, names in aliases.items()]
    frequency = Counter(tag for _, _, tags in index for tag in tags)
    weights = {tag: 1 / (1 + frequency[tag] ** .5) for tag in frequency}
    return index, weights


def compare(a, b):
    if min(len(a), len(b)) < 5 or min(len(a), len(b)) / max(len(a), len(b)) < .55:
        return 0
    return SequenceMatcher(None, a, b, autojunk=False).ratio()


def shortlist(title, index, weights):
    keys, tags = (skeleton(title), distinctive(title)), concepts(title)
    candidates = []
    for slug, aliases, other_tags in index:
        phonetic = max((compare(a, b) for pair in aliases for a, b in zip(keys, pair)), default=0)
        shared = tags & other_tags
        overlap = sum(weights[t] for t in shared)
        denominator = sum(weights.get(t, .10) for t in tags | other_tags)
        semantic = overlap / denominator if denominator and len(shared) >= 2 else 0
        # Semantic suggestions are kept below strong phonetic identity suggestions;
        # neither category is approved or published.
        if phonetic >= .79:
            candidates.append((slug, phonetic, "phonetic"))
        elif semantic >= .45:
            candidates.append((slug, .55 + .20 * semantic, "semantic"))
    return [{"slug": s, "score": round(score, 3), "method": method}
            for s, score, method in sorted(candidates, key=lambda x: (-x[1], x[0]))[:5]]
