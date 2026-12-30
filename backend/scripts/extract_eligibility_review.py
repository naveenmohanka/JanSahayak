"""Read bounded official HTML and PDF sources and prepare eligibility review proposals.

This command only writes a review artifact. It neither updates the
catalogue nor produces rules consumable by the eligibility engine.
"""
import argparse
import hashlib
import json
import re
from collections import Counter, defaultdict
from concurrent.futures import ThreadPoolExecutor
from datetime import date, datetime, timezone
from pathlib import Path
from urllib.parse import urlsplit

from scripts.enrich_catalogue import (
    MAX_WORKERS, OfficialPageParser, _trusted_https, fetch_official_page,
)
from scripts.normalize_catalogue import DEFAULT_CURATED, normalize_text
from scripts.eligibility_language import unicode_key, language_hint, review_tags, parse_hindi_rules
from scripts.official_pdf_review import is_pdf_url, pdf_document
from scripts.district_portals import same_publisher


EXCLUDED_EXTENSIONS = (".doc", ".docx", ".xls", ".xlsx", ".zip")
RULE_VERSION = 2


def _target_url(url):
    return (
        isinstance(url, str) and _trusted_https(url)
        and not urlsplit(url).path.lower().endswith(EXCLUDED_EXTENSIONS)
        and not urlsplit(url).hostname.endswith("indiabudget.gov.in")
    )


def _target(name, identity, kind, url, source):
    return dict(name=name, identity=identity, kind=kind, url=url, source=source)


def targets(feed, curated):
    """Only active curated schemes missing rules and distinct discovery detail URLs."""
    primary, other = defaultdict(list), defaultdict(list)
    for scheme in curated:
        if (scheme.get("status") != "active" or scheme.get("eligibility_criteria")
                or scheme.get("eligibility_rule_groups")):
            continue
        urls = {scheme.get("official_source")}
        urls.update(ref.get("url") for ref in scheme.get("source_references", [])
                    if "eligibility" in str(ref.get("field", "")).casefold())
        for url in sorted(u for u in urls if _target_url(u)):
            primary[url].append(_target(scheme["name"], scheme["scheme_id"], "curated", url, url))
    for row in feed.get("items", []):
        url, source = row.get("url"), row.get("source")
        if (not row.get("id") or not normalize_text(row.get("name"))
                or not _target_url(url) or not _target_url(source)
                or url == source or url in primary):
            continue
        if not same_publisher(source, url):
            continue
        other[url].append(_target(row["name"], row["id"], "discovery", url, source))
    return dict(primary), dict(other)


def reviewed_targets(curated, reviewed_packs=()):
    """Monitor previously cited rules without replacing or re-approving them."""
    grouped = defaultdict(list)
    packs = {p.get("scheme_id"): p for p in reviewed_packs}
    for scheme in curated:
        if scheme.get("status") != "active":
            continue
        conditions = list(scheme.get("eligibility_criteria") or [])
        for group in scheme.get("eligibility_rule_groups") or []:
            conditions.extend(group.get("conditions") or [])
        source_ids = {c.get("source_reference_id") for c in conditions if c.get("source_reference_id")}
        urls = {s.get("url") for s in scheme.get("source_references", []) if s.get("source_id") in source_ids}
        pack = packs.get(scheme.get("scheme_id"))
        if (pack and pack.get("expected_name") == scheme.get("name")
                and pack.get("expected_level") == scheme.get("government_level")
                and set(pack.get("expected_states", [])) == set(scheme.get("applicable_states", []))):
            urls.add(pack.get("source", {}).get("url"))
        for url in sorted(u for u in urls if _target_url(u)):
            target = _target(scheme["name"], scheme["scheme_id"], "curated", url, url)
            target["watch_existing_rules"] = True
            grouped[url].append(target)
    return dict(grouped)


def select_batch(grouped, count, day):
    """Deterministic rotating pages, not the same first N URLs every day."""
    urls = sorted(grouped)
    if not urls or not count:
        return []
    start = day.toordinal() * count % len(urls)
    return [(url, grouped[url]) for url in
            (urls[start:] + urls[:start])[:min(count, len(urls))]]


def _name_variants(name):
    # Parenthesized acronym is optional only if it is the final acronym.
    stripped = re.sub(r"\s*\([A-Z0-9][A-Z0-9 .-]{1,20}\)\s*$", "", name)
    return {unicode_key(name), unicode_key(stripped)} - {""}


def _title_matches(name, titles):
    names = _name_variants(name)
    fragments = list(titles) + [part for title in titles for part in re.split(r"\s+\|\s+|\s+–\s+", title)]
    return bool(names.intersection(v for title in fragments for v in _name_variants(title)))


def _positive_section(heading):
    normalized = unicode_key(heading)
    return normalized in {
        "eligibility", "eligibility criteria", "who can apply", "who is eligible",
        "eligibility conditions", "qualification criteria", "beneficiary", "beneficiaries",
        "who can benefit", "eligible beneficiaries", "पात्रता", "पात्रता मापदंड",
        "पात्रता मानदंड", "आवेदन की पात्रता", "लाभार्थी", "पात्र लाभार्थी",
        "कौन आवेदन कर सकता है", "लाभार्थियों की पात्रता",
    }


def _rule(field, op, value):
    return {"field": field, "operator": op, "value": value}


def parse_candidate_rules(text):
    """Strict full-block patterns; ambiguous, conditional and compound text stays manual.

    Extract fragments only. Even a syntactically matched condition is not
    asserted to be necessary, sufficient, current or applicable to everyone.
    """
    value = normalize_text(text).rstrip(".।")
    if not value or len(value) > 240:
        return []
    hindi_rules = parse_hindi_rules(value)
    if hindi_rules:
        return hindi_rules
    age_range = re.fullmatch(
        r"(?:age(?: limit)?\s*:\s*|(?:the )?applicant must be (?:aged |between ))"
        r"(\d{1,3})\s*(?:to|and|[-–])\s*(\d{1,3})\s*years(?: old)?",
        value, re.I,
    )
    if age_range:
        low, high = map(int, age_range.groups())
        if 0 <= low <= high <= 120:
            return [_rule("age", "gte", low), _rule("age", "lte", high)]
    age_limit = re.fullmatch(
        r"(?:the )?applicant must be (at least|at most|under|over) (\d{1,3}) years old",
        value, re.I,
    )
    if age_limit:
        phrase, number = age_limit.groups()
        if 0 <= int(number) <= 120:
            return [_rule("age", {"at least": "gte", "at most": "lte", "under": "lt", "over": "gt"}[
                phrase.casefold()], int(number))]
    income = re.fullmatch(
        r"(?:the )?(annual family income|monthly income) (must not exceed|must be less than)"
        r"\s*(?:₹|rs\.?\s*|inr\s*)\s*(\d+(?:,\d+)*)(?:\s*(?:rupees|/-))?",
        value, re.I,
    )
    if income:
        field, phrase, number = income.groups()
        # Accept plain digits or valid Indian/international comma groupings only.
        if "," in number and not re.fullmatch(r"\d{1,3}(?:,\d{3})+|\d{1,2}(?:,\d{2})*,\d{3}", number):
            return []
        if len(number.replace(",", "")) > 9:
            return []
        amount = int(number.replace(",", ""))
        if amount > 0:
            return [_rule("annual_family_income" if field.casefold() == "annual family income" else "monthly_income",
                          "lte" if phrase.casefold() == "must not exceed" else "lt", amount)]
    return []


def _proposal(target, url, quote, heading, rule, content_hash, fetched_at):
    material = json.dumps([target["identity"], url, quote, rule], ensure_ascii=False, sort_keys=True)
    return {
        "proposal_id": hashlib.sha256(material.encode()).hexdigest()[:24],
        "status": "NEEDS_REVIEW",
        "target": target,
        "source_url": url,
        "section": heading,
        "evidence_quote": quote,
        "page_sha256": content_hash,
        "fetched_at": fetched_at,
        "proposed_condition": rule,
        "parser_version": RULE_VERSION,
        "language": language_hint(quote),
        "review_tags": review_tags(quote),
        "review_requirements": ["scheme identity", "current official rule", "AND/OR and exceptions",
                                "units and applicant definition", "geographic applicability"],
    }


def inspect_page(url, page_targets, fetcher=fetch_official_page):
    try:
        html, final_url = fetcher(url)
        if not _target_url(final_url) or urlsplit(final_url).hostname != urlsplit(url).hostname:
            raise ValueError("Invalid detail page identity")
        parser = OfficialPageParser()
        parser.feed(html)
        parser.close()
    except Exception as exc:
        return {"url": url, "status": "FETCH_FAILED", "failure_type": type(exc).__name__,
                "targets": page_targets, "proposals": [], "evidence": []}
    fetched_at = datetime.now(timezone.utc).isoformat()
    content_hash = hashlib.sha256(html.encode()).hexdigest()
    matched = [target for target in page_targets if _title_matches(target["name"], parser.page_headings)]
    candidates = [target for target in matched if target["kind"] == "curated"] or matched
    # A shared page must establish exactly one scheme identity, not merely mention a name.
    identities = {target["identity"] for target in candidates}
    base = {"url": final_url, "targets": page_targets, "page_headings": parser.page_headings[:10],
            "page_sha256": content_hash, "fetched_at": fetched_at}
    if len(identities) != 1:
        return dict(base, status="TITLE_UNCONFIRMED", evidence=[], proposals=[])
    target = candidates[0]
    evidence, proposals = [], {}
    for heading, quote in parser.blocks:
        if not _positive_section(heading):
            continue
        # Limit evidence per page; never treat truncation as a complete rule.
        if len(evidence) >= 20:
            break
        evidence.append({"section": heading, "quote": quote[:500], "truncated": len(quote) > 500,
                         "language": language_hint(quote), "review_tags": review_tags(quote)})
        if len(quote) <= 500:
            for rule in parse_candidate_rules(quote):
                proposal = _proposal(target, final_url, quote, heading, rule, content_hash, fetched_at)
                proposals[proposal["proposal_id"]] = proposal
    status = "PROPOSALS" if proposals else "EVIDENCE_ONLY" if evidence else "NO_ELIGIBILITY_SECTION"
    return dict(base, status=status, evidence=evidence, proposals=list(proposals.values()))



def _pdf_title_lines(pages):
    """Exact title candidates only, from the first two pages' initial lines."""
    titles = []
    for page in pages[:2]:
        lines = [normalize_text(line) for line in page.splitlines() if line.strip()][:18]
        for index in range(len(lines)):
            for width in (1, 2, 3):
                fragment = " ".join(lines[index:index + width])
                if len(fragment) > 220:
                    continue
                titles.append(fragment)
                stripped = re.sub(
                    r"^(?:operational guidelines for|guidelines for|scheme guidelines for)\s+",
                    "", fragment, flags=re.I,
                )
                if stripped != fragment:
                    titles.append(stripped)
    return list(dict.fromkeys(titles))


def _pdf_heading(line):
    return re.sub(r"^\d+(?:\.\d+)*[.)]?\s+", "", normalize_text(line))


def _pdf_blocks(page):
    """Read explicitly headed eligibility paragraphs; never flow across pages.

    Only the first block per explicit heading is captured. An inline label
    is also accepted. Layout ambiguities are deliberately left to review.
    """
    heading, parts = None, []
    for line in page.splitlines():
        cleaned = _pdf_heading(line)
        inline = cleaned.split(":", 1)
        explicit = _positive_section(cleaned) or (len(inline) == 2 and _positive_section(inline[0]))
        if explicit:
            if heading and parts:
                yield heading, " ".join(parts)
            heading = inline[0] if len(inline) == 2 else cleaned
            parts = [normalize_text(inline[1])] if len(inline) == 2 and inline[1].strip() else []
            continue
        if heading:
            if not cleaned:
                if parts:
                    yield heading, " ".join(parts)
                    heading, parts = None, []
                continue
            if re.match(r"^\s*\d+(?:\.\d+)+[.)]?\s+", line) or unicode_key(cleaned) in {
                "benefits", "application process", "documents required", "exclusions",
                "implementation", "लाभ", "आवेदन प्रक्रिया", "आवश्यक दस्तावेज", "अपात्रता",
            }:
                if parts:
                    yield heading, " ".join(parts)
                heading, parts = None, []
                continue
            # Do not strip numbered list content from the source quote.
            parts.append(normalize_text(line))
    if heading and parts:
        yield heading, " ".join(parts)



def _pdf_context_evidence(pages, limit=12):
    """Surface nearby mentions on identified PDFs without proposing a condition.

    A document can cover many sub-schemes; context mentions are specifically
    not eligibility conditions for the target scheme. Prefer explicit numeric
    or criteria wording, retain physical page references and exact snippets.
    """
    candidates = []
    for number, page in enumerate(pages, start=1):
        lines = page.splitlines()
        digest = hashlib.sha256(page.encode()).hexdigest()
        for index, raw in enumerate(lines):
            line = normalize_text(raw)
            if not (re.search(r"\b(?:eligibility|eligible|ineligible)\b", line, re.I)
                    or "पात्रता" in line or "पात्र लाभार्थी" in line):
                continue
            # Include consecutive surrounding lines, not another page.
            quote = line
            for continuation in lines[index + 1:index + 3]:
                if not continuation.strip():
                    break
                quote += " " + normalize_text(continuation)
            if quote == line and _positive_section(_pdf_heading(line)):
                continue
            priority = 0 if (re.search(r"\b(?:eligible age|age limit|income|eligibility criteria)\b", quote, re.I)
                             or "आयु" in quote or "आय सीमा" in quote) else 1
            candidates.append((priority, number, index, {
                "section": "Eligibility mention (context only)", "page_number": number,
                "quote": quote[:500], "truncated": len(quote) > 500,
                "page_sha256": digest, "language": language_hint(quote),
                "review_tags": review_tags(quote), "context_only": True,
            }))
    result, seen = [], set()
    for _, _, _, item in sorted(candidates, key=lambda value: value[:3]):
        key = item["page_number"], item["quote"]
        if key in seen:
            continue
        seen.add(key)
        result.append(item)
        if len(result) >= limit:
            break
    return result


def inspect_pdf(url, page_targets, reader=pdf_document):
    try:
        document = reader(url)
        final = document["url"]
        if not _target_url(final) or urlsplit(final).hostname != urlsplit(url).hostname:
            raise ValueError("Invalid PDF identity")
        pages = document["pages"]
        scanned = not any(page.strip() for page in pages)
        if scanned:
            return {"url": final, "status": "PDF_TEXT_UNAVAILABLE", "media_type": "pdf",
                    "targets": page_targets, "proposals": [], "evidence": []}
        titles = _pdf_title_lines(pages)
        matches = [target for target in page_targets if _title_matches(target["name"], titles)]
        identities = {target["identity"] for target in matches}
        fetched = datetime.now(timezone.utc).isoformat()
        base = {"url": final, "targets": page_targets, "media_type": "pdf",
                "document_sha256": document["document_sha256"], "fetched_at": fetched,
                "pages_scanned": len(pages), "page_limit": document["page_limit"]}
        if len(identities) != 1:
            return dict(base, status="TITLE_UNCONFIRMED", evidence=[], proposals=[])
        target = matches[0]
        base["matched_title_lines"] = [line for line in titles if _title_matches(target["name"], [line])][:3]
        evidence, proposals = [], {}
        for number, page in enumerate(pages, start=1):
            digest = hashlib.sha256(page.encode()).hexdigest()
            for heading, quote in _pdf_blocks(page):
                if len(evidence) >= 30:
                    break
                evidence.append({"section": heading, "page_number": number,
                                 "quote": quote[:500], "truncated": len(quote) > 500,
                                 "page_sha256": digest, "language": language_hint(quote),
                                 "review_tags": review_tags(quote)})
                if len(quote) <= 500:
                    for rule in parse_candidate_rules(quote):
                        proposal = _proposal(target, final, quote, heading, rule, digest, fetched)
                        # Same rule text on two pages must retain distinct evidence locations.
                        proposal["proposal_id"] = hashlib.sha256(
                            f'{proposal["proposal_id"]}:{number}'.encode()).hexdigest()[:24]
                        proposal.update(page_number=number, media_type="pdf",
                                        document_sha256=document["document_sha256"])
                        proposals[proposal["proposal_id"]] = proposal
            if len(evidence) >= 30:
                break
        if not evidence:
            context = _pdf_context_evidence(pages)
            if context:
                return dict(base, status="CONTEXT_EVIDENCE_ONLY", evidence=context, proposals=[])
        status = "PROPOSALS" if proposals else "EVIDENCE_ONLY" if evidence else "NO_ELIGIBILITY_SECTION"
        return dict(base, status=status, evidence=evidence, proposals=list(proposals.values()))
    except Exception as exc:
        return {"url": url, "media_type": "pdf", "status": "FETCH_FAILED",
                "failure_type": type(exc).__name__, "targets": page_targets,
                "proposals": [], "evidence": []}


def select_media_batch(grouped, count, day, reserved_pdf):
    """Reserve part of the same total budget for PDF sources, with HTML fallback."""
    pdfs = {url: rows for url, rows in grouped.items() if is_pdf_url(url)}
    html = {url: rows for url, rows in grouped.items() if not is_pdf_url(url)}
    chosen = select_batch(pdfs, min(reserved_pdf, max(1, count // 2), count), day)
    chosen += select_batch(html, count - len(chosen), day)
    if len(chosen) < count:
        remaining = {url: rows for url, rows in pdfs.items() if url not in {u for u, _ in chosen}}
        chosen += select_batch(remaining, count - len(chosen), day)
    return chosen


def build_review(feed, curated, day, curated_limit=8, discovery_limit=24,
                 fetcher=fetch_official_page, pdf_reader=pdf_document, watch_limit=0, reviewed_packs=()):
    if not 0 <= curated_limit <= 12 or not 0 <= discovery_limit <= 48:
        raise ValueError("Review fetch budget exceeded")
    if not 0 <= watch_limit <= curated_limit:
        raise ValueError("Reviewed watch must stay within the curated fetch budget")
    primary, other = targets(feed, curated)
    watch = reviewed_targets(curated, reviewed_packs) if watch_limit else {}
    # If a cited URL also appears in the missing-rule pool, inspect it as a watch
    # target. Avoid duplicate network work and leave ambiguous identities manual.
    for url in watch:
        primary.pop(url, None)
        other.pop(url, None)
    watched = select_media_batch(watch, watch_limit, day, 2)
    batch = watched + select_media_batch(primary, curated_limit - len(watched), day, 4) + select_media_batch(other, discovery_limit, day, 4)
    def inspect(pair):
        return inspect_pdf(*pair, reader=pdf_reader) if is_pdf_url(pair[0]) else inspect_page(*pair, fetcher=fetcher)
    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as pool:
        pages = list(pool.map(inspect, batch))
    outcomes = Counter(page["status"] for page in pages)
    proposals = [proposal for page in pages for proposal in page["proposals"]]
    return {
        "status": "REVIEW_ONLY", "day": day.isoformat(),
        "stats": {"curated_urls": len(primary), "discovery_urls": len(other),
                  "selected_urls": len(batch), "reviewed_watch_urls": len(watch),
                  "reviewed_watch_selected": len(watched), "pdf_urls": sum(is_pdf_url(url) for url, _ in batch),
                  "pdf_pages_scanned": sum(page.get("pages_scanned", 0) for page in pages),
                  "evidence_languages": dict(Counter(e["language"] for page in pages for e in page["evidence"])),
                  "context_only_blocks": sum(bool(e.get("context_only")) for page in pages for e in page["evidence"]),
                  "outcomes": dict(outcomes),
                  "proposals": len(proposals), "evidence_blocks": sum(len(page["evidence"]) for page in pages),
                  "auto_activated": 0},
        "pages": pages,
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--feed", type=Path, required=True)
    parser.add_argument("--curated", type=Path, default=DEFAULT_CURATED)
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--day", type=date.fromisoformat, default=datetime.now(timezone.utc).date())
    parser.add_argument("--curated-limit", type=int, default=8)
    parser.add_argument("--discovery-limit", type=int, default=24)
    parser.add_argument("--watch-limit", type=int, default=2)
    parser.add_argument("--reviewed-packs", type=Path, default=DEFAULT_CURATED.parent / "reviewed_eligibility.json")
    args = parser.parse_args()
    feed = json.loads(args.feed.read_text(encoding="utf-8"))
    curated = json.loads(args.curated.read_text(encoding="utf-8"))
    packs = []
    if args.reviewed_packs.is_file():
        manifest = json.loads(args.reviewed_packs.read_text(encoding="utf-8"))
        if manifest.get("schema_version") == 1 and manifest.get("review_status") == "source_verified_partial":
            packs = manifest.get("packs", [])
    review = build_review(feed, curated, args.day, args.curated_limit, args.discovery_limit,
                          watch_limit=min(args.watch_limit, args.curated_limit), reviewed_packs=packs)
    args.out.write_text(json.dumps(review, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(review["stats"], ensure_ascii=False))


if __name__ == "__main__":
    main()
