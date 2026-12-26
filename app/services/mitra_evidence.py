"""Question-aware evidence retrieval from the selected, backend-approved record."""
from urllib.parse import urlsplit
from app.services.smart_search import tokens, bridge

SECTIONS = (
    ("benefits", ("description", "benefits"), "benefit money amount payment assistance paisa fayda लाभ राशि पैसा"),
    ("eligibility", ("eligibility_criteria", "eligibility_rule_groups", "condition_results",
                      "eligibility_group_results", "missing_information"), "eligible eligibility qualify income age caste पात्रता योग्य आय"),
    ("documents", ("required_documents", "required_document_details"), "document certificate proof paper kagaz दस्तावेज कागज प्रमाणपत्र"),
    ("application", ("application_url", "online_application_steps", "offline_application_steps",
                     "office_details", "contact_details"), "apply application form online offline registration office kaise आवेदन फॉर्म पंजीकरण"),
    ("availability", ("application_lifecycle", "availability_records", "availability_note",
                      "availability_status", "availability_match_note"), "deadline last date open closed availability apply kab अंतिम तारीख बंद खुला"),
)

def valid_url(value):
    if not isinstance(value, str):
        return False
    try:
        url = urlsplit(value)
        return url.scheme == "https" and bool(url.hostname) and not url.username and not url.password
    except ValueError:
        return False

def retrieve_evidence(scheme, question):
    """Rank sections, preserving authoritative decisions in the full record separately."""
    query = tokens(question) | bridge(question)
    ranked = []
    for section, keys, cues in SECTIONS:
        fields = {key: scheme[key] for key in keys if key in scheme and scheme[key] not in (None, [], "")}
        if not fields:
            continue
        score = 7 * len(tokens(cues) & query) + len(tokens(str(fields)) & query)
        ranked.append((score, section, fields))
    ranked.sort(key=lambda item: -item[0])
    # Always provide the top relevant sections; the full record remains available.
    evidence = [{"section": section, "facts": fields} for _, section, fields in ranked[:3]]
    sources = []
    seen = set()
    def add(url, label, verified):
        if valid_url(url) and url not in seen:
            sources.append({"url": url, "label": label, "verified_on": str(verified) if verified else None})
            seen.add(url)
    add(scheme.get("official_source"), "Official scheme information", scheme.get("last_verified"))
    # Application window sources are independently reviewed; only include them when relevant.
    if any(item["section"] == "availability" for item in evidence):
        window = scheme.get("application_lifecycle") or {}
        add(window.get("source_url"), "Application window evidence", window.get("verified_on"))
    # Include only references explicitly attached to retrieved facts.
    def reference_ids(value):
        if isinstance(value, dict):
            for key, item in value.items():
                if key == "source_reference_id" and isinstance(item, str):
                    yield item
                else:
                    yield from reference_ids(item)
        elif isinstance(value, list):
            for item in value:
                yield from reference_ids(item)
    ids = set(reference_ids(evidence))
    for ref in scheme.get("source_references", []):
        if ref.get("source_id") in ids and len(sources) < 5:
            add(ref.get("url"), ref.get("source_name") or "Official reference", ref.get("verified_on"))
    return evidence, sources
