"""Exact Unicode title index for high-volume official-source matching."""
from scripts.candidate_research import text_key


def contains_title(haystack, title):
    key = text_key(title)
    return len(key) >= 12 and len(key.split()) >= 3 and f" {key} " in f" {haystack} "


class TitleIndex:
    """Normalize each candidate once and index shared whole-word prefixes.

    The trie scans each token once and follows only matching prefixes. Existing
    minimum-length and complete-title match rules are unchanged; no fuzzy
    matching, transliteration or title inference is introduced.
    """

    def __init__(self, rows):
        self.trie = {}
        for row in rows:
            for name in [row["canonical_name"], *row.get("alternate_names", [])]:
                key = text_key(name)
                parts = key.split()
                if len(key) < 12 or len(parts) < 3:
                    continue
                node = self.trie
                for part in parts:
                    node = node.setdefault(part, {})
                node.setdefault(None, set()).add(row["canonical_id"])

    def match(self, text):
        tokens = text_key(text).split()
        result = set()
        for start, token in enumerate(tokens):
            node = self.trie.get(token)
            position = start + 1
            while node:
                result.update(node.get(None, ()))
                if position == len(tokens):
                    break
                node = node.get(tokens[position])
                position += 1
        return result
