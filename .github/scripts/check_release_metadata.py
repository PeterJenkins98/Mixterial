#!/usr/bin/env python3
"""Validate that a stable release tag, Gradle version, and notes agree."""
from __future__ import annotations

import argparse
import os
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]
TAG_RE = re.compile(r"^v(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$")


def project_release_metadata(root: Path = ROOT) -> tuple[str, int]:
    gradle_file = (root / "app/build.gradle").read_text(encoding="utf-8")
    code = re.search(r"(?m)^\s*versionCode\s+(\d+)\s*$", gradle_file)
    name = re.search(r"(?m)^\s*versionName\s+['\"]([^'\"]+)['\"]\s*$", gradle_file)
    if code is None or name is None:
        raise ValueError("Could not read versionCode/versionName from app/build.gradle")
    return name.group(1), int(code.group(1))


def validate_release(root: Path, tag: str) -> tuple[str, int, Path]:
    match = TAG_RE.fullmatch(tag)
    if match is None:
        raise ValueError(f"Stable release tag must be vMAJOR.MINOR.PATCH; got {tag!r}")
    version_name, version_code = project_release_metadata(root)
    tagged_version = ".".join(match.groups())
    if tagged_version != version_name:
        raise ValueError(
            f"Tag {tag} does not match app/build.gradle versionName {version_name!r}"
        )
    if version_code < 1:
        raise ValueError(f"versionCode must be positive; got {version_code}")
    if tagged_version != "0.1.0" and version_code <= 42:
        raise ValueError(
            f"A new stable release must increment the published v0.1.0 versionCode 42; got {version_code}"
        )
    notes = root / "docs" / f"RELEASE_NOTES_{version_name}.md"
    if not notes.is_file():
        raise ValueError(f"Release notes are missing: {notes.relative_to(root)}")
    heading = notes.read_text(encoding="utf-8").splitlines()[0:1]
    if not heading or not heading[0].startswith(f"# Mixterial {version_name} "):
        raise ValueError(
            f"Release-notes title must begin '# Mixterial {version_name} '; got {heading!r}"
        )
    return version_name, version_code, notes


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    version_source = parser.add_mutually_exclusive_group()
    version_source.add_argument("--tag", default=os.environ.get("GITHUB_REF_NAME"))
    version_source.add_argument(
        "--project-version",
        action="store_true",
        help="validate the current Gradle version and notes without an explicit tag",
    )
    parser.add_argument("--github-output", type=Path)
    args = parser.parse_args()
    tag = args.tag
    if args.project_version:
        try:
            current_version, _ = project_release_metadata(ROOT)
        except (OSError, ValueError) as exc:
            parser.error(str(exc))
        tag = f"v{current_version}"
    if not tag:
        parser.error("--tag, GITHUB_REF_NAME, or --project-version is required")
    try:
        version_name, version_code, notes = validate_release(ROOT, tag)
    except (OSError, ValueError) as exc:
        parser.error(str(exc))
    if args.github_output:
        with args.github_output.open("a", encoding="utf-8") as output:
            output.write(f"version_name={version_name}\n")
            output.write(f"version_code={version_code}\n")
            output.write(f"notes_file={notes.relative_to(ROOT)}\n")
    print(
        f"Release metadata passed: tag={tag}, versionName={version_name}, "
        f"versionCode={version_code}, notes={notes.relative_to(ROOT)}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
