"""Reviewed application windows are independent of scheme launch dates."""
from datetime import date
from typing import Literal

from pydantic import BaseModel, HttpUrl, model_validator


LifecycleStatus = Literal[
    "OPEN", "ONGOING", "CLOSING_SOON", "UPCOMING", "RECENTLY_CLOSED", "ARCHIVED", "UNVERIFIED"
]


class ApplicationWindow(BaseModel):
    mode: Literal["dated", "rolling"]
    opens_on: date | None = None
    closes_on: date | None = None
    verified_on: date
    source_url: HttpUrl

    @model_validator(mode="after")
    def validate_window(self):
        if self.mode == "dated" and self.closes_on is None:
            raise ValueError("Dated window requires an explicit closing date")
        if self.mode == "rolling" and self.closes_on is not None:
            raise ValueError("Rolling window cannot have a closing date")
        if self.opens_on and self.closes_on and self.opens_on > self.closes_on:
            raise ValueError("Opening date must precede closing date")
        return self


class ApplicationLifecycle(BaseModel):
    status: LifecycleStatus = "UNVERIFIED"
    opens_on: date | None = None
    closes_on: date | None = None
    verified_on: date | None = None
    source_url: HttpUrl | None = None
    as_of: date | None = None
