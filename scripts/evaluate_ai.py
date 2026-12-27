"""Reproducible catalogue retrieval evaluation. No personal data or provider calls by default."""
import argparse
import json
import os
from collections import defaultdict
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[1]


def metrics(rows, k=3):
    if not rows:
        return {"count": 0, "hit_at_k": 0, "recall_at_k": 0, "mrr": 0}
    n = len(rows)
    return {
        "count": n,
        "hit_at_k": round(sum(bool(set(r["returned"][:k]) & set(r["relevant"])) for r in rows) / n, 4),
        "recall_at_k": round(sum(len(set(r["returned"][:k]) & set(r["relevant"])) /
                                 len(r["relevant"]) for r in rows) / n, 4),
        "mrr": round(sum(next((1 / (i + 1) for i, key in enumerate(r["returned"][:k])
                               if key in r["relevant"]), 0) for r in rows) / n, 4),
    }


def evaluate(live=False):
    from app.services import smart_search, search_vectors
    cases = json.loads((ROOT / "evaluations/search_cases.json").read_text(encoding="utf-8"))
    # Use the versioned catalogue for reproducibility. Live mode can call Gemini
    # for these public test queries only and incurs provider usage.
    results = []
    with patch.dict(os.environ, {"CATALOGUE_DATABASE_URL": ""}):
        if not live:
            os.environ["GEMINI_API_KEY"] = ""
            os.environ["MITRA_MODEL"] = ""
        for case in cases:
            page = smart_search.smart_search(case["query"], 3, 0)
            items = page["items"]
            ids = [item.canonical_id for item in items]
            unsafe = [item.canonical_id for item in items if
                      item.classification != "VERIFIED_SCHEME" or not item.official_information_url
                      or item.application_lifecycle.status == "ARCHIVED"]
            results.append({**case, "returned": ids, "unsafe": unsafe, "mode": page["search_mode"]})
    groups = defaultdict(list)
    for row in results:
        groups[row["language"]].append(row)
    return {"mode": "provider_enabled" if live else "local_fallback",
            "k": 3, "overall": metrics(results),
            "by_language": {key: metrics(rows) for key, rows in groups.items()},
            "unsafe_count": sum(len(r["unsafe"]) for r in results), "cases": results}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--live", action="store_true", help="Allow configured Gemini provider calls")
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    report = evaluate(args.live)
    rendered = json.dumps(report, ensure_ascii=False, indent=2)
    if args.output:
        args.output.write_text(rendered + "\n", encoding="utf-8")
    print(json.dumps({k: v for k, v in report.items() if k != "cases"}, ensure_ascii=False, indent=2))
    raise SystemExit(1 if report["unsafe_count"] else 0)


if __name__ == "__main__":
    main()
