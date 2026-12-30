"""Synthetic CPU benchmark of local catalogue ranking. Never calls production or Gemini."""
import argparse
import json
import os
import resource
import statistics
import time
from concurrent.futures import ThreadPoolExecutor
from types import SimpleNamespace
from unittest.mock import patch

from app.services import smart_search, search_vectors

TOPICS = [
    ("Housing assistance", "housing", "Support to build a rural home"),
    ("Crop insurance", "agriculture", "Insurance for farmers and crops"),
    ("College scholarship", "education", "Student tuition assistance"),
    ("Hospital cover", "health", "Medical treatment support"),
    ("Street vendor credit", "livelihood", "Working capital for vendors"),
]
QUERIES = ["ghar banana hai", "fasal bima", "college fees", "hospital treatment", "street vendor loan"]


def records(count):
    result = []
    for i in range(count):
        title, category, description = TOPICS[i % len(TOPICS)]
        result.append(SimpleNamespace(canonical_id=f"synthetic-{i:06}",
            canonical_name=f"{title} {i}", alternate_names=[], category=category,
            description=description, benefits=[], eligibility_evidence=[], required_documents=[],
            ministry="", classification="VERIFIED_SCHEME", official_information_url="https://example.gov.in",
            application_lifecycle=SimpleNamespace(status="ONGOING")))
    return result


def run(count=6000, workers=4, requests=8):
    if not 1 <= count <= 20000 or not 1 <= workers <= 8 or not 1 <= requests <= 100:
        raise ValueError("Use 1–20000 records, 1–8 workers and 1–100 requests")
    rows = records(count)
    def page(**kwargs):
        return {"total": count, "items": rows[:kwargs["limit"]]}
    def search(i):
        start = time.perf_counter()
        result = smart_search.smart_search(QUERIES[i % len(QUERIES)], 10, 0)
        return time.perf_counter() - start, result
    start = time.perf_counter()
    with patch.object(smart_search, "search_normalized_schemes", side_effect=page), \
         patch.object(smart_search, "expand_intent", return_value=(set(), False)), \
         patch.object(search_vectors, "similarities", return_value={}):
        with ThreadPoolExecutor(max_workers=workers) as pool:
            results = list(pool.map(search, range(requests)))
    elapsed = time.perf_counter() - start
    times = sorted(t for t, _ in results)
    return {"synthetic_records": count, "ranking_cap": smart_search.MAX_RECORDS,
            "workers": workers, "requests": requests, "seconds": round(elapsed, 3),
            "requests_per_second": round(requests / elapsed, 2),
            "p50_ms": round(statistics.median(times) * 1000, 2),
            "p95_ms": round(times[min(len(times)-1, int(len(times)*0.95))] * 1000, 2),
            "peak_rss_kib_linux": resource.getrusage(resource.RUSAGE_SELF).ru_maxrss,
            "truncated": all(r["search_truncated"] for _, r in results),
            "nonempty": sum(bool(r["items"]) for _, r in results),
            "scope": "in-process synthetic local ranking; excludes database, HTTP and Gemini"}


def main():
    p = argparse.ArgumentParser()
    p.add_argument("--records", type=int, default=6000)
    p.add_argument("--workers", type=int, default=4)
    p.add_argument("--requests", type=int, default=8)
    p.add_argument("--output")
    args = p.parse_args()
    report = run(args.records, args.workers, args.requests)
    output = json.dumps(report, indent=2)
    print(output)
    if args.output:
        with open(args.output, "w", encoding="utf-8") as f:
            f.write(output + "\n")
    raise SystemExit(0 if report["nonempty"] == args.requests else 1)


if __name__ == "__main__":
    main()
