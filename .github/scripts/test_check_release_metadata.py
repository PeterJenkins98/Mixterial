#!/usr/bin/env python3
"""Unit tests for stable release metadata validation."""
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from check_release_metadata import ROOT, validate_release  # noqa: E402


class ReleaseMetadataTest(unittest.TestCase):
    def test_current_project_tag_matches_gradle_and_notes(self):
        version, code, notes = validate_release(ROOT, "v0.1.1")
        self.assertEqual(version, "0.1.1")
        self.assertEqual(code, 43)
        self.assertEqual(notes.name, "RELEASE_NOTES_0.1.1.md")

    def test_published_v0_1_0_remains_a_valid_historical_baseline(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            (root / "app").mkdir()
            (root / "docs").mkdir()
            (root / "app/build.gradle").write_text(
                "versionCode 42\n" "versionName '0.1.0'\n", encoding="utf-8"
            )
            (root / "docs/RELEASE_NOTES_0.1.0.md").write_text(
                "# Mixterial 0.1.0 — First Public Release\n", encoding="utf-8"
            )
            self.assertEqual(validate_release(root, "v0.1.0")[1], 42)

    def test_mismatched_tag_is_rejected(self):
        with self.assertRaisesRegex(ValueError, "does not match"):
            validate_release(ROOT, "v0.2.0")

    def test_next_release_requires_a_new_installable_version_code(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            (root / "app").mkdir()
            (root / "docs").mkdir()
            (root / "app/build.gradle").write_text(
                "versionCode 43\n" "versionName '0.2.0'\n", encoding="utf-8"
            )
            (root / "docs/RELEASE_NOTES_0.2.0.md").write_text(
                "# Mixterial 0.2.0 — Stable Release\n", encoding="utf-8"
            )
            self.assertEqual(validate_release(root, "v0.2.0")[1], 43)

            gradle_file = root / "app/build.gradle"
            gradle_file.write_text(
                gradle_file.read_text(encoding="utf-8").replace(
                    "versionCode 43", "versionCode 42"
                ),
                encoding="utf-8",
            )
            with self.assertRaisesRegex(ValueError, "increment the published"):
                validate_release(root, "v0.2.0")

    def test_prerelease_or_malformed_tag_is_rejected(self):
        for tag in ("0.1.0", "v0.1.0-rc.1", "v01.2.3", "v1.2"):
            with self.subTest(tag=tag), self.assertRaisesRegex(ValueError, "tag"):
                validate_release(ROOT, tag)


if __name__ == "__main__":
    unittest.main()
