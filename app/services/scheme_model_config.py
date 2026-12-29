"""Opt-in route configuration. Secrets are never included in metadata."""
import os
import re
from dataclasses import dataclass

@dataclass(frozen=True)
class Route:
    id: str
    provider: str
    model: str
    family: str

GEMINI = (
    Route("gemini_hydrogen", "gemini", "gemini-4-hydrogen", "gemini"),
    Route("gemini_flash_lite", "gemini", "gemini-3.5-flash-lite", "gemini"),
)
HELIUM = Route("gemini_helium", "gemini", "gemini-helium", "gemini")
GROQ = Route("groq_gpt_oss", "groq", "openai/gpt-oss-120b", "gpt_oss")
CLOUDFLARE = Route("cloudflare_gpt_oss", "cloudflare", "@cf/openai/gpt-oss-120b", "gpt_oss")
# A pinned, tested free model, not an uncontrolled random model router.
FREE_OPENROUTER_MODEL = re.compile(r"^[a-z0-9][a-z0-9._-]*/[a-z0-9][a-z0-9._-]*:free$")


def v3_enabled():
    return os.getenv("SCHEME_AGENT_V3_ENABLED", "").lower() == "true"


def configured_routes():
    # Operator attests that each named account is free-only/unbilled, that the
    # applicable terms permit this workload and that its credentials have no billing enabled.
    attested = {item.strip() for item in os.getenv("SCHEME_AGENT_FREE_PROVIDERS", "").split(",")}
    routes = []
    if "gemini" in attested and os.getenv("SCHEME_GEMINI_API_KEY"):
        routes.extend(GEMINI)
        if os.getenv("SCHEME_AGENT_ENABLE_HELIUM", "").lower() == "true":
            routes.append(HELIUM)
    if "groq" in attested and os.getenv("GROQ_API_KEY"):
        routes.append(GROQ)
    account = os.getenv("CLOUDFLARE_ACCOUNT_ID", "")
    if ("cloudflare" in attested and os.getenv("CLOUDFLARE_AI_TOKEN")
            and re.fullmatch(r"[a-fA-F0-9]{32}", account)):
        routes.append(CLOUDFLARE)
    pinned = os.getenv("SCHEME_OPENROUTER_MODEL", "")
    if ("openrouter" in attested and os.getenv("OPENROUTER_API_KEY")
            and FREE_OPENROUTER_MODEL.fullmatch(pinned)):
        family = ("gpt_oss" if "gpt-oss" in pinned else "qwen" if pinned.startswith("qwen/")
                  else "gemini" if pinned.startswith("google/gemini") else "other")
        routes.append(Route("openrouter_free", "openrouter", pinned, family))
    return routes


def ready_routes():
    # Individual routes become production-selectable only after live evaluation.
    tested = {item.strip() for item in os.getenv("SCHEME_AGENT_TESTED_ROUTES", "").split(",")}
    return [route for route in configured_routes() if route.id in tested]
