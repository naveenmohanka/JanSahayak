"""Shared libpq connection settings for the reader and scheduled importer."""
from pathlib import Path

import psycopg
from psycopg.conninfo import conninfo_to_dict


SUPABASE_CA = Path(__file__).resolve().parent / "db" / "supabase-prod-ca.pem"


def connect(dsn, timeout):
    host = conninfo_to_dict(dsn).get("host", "").lower()
    is_supabase = host.endswith((".pooler.supabase.com", ".supabase.co"))
    return psycopg.connect(
        dsn, connect_timeout=timeout, prepare_threshold=None,
        sslmode="verify-full",
        sslrootcert=str(SUPABASE_CA) if is_supabase else "system",
    )


def safe_reason(exc):
    """Expose a known cause without logging DSNs or driver messages."""
    detail = str(exc).lower()
    for marker in (
        "certificate verify failed", "does not match host name",
        "password authentication failed", "tenant or user not found",
        "timeout expired", "could not translate host name", "permission denied",
    ):
        if marker in detail:
            return marker
    return type(exc).__name__
