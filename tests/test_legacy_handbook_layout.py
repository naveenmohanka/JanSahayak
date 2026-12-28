from scripts.legacy_handbook_layout import extract_entries, label_field, scope_hint, skeleton
from scripts.state_handbook_review import match_sections, build_queue


def test_shruti_font_title_and_raw_cell_preserved():
    # Synthetic text in the legacy font's extraction representation.
    title = "વહાલી \x88દકર\x8e યોજના"
    raw = "Į. ૫૦,૦૦૦ /-"
    records = [
        {"page": 16, "header": title, "tables": [{"rows": [
            ["યોજનાનો હȱ° ુ", "ઉદાહરણ"],
            ["યોજના ક°ƛ̃ ȶરુ ƨȢતૃ છે ક° રાԌય ȶરુ ƨȢતૃ ?", "રાԌય ȶરુ ƨȢતૃ"],
            ["યોજના હઠ° ળ મળવાપા́ લાભ", raw],
            ["યોજનાનો લાભ લેવા માટ° લાભાથ\x98ની પા́તા", "example eligibility"],
        ]}]},
        {"page": 17, "header": None, "tables": [{"rows": [
            ["યોજનાનો લાભ મેળવવા રજુ કરવાના પરુ ાવા", "example proof"],
            ["અરજ ી કરવાની રીત (ઓનલાઈન/ઓફલાઈન)", "ઓનલાઈન"],
        ]}]},
        {"page": 18, "header": None, "is_index": True, "tables": [{"rows": [
            ["યોજના હઠ° ળ મળવાપા́ લાભ", "not the scheme"],
        ]}]},
    ]
    entry, = extract_entries(records)
    assert entry["title"] == title
    assert entry["pages"] == [16, 17]
    assert entry["fields"]["benefits"][0]["text"] == raw
    assert entry["fields"]["documents"][0]["page"] == 17
    assert entry["historical_scope_hint"] == "state_funding_hint"
    assert {"benefits", "eligibility", "documents", "application"} <= set(entry["fields"])
    rows = [{"name": "Vahli Dikri Yojana", "slug": "vd", "apply_url": "https://example.gov.in/scheme"}]
    result = match_sections([entry], rows, [])
    assert result[0]["matches"][0]["slug"] == "vd"
    assert result[0]["match_kind"] == "strong_title_suggestion"
    assert result[0]["status"] == "needs_current_official_evidence"
    assert build_queue(rows, [], result)["new_publications"] == 0


def test_labels_do_not_confuse_eligibility_and_benefits_or_district_contact():
    assert label_field("યોજનાનો લાભ લેિા માટે લાભાથીની પાતિ્રા") == "eligibility"
    assert label_field("યોજના હઠે ળ મળિાપાત ્રલાભ") == "benefits"
    assert label_field("યોજના અમલીકરણ થતી હોય તેને લાગુ પડતી જિલ્લા કચેરીનું નામ તથા જિલ્લા અધિકારીનો હોદ્દો") is None
    assert label_field("અજ્ઞાત") is None


def test_scope_is_a_funding_hint_only():
    assert scope_hint([{"text": "રાԌય ȶરુ ƨȢતૃ"}]) == "state_funding_hint"
    assert scope_hint([{"text": "ક°ƛ̃ ȶરુ ƨȢતૃ"}]) == "central_funding_hint"
    assert scope_hint([{"text": "ક°ƛ̃ તથા રાԌય ȶરુ ƨȢતૃ"}]) == "shared_funding_hint"
    assert scope_hint([]) == "unknown"


def test_duplicate_or_unrelated_titles_never_become_verified():
    rows = [{"name": "Example Rural Housing Scheme A", "slug": "a"},
            {"name": "Example Rural Housing Scheme B", "slug": "b"}]
    e = {"title": "ગ્રામ્ય આવાસ યોજના", "fields": {}, "font_encoding": "legacy_glyphs_unverified"}
    out = match_sections([e], rows, [])
    assert out[0]["status"] == "needs_current_official_evidence"
    assert out[0]["match_kind"] != "strong_title_suggestion"
