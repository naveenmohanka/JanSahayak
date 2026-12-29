import unittest
from unittest.mock import patch

import update_docs as docs


class SourceMapTests(unittest.TestCase):
    def setUp(self):
        self.android = {key: (str(i) * 40, {"app/Main.kt": "same"})
                        for i, key in enumerate(docs.ANDROID)}
        self.backend = ("a" * 40, {"main.py": "entry"})
        self.base = f"# Manual text\n{docs.START}\n{docs.END}\nFooter"

    def test_all_paths_variants_and_spaces(self):
        self.android["Motion"][1]["app/Main.kt"] = "changed"
        self.android["About"][1]["app/My file.kt"] = "extra"
        result = docs.build(self.base, self.android, self.backend)
        readme = result["README.md"]
        self.assertEqual(readme.count("/app/Main.kt)"), 2)
        self.assertIn("[Motion]", readme)
        self.assertIn("app/My%20file.kt", readme)
        self.assertIn("main.py", result["docs/backend-files.md"])
        self.assertNotIn("main.py", readme)
        self.assertTrue(readme.startswith("# Manual text"))
        self.assertTrue(readme.endswith("Footer"))
        self.assertEqual(result, docs.build(readme, self.android, self.backend))

    def test_refuses_missing_or_duplicate_markers(self):
        for invalid in ("text", self.base * 2, docs.END + docs.START):
            with self.assertRaises(ValueError):
                docs.build(invalid, self.android, self.backend)

    def test_refuses_partial_tree(self):
        with patch.object(docs, "api", side_effect=[{"commit": {"sha": "a" * 40}}, {"truncated": True}]):
            with self.assertRaises(ValueError):
                docs.snapshot("main")

    def test_rejects_table_breakout(self):
        with self.assertRaises(ValueError):
            docs.inventory({"Open": ("c" * 40, {"a|b.kt": "hash"})}, False)
