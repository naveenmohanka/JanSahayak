from scripts.autonomous_catalogue import transient_pause


def test_transient_pause_honors_full_wait_and_budget():
    failure = {"kind": "transient", "retry_after_seconds": 90}
    assert transient_pause("provider_transient", [failure], 0, 400) == 90
    assert transient_pause("provider_transient", [failure], 1, 400) == 0
    assert transient_pause("provider_transient", [failure], 0, 200) == 0


def test_nontransient_and_unbounded_waits_stop():
    assert transient_pause("provider_rate_limited", [{"kind": "rate_limited", "retry_after_seconds": 90}], 0, 500) == 0
    assert transient_pause("provider_transient", [{"kind": "transient", "retry_after_seconds": 600}], 0, 900) == 0
    assert transient_pause("provider_transient", [{"kind": "transient"}], 0, 900) == 0
    assert transient_pause("provider_transient", [{"kind": "authorization", "retry_after_seconds": 30}], 0, 900) == 0
