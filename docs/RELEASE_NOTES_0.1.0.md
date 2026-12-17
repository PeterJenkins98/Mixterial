# Mixterial 0.1.0 — First Public Release

Mixterial is an independently branded, GPL-3.0-or-later fork of Material Files for Android. This is the first non-prerelease GitHub release. The application ID is `io.github.peterjenkins98.mixterial`.

## What is included

- Local file browsing and inherited file-management workflows.
- Multiple primary-pane tabs with a horizontal tab strip, tab switching, duplicate/new/close, close-other-tabs, and move-left/move-right actions.
- Per-tab location history with Back and Forward, separate from breadcrumb Go up; search/query and current-folder view/sort/scroll/selection snapshots are retained when switching tabs.
- Tab workspace saved through Activity state restoration.

## Limitations

This release does not yet implement adaptive two-pane browsing, cross-pane transfers, pinned tabs, or a general in-app audio/video player. Search and navigation do not yet meet the full roadmap scope. No media-codec coverage or complete parity with MiXplorer is claimed. Use this version as an early 0.x release and keep backups of important files.

Inherited remote-storage, LAN discovery, and file-server features remain in the application. They may make network connections to configured or discovered hosts. A packet-capture runtime audit has not been completed, including startup behavior related to SMB hostname resolution. Static Firebase/Google Play Services dependency checks are not proof of no network traffic. See `PRIVACY.md`.

The project is distributed under GPL-3.0-or-later and retains upstream notices. The complete transitive and native dependency-license inventory is still being reviewed; the current About > Licenses list is not represented as a completed compliance audit. Contributions and dependency updates should preserve license notices.

## Verification and installation

The signed-release workflow runs unit tests and lint, builds the release APK, checks the application ID/version, and verifies the APK signature and signing-certificate fingerprint before publishing. CI build/test/lint passed for the tagged source. No physical-device or emulator interaction test has been completed for this release; device/provider behavior may vary.

Download `app-release.apk` from the release assets. Android may require you to allow installation from the browser or file manager used to open the APK. This release is distributed directly from GitHub; Google Play is not required.

## Source

Corresponding source is tagged `v0.1.0` in the Mixterial repository. Preserve the GPL and all upstream copyright/license notices when redistributing or modifying the application.
