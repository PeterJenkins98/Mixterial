# Mixterial 0.1.1 release status

**State: v0.1.1 published with known audit gaps.** The user authorized the stable release after being told device/provider, runtime-network, and complete license audits remain unfinished. These limitations are disclosed; this is not a full audit or certification. The `v0.1.1` source tag and signed APK are published. The release workflow completed successfully in run [50211940111](https://github.com/PeterJenkins98/Mixterial/actions/runs/50211940111).

## Release and verification completed

- The current source and published APK use application ID `io.github.peterjenkins98.mixterial`, `v0.1.1`, and version code 43; the earlier `v0.1.0` uses code 42. This increment allows an in-place Android update if it is signed by the established release key.
- Release workflow now accepts versioned `vMAJOR.MINOR.PATCH` tags, validates the tag against `app/build.gradle`, requires matching `docs/RELEASE_NOTES_<version>.md`, and derives the APK version checks and release notes from that metadata.
- Release CI checks source and packaged backup/security policy, unit tests, lint, signed release APK identity and certificate fingerprint, and release runtime dependencies before publication.
- Release metadata checker tests cover matching version/tag/notes, malformed or mismatched tags, the historical v0.1.0 baseline, and require later stable versionCodes to exceed the published code 42. Current candidate metadata matches `v0.1.1` / code 43.
- GitHub workflow actions were moved to current Node 24 majors (`checkout@v7`, `setup-java@v6`, `upload-artifact@v7`) after prior CI runs surfaced deprecation warnings. These workflow changes passed the fresh Android CI/build runs for commit `8fee03cf` listed below.
- Release candidate commit `4e78898d` passed Android CI run [50211027405](https://github.com/PeterJenkins98/Mixterial/actions/runs/50211027405) and Android build run [50211027319](https://github.com/PeterJenkins98/Mixterial/actions/runs/50211027319); the latter produced a debug APK and unit-test reports. The signed stable release workflow [50211940111](https://github.com/PeterJenkins98/Mixterial/actions/runs/50211940111) passed its release build, signature, package/version, backup, and component-exposure checks and published [app-release.apk](https://github.com/PeterJenkins98/Mixterial/releases/download/v0.1.1/app-release.apk). SHA-256: `c6aa568ee7b9fc34ffac2f4e025f95ac467b247a64c670dd4f4e3e2cae356f98`. I downloaded the published APK and independently confirmed its SHA-256 matches the release asset. It has not been installed or exercised on a device.

## Outstanding checks and accepted limitations

1. Complete the device/provider matrix: API 23 and current Android, local storage and SAF, compact/large-screen resizing, process restoration, accessibility, cross-provider copy/move, cancellation, collisions, errors and permission revocation. This workspace has no Android SDK, emulator, or `adb`; local Gradle build/test/lint could not start, and no device interaction has been done.
2. Capture runtime network traffic from fresh install through idle/startup and each remote-storage feature. No capture has been done; do not claim no background traffic or Google-free operation based solely on static checks.
3. Generate an SBOM and complete direct/transitive/native license and GPL corresponding-source review for the exact release variant. This is incomplete.
4. Re-review inherited destructive file-job and archive behavior (retry/skip/abort gaps, collision/partial failure, archive symlinks and resource exhaustion); add fixtures/integration tests for any release-critical paths found.
5. The user selected `v0.1.1` / `versionCode 43`. The matching release notes and Fastlane changelogs are published and disclose adaptive panes, tabs/pins, cross-pane transfers, disabled backup, and the remaining verification gaps.
6. Confirm the release signing secrets remain configured and the established SHA-256 certificate fingerprint still matches the intended upgrade key. Do not expose the keystore or credentials in logs/artifacts.
7. Completed for `v0.1.1`: the user authorized publishing with the known gaps disclosed; branch CI passed; tag `v0.1.1` and the signed APK were published by the release workflow. Still outstanding: install/update testing on a device, provider matrix, runtime capture, full SBOM/license review, and subsequent fixes based on those results. Do not imply the accepted gaps were completed.

## Local results for this preparation

- Passed locally: release-metadata tests, `check_release_metadata.py --project-version`, `check_backup_policy.py`, `check_manifest_security.py`, Python byte-compilation, XML parsing, workflow YAML and embedded shell syntax parsing, APK download/hash verification, and `git diff --check`.
- Android branch CI and signed-release CI both passed. The release workflow ran `testDebugUnitTest`, `lintDebug`, `assembleRelease`, packaged backup/component checks, dependency guard, APK identity/version checks, and `apksigner` certificate verification.
- Blocked locally: Gradle `testDebugUnitTest lintDebug assembleDebug` could not configure because no Android SDK or `ANDROID_HOME`/`sdk.dir` is installed. This is an environment limitation, not a demonstrated app-code test failure.
- Not run: installing/updating the APK on a physical device or emulator, provider interaction matrix, runtime network capture, or full SBOM/license review.
