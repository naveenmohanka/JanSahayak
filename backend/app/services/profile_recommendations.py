"""Conservative, reusable profile matching against the reviewed bundled rules.

Discovery candidates and budget/service records are deliberately outside this
eligibility assessment; they remain available in the normalized catalogue.
"""
from collections import Counter
from math import isfinite
from typing import Any

from app.services.eligibility_service import evaluate_scheme_eligibility
from app.services.normalized_catalogue import _curated_record
from app.services.scheme_catalogue import load_bundled_schemes, load_schemes
from app.engine.application_lifecycle import recommendable, india_today


def _category(scheme):
    return scheme.category or (scheme.issue_categories[0] if scheme.issue_categories else "")


def _active_schemes(category=None):
    today = india_today()
    curated = load_bundled_schemes()
    # Autonomous schemes have only manual eligibility evidence, never automatic MET.
    autonomous = [scheme for scheme in load_schemes() if scheme.scheme_id.startswith("DISC-")]
    return [
        scheme for scheme in [*curated, *autonomous]
        if scheme.status.value == "active" and recommendable(scheme, today)
        and (not category or _category(scheme).casefold() == category.strip().casefold())
    ]


def _conditions(scheme):
    yield from scheme.eligibility_criteria
    for group in scheme.eligibility_rule_groups:
        if group.rule_type != "informational":
            yield from group.conditions


def _kind(value):
    if isinstance(value, bool):
        return "boolean"
    if isinstance(value, int):
        return "number"
    if isinstance(value, float) and isfinite(value):
        return "number"
    if isinstance(value, str) and value.strip():
        return "text"
    return None


def _automatic(scheme):
    return [
        condition for condition in _conditions(scheme)
        if condition.evaluation_mode == "automatic"
        and condition.rule_type != "informational"
        and condition.field
    ]


def _supported(scheme):
    rules = _automatic(scheme)
    source_ids = {source.source_id for source in scheme.source_references}
    return bool(rules) and all(
        rule.source_reference_id in source_ids
        and _kind(rule.value) is not None
        and rule.operator in {"eq", "neq", "lt", "lte", "gt", "gte"}
        for rule in rules
    )


def _fields(schemes):
    fields = {}
    conflicts = set()
    for scheme in schemes:
        if not _supported(scheme):
            continue
        for rule in _automatic(scheme):
            kind = _kind(rule.value)
            field = fields.setdefault(rule.field, {
                "name": rule.field, "kind": kind, "guidance": [], "categories": [],
            })
            if field["kind"] != kind:
                conflicts.add(rule.field)
            if rule.description not in field["guidance"]:
                field["guidance"].append(rule.description)
            category = _category(scheme)
            if category and category not in field["categories"]:
                field["categories"].append(category)
    for name in conflicts:
        del fields[name]
    common = {"age": 0, "gender": 1, "monthly_income": 2, "annual_family_income": 3,
              "residence_type": 4}
    return sorted(fields.values(), key=lambda f: (common.get(f["name"], 5), f["name"]))


def recommendation_fields():
    schemes = _active_schemes()
    return {
        "categories": sorted({_category(s) for s in schemes if _category(s)}),
        "fields": _fields(schemes),
        "scope": "curated_active",
    }


def _clean_profile(raw, fields):
    # Accept only the exact, evidence-backed field types. No identity fields,
    # coercion of strings into booleans/numbers, or invented default values.
    clean = {}
    for field in fields:
        name, kind = field["name"], field["kind"]
        value = raw.get(name)
        if _kind(value) != kind:
            continue
        if kind == "number" and (value < 0 or value > 1e15):
            continue
        if kind == "text":
            value = value.strip()
            if len(value) > 100:
                continue
        clean[name] = value
    return clean


def _geography(scheme, state, district):
    states = {value.strip().casefold() for value in scheme.applicable_states}
    districts = {value.strip().casefold() for value in scheme.applicable_districts or []}
    if not states:
        return "UNKNOWN", ["state"]
    if "all" not in states:
        if not state:
            return "UNKNOWN", ["state"]
        if state.casefold() not in states:
            return "OUTSIDE", []
    if districts:
        if not state:
            return "UNKNOWN", ["state"]
        if not district:
            return "UNKNOWN", ["district"]
        if district.casefold() not in districts:
            return "OUTSIDE", []
    return "MATCHED", []


ROLE_HINTS = {
    "farmer": ("agriculture", "farmer", "farmers", "kisan"),
    "student": ("education", "student", "scholarship"),
    "vendor": ("street vendor", "street vendors", "svanidhi"),
    "artisan": ("artisan", "artisans", "craftspeople", "vishwakarma"),
    "worker": ("labour", "worker", "workers", "employment"),
    "entrepreneur": ("enterprise", "entrepreneur", "business", "self employment"),
}


def _role_bonus(record, occupation):
    from app.services.smart_search import tokens
    if occupation not in ROLE_HINTS:
        return 0
    words = tokens(" ".join([record.category or "", record.canonical_name, record.description or ""]))
    return int(any(tokens(term) <= words for term in ROLE_HINTS[occupation]))


def recommend_schemes(profile: dict[str, Any], state=None, district=None, category=None,
                      query=None, occupation=None):
    """Rank evaluated matches first; unknown never becomes eligibility."""
    state = (state or "").strip()
    district = (district or "").strip()
    schemes = _active_schemes(category)
    clean = _clean_profile(profile, _fields(schemes))
    items = []
    outside = 0
    for scheme in schemes:
        geography, geography_missing = _geography(scheme, state, district)
        if geography == "OUTSIDE":
            outside += 1
            continue
        supported = _supported(scheme)
        evaluation = evaluate_scheme_eligibility(scheme, clean) if supported else None
        outcome = evaluation["outcome"] if evaluation else "NO_RULES"
        missing = list(dict.fromkeys([
            *(evaluation["missing_information"] if evaluation else []),
            *geography_missing,
        ]))
        if outcome == "ELIGIBLE" and geography != "MATCHED":
            outcome = "UNKNOWN"
        explanation = (
            "Geographic applicability needs confirmation."
            if geography == "UNKNOWN" and outcome == "UNKNOWN"
            else evaluation["explanation"] if evaluation
            else "No complete evidence-backed automatic rule set is available."
        )
        items.append({
            "scheme": _curated_record(scheme),
            "outcome": outcome,
            "geography": geography,
            "missing_information": missing,
            "explanation": explanation,
            "eligibility": evaluation,
        })
    search = {}
    positions = {}
    if query and query.strip():
        from app.services.smart_search import rank_records, MAX_RECORDS
        ranked, mode = rank_records(query, [row["scheme"] for row in items[:MAX_RECORDS]])
        positions = {r.canonical_id: i for i, r in enumerate(ranked)}
        search = {"search_mode": mode, "search_truncated": len(items) > MAX_RECORDS}
        items = [row for row in items if row["scheme"].canonical_id in positions]

    def preference(row):
        record = row["scheme"]
        position = positions.get(record.canonical_id, 0)
        if positions:
            from app.services.smart_search import direct_name
            if direct_name(query, record):
                return -100
        return position - 2 * _role_bonus(record, occupation)

    order = {"ELIGIBLE": 0, "UNKNOWN": 1, "NO_RULES": 2, "NOT_ELIGIBLE": 3}
    items.sort(key=lambda row: (
        order[row["outcome"]],
        preference(row),
        len(row["missing_information"]) if row["outcome"] == "UNKNOWN" else 0,
        row["scheme"].canonical_name.casefold(),
        row["scheme"].canonical_id,
    ))
    counts = Counter(row["outcome"] for row in items)
    return {
        "scope": "curated_active",
        **search,
        "considered": len(schemes),
        "outside_location": outside,
        "counts": {key: counts[key] for key in order},
        "items": items,
    }
