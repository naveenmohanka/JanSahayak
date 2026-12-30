"""Find duplicate candidates for review without changing published records."""
from collections import defaultdict
from difflib import SequenceMatcher
import re

from scripts.candidate_research import text_key
from scripts.mp_scheme_evidence import approved_detail_id


def areas(row, field):
    return frozenset(text_key(x) for x in row.get(field) or [] if x)


def compatible_scope(left, right):
    a, b = (areas(row, "applicable_states") for row in (left, right))
    return not a or not b or "all" in a or "all" in b or bool(a & b)


def variant(name):
    words = text_key(name).split()
    # Only remove a trailing acronym that spells the initials of the title.
    if len(words) >= 5 and words[-1] == "".join(w[0] for w in words[:-1]):
        words.pop()
    spellings = {"yojna": "yojana", "nischay": "nishchay"}
    return " ".join(spellings.get(w, w) for w in words) if len(words) >= 4 else ""


def keys(row):
    for name in [row["canonical_name"], *(row.get("alternate_names") or [])]:
        if name and text_key(name):
            yield ("title", text_key(name))
    detail = approved_detail_id(row.get("official_information_url"))
    if detail:
        yield ("mp_detail", detail)
    states = areas(row, "applicable_states")
    if not states or "all" in states:
        return
    scope = (states, areas(row, "applicable_districts"))
    title = variant(row["canonical_name"])
    if title:
        yield ("spelling", scope, title)
        passage = text_key(row.get("description") or "")
        if len(passage) >= 100 and row.get("category"):
            yield ("shared_text", scope, row["category"], passage[:100])


def similar_titles(left, right):
    a, b = sorted(variant(row["canonical_name"]) for row in (left, right))
    return (re.findall(r"\d+", a) == re.findall(r"\d+", b)
            and SequenceMatcher(None, a, b, autojunk=False).ratio() >= 0.85)


def match(left, right, common):
    if left["canonical_id"] == right["canonical_id"] or not compatible_scope(left, right):
        return None
    for key in common:
        if key[0] != "shared_text" or similar_titles(left, right):
            return key[0]
    return None


def is_duplicate(row, existing):
    wanted = set(keys(row))
    for other in existing:
        common = wanted.intersection(keys(other))
        if common and match(row, other, common):
            return other["canonical_id"]
    return None


def review_pairs(records, limit=30):
    """Report each pair once. Only IDs and the matching rule go into logs."""
    index = defaultdict(list)
    pairs = []
    for row in sorted(records, key=lambda item: item["canonical_id"]):
        seen = set()
        for key in dict.fromkeys(keys(row)):
            for other in index[key]:
                if other["canonical_id"] in seen:
                    continue
                reason = match(row, other, [key])
                if reason:
                    seen.add(other["canonical_id"])
                    pairs.append({"ids": [other["canonical_id"], row["canonical_id"]], "reason": reason})
                    if len(pairs) >= limit:
                        return pairs
            index[key].append(row)
    return pairs
