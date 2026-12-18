# Mixterial next-release readiness

**State: v0.1.1 release authorized by the user, with known audit gaps.** The user selected a stable `v0.1.1` release after being told device/provider, runtime-network, and complete license audits remain unfinished. Those gaps must be clearly disclosed; this is not a full audit or certification. The candidate version is prepared in source, but no tag, signed release APK, or GitHub release exists yet. Tag/publish only after branch CI succeeds and the release workflow's checks pass.

## Preparation completed

- The current candidate source keeps application ID `io.github.peterjenkins98.mixterial` and is set to `v0.1.1` / version code 43; the shipped `v0.1.0` uses code 42. This increment allows an in-place Android update if it is signed by the established release key.
- Release workflow now accepts versioned `vMAJOR.MINOR.PATCH` tags, validates the tag against `app/build.gradle`, requires matching `docs/RELEASE_NOTES_<version>.md`, and derives the APK version checks and release notes from that metadata.
- Release CI checks source and packaged backup/security policy, unit tests, lint, signed release APK identity and certificate fingerprint, and release runtime dependencies before publication.
- Release metadata checker tests cover matching version/tag/notes, malformed or mismatched tags, the historical v0.1.0 baseline, and require later stable versionCodes to exceed the published code 42. Current candidate metadata matches `v0.1.1` / code 43.
- GitHub workflow actions were moved to current Node 24 majors (`checkout@v7`, `setup-java@v6`, `upload-artifact@v7`) after prior CI runs surfaced deprecation warnings. These workflow changes passed the fresh Android CI/build runs for commit `8fee03cf` listed below.
- Source commit `1dec81d9` passed Android CI run `50198431087` and Android build run `50198430975`. Documentation follow-up `b9a835cf` passed Android CI run `50199387406` and Android build run `50199387506`. Release-preparation commit `8fee03cf` passed Android CI run `50201726758` and Android build run `50201726654`; artifacts were debug APKs and unit-test reports, not a signed next-release APK. The Android build run exercised the new release-metadata tests and current-project metadata validation. The release-tag workflow itself was not triggered: no tag, signing, or publication was attempted. YAML parsing and shell syntax validation are local-only checks for that workflow.

## Outstanding checks and accepted limitations

1. Complete the device/provider matrix: API 23 and current Android, local storage and SAF, compact/large-screen resizing, process restoration, accessibility, cross-provider copy/move, cancellation, collisions, errors and permission revocation. This workspace has no Android SDK, emulator, or `adb`; local Gradle build/test/lint could not start, and no device interaction has been done.
2. Capture runtime network traffic from fresh install through idle/startup and each remote-storage feature. No capture has been done; do not claim no background traffic or Google-free operation based solely on static checks.
3. Generate an SBOM and complete direct/transitive/native license and GPL corresponding-source review for the exact release variant. This is incomplete.
4. Re-review inherited destructive file-job and archive behavior (retry/skip/abort gaps, collision/partial failure, archive symlinks and resource exhaustion); add fixtures/integration tests for any release-critical paths found.
5. The user selected `v0.1.1` / `versionCode 43`. The matching release notes and Fastlane changelogs are prepared and disclose adaptive panes, tabs/pins, cross-pane transfers, disabled backup, and the remaining verification gaps.
6. Confirm the release signing secrets remain configured and the established SHA-256 certificate fingerprint still matches the intended upgrade key. Do not expose the keystore or credentials in logs/artifacts.
7. Before tagging, review the outstanding gaps with the user, confirm release secrets and tag protections, and ensure branch CI is green. If proceeding under the user's explicit authorization, push `v0.1.1` only on the exact reviewed commit; the release workflow must pass signature/version/manifest checks before publishing. Then inspect the APK hash and test it as an update when a device is available. Do not imply the accepted gaps were completed.

## Local results for this preparation

- Passed: `check_backup_policy.py`, `check_manifest_security.py`, Python byte-compilation of those checks, XML parsing of the manifest and backup rules, and `git diff --check`.
- Blocked: local Gradle `testDebugUnitTest lintDebug assembleDebug`; Gradle failed configuration because no Android SDK is installed or `ANDROID_HOME`/`sdk.dir` configured. This is environment/tooling, not a demonstrated app-code test failure. CI on the latest code commit is the strongest available build/unit/lint evidence.
- Not run: signed release build, APK inspection from this workspace, emulator/device/provider test, network capture, or full SBOM/license review.
