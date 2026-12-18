# Mixterial 0.1.1 — Security and Navigation Update

Mixterial is an independently branded, GPL-3.0-or-later fork of Material Files for Android. This update adds the prepared navigation work and security hardening to the published 0.1.0 release. The application ID remains `io.github.peterjenkins98.mixterial` so Android can update an existing installation signed with the established Mixterial release key.

## What's new

- Adaptive two-pane browsing on larger windows, with pane switching on compact layouts.
- Independent tabs in both panes, including pinned tabs, reordering, close-others, and tab state restoration.
- Copy and move actions between panes, with self/descendant target protection and list refresh after jobs complete.
- Safer Android backup policy: app data, including remote-storage credentials, is excluded from cloud backup and device transfer. Android will not automatically migrate settings or saved locations; configure them again after moving to a new device. This is a deliberate privacy/security tradeoff.
- `OpenFileActivity` is now internal to the app. Source and packaged-manifest checks guard this exposure boundary.

## Important limitations and audit status

This is an early 0.x release. The broad application audit is incomplete. Build, unit-test, lint, and selected packaged-manifest CI checks passed, but no emulator or physical-device interaction/provider matrix was completed for this update. Runtime network capture and the complete direct/transitive/native dependency-license and GPL corresponding-source review are also unfinished. Do not interpret the static checks as proof of no runtime network activity or a completed security/license certification.

Inherited remote-storage, LAN discovery, and file-server features remain. They may connect to configured or discovered hosts; some protocols may expose credentials or content if used without encryption. See `PRIVACY.md` and use trusted endpoints.

A general in-app audio/video player, richer bookmarks/search, drag-and-drop, and complete file-operation menu parity remain unfinished. Supported media codecs and complete parity with other file managers are not claimed. Test storage/provider behavior with your own important data backed up independently.

## Verification and installation

The Android build workflow assembles the debug APK, runs unit tests and lint, checks selected dependency and manifest patterns, validates backup and component-exposure policy in the packaged debug APK, and uploads a debug artifact. The stable release workflow also builds a signed release APK and checks its package/version, manifest policy, and signing certificate before publication. These CI checks do not replace device/provider testing. No signed release artifact is considered verified until the release-tag workflow completes successfully and the resulting APK is inspected and tested as an update.

The APK is distributed directly from GitHub; Google Play is not required. Corresponding source is tagged `v0.1.1` when the release is published. Preserve the GPL and all upstream copyright/license notices when redistributing or modifying the application.
