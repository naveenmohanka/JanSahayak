"""Read-only, bounded live deployment verification. No deploy secrets or user records."""
import json
import os
import re
import time
from urllib.request import Request, urlopen

BASE = "https://jansahayak-backend-bxv9.onrender.com"
BACKEND_BRANCH_API = "https://api.github.com/repos/naveenmohanka/JanSahayak/branches/jan-sahayak-backend"
SHA_PATTERN = re.compile(r"[0-9a-f]{40}")

def get_json(url, headers=None):
    request = Request(url, headers=headers or {"Accept": "application/json", "Cache-Control": "no-cache"})
    with urlopen(request, timeout=35) as response:
        return json.load(response)

def check_health(health, revision):
    if health.get("status") != "healthy":
        raise ValueError("Backend status is not healthy")
    if "farmer_profile_v1" not in health.get("capabilities", []):
        raise ValueError("Farmer-profile capability is missing")
    if revision and health.get("revision") != revision:
        raise ValueError("Expected backend revision is not live yet")

def check_public_catalogue(catalogue):
    entries = catalogue["schemes"]
    if catalogue["total_schemes"] != len(entries):
        raise ValueError("Catalogue count does not match")
    ids = [item["scheme_id"] for item in entries]
    if not {"PM-KISAN-001", "PMFBY-001"}.issubset(ids) or len(ids) != len(set(ids)):
        raise ValueError("Baseline active catalogue is missing or contains duplicates")
    if any(item["status"] != "active" or item["eligibility_status"] != "UNKNOWN" or item["condition_results"] for item in entries):
        raise ValueError("Public catalogue returned non-public assessment data")

def check_openapi(schema):
    components = schema["components"]["schemas"]
    for model in ("UserDetails", "MitraChatRequest"):
        if "farmer_profile" not in components[model]["properties"]:
            raise ValueError(f"Missing farmer-profile field in {model}")

def current_backend_head(token):
    headers = {"Accept": "application/vnd.github+json", "Authorization": f"Bearer {token}", "Cache-Control": "no-cache"}
    return get_json(BACKEND_BRANCH_API, headers)["commit"]["sha"]

def run():
    revision = os.getenv("EXPECTED_REVISION", "").strip().lower()
    automatic = os.getenv("AUTOMATIC", "").lower() == "true"
    token = os.getenv("GH_TOKEN", "")
    if revision and not SHA_PATTERN.fullmatch(revision):
        raise SystemExit("Expected revision must be a complete 40-character SHA")
    if automatic and (not revision or not token):
        raise SystemExit("Automatic verification requires the backend SHA and read-only GitHub token")
    deadline = time.monotonic() + (12 * 60 if revision else 3 * 60)
    while True:
        try:
            if automatic and current_backend_head(token) != revision:
                print("Verification superseded by a newer backend branch head.", flush=True)
                return
            check_health(get_json(BASE + "/health"), revision)
            check_public_catalogue(get_json(BASE + "/catalogue"))
            check_openapi(get_json(BASE + "/openapi.json"))
            check_health(get_json(BASE + "/health"), revision)
            print("Hosted health, public catalogue, and discovery/Mitra schema confirmed.", flush=True)
            if revision:
                print(f"Exact live backend revision: {revision}", flush=True)
            else:
                print("Manual contract check only; exact deployment revision was not requested.", flush=True)
            return
        except (OSError, ValueError, TypeError, KeyError) as exc:
            print(f"Backend not yet verified: {type(exc).__name__}: {exc}", flush=True)
            if time.monotonic() >= deadline:
                raise SystemExit("Live backend verification timed out") from None
            time.sleep(15)

if __name__ == "__main__":
    run()
