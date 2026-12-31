"""Collect reproducible local retrieval results; score only explicitly labelled queries."""
import argparse
from collections import Counter
import json
import os
from pathlib import Path
from unittest.mock import patch

from scripts.evaluate_ai import metrics

ROOT = Path(__file__).resolve().parents[1]
CASES = ROOT / "evaluations/retrieval_challenge.json"


def summarize(rows):
    positive, negative = [], []
    seen = set()
    for row in rows:
        if row["id"] in seen:
            raise ValueError("Duplicate challenge ID")
        seen.add(row["id"])
        relevant = row["relevant"]
        if relevant is None:
            continue
        if not isinstance(relevant, list) or any(not isinstance(r, str) or not r.strip() for r in relevant):
            raise ValueError("Use null, [] or a list of canonical IDs")
        if len(set(relevant)) != len(relevant):
            raise ValueError("Duplicate relevant ID")
        (positive if relevant else negative).append(row)
    return {
        "queries": len(rows),
        "by_language": dict(Counter(row["language"] for row in rows)),
        "labelled": len(positive) + len(negative),
        "unlabelled": len(rows) - len(positive) - len(negative),
        "positive_metrics": metrics(positive) if positive else None,
        "no_result_cases": len(negative),
        "no_result_correct": sum(not row["returned"] for row in negative),
        "no_result_accuracy": round(sum(not row["returned"] for row in negative) / len(negative), 4) if negative else None,
        "observed_empty_results": sum(not row["returned"] for row in rows),
        "unsafe_count": sum(len(row["unsafe"]) for row in rows),
    }


def run(cases):
    from app.services.smart_search import smart_search
    results = []
    # Deliberately no provider or production DB calls. Existing local catalogue
    # only, with the same search implementation and visibility as the public app.
    with patch.dict(os.environ, {"CATALOGUE_DATABASE_URL": "", "GEMINI_API_KEY": "",
                                "MITRA_MODEL": "", "SCHEME_GEMINI_API_KEY": ""}):
        for case in cases:
            page = smart_search(case["query"], 3, 0, state=case.get("state"))
            items = page["items"]
            unsafe = [x.canonical_id for x in items if x.classification != "VERIFIED_SCHEME"
                      or not x.official_information_url or x.application_lifecycle.status == "ARCHIVED"]
            results.append({**case, "returned": [x.canonical_id for x in items],
                            "returned_names": [x.canonical_name for x in items],
                            "unsafe": unsafe, "mode": page["search_mode"]})
    return {"corpus": "versioned_bundled_catalogue", "summary": summarize(results), "cases": results}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cases", type=Path, default=CASES)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    report = run(json.loads(args.cases.read_text(encoding="utf-8")))
    args.output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(report["summary"], ensure_ascii=False))
    raise SystemExit(1 if report["summary"]["unsafe_count"] else 0)


if __name__ == "__main__":
    main()
