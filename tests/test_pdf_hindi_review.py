from datetime import date
import shutil

import pytest

from scripts.eligibility_language import unicode_key, review_tags
from scripts.extract_eligibility_review import (
    inspect_page, inspect_pdf, parse_candidate_rules, select_media_batch,
)
from scripts.official_pdf_review import pdf_document, pdf_to_pages, MAX_PAGES


PDF = "https://dept.gov.in/guidelines.pdf"
TARGET = {"identity": "S1", "name": "Example Scheme", "kind": "curated",
          "source": PDF, "url": PDF}


def document(pages):
    return {"url": PDF, "pages": pages, "document_sha256": "a" * 64, "page_limit": MAX_PAGES}


def test_pdf_proposal_has_exact_page_and_document_identity():
    pages = ["Operational Guidelines for\nExample Scheme\n", "\n2.1 Eligibility Criteria\n\nApplicant must be aged 18 to 60 years.\n\nBenefits\n"]
    result = inspect_pdf(PDF, [TARGET], lambda _: document(pages))
    assert result["status"] == "PROPOSALS"
    assert result["pages_scanned"] == 2
    assert result["matched_title_lines"]
    assert len(result["proposals"]) == 2
    for proposal in result["proposals"]:
        assert proposal["page_number"] == 2
        assert proposal["document_sha256"] == "a" * 64
        assert len(proposal["page_sha256"]) == 64
        assert proposal["status"] == "NEEDS_REVIEW"
        assert proposal["evidence_quote"] == "Applicant must be aged 18 to 60 years."
        assert "evaluation_mode" not in proposal["proposed_condition"]


def test_pdf_does_not_guess_identity_or_cross_page_sections():
    result = inspect_pdf(PDF, [TARGET], lambda _: document(["Other Scheme\nEligibility\nApplicant must be at least 18 years old."]))
    assert result["status"] == "TITLE_UNCONFIRMED" and result["proposals"] == []
    result = inspect_pdf(PDF, [TARGET], lambda _: document(["Example Scheme\nEligibility\n", "Applicant must be at least 18 years old."]))
    assert result["status"] == "CONTEXT_EVIDENCE_ONLY"
    assert result["proposals"] == []
    assert all(item["context_only"] for item in result["evidence"])
    result = inspect_pdf(PDF, [TARGET], lambda _: document(["", ""]))
    assert result["status"] == "PDF_TEXT_UNAVAILABLE"


def test_pdf_inline_label_supports_evidence_and_tags_without_guessing():
    result = inspect_pdf(PDF, [TARGET], lambda _: document([
        "Example Scheme\n\nEligibility: Applicant must be at least 18 years old except special categories.\n\n"
    ]))
    assert result["status"] == "EVIDENCE_ONLY"
    assert "exception_or_relaxation" in result["evidence"][0]["review_tags"]
    assert result["proposals"] == []


def test_hindi_marks_and_number_patterns():
    assert unicode_key("पात्रता मानदंड:") == "पात्रता मानदंड"
    assert unicode_key("किसान") != unicode_key("किसन")
    assert parse_candidate_rules("आवेदक की आयु १८ से ६० वर्ष होनी चाहिए।") == [
        {"field": "age", "operator": "gte", "value": 18},
        {"field": "age", "operator": "lte", "value": 60},
    ]
    assert parse_candidate_rules("परिवार की वार्षिक आय २.५ लाख रुपये से अधिक नहीं होनी चाहिए।") == [
        {"field": "annual_family_income", "operator": "lte", "value": 250000},
    ]
    assert parse_candidate_rules("आवेदक की मासिक आय ₹15,000 से कम होनी चाहिए।") == [
        {"field": "monthly_income", "operator": "lt", "value": 15000},
    ]
    assert parse_candidate_rules("यदि आवेदक की आयु कम से कम 18 वर्ष होनी चाहिए।") == []
    assert parse_candidate_rules("आवेदक की आयु 18 से 60 वर्ष होनी चाहिए या छूट लागू है।") == []
    assert parse_candidate_rules("परिवार की वार्षिक आय 2.5 लाख से अधिक नहीं होनी चाहिए।") == []
    assert parse_candidate_rules("आवेदक की आयु 61 से 18 वर्ष होनी चाहिए।") == []
    assert "alternative" in review_tags("आवेदक किसान या श्रमिक हो।")


def test_hindi_html_heading_matches_and_preserves_quote():
    url = "https://dept.gov.in/scheme"
    html = "<h1>किसान सहायता योजना</h1><h2>पात्रता:</h2><p>आवेदक की आयु कम से कम १८ वर्ष होनी चाहिए।</p>"
    target = dict(TARGET, name="किसान सहायता योजना", url=url)
    result = inspect_page(url, [target], lambda _: (html, url))
    assert result["status"] == "PROPOSALS"
    assert result["proposals"][0]["language"] == "hi"
    assert result["proposals"][0]["proposed_condition"]["value"] == 18


def test_pdf_and_html_rotation_keeps_total_budget():
    group = {f"https://dept.gov.in/{i}.pdf": [] for i in range(5)}
    group.update({f"https://dept.gov.in/{i}": [] for i in range(7)})
    batch = select_media_batch(group, 6, date(2026, 12, 25), 2)
    assert len(batch) == 6 and len({u for u, _ in batch}) == 6
    assert sum(url.endswith(".pdf") for url, _ in batch) == 2
    assert select_media_batch(group, 6, date(2026, 12, 26), 2) != batch


def test_pdf_document_validates_data_and_redirect():
    result = pdf_document(PDF, lambda _: (b"%PDF-test", PDF), lambda _: ["Example Scheme"])
    assert len(result["document_sha256"]) == 64
    with pytest.raises(ValueError):
        pdf_document(PDF, lambda _: (b"invalid", PDF), lambda _: [])
    with pytest.raises(ValueError):
        pdf_document(PDF, lambda _: (b"%PDF-test", "https://other.gov.in/a.pdf"), lambda _: [])
    with pytest.raises(ValueError):
        pdf_document(PDF, lambda _: (b"%PDF-test", PDF), lambda _: ["x"] * (MAX_PAGES + 1))


def tiny_pdf():
    """Original synthetic fixture with a one-page text stream."""
    stream = b"BT /F1 16 Tf 50 700 Td (Example Scheme) Tj ET"
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
        b"<< /Length " + str(len(stream)).encode() + b" >>\nstream\n" + stream + b"\nendstream",
    ]
    data = b"%PDF-1.4\n"
    offsets = [0]
    for i, obj in enumerate(objects, 1):
        offsets.append(len(data))
        data += str(i).encode() + b" 0 obj\n" + obj + b"\nendobj\n"
    xref = len(data)
    data += b"xref\n0 6\n0000000000 65535 f \n"
    for offset in offsets[1:]:
        data += f"{offset:010d} 00000 n \n".encode()
    return data + b"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n" + str(xref).encode() + b"\n%%EOF\n"


@pytest.mark.skipif(not shutil.which("pdftotext") or not shutil.which("prlimit"), reason="bounded PDF tools not installed")
def test_real_poppler_extraction():
    pages = pdf_to_pages(tiny_pdf())
    assert len(pages) == 1
    assert "Example Scheme" in pages[0]


def test_multi_scheme_pdf_context_retains_subscheme_mention_but_never_proposes():
    result = inspect_pdf(PDF, [TARGET], lambda _: document([
        "Example Scheme\n", "1.1 Sub-schemes, Eligibility Criteria and Scale of Assistance\n"
        "Sub-scheme A: The eligible age for\npension is 60 years.\n"
    ]))
    assert result["status"] == "CONTEXT_EVIDENCE_ONLY"
    assert result["proposals"] == []
    assert any(e["page_number"] == 2 and e["context_only"] and "60 years" in e["quote"]
               for e in result["evidence"])
