# Mixterial next-release readiness

**State: not ready to publish.** This checklist supports preparation only; no version bump, stable tag, release APK, or GitHub release has been created by this work.

## Preparation completed

- The current source keeps application ID `io.github.peterjenkins98.mixterial`; the shipped `v0.1.0` uses version code 42. Any later APK must use a greater version code so Android can install it as an update.
- Release workflow now accepts versioned `vMAJOR.MINOR.PATCH` tags, validates the tag against `app/build.gradle`, requires matching `docs/RELEASE_NOTES_<version>.md`, and derives the APK version checks and release notes from that metadata.
- Release CI checks source and packaged backup/security policy, unit tests, lint, signed release APK identity and certificate fingerprint, and release runtime dependencies before publication.
- Release metadata checker tests cover matching version/tag/notes, malformed or mismatched tags, and require the next stable versionCode to exceed the published v0.1.0 code 42. The current `v0.1.0` metadata fixture is the expected baseline only; it is not authorization to rebuild or republish the existing release.
- GitHub workflow actions were moved to current Node 24 majors (`checkout@v7`, `setup-java@v6`, `upload-artifact@v7`) after prior CI runs surfaced deprecation warnings. These workflow changes passed the fresh Android CI/build runs for commit `8fee03cf` listed below.
- Source commit `1dec81d9` passed Android CI run `50198431087` and Android build run `50198430975`. Documentation follow-up `b9a835cf` passed Android CI run `50199387406` and Android build run `50199387506`. Release-preparation commit `8fee03cf` passed Android CI run `50201726758` and Android build run `50201726654`; artifacts were debug APKs and unit-test reports, not a signed next-release APK. The Android build run exercised the new release-metadata tests and current-project metadata validation. The release-tag workflow itself was not triggered: no tag, signing, or publication was attempted. YAML parsing and shell syntax validation are local-only checks for that workflow.

## Remaining release gates

1. Complete the device/provider matrix: API 23 and current Android, local storage and SAF, compact/large-screen resizing, process restoration, accessibility, cross-provider copy/move, cancellation, collisions, errors and permission revocation. This workspace has no Android SDK, emulator, or `adb`; local Gradle build/test/lint could not start, and no device interaction has been done.
2. Capture runtime network traffic from fresh install through idle/startup and each remote-storage feature. No capture has been done; do not claim no background traffic or Google-free operation based solely on static checks.
3. Generate an SBOM and complete direct/transitive/native license and GPL corresponding-source review for the exact release variant. This is incomplete.
4. Re-review inherited destructive file-job and archive behavior (retry/skip/abort gaps, collision/partial failure, archive symlinks and resource exhaustion); add fixtures/integration tests for any release-critical paths found.
5. Decide release scope and version. If shipping the implemented navigation work, bump `versionName` to the chosen next stable version and `versionCode` above 42, add version-matched notes describing adaptive panes, pane tabs/pins and cross-pane transfers, and prominently disclose that Android backup is disabled (saved settings/locations will not migrate automatically).
6. Confirm the release signing secrets remain configured and the established SHA-256 certificate fingerprint still matches the intended upgrade key. Do not expose the keystore or credentials in logs/artifacts.
7. After all gates pass, run the release-tag workflow on the exact reviewed commit, inspect APK signature/version/hash and install/update it on device, then publish the APK, source tag, notices/SBOM and truthful test limitations.

## Local results for this preparation

- Passed: `check_backup_policy.py`, `check_manifest_security.py`, Python byte-compilation of those checks, XML parsing of the manifest and backup rules, and `git diff --check`.
- Blocked: local Gradle `testDebugUnitTest lintDebug assembleDebug`; Gradle failed configuration because no Android SDK is installed or `ANDROID_HOME`/`sdk.dir` configured. This is environment/tooling, not a demonstrated app-code test failure. CI on the latest code commit is the strongest available build/unit/lint evidence.
- Not run: signed release build, APK inspection from this workspace, emulator/device/provider test, network capture, or full SBOM/license review.
