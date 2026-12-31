from scripts.grounded_recovery import embedded_residence_scope


def test_recovers_complete_sentence_from_multisentence_eligibility():
    clause = "Students must attend school. Applicants must reside in Bihar."
    scope = embedded_residence_scope(None, [clause], {"text": clause})
    assert scope == {"level": "state", "states": ["bihar"], "districts": [],
                     "evidence": "Applicants must reside in Bihar."}


def test_hindi_sentence_is_grounded():
    clause = "छात्र विद्यालय में पढ़ते हों। आवेदक बिहार का मूल निवासी होना चाहिए।"
    assert embedded_residence_scope({}, [clause], {"text": clause})["states"] == ["bihar"]


def test_no_widening_or_invented_quotes():
    for clause in ("Applicants must reside in Bihar or Goa.",
                   "Applicants must not reside in Bihar.",
                   "Applicants must reside in Patna district of Bihar.",
                   "Applicants must reside in Bihar. Applicants must reside in Goa."):
        assert not embedded_residence_scope(None, [clause], {"text": clause})
    clause = "Applicants must reside in Bihar."
    assert not embedded_residence_scope(None, [clause], {"text": "Office in Bihar."})
    assert not embedded_residence_scope({"level": "district", "districts": ["Patna"]},
                                         [clause], {"text": clause})
    assert not embedded_residence_scope({"level": "unknown", "evidence": "Unverified claim"},
                                         [clause], {"text": clause})
