"""Short-lived GitHub OIDC trust for the daily catalogue worker, no shared AI secret."""
from functools import lru_cache

import jwt

ISSUER = "https://token.actions.githubusercontent.com"
AUDIENCE = "jansahayak-catalogue-agent"
REPO_ID = "1488584433"
WORKFLOW = "naveenmohanka/JanSahayak/.github/workflows/autonomous-catalogue.yml@refs/heads/main"


@lru_cache(maxsize=1)
def jwks():
    return jwt.PyJWKClient(ISSUER + "/.well-known/jwks", timeout=5)


def authorized_claims(claims):
    return (str(claims.get("repository_id")) == REPO_ID
            and claims.get("repository", "").casefold() == "naveenmohanka/jansahayak"
            and claims.get("ref") == "refs/heads/main"
            and claims.get("workflow_ref") == WORKFLOW
            and claims.get("event_name") in ("schedule", "push", "workflow_dispatch"))


def authorize(header):
    if not isinstance(header, str) or not header.startswith("Bearer ") or len(header) > 12000:
        return False
    token = header[7:]
    try:
        # Fixed issuer/key endpoint and algorithm; never honor a token-supplied key URL.
        key = jwks().get_signing_key_from_jwt(token).key
        claims = jwt.decode(token, key, algorithms=["RS256"], issuer=ISSUER,
                            audience=AUDIENCE, options={"require": ["exp", "iat", "nbf", "iss", "aud"]})
        return authorized_claims(claims)
    except (jwt.PyJWTError, OSError, ValueError, TypeError):
        return False
