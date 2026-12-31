"""Research routing hints only. These never establish eligibility geography."""


def scope_of(record):
    if record.get("bihar_dbt_import"):
        return "Bihar"
    meta = record.get("hf_import")
    return meta.get("state_hint", "Bihar") if isinstance(meta, dict) and meta else None
