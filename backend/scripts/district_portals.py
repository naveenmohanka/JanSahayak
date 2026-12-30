"""Explicit, source-verified district host equivalences (not arbitrary redirects)."""
from urllib.parse import urlsplit


# Both configured indexes link to scheme pages on the alternate official host.
# Checked 2026-12-26 on the district portals and their linked scheme pages.
HOST_ALIASES = {
    "shimoga.nic.in": {"shivamogga.nic.in"},
    "umaria.mp.gov.in": {"umaria.nic.in"},
}


def same_publisher(source, target):
    """HTTPS exact source host or a specifically verified legacy host alias."""
    try:
        origin, destination = urlsplit(source), urlsplit(target)
        hosts = {origin.netloc, *HOST_ALIASES.get(origin.netloc, set())}
        return (
            origin.scheme == destination.scheme == "https"
            and bool(origin.netloc)
            and destination.netloc in hosts
            and not destination.username and not destination.password
            and destination.port is None
        )
    except (TypeError, ValueError):
        return False


def allowed_index_response(source, endpoint, actual):
    if not same_publisher(source, actual):
        return False
    final, requested = urlsplit(actual), urlsplit(endpoint)
    if final.query or final.fragment:
        return False
    if "/page/" in requested.path:
        return final.path == requested.path
    return final.path in {"/schemes/", "/en/schemes/"}
