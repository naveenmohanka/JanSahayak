"""Count validation gaps without retaining quotes, model text or claim values."""
from collections import Counter
from scripts.autonomous_validation import quote, quoted_facts

CORE = ("description", "benefits", "eligibility", "application_steps")
REASONS = {"scope_unknown", "insufficient_core_evidence", "identity_not_grounded",
           "hf_scope_mismatch", "not_confirmed_scheme"}


def evidence_gap(reason, raw, document):
    if reason not in REASONS:
        return None
    model = raw if isinstance(raw, dict) else {}
    facts = model.get("facts")
    facts = quoted_facts(facts if isinstance(facts, dict) else {}, document)
    scope = model.get("geography")
    scope = scope if isinstance(scope, dict) else {}
    return {"reason": reason, "missing_core": [field for field in CORE if not facts.get(field)],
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
            if item["reason"] in ("scope_unknown", "hf_scope_mismatch"):
                counts["scope_quote_grounded" if item["scope_quote_grounded"]
                       else "scope_quote_absent_or_unsupported"] += 1
    return dict(counts)
