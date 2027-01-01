"""Bounded evidence-guided extraction. Every result uses the original gates."""
import json

from scripts.autonomous_validation import validate, quote
from scripts.evidence_gap_report import evidence_gap
from scripts.grounded_recovery import recover
from scripts.reviewed_source_identity import component_quote, component_retry
from scripts.candidate_research import text_key
from scripts.evidence_hints import evidence_hints, scoped_geography_hints

EXTRACTION_REVISION = "evidence-guided-v12"
MAX_REPAIRS = 8
REPAIRABLE = {"scope_unknown", "insufficient_core_evidence"}


def eligible_for_revision_retry(row, previous):
    """One re-evaluation per extraction revision for source-grounded gaps only."""
    from scripts.structured_mp_evidence import revision_retry
    if component_retry(row, previous):
        return True
    return (row.get("classification") != "VERIFIED_SCHEME"
            and previous.get("engine") == "autonomous-v1"
            and previous.get("result") in REPAIRABLE
            and ((previous.get("extraction_revision") != EXTRACTION_REVISION
                  and (previous.get("extraction_revision") != "evidence-guided-v11"
                       or previous.get("result") == "scope_unknown"))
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
    label = component_quote(candidate, document)
    if label:
        hints["identity"] = [label]
    raw = model("extract", name, model_document(document, name, hints))
    facts, reason = validator(candidate, document, raw, today)
    if facts:
        return raw, facts, reason
    gap = evidence_gap(reason, raw, document)
    if diagnostics is not None and gap:
        diagnostics.setdefault("validation_gaps", []).append(gap)
    if reason == "identity_not_grounded" and expected == "Puducherry" and isinstance(raw, dict):
        if diagnostics is not None:
            diagnostics["component_title_checked"] = True
        # Never replace a conflicting identity with the candidate's title.
        identity = raw.get("identity")
        missing = identity is None or (isinstance(identity, str) and not identity.strip())
        compatible = isinstance(identity, str) and text_key(identity) in {text_key(name), text_key(label)}
        if label and raw.get("kind") == "scheme" and (missing or compatible):
            raw = {**raw, "identity": label}
            facts, reason = validator(candidate, document, raw, today)
            if reason != "identity_not_grounded" and diagnostics is not None:
                diagnostics["restored_fields"] = ["identity"]
            if facts:
                return raw, facts, reason
            gap = evidence_gap(reason, raw, document)
    if reason == "scope_unknown" and isinstance(raw, dict):
        from scripts.labelled_scope_recovery import labelled_scope
        proposal = labelled_scope(candidate, document, raw)
        if proposal:
            repaired, result = validator(candidate, document, proposal, today)
            if repaired:
                if diagnostics is not None:
                    diagnostics.setdefault("restored_fields", []).append("geography")
                return proposal, repaired, result
    if reason in REPAIRABLE and isinstance(raw, dict):
        from scripts.structured_mp_evidence import restore_geography
        proposal = restore_geography(candidate, document, raw)
        if proposal:
            repaired, result = validator(candidate, document, proposal, today)
            if repaired:
                if diagnostics is not None:
                    diagnostics.setdefault("restored_fields", []).append("geography")
                return proposal, repaired, result
    if reason in REPAIRABLE | {"identity_not_grounded"} and isinstance(raw, dict):
        proposal, restored = recover(raw, document, name)
        if restored:
            repaired, result = validator(candidate, document, proposal, today)
            # Keep validated partials available for linked official sources.
            if repaired or (result == "insufficient_core_evidence"
                            and validator(candidate, document, proposal, today, allow_partial=True)[0]):
                if diagnostics is not None:
                    diagnostics.setdefault("restored_fields", []).extend(restored)
                if repaired:
                    return proposal, repaired, result
                raw, reason = proposal, result
                gap = evidence_gap(reason, raw, document)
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
            "list of English state keys. For district scope copy each district name exactly "
            "in its original script and include both state and district in the quote. "
            "Do not widen a district restriction. For explicit nationwide scope use central "
            "and [all]. A dataset hint alone is never evidence. Use only explicit scheme "
            "jurisdiction in the source; leave unknown if unsupported."
            if reason == "scope_unknown" else
            "Re-extract complete record using only exact source quotations."
        )
    })
    if retry_doc is document:
        return raw, facts, reason
    diagnostics["repair_attempted"] = True
    diagnostics["repair_reason"] = reason
    from scripts.autonomous_agent import AgentUnavailable
    try:
        retry_raw = model("extract", name, retry_doc)
    except AgentUnavailable as error:
        # A rejected optional repair must not erase the first extraction
        # or prevent an already permitted, linked source from filling gaps.
        if error.kind != "request_rejected" or error.stage != "extract":
            raise
        diagnostics["repair_result"] = "request_rejected"
        diagnostics["repair_failure"] = error.diagnostic()
        return raw, facts, reason
    retry_facts, retry_reason = validator(candidate, document, retry_raw, today)
    if (retry_facts and isinstance(scope, dict)
            and (scope.get("level") == "district" or scope.get("districts"))
            and retry_facts["government_level"] != "district"):
        diagnostics["repair_result"] = "scope_unknown"
        return raw, facts, reason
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
