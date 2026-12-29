"""Conservative script detection and extraction route preference."""
import json
from collections import Counter

# Devanagari is shared by Hindi, Marathi and other languages.
SCRIPTS = ((0x0900, 0x097F, "devanagari"), (0x0A80, 0x0AFF, "gujarati"),
           (0x0980, 0x09FF, "bengali"), (0x0B80, 0x0BFF, "tamil"),
           (0x0C00, 0x0C7F, "telugu"), (0x0C80, 0x0CFF, "kannada"),
           (0x0D00, 0x0D7F, "malayalam"), (0x0B00, 0x0B7F, "odia",
           ), (0x0A00, 0x0A7F, "gurmukhi"))
REGIONAL = {name for _, _, name in SCRIPTS}


def detect_script(encoded):
    try:
        text = json.loads(encoded)["document"]["text"]
    except (ValueError, TypeError, KeyError):
        return "unknown"
    if not isinstance(text, str):
        return "unknown"
    counts = Counter()
    for char in text:
        code = ord(char)
        if char.isalpha():
            for low, high, name in SCRIPTS:
                if low <= code <= high:
                    counts[name] += 1
                    break
            else:
                if char.isascii():
                    counts["english"] += 1
    regional = [(name, count) for name, count in counts.items() if name in REGIONAL]
    if not regional:
        return "english" if counts["english"] >= 20 else "unknown"
    regional.sort(key=lambda item: item[1], reverse=True)
    name, count = regional[0]
    # English titles often accompany regional passages. Preserve the native
    # route when there is substantial native text.
    if count < 12 or (len(regional) > 1 and regional[1][1] >= count * 0.5):
        return "mixed"
    return name


def prefer_language(routes, encoded):
    script = detect_script(encoded)
    if script == "english":
        priority = ("groq_gpt_oss", "gemini_hydrogen", "gemini_helium")
    elif script in REGIONAL:
        priority = ("gemini_helium", "gemini_hydrogen", "gemini_flash_lite")
    else:
        return routes
    ranks = {name: index for index, name in enumerate(priority)}
    return sorted(routes, key=lambda route: ranks.get(route.id, len(ranks)))
