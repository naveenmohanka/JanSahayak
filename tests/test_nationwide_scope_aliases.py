from datetime import date
from scripts.autonomous_validation import state_key, validate


def example(scope_text):
    name = "National Student Assistance Scheme"
    facts = {
        "description": ["The scheme supports student education."],
        "benefits": ["Students receive a monthly scholarship."],
        "eligibility": ["Eligible students must attend school."],
        "application_steps": ["Submit the form to the school office."],
    }
    url = "https://example.gov.in/scheme"
    document = {"url": url, "heading": name, "links": [],
                "text": " ".join([name, scope_text, *[v[0] for v in facts.values()]])}
    raw = {"kind": "scheme", "identity": name, "facts": facts,
           "geography": {"level": "central", "states": ["All India"], "districts": [],
                         "evidence": scope_text}}
    return validate({"canonical_name": name, "hf_import": {"state_hint": "Central"}},
                    document, raw, date(2026, 12, 29))


def test_nationwide_alias_still_requires_grounded_scope():
    assert state_key("All India") == "all"
    assert state_key("Pan-India") == "all"
    assert example("The scheme is available throughout India.")[1] == "validated"
    assert example("The ministry is based in India.")[1] == "scope_unknown"
