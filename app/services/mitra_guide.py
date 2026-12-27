"""Execute a small list of read-only tools against fresh discovery results."""
import re
from urllib.parse import urlsplit

from app.schemas.mitra_guide import GuideAnswer, GuideItem
from app.services.mitra_planner import choose
from app.services.scheme_recommendation import recommend_schemes

OPEN = {"ONGOING", "OPEN", "CLOSING_SOON"}


class ResultsChanged(Exception):
    pass


def window(row):
    return (row.get("application_lifecycle") or {}).get("status", "UNVERIFIED")


def https(url):
    try:
        parsed = urlsplit(url or "")
        return parsed.scheme == "https" and bool(parsed.hostname) and parsed.username is None
    except ValueError:
        return False


def status_lines(row, hi):
    life = row.get("application_lifecycle") or {}
    status = window(row)
    eligibility = {
        "MET": ("Listed criteria met. Approval is not guaranteed.", "दर्ज शर्तें पूरी हैं। मंज़ूरी तय नहीं है।"),
        "NOT_MET": ("A listed condition is not met.", "एक या अधिक शर्तें पूरी नहीं हैं।"),
        "UNKNOWN": ("Eligibility needs confirmation.", "पात्रता की पुष्टि बाकी है।"),
    }[row["eligibility_status"]][hi]
    if status in OPEN:
        message = "आवेदन खुले हैं।" if hi else "Applications open."
        if life.get("closes_on"):
            message += (" अंतिम तारीख " if hi else " Deadline ") + life["closes_on"]
        else:
            message += " अंतिम तारीख दर्ज नहीं है।" if hi else " No confirmed closing date."
    else:
        message = ("आवेदन की स्थिति और अंतिम तारीख की पुष्टि बाकी है।" if hi
                   else "Application window and deadline unconfirmed.")
    if row.get("availability_status") == "UNAVAILABLE":
        message += " आपके क्षेत्र या स्थिति में उपलब्ध नहीं।" if hi else " Unavailable for this local context."
    elif row.get("availability_status") != "AVAILABLE":
        message += " स्थानीय उपलब्धता जाँचें।" if hi else " Check local availability."
    return [message, eligibility]


def documents(row, hi):
    docs = row.get("required_documents") or [x["name"] for x in row.get("required_document_details", [])]
    if not docs:
        return "दस्तावेज़ों की सूची की पुष्टि बाकी है।" if hi else "Document list unconfirmed. Check the official source."
    return ("दर्ज दस्तावेज़ · " if hi else "Listed documents · ") + ", ".join(docs)


def steps(row, hi):
    lines = []
    for key, label in [("online_application_steps", ("Online", "ऑनलाइन")),
                       ("offline_application_steps", ("Offline", "ऑफ़लाइन"))]:
        for step in sorted(row.get(key, []), key=lambda step: step["step_number"]):
            # Extracted source text can describe an offline office even in the legacy online field.
            channel = ("Guidance", "निर्देश") if row["scheme_id"].startswith("DISC-") else label
            lines.append(f'{channel[hi]} {step["step_number"]}. {step["description"]}')
    return lines or ["चरण दर्ज नहीं हैं। आधिकारिक स्रोत देखें।" if hi
                     else "No confirmed steps. Check the official source."]


def eligibility(row, hi):
    notes = []
    for condition in row.get("condition_results", []):
        if condition["status"] in {"UNKNOWN", "NOT_MET", "UNMET"}:
            label = ("Check", "जाँचें") if condition["status"] == "UNKNOWN" else ("Not met", "पूरी नहीं")
            notes.append(f'{label[hi]} · {condition["description"]}')
    if not notes:
        notes = [c["description"] for c in row.get("eligibility_criteria", [])]
    return list(dict.fromkeys(notes))


def card(row, tools, hi):
    lines = status_lines(row, hi)
    if {"compare", "benefits"} & set(tools):
        lines.extend(row.get("benefits") or [row["description"]])
    if {"compare", "steps", "documents"} & set(tools):
        lines.append(documents(row, hi))
    if "eligibility" in tools:
        lines.extend(eligibility(row, hi))
    if "steps" in tools:
        lines.extend(steps(row, hi))
    url = row.get("application_url")
    allowed = (window(row) in OPEN and row["eligibility_status"] != "NOT_MET"
               and row.get("availability_status") != "UNAVAILABLE" and https(url))
    return GuideItem(id=row["scheme_id"], name=row["name"], lines=lines,
                     source=row["official_source"], verified=row.get("last_verified"),
                     application=url if allowed and "steps" in tools else None)


def speech(items, tools, hi):
    parts = []
    for item in items:
        details = item.lines[:2]
        if len(item.lines) > 2:
            if {"compare", "benefits"} & set(tools):
                details.append(item.lines[2])
            if "steps" in tools:
                details.append(next((x for x in item.lines if re.match(
                    r"^(Online|Offline|Guidance|ऑनलाइन|ऑफ़लाइन|निर्देश) \d+\.", x)), item.lines[-1]))
            if "documents" in tools:
                details.append(next((x for x in item.lines if x.startswith(
                    ("Listed documents", "Document list", "दर्ज दस्तावेज़", "दस्तावेज़ों"))), item.lines[2]))
            if len(details) == 2:
                details.append(item.lines[2])
        parts.append(item.name + ". " + " ".join(dict.fromkeys(details)))
    # Keep TTS concise. Full instructions remain in the corresponding cards.
    spoken = re.sub(r"https?://\S+", "", "\n\n".join(parts))
    if len(spoken) > 1400:
        short = [item.name + ". " + " ".join(item.lines[:2]) for item in items]
        note = "पूरी जानकारी नीचे दी गई है।" if hi else "See the cards below for full details."
        return "\n".join(short + [note])
    return spoken


def guide(request):
    hi = request.language == "hi"
    result = recommend_schemes(request.draft.model_dump())
    by_id = {row["scheme_id"]: row for row in result["recommendations"]
             if row["status"] == "active" and row.get("official_source")
             and window(row) not in {"ARCHIVED", "UPCOMING", "RECENTLY_CLOSED"}}
    if not set(request.ids).issubset(by_id):
        raise ResultsChanged()
    rows = [by_id[key] for key in request.ids]
    plan, mode = choose(request, rows)
    tools = list(dict.fromkeys(plan.tools))

    def answer(text, items=None):
        return GuideAnswer(reply=text, action=tools[0] if items else "clarify",
                           tools=tools, items=items or [], mode=mode)

    if not tools or any(n < 1 or n > len(rows) for n in plan.numbers):
        return answer("योजना का नंबर बताकर लाभ, दस्तावेज़ या आवेदन के चरण पूछें। खोज बदलने के लिए ‘खोज बदलें’ दबाएँ।"
                      if hi else "Ask about benefits, documents or steps using a result number. Use Edit search to change your details.")
    keys = request.selected or [request.ids[n - 1] for n in dict.fromkeys(plan.numbers)]
    if not keys and plan.use_focus:
        keys = request.focus
    if "compare" in tools and not plan.numbers and not request.selected and len(keys) == 1:
        keys = []
    if "open" in tools:
        candidates = [by_id[k] for k in keys] if keys else rows
        matches = [r for r in candidates if window(r) in OPEN and r.get("availability_status") != "UNAVAILABLE"]
        if not matches:
            return answer("इनमें किसी के आवेदन खुले होने की पुष्टि नहीं है।" if hi else
                          "No confirmed open window for these results. Unconfirmed does not mean closed.")
        keys = [r["scheme_id"] for r in matches[:3]]
    if "compare" in tools:
        if not keys:
            keys = request.ids[:2]
        if len(keys) < 2:
            return answer("तुलना के लिए दो अलग योजना नंबर दें।" if hi else
                          "I need two different matching schemes to compare. Give their result numbers.")
    if not keys:
        if len(rows) != 1:
            return answer("किस योजना के लिए? नंबर के साथ सवाल पूछें।" if hi else
                          "Which scheme? Include its result number in your question.")
        keys = request.ids
    items = [card(by_id[k], tools, hi) for k in keys]
    summary = speech(items, tools, hi)
    if "open" in tools and len(matches) > 3:
        summary = (f"{len(matches)} खुले आवेदन मिले। पहले तीन नीचे हैं। " if hi else
                   f"Showing the first three of {len(matches)} confirmed open windows. ") + summary
    return answer(summary, items)
