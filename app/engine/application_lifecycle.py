"""Compute visibility from reviewed evidence at request time, never from launch year."""
from datetime import date, datetime
from zoneinfo import ZoneInfo

from app.schemas.application_lifecycle import ApplicationLifecycle, ApplicationWindow

GRACE_DAYS = 30
FRESHNESS_DAYS = 30
CLOSING_SOON_DAYS = 7


def india_today() -> date:
    return datetime.now(ZoneInfo("Asia/Kolkata")).date()


def lifecycle(window: ApplicationWindow | None, today: date | None = None) -> ApplicationLifecycle:
    today = today or india_today()
    if window is None or window.verified_on > today:
        return ApplicationLifecycle(as_of=today)
    status = "UNVERIFIED"
    if window.closes_on and window.closes_on < today:
        elapsed = (today - window.closes_on).days
        status = "RECENTLY_CLOSED" if elapsed <= GRACE_DAYS else "ARCHIVED"
    elif window.blocked_on and window.verified_on <= window.blocked_on <= today:
        status = "UNVERIFIED"
    elif (today - window.verified_on).days <= FRESHNESS_DAYS:
        if window.opens_on and window.opens_on > today:
            status = "UPCOMING"
        elif window.mode == "rolling":
            status = "ONGOING"
        elif window.opens_on and window.closes_on:
            status = "CLOSING_SOON" if (window.closes_on - today).days <= CLOSING_SOON_DAYS else "OPEN"
        # A deadline alone cannot establish that applications have started.
    return ApplicationLifecycle(
        status=status, opens_on=window.opens_on, closes_on=window.closes_on,
        verified_on=window.verified_on, source_url=window.source_url, as_of=today,
    )


def for_scheme(scheme, today=None):
    return lifecycle(getattr(scheme, "application_window", None), today)


def recommendable(scheme, today=None):
    return for_scheme(scheme, today).status not in {"ARCHIVED", "RECENTLY_CLOSED", "UPCOMING"}
