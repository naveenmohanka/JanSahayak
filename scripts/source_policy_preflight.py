"""Fetch only robots.txt for precisely reviewed public official source paths.

This is a discovery review tool, not an allowlist editor or scheme importer.
A successful result is a prerequisite for scoped human review, never permission
to acquire content automatically. Runtime workers still repeat their own gate.
"""
import argparse
from datetime import date
import json
from pathlib import Path
from urllib.parse import urlsplit

from scripts.enrich_catalogue import _trusted_https, robots_allowed
from scripts.source_access import automation_block_reason

REGISTRY = Path(__file__).resolve().parents[1] / "data/source_preflight_registry.json"
MAX_TARGETS = 12


def probe(registry, allowed=robots_allowed):
    entries = registry.get("sources")
    if (registry.get("schema_version") != 1 or not isinstance(entries, list)
            or not 1 <= len(entries) <= MAX_TARGETS
            or date.fromisoformat(registry["reviewed_on"]) > date.today()):
        raise ValueError("Invalid preflight registry")
    results = []
    for source in entries:
        target = source["target_url"]
        policy, terms = source["policy_url"], source["terms_url"]
        urls = (target, policy, terms)
        host = urlsplit(target).hostname
        outcome = "unreviewed_or_unsafe"
        if (source.get("review_status") == "reuse_reviewed"
                and source.get("kind") in ("directory", "detail", "pdf")
                and all(_trusted_https(url) and urlsplit(url).hostname == host
                        and not urlsplit(url).fragment and not urlsplit(url).query
                        for url in urls)):
            if any(automation_block_reason(url) for url in urls):
                outcome = "explicit_policy_hold"
            else:
                try:
                    outcome = "robots_gate_passed" if allowed(target) else "robots_denied_or_unavailable"
                except (OSError, ValueError):
                    outcome = "robots_denied_or_unavailable"
        results.append({"scope": source["scope"], "target_url": target,
                        "policy_url": policy, "terms_url": terms, "kind": source["kind"],
                        "result": outcome, "automatic_source_approved": False})
    return {"reviewed_paths": len(results), "results": results,
            "passed_robots_gate": sum(r["result"] == "robots_gate_passed" for r in results),
            "content_requests": 0, "database_writes": 0, "schemes_published": 0}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    report = probe(json.loads(REGISTRY.read_text()))
    args.out.write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps(report))


if __name__ == "__main__":
    main()
