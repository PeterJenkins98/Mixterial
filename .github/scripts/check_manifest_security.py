#!/usr/bin/env python3
"""Guard important Android component exposure boundaries in the source manifest."""
import argparse
from pathlib import Path
import os
import re
import subprocess
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
ANDROID_NS = "http://schemas.android.com/apk/res/android"
ANDROID = f"{{{ANDROID_NS}}}"
manifest = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
app = manifest.find("application")
assert app is not None, "AndroidManifest.xml has no application element"

activities = {item.get(ANDROID + "name"): item for item in app.findall("activity")}
open_file = activities.get("me.zhanghai.android.files.filelist.OpenFileActivity")
assert open_file is not None, "OpenFileActivity declaration is missing"
assert open_file.get(ANDROID + "exported") == "false", \
    "OpenFileActivity handles a caller-controlled path and must remain app-internal"

providers = {item.get(ANDROID + "name"): item for item in app.findall("provider")}
file_provider = providers.get("me.zhanghai.android.files.file.FileProvider")
assert file_provider is not None, "FileProvider declaration is missing"
assert file_provider.get(ANDROID + "exported") == "false", \
    "FileProvider must not be generally exported"
assert file_provider.get(ANDROID + "grantUriPermissions") == "true", \
    "FileProvider must use explicit, revocable URI grants"

shizuku = providers.get("rikka.shizuku.ShizukuProvider")
assert shizuku is not None and shizuku.get(ANDROID + "exported") == "true", \
    "Shizuku provider declaration changed; review integration before changing this check"
assert shizuku.get(ANDROID + "permission") == "android.permission.INTERACT_ACROSS_USERS_FULL", \
    "Exported Shizuku provider must retain its cross-user permission guard"

tile = next((item for item in app.findall("service")
             if item.get(ANDROID + "name") == "me.zhanghai.android.files.ftpserver.FtpServerTileService"), None)
assert tile is not None and tile.get(ANDROID + "exported") == "true", \
    "FTP Quick Settings tile service declaration changed"
assert tile.get(ANDROID + "permission") == "android.permission.BIND_QUICK_SETTINGS_TILE", \
    "Exported FTP tile service must remain protected by the system binding permission"

parser = argparse.ArgumentParser()
parser.add_argument("--apk", type=Path, help="also verify the packaged APK manifest")
args = parser.parse_args()
if args.apk:
    sdk = Path(os.environ["ANDROID_HOME"])
    aapt = sdk / "build-tools/37.0.0/aapt"
    dump = subprocess.check_output(
        [str(aapt), "dump", "xmltree", str(args.apk), "AndroidManifest.xml"],
        text=True,
    )
    lines = dump.splitlines()

    def component_block(tag: str, class_name: str) -> str:
        for start, line in enumerate(lines):
            match = re.match(rf"^(\s*)E: {re.escape(tag)}(?:\s|$)", line)
            if match is None:
                continue
            indent = len(match.group(1))
            end = len(lines)
            for index in range(start + 1, len(lines)):
                next_match = re.match(r"^(\s*)E: ", lines[index])
                if next_match is not None and len(next_match.group(1)) <= indent:
                    end = index
                    break
            block = "\n".join(lines[start:end])
            if class_name in block:
                return block
        raise AssertionError(f"Packaged APK is missing {tag} {class_name}")

    open_file_block = component_block(
        "activity", "me.zhanghai.android.files.filelist.OpenFileActivity"
    )
    assert re.search(
        r"android:exported\([^)]*\)=\(type 0x12\)0x0(?:\s|$)", open_file_block
    ), "Packaged OpenFileActivity must remain non-exported"
    file_provider_block = component_block(
        "provider", "me.zhanghai.android.files.file.FileProvider"
    )
    assert re.search(
        r"android:exported\([^)]*\)=\(type 0x12\)0x0(?:\s|$)", file_provider_block
    ), "Packaged FileProvider must remain non-exported"

print("Manifest security check passed: sensitive file-open activity is internal; providers and system services retain guards.")
