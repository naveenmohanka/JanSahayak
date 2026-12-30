from scripts.enrich_catalogue import enrich_candidate, enrich_feed, enrich_report, extract_facts


HTML = """
<html><body>
<h1>Official Scheme</h1>
<p>This is an official summary of support available under the scheme.</p>
<h2>Benefits</h2><ul><li>Financial assistance is provided to eligible households.</li></ul>
<h2>Eligibility</h2><p>The applicant must meet the notified household criteria.</p>
<h2>Documents Required</h2><li>Identity proof</li>
<h2>How to Apply</h2><p>Submit the application through the official portal.</p>
<a href="/apply">Apply online</a>
</body></html>
"""


def test_extracts_only_visible_section_facts_and_same_host_application_link():
    facts = extract_facts(HTML, "https://scheme.gov.in/details")
    assert facts["description"].startswith("This is an official summary")
    assert facts["benefits"] == ["Financial assistance is provided to eligible households."]
    assert facts["eligibility_evidence"] == ["The applicant must meet the notified household criteria."]
    assert facts["required_documents"] == ["Identity proof"]
    assert facts["application_steps"] == ["Submit the application through the official portal."]
    assert facts["official_application_url"] == "https://scheme.gov.in/apply"


def test_enrichment_preserves_candidate_classification_and_records_evidence():
    row = {"name": "Example Scheme", "review_status": "needs_review"}
    updated, status = enrich_candidate(
        "https://scheme.gov.in/index",
        row,
        fetcher=lambda _: (HTML, "https://scheme.gov.in/details"),
    )
    assert status == "enriched"
    assert updated["review_status"] == "needs_review"
    assert updated["description"].startswith("This is an official summary")
    assert updated["enrichment_evidence"][0]["page_url"] == "https://scheme.gov.in/details"


def test_enrichment_fails_closed_when_robots_policy_blocks():
    row, status = enrich_candidate(
        "https://scheme.gov.in/index",
        {"name": "Example"},
        fetcher=lambda _: (_ for _ in ()).throw(PermissionError("blocked")),
    )
    assert row["name"] == "Example"
    assert status == "policy_blocked"


def test_enrichment_is_bounded_and_does_not_select_budget_pdfs():
    reports = [{
        "source": "https://dept.gov.in/schemes",
        "candidates": [
            {"name": "Budget", "listed_url": "https://www.indiabudget.gov.in/doc/file.pdf"},
            {"name": "Public Scheme", "listed_url": "https://dept.gov.in/scheme/1"},
        ],
    }]
    enriched, stats = enrich_report(
        reports, limit=1,
        fetcher=lambda _: (HTML, "https://dept.gov.in/scheme/1"),
    )
    assert stats["selected"] == 1
    assert enriched[0]["candidates"][0]["name"] == "Budget"
    assert enriched[0]["candidates"][1]["description"].startswith("This is an official summary")


def test_enrichment_accepts_accumulated_public_feed_and_preserves_sightings():
    feed = {"items": [
        {"id": "one", "name": "Example", "source": "https://dept.gov.in/index",
         "url": "https://dept.gov.in/scheme/1", "publisher": "Department"},
        {"id": "two", "name": "Other", "source": "https://dept.gov.in/index",
         "url": "https://dept.gov.in/scheme/2", "publisher": "Department"},
    ]}
    enriched, stats = enrich_feed(
        feed, limit=1,
        fetcher=lambda _: (HTML, "https://dept.gov.in/scheme/1"),
    )
    assert stats["selected"] == 1
    assert len(enriched["items"]) == 2
    assert enriched["items"][0]["description"].startswith("This is an official summary")
    assert "description" not in enriched["items"][1]


