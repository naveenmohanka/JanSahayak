from scripts.evidence_hints import scoped_geography_hints


def test_scope_hints_prefer_expected_state_without_inventing_text():
    text = "Applicants must be residents of Bihar. " + ("Other details. " * 45) + "Applicants must be residents of Goa."
    hints = scoped_geography_hints(text, "Goa")
    assert hints and all(h in text and "Goa" in h for h in hints)
    assert not scoped_geography_hints(text, "Kerala")


def test_central_hints_require_explicit_nationwide_wording():
    assert not scoped_geography_hints("The ministry is based in India.", "Central")
    text = "The scheme is available throughout India."
    assert scoped_geography_hints(text, "Central") == [text]
