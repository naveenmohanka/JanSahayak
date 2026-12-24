"""Opt-in, single-process hackathon OTP prototype. NOT production auth."""
import hashlib
import hmac
import os
import secrets
import threading
import time
from collections import defaultdict, deque

from fastapi import APIRouter, Header, HTTPException
from pydantic import BaseModel, Field

router = APIRouter(prefix="/demo-auth", tags=["demo-auth"])
_lock = threading.RLock()
_pending = {}
_outbox = deque()
_attempts = defaultdict(deque)
_sessions = {}
_TTL = 300
_MAX_ATTEMPTS = 5


class PhoneRequest(BaseModel):
    phone: str = Field(pattern=r"^\+91[6-9][0-9]{9}$")


class VerifyRequest(PhoneRequest):
    code: str = Field(pattern=r"^[0-9]{6}$")


class DeliveryAck(BaseModel):
    message_id: str


def _require_demo():
    if os.getenv("JANSAHAYAK_DEMO_OTP_ENABLED") != "true":
        raise HTTPException(503, "Demo OTP disabled")
    if not os.getenv("JANSAHAYAK_DEMO_GATEWAY_SECRET"):
        raise HTTPException(503, "Demo gateway secret not configured")
    if not os.getenv("JANSAHAYAK_DEMO_ALLOWED_PHONES"):
        raise HTTPException(503, "Demo phone allowlist not configured")


def _gateway_auth(value: str | None):
    _require_demo()
    expected = os.environ["JANSAHAYAK_DEMO_GATEWAY_SECRET"]
    if not value or not hmac.compare_digest(value, expected):
        raise HTTPException(401, "Invalid gateway credential")


def _digest(phone: str, code: str) -> str:
    secret = os.environ["JANSAHAYAK_DEMO_GATEWAY_SECRET"]
    return hmac.new(secret.encode(), f"{phone}:{code}".encode(), hashlib.sha256).hexdigest()


@router.post("/request")
def request_otp(body: PhoneRequest):
    _require_demo()
    allowed = {p.strip() for p in os.environ["JANSAHAYAK_DEMO_ALLOWED_PHONES"].split(",")}
    if body.phone not in allowed:
        raise HTTPException(403, "Number not approved for demo")
    now = time.monotonic()
    with _lock:
        times = _attempts[body.phone]
        while times and now - times[0] > 3600:
            times.popleft()
        if len(times) >= 5 or (times and now - times[-1] < 60):
            raise HTTPException(429, "Please wait before requesting another code")
        times.append(now)
        code = f"{secrets.randbelow(1000000):06d}"
        message_id = secrets.token_urlsafe(16)
        _pending[body.phone] = {
            "digest": _digest(body.phone, code),
            "expires": now + _TTL,
            "attempts": 0,
            "message_id": message_id,
        }
        _outbox.append({
            "message_id": message_id,
            "phone": body.phone,
            "text": f"JanSahayak demo login code: {code}. Expires in 5 minutes. Do not share.",
            "expires": now + _TTL,
        })
    return {"status": "queued", "expires_in_seconds": _TTL}


@router.get("/gateway/next")
def gateway_next(x_gateway_secret: str | None = Header(default=None)):
    _gateway_auth(x_gateway_secret)
    with _lock:
        now = time.monotonic()
        while _outbox and _outbox[0]["expires"] <= now:
            _outbox.popleft()
        if not _outbox:
            return {"message": None}
        message = _outbox[0]
        return {"message": {key: message[key] for key in ("message_id", "phone", "text")}}


@router.post("/gateway/ack")
def gateway_ack(body: DeliveryAck, x_gateway_secret: str | None = Header(default=None)):
    _gateway_auth(x_gateway_secret)
    with _lock:
        if _outbox and _outbox[0]["message_id"] == body.message_id:
            _outbox.popleft()
            return {"status": "acknowledged"}
    raise HTTPException(409, "Message no longer queued")


@router.post("/verify")
def verify_otp(body: VerifyRequest):
    _require_demo()
    with _lock:
        entry = _pending.get(body.phone)
        if not entry or time.monotonic() > entry["expires"]:
            _pending.pop(body.phone, None)
            raise HTTPException(400, "Code expired or missing")
        entry["attempts"] += 1
        if entry["attempts"] > _MAX_ATTEMPTS:
            _pending.pop(body.phone, None)
            raise HTTPException(429, "Too many incorrect attempts")
        if not hmac.compare_digest(entry["digest"], _digest(body.phone, body.code)):
            raise HTTPException(400, "Invalid code")
        del _pending[body.phone]
        token = secrets.token_urlsafe(32)
        _sessions[hashlib.sha256(token.encode()).hexdigest()] = {
            "phone": body.phone, "expires": time.monotonic() + 86400
        }
    return {"access_token": token, "token_type": "bearer", "expires_in": 86400}


@router.get("/me")
def current_user(authorization: str | None = Header(default=None)):
    _require_demo()
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(401, "Missing token")
    token_hash = hashlib.sha256(authorization[7:].encode()).hexdigest()
    with _lock:
        session = _sessions.get(token_hash)
        if not session or session["expires"] <= time.monotonic():
            _sessions.pop(token_hash, None)
            raise HTTPException(401, "Invalid session")
        return {"phone": session["phone"]}
