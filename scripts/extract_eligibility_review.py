"""Read bounded official HTML sources and prepare eligibility review proposals.

This command only writes a private review artifact. It neither updates the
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
from scripts.normalize_catalogue import DEFAULT_CURATED, name_key, normalize_text


EXCLUDED_EXTENSIONS = (".pdf", ".doc", ".docx", ".xls", ".xlsx", ".zip")
RULE_VERSION = 1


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
        if urlsplit(url).hostname != urlsplit(source).hostname:
            continue
        other[url].append(_target(row["name"], row["id"], "discovery", url, source))
    return dict(primary), dict(other)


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
    return {name_key(name), name_key(stripped)} - {""}


def _title_matches(name, titles):
    names = _name_variants(name)
    fragments = [part for title in titles for part in re.split(r"\s+\|\s+|\s+–\s+", title)]
    return bool(names.intersection(v for title in fragments for v in _name_variants(title)))


def _positive_section(heading):
    normalized = name_key(heading)
    return normalized in {
        "eligibility", "eligibility criteria", "who can apply", "who is eligible",
        "eligibility conditions", "qualification criteria", "beneficiary", "beneficiaries",
        "who can benefit", "eligible beneficiaries", "पात्रता", "पात्रता मापदंड",
        "पात्रता मानदंड", "आवेदन की पात्रता",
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
        evidence.append({"section": heading, "quote": quote[:500], "truncated": len(quote) > 500})
        if len(quote) <= 500:
            for rule in parse_candidate_rules(quote):
                proposal = _proposal(target, final_url, quote, heading, rule, content_hash, fetched_at)
                proposals[proposal["proposal_id"]] = proposal
    status = "PROPOSALS" if proposals else "EVIDENCE_ONLY" if evidence else "NO_ELIGIBILITY_SECTION"
    return dict(base, status=status, evidence=evidence, proposals=list(proposals.values()))


def build_review(feed, curated, day, curated_limit=8, discovery_limit=24, fetcher=fetch_official_page):
    if not 0 <= curated_limit <= 12 or not 0 <= discovery_limit <= 48:
        raise ValueError("Review fetch budget exceeded")
    primary, other = targets(feed, curated)
    batch = select_batch(primary, curated_limit, day) + select_batch(other, discovery_limit, day)
    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as pool:
        pages = list(pool.map(lambda pair: inspect_page(*pair, fetcher=fetcher), batch))
    outcomes = Counter(page["status"] for page in pages)
    proposals = [proposal for page in pages for proposal in page["proposals"]]
    return {
        "status": "REVIEW_ONLY", "day": day.isoformat(),
        "stats": {"curated_urls": len(primary), "discovery_urls": len(other),
                  "selected_urls": len(batch), "outcomes": dict(outcomes),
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
    args = parser.parse_args()
    feed = json.loads(args.feed.read_text(encoding="utf-8"))
    curated = json.loads(args.curated.read_text(encoding="utf-8"))
    review = build_review(feed, curated, args.day, args.curated_limit, args.discovery_limit)
    args.out.write_text(json.dumps(review, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(review["stats"], ensure_ascii=False))


if __name__ == "__main__":
    main()
