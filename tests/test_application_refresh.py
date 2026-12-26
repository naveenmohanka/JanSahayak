from datetime import date, timedelta
from app.schemas.application_lifecycle import ApplicationWindow
from app.services.reviewed_application_windows import prefer_reviewed_window
from app.engine.application_lifecycle import lifecycle
from scripts.refresh_application_windows import verify
from scripts.normalize_catalogue import retain_reviewed_window, stable_content_hash

TODAY = date(2026, 12, 26)
SEED = {"mode": "rolling", "verified_on": "2026-11-01",
        "source_url": "https://example.gov.in/registration",
        "evidence_note": "Reviewed registration route",
        "refresh_markers": ["Open account", "Registration form"]}


def manifest(*keys):
    return {"schema_version": 1, "windows": {key: dict(SEED) for key in keys}}


def test_refresh_requires_all_visible_markers_and_no_closure():
    result = verify(manifest("A"), TODAY, lambda _: "<h1>Open account</h1><p>Registration form</p>")
    assert result["windows"]["A"]["verified_on"] == TODAY.isoformat()
    for page in ("Open account only", "<script>Open account</script> Registration form",
                 "Open account Registration form. Applications are closed"):
        result = verify(manifest("A"), TODAY, lambda _: page)
        assert result["windows"] == {}
        assert result["checks"]["A"].endswith("_review")


def test_source_failure_and_shared_portal():
    calls = []
    def fetch(url):
        calls.append(url)
        raise OSError("unavailable")
    report = verify(manifest("A", "B"), TODAY, fetch)
    assert report["windows"] == {}
    assert report["checks"] == {"A": "source_unavailable", "B": "source_unavailable"}
    assert len(calls) == 1


def test_dated_and_nonofficial_sources_are_not_renewed():
    data = manifest("A", "B")
    data["windows"]["A"]["mode"] = "dated"
    data["windows"]["B"]["source_url"] = "https://fake.gov.in.example.com/"
    def never(_):
        raise AssertionError("Unexpected fetch")
    report = verify(data, TODAY, never)
    assert report["windows"] == {}
    assert report["checks"]["A"] == "manual_review"
    assert report["checks"]["B"] == "source_unavailable"


def test_only_newer_matching_reviewed_evidence_refreshes_lifecycle():
    seed = ApplicationWindow.model_validate(SEED)
    checked = seed.model_copy(update={"verified_on": TODAY})
    assert lifecycle(seed, TODAY).status == "UNVERIFIED"
    assert lifecycle(prefer_reviewed_window(seed, checked, TODAY), TODAY).status == "ONGOING"
    future = checked.model_copy(update={"verified_on": TODAY + timedelta(days=1)})
    assert prefer_reviewed_window(seed, future, TODAY) == seed
    other = ApplicationWindow.model_validate({**SEED, "verified_on": TODAY,
                                               "source_url": "https://other.gov.in/"})
    assert prefer_reviewed_window(seed, other, TODAY) == seed


def test_normalization_keeps_previous_success_when_source_is_unavailable():
    from app.engine.application_lifecycle import india_today
    record = {"classification": "VERIFIED_SCHEME", "application_window": dict(SEED)}
    old = {"classification": "VERIFIED_SCHEME",
           "application_window": {**SEED, "verified_on": india_today().isoformat()}}
    retain_reviewed_window(record, old)
    assert record["application_window"]["verified_on"] == india_today().isoformat()
    assert record["content_hash"] == stable_content_hash(record)
    candidate = {"classification": "DISCOVERY_CANDIDATE", "application_window": dict(SEED)}
    retain_reviewed_window(candidate, old)
    assert candidate["application_window"] == SEED

def test_changed_evidence_blocks_open_status_even_on_seed_date():
    seed = ApplicationWindow.model_validate({**SEED, "verified_on": TODAY})
    blocked = ApplicationWindow.model_validate({**SEED, "verified_on": TODAY,
                                                 "checked_on": TODAY, "blocked_on": TODAY})
    assert lifecycle(prefer_reviewed_window(seed, blocked, TODAY), TODAY).status == "UNVERIFIED"
    restored = ApplicationWindow.model_validate({**SEED, "verified_on": TODAY,
                                                  "checked_on": TODAY})
    assert lifecycle(prefer_reviewed_window(seed, restored, TODAY), TODAY).status == "ONGOING"


def test_block_survives_failed_check_and_success_can_restore():
    from app.engine.application_lifecycle import india_today
    today = india_today().isoformat()
    blocked = {**SEED, "checked_on": today, "blocked_on": today}
    old = {"classification": "VERIFIED_SCHEME", "application_window": blocked}
    record = {"classification": "VERIFIED_SCHEME", "application_window": dict(SEED)}
    retain_reviewed_window(record, old)
    assert record["application_window"]["blocked_on"] == today
    restored = {"classification": "VERIFIED_SCHEME",
                "application_window": {**SEED, "verified_on": today, "checked_on": today}}
    retain_reviewed_window(restored, old)
    assert "blocked_on" not in restored["application_window"]
