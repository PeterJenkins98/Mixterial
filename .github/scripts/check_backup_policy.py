#!/usr/bin/env python3
"""Fail CI if app backup rules would include potentially sensitive app data."""
import argparse
from pathlib import Path
import re
import subprocess
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
ANDROID_NS = "http://schemas.android.com/apk/res/android"
ANDROID = f"{{{ANDROID_NS}}}"

manifest = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
application = manifest.find("application")
assert application is not None, "AndroidManifest.xml has no application element"
assert application.get(ANDROID + "allowBackup") == "false", \
    "App backup must remain explicitly disabled"
assert application.get(ANDROID + "fullBackupContent") == "@xml/backup_rules", \
    "Legacy backup rules must be explicitly referenced"
assert application.get(ANDROID + "dataExtractionRules") == "@xml/data_extraction_rules", \
    "Android 12+ extraction rules must be explicitly referenced"

legacy_expected = {"root", "file", "database", "sharedpref", "external"}
legacy = ET.parse(ROOT / "app/src/main/res/xml/backup_rules.xml").getroot()
assert legacy.tag == "full-backup-content"
legacy_excludes = {
    (element.get("domain"), element.get("path"))
    for element in legacy
    if element.tag == "exclude"
}
assert len(legacy_excludes) == len(legacy), "Legacy rules must contain only exclusions"
assert legacy_excludes == {(domain, ".") for domain in legacy_expected}, \
    f"Legacy backup exclusions are incomplete: {legacy_excludes}"

modern_expected = legacy_expected | {
    "device_root", "device_file", "device_database", "device_sharedpref"
}
modern = ET.parse(ROOT / "app/src/main/res/xml/data_extraction_rules.xml").getroot()
assert modern.tag == "data-extraction-rules"
sections = {section.tag: section for section in modern}
assert set(sections) == {"cloud-backup", "device-transfer"}, \
    "Cloud backup and device transfer must both be covered"
for name, section in sections.items():
    excludes = {
        (element.get("domain"), element.get("path"))
        for element in section
        if element.tag == "exclude"
    }
    assert len(excludes) == len(section), f"{name} rules must contain only exclusions"
    assert excludes == {(domain, ".") for domain in modern_expected}, \
        f"{name} exclusions are incomplete: {excludes}"

parser = argparse.ArgumentParser()
parser.add_argument("--apk", type=Path, help="also verify the packaged APK manifest")
args = parser.parse_args()
if args.apk:
    import os

    sdk = Path(os.environ["ANDROID_HOME"])
    aapt = sdk / "build-tools/37.0.0/aapt"
    manifest_dump = subprocess.check_output(
        [str(aapt), "dump", "xmltree", str(args.apk), "AndroidManifest.xml"],
        text=True,
    )
    assert re.search(
        r"android:allowBackup\([^)]*\)=\(type 0x12\)0x0(?:\s|$)", manifest_dump
    ), "Packaged APK does not have android:allowBackup=false"
    assert "android:fullBackupContent" in manifest_dump, \
        "Packaged APK is missing legacy backup rules reference"
    assert "android:dataExtractionRules" in manifest_dump, \
        "Packaged APK is missing Android 12+ extraction rules reference"

print("Backup policy check passed: app data is excluded from legacy/cloud/device-transfer backup.")
