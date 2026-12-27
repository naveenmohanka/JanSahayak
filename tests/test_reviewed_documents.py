from app.services.scheme_catalogue import load_bundled_schemes
from app.services.reviewed_documents import PACKS, apply_documents, hydrate_documents
from app.services.normalized_catalogue import _curated_record
from scripts.load_catalogue import run


def test_document_packs_are_linked_and_idempotent():
    schemes = {s.scheme_id: s for s in load_bundled_schemes()}
    for key in PACKS:
        scheme = schemes[key]
        assert scheme.required_document_details
        refs = {r.source_id: r for r in scheme.source_references}
        for doc in scheme.required_document_details:
            assert doc.source_reference_id in refs
            assert str(refs[doc.source_reference_id].url).startswith("https://")
            assert doc.mandatory is None
        assert apply_documents([scheme])[0] == scheme
        record = _curated_record(scheme)
        assert record.required_document_details
        assert hydrate_documents(record, [scheme]) == record


def test_document_pack_does_not_change_other_scheme_identity():
    from app.schemas.scheme import Scheme
    schemes = load_bundled_schemes()
    scheme = next(s for s in schemes if s.scheme_id == "PMJDY-001")
    changed = scheme.model_copy(update={"name": "Different scheme", "required_documents": [],
                                       "required_document_details": []})
    assert not apply_documents([changed])[0].required_documents


def test_load_benchmark_small_smoke():
    report = run(count=30, workers=2, requests=2)
    assert report["nonempty"] == 2
    assert report["p95_ms"] > 0
    assert not report["truncated"]
