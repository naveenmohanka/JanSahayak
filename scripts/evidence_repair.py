"""Bounded evidence-guided extraction. Every result uses the original gates."""
import json

from scripts.autonomous_validation import validate, quote
from scripts.evidence_gap_report import evidence_gap
from scripts.grounded_recovery import recover
from scripts.evidence_hints import evidence_hints, scoped_geography_hints

EXTRACTION_REVISION = "evidence-guided-v7"
MAX_REPAIRS = 8
REPAIRABLE = {"scope_unknown", "insufficient_core_evidence"}


def eligible_for_revision_retry(row, previous):
    """One re-evaluation per extraction revision for source-grounded gaps only."""
    from scripts.structured_mp_evidence import revision_retry
    return (row.get("classification") != "VERIFIED_SCHEME"
            and previous.get("engine") == "autonomous-v1"
            and previous.get("result") in REPAIRABLE
            and (previous.get("extraction_revision") != EXTRACTION_REVISION
                 or revision_retry(row, previous)))


def model_document(document, name, hints, feedback=None):
    # Hints/feedback guide attention; they are not accepted as quote evidence.
    if not hints and not feedback:
        return document
    extra = {"evidence_hints": hints}
    if feedback:
        extra["validation_feedback"] = feedback
    proposed = {**document, **extra}
    size = len(json.dumps({"stage": "extract", "candidate_name": name,
                           "document": proposed, "claims": None}, ensure_ascii=False))
    return proposed if size <= 42000 else document


def promising_gap(gap, hints):
    if not gap or gap["reason"] not in REPAIRABLE or not gap["identity_quote_grounded"]:
        return False
    if gap["reason"] == "scope_unknown":
        return bool(gap["scope_quote_grounded"] or hints.get("geography"))
    fields = gap["missing_core"]
    return 0 < len(fields) <= 2 and all(hints.get(field) for field in fields)


def extract_with_repair(candidate, document, today, model, diagnostics, validator=validate):
    name = candidate["canonical_name"]
    text = document.get("text") or ""
    hints = evidence_hints(text)
    expected = (candidate.get("hf_import") or {}).get("state_hint")
    scoped = scoped_geography_hints(text, expected)
    if scoped:
        hints["geography"] = scoped
    raw = model("extract", name, model_document(document, name, hints))
    facts, reason = validator(candidate, document, raw, today)
    if facts:
        return raw, facts, reason
    gap = evidence_gap(reason, raw, document)
    if diagnostics is not None and gap:
        diagnostics.setdefault("validation_gaps", []).append(gap)
    if reason in REPAIRABLE | {"identity_not_grounded"} and isinstance(raw, dict):
        proposal, restored = recover(raw, document)
        if restored:
            if "identity" in restored:
                from scripts.candidate_research import text_key
                if text_key(proposal["identity"]) != text_key(name):
                    return raw, facts, reason
            repaired, result = validator(candidate, document, proposal, today)
            if repaired:
                if diagnostics is not None:
                    diagnostics["restored_fields"] = restored
                return proposal, repaired, result
    # At most one extra extraction per candidate, with a shared batch allowance.
    # Never retry unknown identities, non-schemes, rejected reviewers, or any
    # source that did not pass the original fetch/access/identity checks.
    if (diagnostics is None or diagnostics.get("_repair_allowance", 0) <= 0
            or diagnostics.get("repair_attempted") or not promising_gap(gap, hints)):
        return raw, facts, reason
    scope = raw.get("geography") if isinstance(raw, dict) else None
    scope_quote = quote(scope.get("evidence"), document) if isinstance(scope, dict) else None
    retry_doc = model_document(document, name, hints, {
        "reason": gap["reason"], "missing_core": gap["missing_core"],
        "scope_quote_grounded": gap["scope_quote_grounded"],
        "scope_issue": gap.get("scope_issue"),
        "previous_grounded_scope_quote": scope_quote if reason == "scope_unknown" else None,
        "expected_scope_hint": (candidate.get("hf_import") or {}).get("state_hint"),
        "instruction": (
            "Re-extract the complete record using exact source quotations. "
            "For geography, provide level central, state or district, a nonempty states "
            "list, and districts for district scope. Fill states with explicitly named states in the grounded scope quote when supported. For explicit nationwide scope use central and [all]. A dataset hint alone is never evidence. Use only explicit scheme jurisdiction "
            "in the source; leave unknown if unsupported."
            if reason == "scope_unknown" else
            "Re-extract complete record using only exact source quotations."
        )
    })
    if retry_doc is document:
        return raw, facts, reason
    diagnostics["repair_attempted"] = True
    diagnostics["repair_reason"] = reason
    retry_raw = model("extract", name, retry_doc)
    retry_facts, retry_reason = validator(candidate, document, retry_raw, today)
    diagnostics["repair_result"] = retry_reason
    if retry_facts:
        return retry_raw, retry_facts, retry_reason
    # Keep the first extraction's partial facts and follow links for the
    # existing multi-source recovery path. Neither result is automatically approved.
    return raw, facts, reason

def repair_summary(records, budget):
    attempts = approved = validated = 0
    for row in records:
        analysis = row.get("analysis") or {}
        diagnostics = analysis.get("diagnostics") or {}
        if diagnostics.get("repair_attempted") is True:
            attempts += 1
            if diagnostics.get("repair_result") == "validated":
                validated += 1
                approved += int(analysis.get("result") == "approved")
    return {"repair_budget": budget, "repair_attempts": attempts,
            "repair_validated": validated, "repair_approved": approved}

