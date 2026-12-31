"""Provider adapters; no retries, no tools, no redirects, and no paid model fallback."""
import json
import os

import httpx
from google import genai
from google.genai import errors, types

from app.services.scheme_model_router import RouteFailure
from app.services.scheme_quote_refs import mark_document, resolve_quotes
from app.services.scheme_source_context import bounded_context
from scripts.agent_retry_policy import provider_status, retry_after_seconds


def model_specific_quota(error, model):
    # Do not guess quota scope from free-form error messages. Only a structured
    # model dimension on every quota violation justifies switching Gemini models.
    details = getattr(error, "details", None)
    if isinstance(details, dict):
        body = details.get("error", details)
        details = body.get("details", []) if isinstance(body, dict) else []
    if not isinstance(details, list):
        return False
    violations = []
    for item in details:
        if isinstance(item, dict) and str(item.get("@type", "")).endswith("QuotaFailure"):
            items = item.get("violations")
            if isinstance(items, list):
                violations.extend(items)
    return bool(violations) and all(
        isinstance(v, dict) and isinstance(v.get("quotaDimensions"), dict)
        and v["quotaDimensions"].get("model") in (model, "models/" + model)
        for v in violations)


def classify(status, headers=None, *, model_specific=False):
    wait = retry_after_seconds((headers or {}).get("Retry-After"))
    if status == 429:
        return RouteFailure("rate_limited", status, wait, model_specific)
    if status in (500, 502, 503, 504, 529):
        return RouteFailure("transient", status, wait)
    # A payment-required or unauthorized route must not be auto-upgraded.
    if status in (401, 402, 403, 404):
        return RouteFailure("configuration", status)
    if status is not None and 400 <= status < 500:
        return RouteFailure("request_rejected", status)
    return RouteFailure("invalid_response", status)


def fits(route, system, encoded, stage):
    # Groq free plan's token-per-minute allowance can be much smaller than
    # the model context. Use a conservative input-byte budget; do not truncate
    # source evidence. Actual token accounting remains the provider's authority.
    if route.provider != "groq":
        return True
    max_input = 5400 if stage == "extract" else 7200
    return bounded_context(system, encoded, stage, max_input) is not None


def parse(raw, stage):
    if not isinstance(raw, str) or len(raw) > 20000:
        raise RouteFailure("invalid_response")
    try:
        result = json.loads(raw)
    except (TypeError, ValueError):
        raise RouteFailure("invalid_response") from None
    if not isinstance(result, dict):
        raise RouteFailure("invalid_response")
    if stage == "verify" and (set(result) != {"approved"} or type(result["approved"]) is not bool):
        raise RouteFailure("invalid_response")
    return result


def gemini_call(route, system, encoded, stage, timeout):
    # Use supported thinking levels explicitly. Hydrogen defaults to HIGH,
    # which can exhaust latency/output budgets on routine JSON extraction.
    # Review retains LOW reasoning and enough room for thinking plus its JSON verdict.
    level = "MINIMAL" if route.id in {"gemini_flash_lite", "gemini_helium"} and stage == "extract" else "LOW"
    try:
        client = genai.Client(api_key=os.environ["SCHEME_GEMINI_API_KEY"], http_options=types.HttpOptions(
            timeout=int(timeout * 1000), retry_options=types.HttpRetryOptions(attempts=1)))
        try:
            result = client.models.generate_content(
                model=route.model, contents=encoded,
                config=types.GenerateContentConfig(system_instruction=system, temperature=0.0,
                    response_mime_type="application/json",
                    thinking_config=types.ThinkingConfig(thinking_level=level),
                    max_output_tokens=6500 if stage == "extract" else 4096),
            )
            return parse(result.text or "", stage)
        finally:
            client.close()
    except errors.APIError as error:
        response = getattr(error, "response", None)
        raise classify(provider_status(error.code), getattr(response, "headers", None),
                       model_specific=model_specific_quota(error, route.model)) from None
    except (httpx.TimeoutException, httpx.TransportError):
        raise RouteFailure("transport_unknown") from None
    except RouteFailure:
        raise
    except Exception:
        raise RouteFailure("invalid_response") from None


def endpoint_and_key(route):
    if route.provider == "groq":
        return "https://api.groq.com/openai/v1/chat/completions", os.environ["GROQ_API_KEY"]
    if route.provider == "cloudflare":
        account = os.environ["CLOUDFLARE_ACCOUNT_ID"]
        return (f"https://api.cloudflare.com/client/v4/accounts/{account}/ai/v1/chat/completions",
                os.environ["CLOUDFLARE_AI_TOKEN"])
    if route.provider == "openrouter":
        return "https://openrouter.ai/api/v1/chat/completions", os.environ["OPENROUTER_API_KEY"]
    raise RouteFailure("configuration")


def groq_extraction_error(response):
    """Allowlist technical codes only. Never log the body or failed generation."""
    if response.status_code != 400 or len(response.content) > 200000:
        return None
    try:
        body = response.json()
    except (ValueError, RecursionError):
        return None
    error = body.get("error") if isinstance(body, dict) else None
    if not isinstance(error, dict) or error.get("type") != "invalid_request_error":
        return None
    code = error.get("code")
    if code in ("json_validate_failed", "context_length_exceeded"):
        return code
    return None


def compatible_call(route, system, encoded, stage, timeout):
    url, key = endpoint_and_key(route)
    refs = {}
    if route.provider == "groq":
        context = bounded_context(system, encoded, stage, 5400 if stage == "extract" else 7200)
        if context is None:
            raise RouteFailure("request_rejected")
        system, encoded = context
    if route.provider == "groq" and stage == "extract":
        system, encoded, refs = mark_document(system, encoded, 5400)
    max_output = 2400 if stage == "extract" else 600
    payload = {"model": route.model, "messages": [{"role": "system", "content": system},
               {"role": "user", "content": encoded}], "temperature": 0,
               "response_format": {"type": "json_object"}, "stream": False}
    payload["max_completion_tokens" if route.provider == "groq" else "max_tokens"] = max_output
    if route.provider == "openrouter":
        # Only an explicit :free model; no paid fallback, no auto model selection.
        if not route.model.endswith(":free"):
            raise RouteFailure("configuration")
        payload["provider"] = {"allow_fallbacks": False, "require_parameters": True}
    if route.provider == "cloudflare":
        payload["options"] = {"rejectIfBusy": True}
    try:
        with httpx.Client(timeout=timeout, follow_redirects=False) as client:
            response = client.post(url, json=payload, headers={"Authorization": "Bearer " + key})
        if response.status_code != 200:
            if route.provider == "groq" and stage == "extract":
                code = groq_extraction_error(response)
                if code:
                    raise RouteFailure("request_rejected", 400, technical_code=code)
            raise classify(response.status_code, response.headers)
        if len(response.content) > 200000:
            raise RouteFailure("invalid_response")
        raw = response.json()["choices"][0]["message"]["content"]
        return resolve_quotes(parse(raw, stage), refs)
    except (httpx.TimeoutException, httpx.TransportError):
        raise RouteFailure("transport_unknown") from None
    except RouteFailure:
        raise
    except Exception:
        raise RouteFailure("invalid_response") from None


def invoke(route, system, encoded, stage, timeout):
    if route.provider == "gemini":
        return gemini_call(route, system, encoded, stage, timeout)
    return compatible_call(route, system, encoded, stage, timeout)
