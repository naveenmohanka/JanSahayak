from scripts.evidence_hints import scoped_geography_hints


def test_prefers_complete_residence_over_office_address():
    text = ("The office is located in Bihar. "
            "Applicants must reside in Bihar. Applications are submitted online.")
    hints = scoped_geography_hints(text, "Bihar")
    assert hints[0] == "Applicants must reside in Bihar."
    assert all(hint in text for hint in hints)


def test_hindi_residence_is_preserved_verbatim():
    text = "आवेदन प्रक्रिया। आवेदक बिहार का मूल निवासी होना चाहिए।"
    assert scoped_geography_hints(text, "Bihar")[0] == "आवेदक बिहार का मूल निवासी होना चाहिए।"


def test_ambiguous_or_other_state_is_not_prioritized():
    text = ("Applicants must reside in Bihar or Goa. "
            "Applicants must reside in Goa. The office is in Bihar.")
    hints = scoped_geography_hints(text, "Bihar")
    assert "Applicants must reside in Bihar or Goa." not in hints
    assert "Applicants must reside in Goa." not in hints
    assert scoped_geography_hints(text, None) == []


def test_central_hint_remains_available():
    text = "The scheme operates across India."
    assert scoped_geography_hints(text, "Central") == [text]
