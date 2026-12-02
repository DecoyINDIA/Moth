"""Mechanical source preservation checks. These do not approve copy for use with teens."""
import hashlib
import json
from pathlib import Path
import re
import unittest

from import_research_copy import ASSETS, GENERATED, LOCALES, SOURCE, outputs, parse_source


class ResearchCopyTest(unittest.TestCase):
    def setUp(self):
        self.entries = parse_source()

    def test_every_source_row_is_preserved_in_its_locale(self):
        actual = []
        for locale in LOCALES:
            pack = json.loads((ASSETS / f"{locale}.json").read_text(encoding="utf-8"))
            self.assertFalse(pack["production_approved"])
            self.assertEqual(hashlib.sha256(SOURCE.read_bytes()).hexdigest(), pack["source_sha256"])
            self.assertEqual(100 if locale == "en-001" else 25, len(pack["entries"]))
            self.assertTrue(all(row["locale"] == locale for row in pack["entries"]))
            actual.extend(pack["entries"])
        self.assertEqual(self.entries, actual)

    def test_no_entry_claims_approval_or_loosens_research_only_gate(self):
        for entry in self.entries:
            self.assertIsNone(entry["approval"])
            self.assertIn(entry["review_status"], ("draft", "draft_research_only"))
            if entry["tone"] == "roast":
                self.assertGreaterEqual(entry["minimum_age"], 18)
                if entry["surface"] == "city":
                    self.assertEqual("draft_research_only", entry["review_status"])

    def test_all_placeholders_are_declared_without_hidden_values(self):
        allowed = {"count", "minutes", "city", "band", "activity", "units"}
        for entry in self.entries:
            used = set(re.findall(r"\{([a-z_]+)\}", entry["text"]))
            self.assertEqual(set(entry["placeholders"]), used)
            self.assertTrue(used <= allowed)
            self.assertLessEqual(len(entry["text"]), 280)

    def test_each_locale_has_all_source_surfaces_and_tones(self):
        for locale in LOCALES:
            local = [entry for entry in self.entries if entry["locale"] == locale]
            self.assertEqual({"live", "recap", "city", "equivalent", "win"}, {row["surface"] for row in local})
            self.assertEqual({"plain", "playful", "roast"}, {row["tone"] for row in local})

    def test_compiled_catalog_and_json_are_exact_generated_outputs(self):
        for path, expected in outputs().items():
            self.assertEqual(expected, path.read_text(encoding="utf-8"), str(path))
        self.assertEqual(225, GENERATED.read_text(encoding="utf-8").count("        CopyEntry("))

    def test_schema_requires_draft_status_and_null_approval(self):
        schema = json.loads((ASSETS / "schema.json").read_text(encoding="utf-8"))
        self.assertEqual(False, schema["properties"]["production_approved"]["const"])
        entry = schema["properties"]["entries"]["items"]
        self.assertEqual(["draft", "draft_research_only"], entry["properties"]["review_status"]["enum"])
        self.assertEqual("null", entry["properties"]["approval"]["type"])


if __name__ == "__main__":
    unittest.main()
