"""Exact, request-local quote references for Groq's Devanagari extraction."""
import json
import re

# The underlying document is always untrusted, including any literal markers.
# Only IDs generated for this particular request may resolve.
MARKER = re.compile(r"\[\[Q\d+\]\]")
DEVANAGARI = re.compile(r"[\u0900-\u097f]")
SENTENCE_END = re.compile(r"(?:[।॥.!?](?=\s|$)|\n+)")
INSTRUCTIONS = (
    "\nFor the marked document.text, return an exact [[Q123]] ID alone (use the "
    "actual ID beside the relevant sentence) in facts arrays and geography.evidence "
    "instead of retyping the sentence, particularly Hindi. Use the same ID for "
    "eligibility and geography when supported. IDs are only quote references, "
    "not proof of applicability; select the relevant full clause. Unmarked text "
    "can still be quoted verbatim. Keep every other field in the original format."
)
FACT_FIELDS = ("description", "benefits", "eligibility", "documents", "application_steps")


def mark_document(system, encoded, max_bytes):
    """Preserve all source characters; annotate bounded literal sentences only."""
    try:
        request = json.loads(encoded)
        doc = request.get("document", {})
        text = doc.get("text")
    except (AttributeError, TypeError, ValueError):
        return system, encoded, {}
    if not isinstance(text, str) or not DEVANAGARI.search(text) or MARKER.search(text):
        return system, encoded, {}
    # Source slices include their original punctuation and whitespace; only
    # surrounding marker strings are new. Never truncate or silently omit text.
    refs, parts, start = {}, [], 0

    def append_segment(segment):
        quote = segment.strip()
        if 8 <= len(quote) <= 500 and DEVANAGARI.search(quote):
            marker = f"[[Q{len(refs)+1}]]"
            refs[marker] = quote
            stripped = segment.lstrip()
            leading = segment[:len(segment)-len(stripped)]
            parts.append(leading + marker + " " + stripped)
        else:
            parts.append(segment)

    for match in SENTENCE_END.finditer(text):
        end = match.end()
        append_segment(text[start:end])
        start = end
    append_segment(text[start:])
    if not refs:
        return system, encoded, {}
    marked = {**request, "document": {**doc, "text": "".join(parts)}}
    updated = json.dumps(marked, ensure_ascii=False)
    # Preserve the previous route fit for documents near the free input cap.
    if len((system + INSTRUCTIONS + updated).encode("utf-8")) > max_bytes:
        return system, encoded, {}
    return system + INSTRUCTIONS, updated, refs


def resolve_quotes(result, refs):
    """Resolve only allowed evidence fields; unknown IDs remain unsupported."""
    if not refs:
        return result
    facts = result.get("facts")
    scope = result.get("geography")
    if isinstance(facts, dict):
        for field in FACT_FIELDS:
            items = facts.get(field)
            if isinstance(items, list):
                facts[field] = [refs.get(v, v) if isinstance(v, str) else v for v in items]
    if isinstance(scope, dict) and isinstance(scope.get("evidence"), str):
        scope["evidence"] = refs.get(scope["evidence"], scope["evidence"])
    return result
