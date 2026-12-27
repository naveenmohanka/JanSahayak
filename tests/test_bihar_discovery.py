from app.services.bihar_discovery import public_item


def test_public_directory_exposes_only_name_link_and_verification():
    record = {"canonical_id": "DISC-1", "canonical_name": "Example",
              "classification": "NEEDS_REVIEW", "hf_import": {
                  "slug": "example", "original_url": "https://www.myscheme.gov.in/schemes/example",
                  "claims": {"eligibility_text": "Unverified"}}}
    item = public_item(record)
    assert item.model_dump() == {"id": "DISC-1", "name": "Example", "verified": False,
                                 "official_url": record["hf_import"]["original_url"]}
    assert public_item({**record, "classification": "VERIFIED_SCHEME"}).verified


def test_rejects_mismatched_or_non_government_links():
    record = {"canonical_id": "DISC-1", "canonical_name": "Example",
              "hf_import": {"slug": "example", "original_url": "https://myscheme.gov.in.evil.test/schemes/example"}}
    assert public_item(record) is None
    record["hf_import"]["original_url"] = "https://www.myscheme.gov.in/schemes/other"
    assert public_item(record) is None
