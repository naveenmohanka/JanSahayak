from scripts.evidence_gap_report import scope_issue


def test_scope_issue_distinguishes_grounding_from_shape():
    doc = {"text": "Applicants must reside in Bihar. The scheme operates across India."}
    assert scope_issue({"evidence": "Invented evidence", "level": "state", "states": ["Bihar"]}, doc) == "missing_or_ungrounded_quote"
    assert scope_issue({"evidence": "Applicants must reside in Bihar.", "level": "state", "states": ["Goa"]}, doc) == "state_not_in_quote"
    assert scope_issue({"evidence": "Applicants must reside in Bihar.", "level": "district", "states": ["Bihar"]}, doc) == "district_not_in_quote"
    assert scope_issue({"evidence": "The scheme operates across India.", "level": "central", "states": ["All India"]}, doc) == "other_scope_rejection"
