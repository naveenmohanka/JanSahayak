"""Normalize discovery sightings without promoting them to verified schemes."""
import argparse
import hashlib
import json
import os
import re
import unicodedata
from collections import defaultdict
from datetime import datetime, timezone
from pathlib import Path
from urllib.parse import urlsplit

DEFAULT_CURATED = Path(__file__).resolve().parents[1] / "data" / "schemes.json"
DEFAULT_ALIASES = Path(__file__).resolve().parents[1] / "data" / "scheme_aliases.json"
GOVERNMENT_SUFFIXES = (".gov.in", ".nic.in", ".gov", ".ap.gov.in")


def normalize_text(value):
    """NFKC-normalize and collapse Unicode whitespace while retaining text."""
    if value is None:
        return ""
    return " ".join(unicodedata.normalize("NFKC", str(value)).split())


def name_key(value):
    normalized = normalize_text(value).casefold()
    return " ".join(re.findall(r"[^\W_]+", normalized, flags=re.UNICODE))


def is_government_url(value):
    try:
        parts = urlsplit(value)
        host = (parts.hostname or "").casefold().rstrip(".")
    except (TypeError, ValueError):
        return False
    return parts.scheme == "https" and bool(host) and any(
        host == suffix.lstrip(".") or host.endswith(suffix)
        for suffix in GOVERNMENT_SUFFIXES
    )


def safe_url(value):
    if not isinstance(value, str):
        return None
    try:
        parts = urlsplit(value)
    except (TypeError, ValueError):
        return None
    if parts.scheme != "https" or not parts.hostname or len(value) > 2048:
        return None
    if re.search(r"[\s\\]", value):
        return None
    return value


def source_reference(url, name, source_type, evidence, first_seen=None, last_seen=None):
    clean_url = safe_url(url)
    if not clean_url:
        return None
    return {
        "source_name": normalize_text(name) or urlsplit(clean_url).hostname,
        "url": clean_url,
        "source_type": source_type,
        "evidence": evidence,
        "first_seen_at": first_seen,
        "last_seen_at": last_seen,
    }


def classify_category(name, description=""):
    text = f"{name} {description}".casefold()
    rules = (
        ("agriculture", ("farmer", "agriculture", "kisan", "crop", "irrigation")),
        ("education", ("scholarship", "student", "education", "school", "college")),
        ("health", ("health", "medical", "maternity", "hospital", "insurance")),
        ("social_security", ("pension", "disability", "widow", "old age", "social security")),
        ("housing", ("housing", "awas", "home", "dwelling")),
        ("energy", ("solar", "electricity", "energy", "bijli")),
        ("employment", ("employment", "livelihood", "vendor", "skill", "worker")),
        ("financial_inclusion", ("bank", "credit", "loan", "insurance", "financial inclusion")),
    )
    matches = [category for category, words in rules if any(word in text for word in words)]
    return matches[0] if len(matches) == 1 else None


def _clean_text_list(value):
    if not isinstance(value, list):
        return []
    return list(dict.fromkeys(
        normalize_text(item) for item in value
        if isinstance(item, (str, int, float)) and normalize_text(item)
    ))


def _iso_date(value):
    if not value:
        return None
    candidate = normalize_text(value)
    try:
        datetime.fromisoformat(candidate.replace("Z", "+00:00"))
        return candidate
    except ValueError:
        try:
            from datetime import date
            return date.fromisoformat(candidate).isoformat()
        except ValueError:
            return None


def load_alias_index(alias_data):
    aliases = {}
    for item in alias_data.get("aliases", []):
        canonical_id = normalize_text(item.get("canonical_id"))
        canonical_name = normalize_text(item.get("canonical_name"))
        if not canonical_id or not canonical_name:
            raise ValueError("Alias entry requires canonical_id and canonical_name")
        for value in [canonical_name, *item.get("aliases", [])]:
            key = name_key(value)
            if not key:
                continue
            previous = aliases.get(key)
            if previous and previous["canonical_id"] != canonical_id:
                raise ValueError(f"Alias maps to multiple canonical IDs: {value}")
            aliases[key] = {
                "canonical_id": canonical_id,
                "canonical_name": canonical_name,
                "alias_type": item.get("alias_type", "official"),
                "evidence_url": item.get("evidence_url"),
            }
    return aliases


def _stable_id(prefix, *parts):
    material = "\0".join(normalize_text(part) for part in parts)
    return prefix + hashlib.sha256(material.encode("utf-8")).hexdigest()[:24].upper()


def stable_content_hash(record):
    """Hash substantive facts, excluding freshness-only timestamps."""
    stable = {key: value for key, value in record.items()
              if key not in ("version", "freshness_at", "origin", "content_hash", "analysis")}
    window = stable.get("application_window")
    if isinstance(window, dict) and window.get("mode") == "rolling":
        stable["application_window"] = {key: value for key, value in window.items() if key not in ("verified_on", "checked_on", "blocked_on")}
        if window.get("blocked_on"):
            stable["application_window"]["blocked"] = True
    references = []
    for reference in stable.get("source_references", []):
        cleaned = dict(reference)
        cleaned.pop("first_seen_at", None)
        cleaned.pop("last_seen_at", None)
        evidence = dict(cleaned.get("evidence") or {})
        evidence.pop("first_seen", None)
        evidence.pop("last_seen", None)
        cleaned["evidence"] = evidence
        references.append(cleaned)
    stable["source_references"] = references
    payload = json.dumps(stable, ensure_ascii=False, sort_keys=True, separators=(",", ":"))
    return hashlib.sha256(payload.encode("utf-8")).hexdigest()


def _candidate_rows(reports=None, feed=None):
    rows = []
    failures = []
    if feed is not None:
        if not isinstance(feed, dict) or not isinstance(feed.get("items"), list):
            raise ValueError("Feed must contain an items list")
        for item in feed["items"]:
            row = dict(item)
            rows.append((row.get("source", ""), row))
        for failure in feed.get("source_failures", []):
            if isinstance(failure, dict):
                failures.append({
                    "source": failure.get("source"),
                    "failure_types": failure.get("failure_types", []),
                })
        return rows, failures
    if not isinstance(reports, list):
        raise ValueError("Source report must be a list")
    for report in reports:
        if report.get("error"):
            failures.append({
                "source": report.get("source"),
                "failure_types": report.get("failure_types", []),
            })
        for item in report.get("candidates", []):
            rows.append((report.get("source", ""), dict(item)))
    return rows, failures


def normalize_catalogue(candidate_rows, curated, alias_data):
    """Return normalized records and a conservative duplicate review report."""
    aliases = load_alias_index(alias_data)
    now = datetime.now(timezone.utc).isoformat()
    records = {}
    observations = defaultdict(list)
    alias_groups = set()
    alias_sightings = 0
    invalid_sources = 0

    for scheme in curated:
        canonical_id = scheme["scheme_id"]
        canonical_name = normalize_text(scheme["name"])
        classification = (
            "VERIFIED_SCHEME" if scheme.get("status") == "active" else "NEEDS_REVIEW"
        )
        refs = []
        base_url = str(scheme.get("official_source") or "")
        ref = source_reference(
            base_url, scheme.get("department_name") or urlsplit(base_url).hostname or "",
            "official_information", {"field": "official_source"},
            last_seen=scheme.get("last_verified"),
        )
        if ref:
            refs.append(ref)
        for source in scheme.get("source_references", []):
            ref = source_reference(
                str(source.get("url") or ""), source.get("source_name", ""),
                "official_information", source,
                last_seen=str(source.get("verified_on") or "") or None,
            )
            if ref:
                refs.append(ref)
        records[canonical_id] = {
            "canonical_id": canonical_id,
            "canonical_name": canonical_name,
            "normalized_name": name_key(canonical_name),
            "alternate_names": [],
            "government_level": scheme.get("government_level", "unknown"),
            "applicable_states": scheme.get("applicable_states") or [],
            "applicable_districts": scheme.get("applicable_districts") or [],
            "geographic_scope_known": bool(scheme.get("applicable_states")),
            "ministry": scheme.get("department_name"),
            "category": scheme.get("category") or (
                scheme.get("issue_categories", [None])[0]
                if scheme.get("issue_categories") else None
            ),
            "description": scheme.get("description"),
            "benefits": scheme.get("benefits") or [],
            "eligibility_evidence": [],
            "eligibility_conditions": [
                item.model_dump(mode="json") if hasattr(item, "model_dump") else item
                for item in scheme.get("eligibility_criteria", [])
            ],
            "eligibility_rule_groups": [
                item.model_dump(mode="json") if hasattr(item, "model_dump") else item
                for item in scheme.get("eligibility_rule_groups", [])
            ],
            "required_documents": scheme.get("required_documents") or [],
            "application_steps": [
                item.model_dump(mode="json") if hasattr(item, "model_dump") else item
                for item in (scheme.get("online_application_steps", []) or []) +
                             (scheme.get("offline_application_steps", []) or [])
            ],
            "official_information_url": safe_url(base_url),
            "official_application_url": safe_url(str(scheme.get("application_url") or "")),
            "application_deadline": scheme.get("application_deadline"),
            "application_window": scheme.get("application_window"),
            "source_references": refs,
            "last_verified_at": str(scheme.get("last_verified") or "") or None,
            "classification": classification,
            "freshness_at": str(scheme.get("last_verified") or "") or None,
            "version": 1,
            "origin": "curated_catalogue",
        }

    for source, row in candidate_rows:
        title = normalize_text(row.get("name"))
        title_key = name_key(title)
        source_id = normalize_text(row.get("source_id") or row.get("id"))
        if not title or not title_key:
            continue
        if not source_id:
            source_id = hashlib.sha256(
                f"{source}\0{title}\0{row.get('listed_url') or row.get('url') or ''}".encode()
            ).hexdigest()[:24]
        alias = aliases.get(title_key)
        if alias:
            alias_sightings += 1
            canonical_id = alias["canonical_id"]
            canonical_name = alias["canonical_name"]
            alias_groups.add(canonical_id)
        else:
            canonical_id = _stable_id("DISC-", source, source_id)
            canonical_name = title

        information_url = safe_url(row.get("listed_url") or row.get("url") or source)
        source_url = safe_url(source)
        if information_url and not (
            is_government_url(information_url)
            or (source_url and urlsplit(information_url).hostname == urlsplit(source_url).hostname)
        ):
            information_url = source_url
        if not source_url or not is_government_url(source_url):
            invalid_sources += 1
        host = urlsplit(source_url).hostname if source_url else "unknown source"
        publisher = normalize_text(row.get("publisher") or row.get("department"))
        evidence = {
            "source_id": source_id,
            "publishing_authority": publisher or None,
            "publisher_scope_is_not_eligibility_scope": True,
            "first_seen": row.get("first"),
            "last_seen": row.get("seen") or row.get("last_seen"),
            "review_status": row.get("review_status", "needs_review"),
            "enrichment": row.get("enrichment_evidence", []),
        }
        if isinstance(row.get("export_provenance"), dict):
            evidence["reviewed_export"] = row["export_provenance"]
        # Export facts remain unverified discovery hints until independent verification.
        export = row.get("export_facts") if isinstance(row.get("export_provenance"), dict) else {}
        if not isinstance(export, dict):
            export = {}
        effective = {**export, **{key: value for key, value in row.items() if value}}
        refs = []
        if source_url:
            ref = source_reference(source_url, publisher or host, "discovery_index", evidence,
                                   row.get("first"), row.get("seen") or row.get("last_seen"))
            if ref:
                refs.append(ref)
        if information_url and information_url != source_url:
            ref = source_reference(information_url, publisher or host, "scheme_detail", evidence,
                                   row.get("first"), row.get("seen") or row.get("last_seen"))
            if ref:
                refs.append(ref)

        host_key = (urlsplit(source_url).hostname or "").casefold() if source_url else ""
        path = urlsplit(source_url).path.casefold() if source_url else ""
        if any(host_key.endswith(s) for s in (".indiabudget.gov.in", "indiabudget.gov.in")):
            classification = "BUDGET_PROGRAMME"
        elif "notified_service" in path or row.get("record_type") == "administrative_service":
            classification = "ADMINISTRATIVE_SERVICE"
        elif str(row.get("status", "")).casefold() in ("expired", "closed"):
            classification = "EXPIRED"
        elif not source_url or not is_government_url(source_url):
            classification = "NEEDS_REVIEW"
        else:
            classification = "DISCOVERY_CANDIDATE"

        entry = records.get(canonical_id)
        if entry is None:
            explicit_states = _clean_text_list(row.get("applicable_states"))
            explicit_districts = _clean_text_list(row.get("applicable_districts"))
            level = normalize_text(row.get("government_level")).casefold()
            if level not in ("central", "state", "union_territory", "district"):
                level = "unknown"
            description = normalize_text(effective.get("description") or row.get("summary")) or None
            benefits = _clean_text_list(effective.get("benefits"))
            eligibility = row.get("eligibility_conditions")
            eligibility = [item for item in eligibility if isinstance(item, dict)] if isinstance(eligibility, list) else []
            groups = row.get("eligibility_rule_groups")
            groups = [item for item in groups if isinstance(item, dict)] if isinstance(groups, list) else []
            entry = {
                "canonical_id": canonical_id,
                "canonical_name": canonical_name,
                "normalized_name": name_key(canonical_name),
                "alternate_names": [],
                "government_level": level,
                # Source publishers are retained in provenance, never used as eligibility scope.
                "applicable_states": explicit_states,
                "applicable_districts": explicit_districts,
                "geographic_scope_known": bool(explicit_states or explicit_districts),
                "ministry": normalize_text(row.get("ministry") or row.get("department")) or None,
                "category": normalize_text(row.get("category")) or classify_category(title, description),
                "description": description[:10000] if description else None,
                "benefits": benefits,
                "eligibility_evidence": _clean_text_list(effective.get("eligibility_evidence")),
                "eligibility_conditions": eligibility,
                "eligibility_rule_groups": groups,
                "required_documents": _clean_text_list(effective.get("required_documents") or row.get("documents")),
                "application_steps": _clean_text_list(effective.get("application_steps")),
                "official_information_url": information_url,
                "official_application_url": safe_url(row.get("application_url")) if is_government_url(safe_url(row.get("application_url")) or "") else None,
                "application_deadline": _iso_date(row.get("application_deadline")),
                "source_references": [],
                "last_verified_at": None,
                "classification": classification,
                "freshness_at": row.get("seen") or row.get("last_seen") or row.get("collected_at"),
                "version": 1,
                "origin": "discovery",
            }
            records[canonical_id] = entry
        elif title != entry["canonical_name"]:
            entry["alternate_names"] = sorted(set(entry["alternate_names"] + [title]))
        known_urls = {item["url"] for item in entry["source_references"]}
        for ref in refs:
            if ref["url"] not in known_urls:
                entry["source_references"].append(ref)
                known_urls.add(ref["url"])
        observations[title_key].append({
            "canonical_id": canonical_id,
            "name": title,
            "source": source_url,
            "source_id": source_id,
        })

    for alias_item in alias_data.get("aliases", []):
        entry = records.get(normalize_text(alias_item.get("canonical_id")))
        if entry:
            entry["alternate_names"] = sorted(set(
                entry["alternate_names"] + [
                    normalize_text(value) for value in alias_item.get("aliases", [])
                    if normalize_text(value) != entry["canonical_name"]
                ]
            ))

    for entry in records.values():
        entry["source_references"].sort(key=lambda item: (item["source_name"], item["url"]))
        entry["alternate_names"] = sorted(set(entry["alternate_names"]))
        entry["content_hash"] = stable_content_hash(entry)

    possible_duplicates = []
    for title_key, seen in sorted(observations.items()):
        canonical_ids = sorted({item["canonical_id"] for item in seen})
        if len(seen) > 1:
            possible_duplicates.append({
                "normalized_name": title_key,
                "observed_names": sorted({item["name"] for item in seen}),
                "canonical_ids": canonical_ids,
                "source_count": len({item["source"] for item in seen}),
                "same_name_sightings": len(seen),
                "automatic_merge": False,
                "reason": "Exact or punctuation-normalized names require official identity review.",
            })

    by_status = defaultdict(int)
    for item in records.values():
        by_status[item["classification"]] += 1
    stats = {
        "input_sightings": len(candidate_rows),
        "normalized_records": len(records),
        "curated_records": sum(item["origin"] == "curated_catalogue" for item in records.values()),
        "candidate_records": sum(item["origin"] == "discovery" for item in records.values()),
        "classification_counts": dict(sorted(by_status.items())),
        "alias_groups_matched": len(alias_groups),
        "alias_sightings_matched": alias_sightings,
        "possible_duplicate_groups": len(possible_duplicates),
        "same_name_sightings_in_groups": sum(item["same_name_sightings"] for item in possible_duplicates),
        "sources_requiring_review": invalid_sources,
    }
    return sorted(records.values(), key=lambda item: (item["canonical_name"].casefold(), item["canonical_id"])), possible_duplicates, stats


def retain_reviewed_window(record, previous):
    """Keep a recent, previously confirmed check through an unavailable source."""
    if isinstance(previous, str):
        previous = json.loads(previous)
    if record.get("classification") != "VERIFIED_SCHEME" or not isinstance(previous, dict):
        return
    if previous.get("classification") != "VERIFIED_SCHEME":
        return
    current, prior = record.get("application_window"), previous.get("application_window")
    if not current or not prior or current.get("mode") != "rolling":
        return
    keys = ("mode", "source_url", "opens_on", "closes_on")
    if all(current.get(key) == prior.get(key) for key in keys):
        from datetime import date
        from zoneinfo import ZoneInfo
        try:
            old_date = date.fromisoformat(prior["verified_on"])
            seed_date = date.fromisoformat(current["verified_on"])
            old_check = date.fromisoformat(prior.get("checked_on") or prior["verified_on"])
            new_check = date.fromisoformat(current.get("checked_on") or current["verified_on"])
            today = datetime.now(ZoneInfo("Asia/Kolkata")).date()
            if seed_date <= old_date <= old_check <= today:
                if old_check > new_check or (old_check == new_check and not current.get("checked_on")):
                    record["application_window"] = {**current, **{
                        key: prior[key] for key in ("verified_on", "checked_on", "blocked_on") if key in prior
                    }}
                elif current.get("blocked_on") and old_date > seed_date:
                    record["application_window"] = {**current, "verified_on": prior["verified_on"]}
                record["content_hash"] = stable_content_hash(record)
        except (ValueError, KeyError, TypeError):
            pass


def retain_autonomous_result(record, previous):
    """Daily discovery refresh cannot overwrite accepted autonomous analysis."""
    if isinstance(previous, str):
        previous = json.loads(previous)
    if not isinstance(previous, dict) or record.get("analysis"):
        return
    analysis = previous.get("analysis") or {}
    if (analysis.get("engine") in ("bihar-reviewed-v1", "state-reviewed-v1") and record.get("origin") == "discovery"
            and previous.get("classification") == "VERIFIED_SCHEME"
            and previous.get("canonical_id") == record.get("canonical_id")):
        # A stale staging replay must not replace independently reviewed facts.
        record.clear()
        record.update(previous)
        return
    if analysis.get("engine") != "autonomous-v1" or record.get("origin") != "discovery":
        return
    fields = ("analysis", "classification", "government_level", "applicable_states",
              "applicable_districts", "geographic_scope_known", "category", "description",
              "benefits", "eligibility_evidence", "required_documents", "application_steps",
              "official_information_url", "official_application_url", "application_deadline",
              "application_window", "last_verified_at", "identity_evidence", "geographic_evidence",
              "verification_method", "field_source_urls")
    for field in fields:
        if field in previous:
            record[field] = previous[field]
    refs = {ref["url"]: ref for ref in record.get("source_references", [])}
    for ref in previous.get("source_references", []):
        if ref.get("evidence", {}).get("validation") == "autonomous-v1":
            refs[ref["url"]] = ref
        else:
            refs.setdefault(ref["url"], ref)
    record["source_references"] = list(refs.values())
    record["content_hash"] = stable_content_hash(record)


def retain_candidate_evidence(record, previous):
    """A skipped or failed detail fetch is not evidence that earlier facts disappeared."""
    if isinstance(previous, str):
        previous = json.loads(previous)
    if record.get("analysis") or not isinstance(previous, dict) or record.get("origin") != "discovery" or previous.get("origin") != "discovery":
        return
    for field in ("description", "benefits", "required_documents", "application_steps",
                  "application_deadline", "eligibility_evidence", "official_application_url"):
        if not record.get(field) and previous.get(field):
            record[field] = previous[field]
    old_refs = {ref["url"]: ref for ref in previous.get("source_references", [])}
    for ref in record.get("source_references", []):
        old = old_refs.get(ref["url"], {})
        evidence = ref.get("evidence", {})
        prior = old.get("evidence", {}).get("enrichment")
        if prior and not evidence.get("enrichment"):
            evidence["enrichment"] = prior
    record["content_hash"] = stable_content_hash(record)


def persist_records(records, duplicates, stats, db):
    """Upsert normalized rows and retain a version before each changed update."""
    with db.transaction():
        # Serialize catalogue writers and read existing versions in one round trip.
        db.execute("SELECT pg_advisory_xact_lock(hashtext('jansahayak.normalized_schemes'))")
        existing = {row[0]: row[1:] for row in db.execute(
            "SELECT canonical_id, content_hash, version, record FROM jansahayak.normalized_schemes "
            "WHERE canonical_id = ANY(%s)", ([r["canonical_id"] for r in records],),
        ).fetchall()}
        run = db.execute(
            """INSERT INTO jansahayak.normalization_runs
               (dry_run, input_count, duplicate_groups)
               VALUES (false, %s, %s) RETURNING run_id""",
            (stats["input_sightings"], stats["possible_duplicate_groups"]),
        ).fetchone()[0]
        created = updated = unchanged = 0
        # Queue writes without a network round trip for every statement.
        for start in range(0, len(records), 100):
            with db.pipeline():
                for record in records[start:start + 100]:
                    canonical_id = record["canonical_id"]
                    old = existing.get(canonical_id)
                    if old:
                        retain_autonomous_result(record, old[2])
                        retain_candidate_evidence(record, old[2])
                        retain_reviewed_window(record, old[2])
                    if old and old[0] == record["content_hash"]:
                        unchanged += 1
                        record["version"] = old[1]
                        db.execute(
                            """UPDATE jansahayak.normalized_schemes
                               SET record=%s::jsonb,
                                   last_seen_at=coalesce(NULLIF(%s,'')::timestamptz, last_seen_at),
                                   updated_at=now()
                               WHERE canonical_id=%s""",
                            (json.dumps(record, ensure_ascii=False),
                             str(record.get("freshness_at") or ""), canonical_id),
                        )
                    else:
                        version = (old[1] + 1) if old else 1
                        record["version"] = version
                        if old:
                            db.execute(
                                """INSERT INTO jansahayak.scheme_versions
                                   (canonical_id, version, content_hash, record)
                                   VALUES (%s,%s,%s,%s::jsonb) ON CONFLICT DO NOTHING""",
                                (canonical_id, old[1], old[0], json.dumps(old[2], ensure_ascii=False)),
                            )
                            updated += 1
                        else:
                            created += 1
                        db.execute(
                            """INSERT INTO jansahayak.normalized_schemes
                               (canonical_id, canonical_name, normalized_name, classification,
                                government_level, category, applicable_states, applicable_districts,
                                record, content_hash, version, last_seen_at, updated_at)
                               VALUES (%s,%s,%s,%s,%s,%s,%s::jsonb,%s::jsonb,%s::jsonb,%s,%s,
                                       NULLIF(%s,'')::timestamptz, now())
                               ON CONFLICT (canonical_id) DO UPDATE SET
                                 canonical_name=EXCLUDED.canonical_name,
                                 normalized_name=EXCLUDED.normalized_name,
                                 classification=EXCLUDED.classification,
                                 government_level=EXCLUDED.government_level,
                                 category=EXCLUDED.category,
                                 applicable_states=EXCLUDED.applicable_states,
                                 applicable_districts=EXCLUDED.applicable_districts,
                                 record=EXCLUDED.record, content_hash=EXCLUDED.content_hash,
                                 version=EXCLUDED.version,
                                 last_seen_at=coalesce(EXCLUDED.last_seen_at, jansahayak.normalized_schemes.last_seen_at),
                                 updated_at=now()""",
                            (canonical_id, record["canonical_name"], record["normalized_name"],
                             record["classification"], record["government_level"], record["category"],
                             json.dumps([value.casefold() for value in record["applicable_states"]]),
                             json.dumps([value.casefold() for value in record["applicable_districts"]]),
                             json.dumps(record, ensure_ascii=False), record["content_hash"], version,
                             str(record.get("freshness_at") or "")),
                        )
                    for ref in record["source_references"]:
                        ref_id = _stable_id("SRC-", canonical_id, ref["url"])
                        db.execute(
                            """INSERT INTO jansahayak.scheme_sources
                               (source_ref_id, canonical_id, source_url, source_name, source_type,
                                evidence, first_seen_at, last_seen_at)
                               VALUES (%s,%s,%s,%s,%s,%s::jsonb,
                                       coalesce(NULLIF(%s,'')::timestamptz,now()),
                                       coalesce(NULLIF(%s,'')::timestamptz,now()))
                               ON CONFLICT (canonical_id, source_url) DO UPDATE SET
                                 source_name=EXCLUDED.source_name, source_type=EXCLUDED.source_type,
                                 evidence=EXCLUDED.evidence, last_seen_at=greatest(
                                   jansahayak.scheme_sources.last_seen_at, EXCLUDED.last_seen_at)""",
                            (ref_id, canonical_id, ref["url"], ref["source_name"], ref["source_type"],
                             json.dumps(ref["evidence"], ensure_ascii=False),
                             str(ref.get("first_seen_at") or ""), str(ref.get("last_seen_at") or "")),
                        )
                    for alias in [record["canonical_name"], *record["alternate_names"]]:
                        key = name_key(alias)
                        if key:
                            db.execute(
                                """INSERT INTO jansahayak.scheme_aliases
                                   (normalized_alias, alias, canonical_id, alias_type, evidence)
                                   VALUES (%s,%s,%s,%s,%s::jsonb)
                                   ON CONFLICT (normalized_alias) DO NOTHING""",
                                (key, alias, canonical_id,
                                 "official" if alias == record["canonical_name"] else "observed",
                                 json.dumps({"canonical_id": canonical_id}, ensure_ascii=False)),
                            )
        db.execute(
            """UPDATE jansahayak.normalization_runs
               SET finished_at=now(), created_count=%s, updated_count=%s, unchanged_count=%s,
                   failure_summary=%s
               WHERE run_id=%s""",
            (created, updated, unchanged,
             json.dumps(stats.get("source_failures_by_type", {})), run),
        )
    return {"created": created, "updated": updated, "unchanged": unchanged, "run_id": run}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    inputs = parser.add_mutually_exclusive_group(required=True)
    inputs.add_argument("--report", type=Path)
    inputs.add_argument("--feed", type=Path)
    parser.add_argument("--curated", type=Path, default=DEFAULT_CURATED)
    parser.add_argument("--aliases", type=Path, default=DEFAULT_ALIASES)
    parser.add_argument("--verified-windows", type=Path, help="Daily source check report.")
    parser.add_argument("--apply", action="store_true", help="Persist through CATALOGUE_INGEST_URL.")
    parser.add_argument("--out", type=Path, help="Write the normalized preview JSON.")
    args = parser.parse_args()

    try:
        curated = json.loads(args.curated.read_text(encoding="utf-8"))
        if args.curated.resolve() == DEFAULT_CURATED.resolve():
            manifest = json.loads((DEFAULT_CURATED.parent / "application_windows.json").read_text(encoding="utf-8"))
            if manifest.get("schema_version") != 1:
                raise ValueError("Invalid reviewed application window manifest")
            from datetime import date
            from zoneinfo import ZoneInfo
            today = datetime.now(ZoneInfo("Asia/Kolkata")).date().isoformat()
            refresh = {}
            checks = {}
            if args.verified_windows:
                report = json.loads(args.verified_windows.read_text(encoding="utf-8"))
                if report.get("as_of") == today:
                    refresh = report.get("windows", {})
                    checks = report.get("checks", {})
            for scheme in curated:
                scheme_id = scheme["scheme_id"]
                window = manifest["windows"].get(scheme_id)
                checked = refresh.get(scheme_id)
                if (window and checked and window.get("mode") == "rolling"
                        and checked == {**window, "verified_on": today}):
                    window = {**checked, "checked_on": today}
                elif (window and window.get("mode") == "rolling"
                        and checks.get(scheme_id) in ("possible_closure_review", "evidence_changed_review")):
                    window = {**window, "checked_on": today, "blocked_on": today}
                if window:
                    scheme["application_window"] = dict(window)
        alias_data = json.loads(args.aliases.read_text(encoding="utf-8"))
        input_data = json.loads((args.feed or args.report).read_text(encoding="utf-8"))
        candidates, failures = _candidate_rows(
            feed=input_data if args.feed else None,
            reports=input_data if args.report else None,
        )
        records, duplicates, stats = normalize_catalogue(candidates, curated, alias_data)
        stats["source_failure_count"] = len(failures)
        stats["source_failures_by_type"] = {}
        for failure in failures:
            for kind in failure["failure_types"] or ["unclassified"]:
                stats["source_failures_by_type"][kind] = stats["source_failures_by_type"].get(kind, 0) + 1
        result = {"generated_at": datetime.now(timezone.utc).isoformat(),
                  "dry_run": not args.apply, "stats": stats,
                  "enrichment_stats": input_data.get("enrichment_stats", {}) if args.feed else {},
                  "duplicate_groups": duplicates, "records": records}
        if args.out:
            args.out.write_text(json.dumps(result, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        applied = None
        if args.apply:
            import psycopg
            from catalogue_tls import connect
            dsn = os.environ.get("CATALOGUE_INGEST_URL")
            if not dsn:
                raise SystemExit("CATALOGUE_INGEST_URL is required with --apply")
            with connect(dsn, timeout=10) as db:
                applied = persist_records(records, duplicates, stats, db)
        print(json.dumps({"dry_run": not args.apply, "stats": stats, "database": applied}, ensure_ascii=False))
    except (OSError, json.JSONDecodeError, ValueError) as exc:
        raise SystemExit(f"Normalization failed: {type(exc).__name__}: {exc}") from None


if __name__ == "__main__":
    main()


