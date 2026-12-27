"""Bounded read-only planning over reviewed catalogue evidence."""
from urllib.parse import urlsplit
from app.schemas.mitra_workspace import ActionCard, MemberPlan, WorkspacePlan
from app.services.profile_recommendations import recommend_schemes
from app.services.smart_search import rank_records


def safe_url(value):
    try:
        url = urlsplit(str(value or ""))
        return str(value) if url.scheme == "https" and url.hostname and not url.username else None
    except ValueError:
        return None


def build_workspace(request):
    plans = []
    for member in request.members:
        result = recommend_schemes(member.profile, request.state, request.district)
        by_id = {row["scheme"].canonical_id: row for row in result["items"]}
        ranked, _ = rank_records(member.need, [row["scheme"] for row in result["items"]])
        rows = [by_id[scheme.canonical_id] for scheme in ranked]
        rows.sort(key=lambda row: {"ELIGIBLE": 0, "UNKNOWN": 1, "NO_RULES": 2, "NOT_ELIGIBLE": 3}[row["outcome"]])
        cards = []
        for row in rows:
            scheme = row["scheme"]
            source = safe_url(scheme.official_information_url)
            if not source or row["outcome"] == "NOT_ELIGIBLE":
                continue
            steps = []
            for step in scheme.application_steps:
                if isinstance(step, dict) and isinstance(step.get("description"), str):
                    steps.append(step["description"])
            window = scheme.application_lifecycle.status
            application = safe_url(scheme.official_application_url) if (
                window in {"OPEN", "ONGOING", "CLOSING_SOON"} and row["outcome"] == "ELIGIBLE"
            ) else None
            cards.append(ActionCard(id=scheme.canonical_id, name=scheme.canonical_name,
                outcome=row["outcome"], missing=row["missing_information"], benefits=scheme.benefits[:4],
                documents=scheme.required_documents[:20], steps=steps[:12], source=source,
                checked=str(scheme.last_verified_at) if scheme.last_verified_at else None,
                window=window, application=application))
            if len(cards) == 3:
                break
        plans.append(MemberPlan(label=member.label, cards=cards))
    return WorkspacePlan(members=plans)
