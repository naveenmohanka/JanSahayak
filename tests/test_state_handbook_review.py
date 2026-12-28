from pathlib import Path
import shutil
import subprocess

import pytest

from scripts.state_handbook_review import build_queue, match_sections, read_pdf, sections, source_status


def lead(slug, name, url="https://example.gujarat.gov.in/scheme"):
    return {"slug": slug, "name": name, "apply_url": url, "department": "Education"}


def test_handbook_sections_capture_page_and_fields_without_publishing():
    pages = [
        "Contents\nયોજનાનું નામ : ઉદાહરણ યોજના\nયોજનાનો હેતુ  શૈક્ષણિક સહાય\n"
        "યોજનાનો લાભ લેવા માટે લાયકાતની પાત્રતા  ધોરણ દસ\n"
        "યોજનાના હેઠળ મળવાપાત્ર લાભ  સહાય રકમ\n",
        "યોજનાનો લાભ મેળવવા રજુ કરવાનો પુરાવો  પ્રમાણપત્ર\nઅરજી કરવાની રીત  ઓનલાઇન\n"
        "Scheme name: Example Two\nBenefits: test amount"
    ]
    items = sections(pages)
    assert len(items) == 2
    assert items[0]["pages"] == [1, 2]
    assert items[0]["fields"]["eligibility"][0]["text"] == "ધોરણ દસ"
    assert items[0]["fields"]["documents"][0]["page"] == 2
    assert items[0]["fields"]["application"][0]["text"] == "ઓનલાઇન"
    assert items[1]["fields"]["benefits"][0]["text"] == "test amount"


def test_matching_is_review_only_even_exact_and_ambiguous():
    rows = [lead("one", "Example"), lead("two", "Example"), lead("three", "Vidya Deep Yojana")]
    entries = match_sections(sections(["Scheme name: Example\nBenefits: old",
                                      "યોજનાનું નામ : વિદ્યાદીપ યોજના"]), rows, [])
    assert entries[0]["match_kind"] == "ambiguous_name"
    assert {m["slug"] for m in entries[0]["matches"]} == {"one", "two"}
    assert entries[1]["matches"][0]["slug"] == "three"
    assert entries[1]["match_kind"] == "phonetic_suggestion"
    assert all(e["status"] == "needs_current_official_evidence" for e in entries)
    queue = build_queue(rows, [], entries)
    assert queue["handbook_matched_sections"] == 2
    assert queue["new_publications"] == queue["database_writes"] == 0
    assert all("classification" not in r for b in queue["source_batches"] for r in b["leads"])


def test_reviewed_alias_and_no_match():
    rows = [lead("one", "Test Education Aid")]
    aliases = [{"slug": "one", "title": "Test Education Aid", "aliases": ["Example Grant"]}]
    entries = match_sections(sections(["Scheme name: Example Grant\nScheme name: Totally Unrelated"]), rows, aliases)
    assert entries[0]["match_kind"] == "exact_name"
    assert entries[1]["match_kind"] == "unmatched"
    assert build_queue(rows, aliases, entries)["outside_review_pack"] == 0


def test_queue_preserves_all_pending_and_blocks_restricted_links():
    rows = [lead("one", "One"), lead("two", "Two", "https://www.myscheme.gov.in/schemes/two"),
            lead("three", "Three", "https://sje.gujarat.gov.in/test"),
            lead("four", "Four", "http://example.gov.in/a"),
            lead("five", "Five", "https://user:password@example.gov.in/a")]
    result = build_queue(rows, [{"slug": "one"}])
    assert result["outside_review_pack"] == 4
    assert result["source_status_counts"] == {"policy_hold": 2, "no_trusted_https_link": 2}
    assert "password" not in str(result)
    assert source_status("https://[invalid") == "no_trusted_https_link"
    assert result["handbook_sections"] == 0


def test_invalid_pdf_fails_closed(tmp_path):
    path = tmp_path / "document.pdf"
    path.write_text("not pdf")
    with pytest.raises(ValueError, match="Invalid"):
        read_pdf(path)


def test_local_pdf_extraction(tmp_path):
    if not all(shutil.which(x) for x in ("pdfinfo", "pdftotext", "prlimit")):
        pytest.skip("Poppler+prlimit not installed")
    # Tiny original PDF with a plain text page, no dependencies or network.
    stream = b"BT /F1 12 Tf 30 120 Td (Scheme name: Example Grant) Tj ET"
    objects = [
        b"<< /Type /Catalog /Pages 2 0 R >>",
        b"<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
        b"<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 200] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
        b"<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
        b"<< /Length " + str(len(stream)).encode() + b" >>\nstream\n" + stream + b"\nendstream",
    ]
    pdf = b"%PDF-1.4\n"
    offsets = [0]
    for number, obj in enumerate(objects, 1):
        offsets.append(len(pdf))
        pdf += f"{number} 0 obj\n".encode() + obj + b"\nendobj\n"
    xref = len(pdf)
    pdf += b"xref\n0 6\n0000000000 65535 f \n"
    pdf += b"".join(f"{offset:010d} 00000 n \n".encode() for offset in offsets[1:])
    pdf += f"trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n{xref}\n%%EOF\n".encode()
    path = tmp_path / "document.pdf"
    path.write_bytes(pdf)
    import hashlib
    pages, digest = read_pdf(path)
    assert digest == hashlib.sha256(pdf).hexdigest()
    assert len(pages) == 1 and sections(pages)[0]["title"] == "Example Grant"


def test_authorized_export_remains_private_and_rejects_duplicate_ids(tmp_path):
    from scripts.state_handbook_review import read_export
    import json
    source = tmp_path / "export.json"
    row = {"id": "example-1", "title": "Example", "fields": {"documents": "Example certificate"},
           "official_url": "https://example.gujarat.gov.in/scheme"}
    source.write_text(json.dumps([row]))
    entries, digest = read_export(source)
    assert len(digest) == 64
    assert entries[0]["fields"]["documents"] == [{"record_id": "example-1", "text": "Example certificate"}]
    matched = match_sections(entries, [lead("one", "Example")], [])
    assert matched[0]["status"] == "needs_current_official_evidence"
    source.write_text(json.dumps([row, row]))
    with pytest.raises(ValueError, match="identity"):
        read_export(source)
    source.write_text(json.dumps([dict(row, official_url="https://myscheme.gov.in/schemes/a")]))
    assert read_export(source)[0][0]["official_url_hint"] is None
