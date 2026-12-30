"""Daily review report: extracted dates are leads, not verified application windows."""
import argparse
import json
from collections import Counter
from datetime import date, datetime
from pathlib import Path
from zoneinfo import ZoneInfo


def build_review(records, today=None):
    today = today or datetime.now(ZoneInfo("Asia/Kolkata")).date()
    tasks = []
    counts = Counter()
    for record in records:
        classification = record.get("classification")
        window = record.get("application_window")
        raw_deadline = record.get("application_deadline")
        try:
            deadline = date.fromisoformat(str(raw_deadline)[:10]) if raw_deadline else None
        except ValueError:
            deadline = None
        if classification == "VERIFIED_SCHEME":
            if window:
                try:
                    verified = date.fromisoformat(window["verified_on"])
                    reason = ("VERIFY_CHANGED_SOURCE" if window.get("blocked_on") else
                              "RECHECK_WINDOW" if (today - verified).days > 30 else None)
                except (ValueError, KeyError, TypeError):
                    reason = "INVALID_WINDOW"
            else:
                reason = "VERIFY_APPLICATION_WINDOW"
        elif deadline:
            reason = "REVIEW_HISTORICAL_DEADLINE" if deadline < today else "VERIFY_EXTRACTED_DEADLINE"
        elif classification == "EXPIRED":
            reason = "VERIFY_EXPLICIT_CLOSURE"
        else:
            continue
        if not reason:
            continue
        counts[reason] += 1
        tasks.append({
            "id": record.get("canonical_id"),
            "name": record.get("canonical_name"),
            "reason": reason,
            "classification": classification,
            "unverified_extracted_deadline": deadline.isoformat() if deadline else None,
            "official_information_url": record.get("official_information_url"),
            "source_references": record.get("source_references", []),
        })
    priority = {"INVALID_WINDOW": 0, "RECHECK_WINDOW": 1, "VERIFY_APPLICATION_WINDOW": 2,
                "VERIFY_EXTRACTED_DEADLINE": 3, "REVIEW_HISTORICAL_DEADLINE": 4, "VERIFY_EXPLICIT_CLOSURE": 5, "VERIFY_CHANGED_SOURCE": 0}
    tasks.sort(key=lambda row: (priority[row["reason"]], row["id"] or ""))
    return {"as_of": today.isoformat(), "status": "REVIEW_ONLY",
            "stats": dict(counts), "auto_activated": 0, "tasks": tasks}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--preview", type=Path, required=True)
    parser.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    data = json.loads(args.preview.read_text(encoding="utf-8"))
    records = data["records"]
    if not isinstance(records, list):
        raise ValueError("Normalized preview must contain a records list")
    report = build_review(records)
    args.out.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"status": report["status"], "stats": report["stats"], "auto_activated": 0}))


if __name__ == "__main__":
    main()
