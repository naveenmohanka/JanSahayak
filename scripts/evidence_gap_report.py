"""Count validation gaps without retaining quotes, model text or claim values."""
from collections import Counter
from scripts.autonomous_validation import (quote, quoted_facts, normalized, state_key, state_in_scope, district_in_scope,
    HINDI_NATIONWIDE, GUJARATI_NATIONWIDE, hindi_scope_contains, gujarati_scope_contains)
import re

CORE = ("description", "benefits", "eligibility", "application_steps")
REASONS = {"scope_unknown", "insufficient_core_evidence", "identity_not_grounded",
           "hf_scope_mismatch", "not_confirmed_scheme"}


def scope_issue(scope, document):
    """Explain a rejected scope without storing source text or model output."""
    evidence = quote(scope.get("evidence"), document)
    if not evidence:
        return "missing_or_ungrounded_quote"
    level, states, districts = scope.get("level"), scope.get("states"), scope.get("districts", [])
    if level not in ("central", "state", "district"):
        return "invalid_level"
    if (not isinstance(states, list) or not 1 <= len(states) <= 36
            or not isinstance(districts, list) or len(districts) > 30
            or not all(isinstance(v, str) and len(v) <= 100 for v in states + districts)):
        return "invalid_state_or_district_list"
    states = list(dict.fromkeys(state_key(v) for v in states))
    text = normalized(evidence)
    if states == ["all"]:
        nationwide = (re.search(r"\b(?:all india|across india|throughout india|all over india|nationwide|all states|entire country|across the country|throughout the country)\b", text)
                      or any(hindi_scope_contains(text, p) for p in HINDI_NATIONWIDE)
                      or any(gujarati_scope_contains(text, p) for p in GUJARATI_NATIONWIDE))
        if level != "central" or not nationwide:
            return "nationwide_not_explicit"
    elif not all(state_in_scope(v, text) for v in states):
        return "state_not_in_quote"
    if (level == "district" and not districts) or not all(district_in_scope(v, text) for v in districts):
        return "district_not_in_quote"
    return "other_scope_rejection"


def evidence_gap(reason, raw, document):
    if reason not in REASONS:
        return None
    model = raw if isinstance(raw, dict) else {}
    facts = model.get("facts")
    facts = quoted_facts(facts if isinstance(facts, dict) else {}, document)
    scope = model.get("geography")
    scope = scope if isinstance(scope, dict) else {}
    return {"reason": reason,
            "scope_issue": scope_issue(scope, document) if reason == "scope_unknown" else None, "missing_core": [field for field in CORE if not facts.get(field)],
            "identity_quote_grounded": bool(quote(model.get("identity"), document)),
            "scope_quote_grounded": bool(quote(scope.get("evidence"), document)),
            "scope_shape_present": (scope.get("level") in ("central", "state", "district")
                                    and isinstance(scope.get("states"), list)
                                    and bool(scope["states"]))}


def summarize_gaps(records):
    """Count failed source extractions, not unique candidates or publications."""
    counts = Counter()
    for row in records:
        analysis = row.get("analysis") or {}
        for item in (analysis.get("diagnostics") or {}).get("validation_gaps", []):
            counts["source_attempts_with_gap"] += 1
            counts["reason:" + item["reason"]] += 1
            for field in item["missing_core"]:
                counts["missing:" + field] += 1
            if item.get("scope_issue"):
                counts["scope_issue:" + item["scope_issue"]] += 1
            if item["reason"] in ("scope_unknown", "hf_scope_mismatch"):
                counts["scope_quote_grounded" if item["scope_quote_grounded"]
                       else "scope_quote_absent_or_unsupported"] += 1
    return dict(counts)
