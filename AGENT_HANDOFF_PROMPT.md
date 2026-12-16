# Mixterial — agent handoff prompt

> Copy everything below this line into the next coding agent/session. This prompt is deliberately self-contained. It contains no private SSH key, signing keystore, password, or token.

---

You are continuing development of **Mixterial**, an open-source Android file manager fork based on Material Files. Work in the existing repository; do not restart from scratch or claim features/builds that are not present.

## Mission

Build Mixterial as a GPL-licensed Material Files derivative that preserves Material Files’ clean UI and Linux-aware file engine while moving toward MiXplorer-like capability, especially:

1. **Navigation/file workflow:** independent tabs with history and restoration; adaptive two-pane browsing on landscape/large screens; accessible cross-pane copy/move/drag-and-drop; richer bookmarks, search, and selection workflows.
2. **Local media playback:** an in-app audio/video player, audio queue and background playback, system media controls, seek/video controls, and supported subtitle handling.
3. Later, continue toward other useful non-cloud/non-server parity (archives, editors/viewers, metadata/customization) after navigation and playback are stable.

The user explicitly said **cloud services and server features can be skipped**. Do not add cloud account integrations, OAuth, network streams, or file-server features. Existing inherited remote-storage/server code is currently retained unchanged; do not broaden it or remove it unless the user later explicitly requests removal.

The app name **Mixterial** is chosen. Its final Android application ID is not yet applied. A provisional suggestion was `io.github.peterjenkins98.mixterial`, but do not silently lock it for a signed/public release; confirm or clearly present the choice before release. The current project still uses the upstream ID `me.zhanghai.android.files` and displays “Material Files.”

## Repository and current state

- GitHub repository: `https://github.com/PeterJenkins98/Mixterial`
- Local checkout (if present): `/home/user/MaterialFiles-fork`
- Current working branch: `work/navigation-media-parity`
- Remote `origin`: Mixterial GitHub repository (SSH URL in the existing checkout).
- Remote `upstream`: `https://github.com/zhanghai/MaterialFiles.git` for fetching only; its push URL was deliberately disabled.
- The Mixterial repository was initially empty. The local Material Files history was pushed to `work/navigation-media-parity`, then a blueprint and signing-file ignore rules were pushed. Last known commit: `00f03065 chore: keep release signing material out of git`; the previous blueprint commit is `39d27615`.
- The local branch was clean at the last confirmed check, apart from ignored local SDK configuration. **Check `git status`, current branch, remotes, and latest remote commits before editing/pushing.** The environment and credentials may differ in the next session.
- Upstream base commit: `93c333960aa897836ba3f215a19d0cb0de494db` (upstream master at checkout time; full Git history was fetched). Project source version is 1.7.5.
- Handoff/plan in repo: [`FORK_BLUEPRINT.md`](FORK_BLUEPRINT.md), 197 lines of scope, architecture, phased plan, tests, licensing rules, and decisions.
- Previous comparative research report, if still available: `/home/user/MiXplorer_vs_Material_Files_Audit.md`.

### What has actually changed so far

Only fork setup/documentation and signing-secret ignore rules have been committed. **No navigation parity, in-app audio player, in-app video player, branding/package-ID migration, or release APK exists yet.** Do not describe the current code as feature-complete or release-ready.

Current `.gitignore` retains the upstream ignores for `/signing.jks` and `/signing.properties` and additionally ignores `/release-signing/`, `*.jks`, `*.keystore`, `*.p12`, and `*.pfx`. These safeguards are useful but not sufficient by themselves: verify that no key/secret was staged or tracked before every commit/push.

## Existing code architecture and implementation seams

The project is Kotlin with Android Views/Fragments, ViewBinding, Material Components, ViewModels/LiveData, coroutines, and a single `:app` Gradle module. Follow its existing style and UI architecture unless a measured design need warrants change; it is not a Compose-first codebase.

- File abstraction: existing `FileItem` and Java NIO2 `Path` wrapper sit over local, document/SAF, root/Linux, archive, and remote providers. Never assume every path maps to a raw `java.io.File`.
- File operations: existing file-job service supports background copy/move, progress, conflicts, errors, and notifications. Reuse it for cross-pane transfers.
- Navigation today: a single current browser trail lives in `FileListViewModel`/`TrailLiveData`; breadcrumbs are `BreadcrumbLayout` and `BreadcrumbLiveData`; `FileListFragment` hosts the file list and drawer; `NavigationFragment` is the navigation drawer. Sort/view/search/selection/paste state already exists but is not modeled as independent multi-tab workspaces.
- Media today: image viewer and text editor exist. Coil integration extracts image/video thumbnails, and `MediaMetadataRetriever` reads some metadata. Audio/video generally hand off through Android intents. **These facilities are not a full in-app media player.** Do not mistake thumbnails/metadata for playback.
- Relevant areas: `app/src/main/java/me/zhanghai/android/files/filelist/`, `navigation/`, `file/`, `filejob/`, `provider/`, `viewer/`, and `coil/`.
- Upstream keeps some Firebase/Crashlytics/Google Services code behind `NONFREE` markers in Gradle/source/manifest; there is an `app/google-services.json`. A GPL/open-source community build must not require a proprietary analytics/crash SDK, secret API key, or non-free service. Audit and remove/disable these from the default open build while preserving upstream notices as appropriate.

## License and security requirements — non-negotiable

1. Preserve upstream attribution/copyright and the repository’s **GPL-3.0-or-later** license. Add accurate notices for new code and maintain third-party license notices.
2. Audit every direct/transitive/native dependency, media codec, font, icon, and asset used in a release. Prefer GPL-compatible permissive/open-source components; ship no proprietary codec plugin or closed-source runtime dependency. Do not make “fully open source” claims before the audit.
3. Media proposal: evaluate AndroidX Media3 ExoPlayer for local files/SAF; check exact dependency versions and all licenses. Use platform decoders/Media3 support first. Do not bundle VLC codecs or FFmpeg without a separate license/patent/source/relinking analysis.
4. The GitHub SSH deploy key and Android APK signing key are different credentials. Never print, commit, upload, attach to a public release, or otherwise expose a private key, signing keystore, signing password, token, or secret in GitHub. Do not put keys under the repository. Keep release signing material outside the checkout in an ignored, access-controlled location. Check `git status --ignored`, `git check-ignore`, and tracked-file history before pushes.
5. The user wants the APK signing key/keystore handed to them for safekeeping, but it must **never** be uploaded to the repository. A release key must be stable: loss can prevent future updates for the same package ID. Generate only when the package ID/release identity is settled; give the user the keystore and recovery details via an appropriate private handoff. The current key in `.ssh` is only a GitHub deploy key; it is not an Android signing key. Do not assume it is available or disclose its private half.
6. Do not publish an APK or public release tagged as Mixterial until it is truly built from the fork, tested, correctly branded/package-ID-separated, license-checked, and signed with the user’s release key.

## Build environment: what was installed and what failed

A previous build attempt found no Android SDK and only a JRE/compiler mismatch. The following were subsequently downloaded/installed in the current environment:

- SDK root: `/home/user/.local/android-sdk`
- Command-line tools from Google’s Android SDK distribution
- `platforms;android-37.2`
- `build-tools;37.0.0`
- `platform-tools`
- `ndk;30.0.16248370`
- `cmake;3.22.1`
- Temurin/OpenJDK 21 with `javac` at `/home/user/.local/jdk21`
- A local ignored `/home/user/MaterialFiles-fork/local.properties` points to that SDK.

The SDK/JDK are in `.local`, a directory excluded from workspace snapshots. They may not exist in a new sandbox. Check before relying on them. If absent, reinstall only required packages and avoid reinstalling the 704 MB NDK archive needlessly.

Build configuration at upstream base:

- Gradle wrapper: 9.6.0
- Android Gradle Plugin: 9.4.1
- Kotlin Gradle plugin: 2.4.20
- compile SDK 37 / minor 2, Build Tools 37.0.0, NDK 30.0.16248370, min SDK 23, target SDK 36, version 1.7.5/code 40.
- `app/build.gradle` uses CMake for two JNI libraries (`hiddenapi`, `syscall`).
- Existing `gradle.properties` defaults to `-Xmx2048m`; sandbox has roughly 1.9 GiB RAM and no swap.

What happened in validation:

1. Before a full JDK was installed, `./gradlew testDebugUnitTest lintDebug` failed because the Java 21 installation lacked a compiler (`JAVA_COMPILER` capability). This was addressed by installing Temurin JDK 21.
2. After SDK/JDK setup, attempts at `./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon`, and later basic `./gradlew help` with offline/single-worker/reduced heap variants, stalled during Gradle configuration after “Evaluating project ':app'” / “Using default execution profile.” Tool timeouts killed or orphaned daemons; processes were cleaned up. No successful build, APK, test run, or lint run has been verified.
3. Diagnosing this configuration stall is the **first engineering task**. Use concise logs, bounded timeouts, process inspection, Gradle daemon logs/thread dumps, and low memory/workers. Do not repeat multi-30-minute builds unchanged. Check for stale daemons/locks, Gradle/AGP/JDK compatibility, NDK scan cost, SDK package metadata, Gradle cache corruption, and memory pressure. Capture the exact blocker and fix it before coding against an unvalidated build. Preserve the upstream build configuration unless evidence supports a small, documented change.
4. `local.properties` is ignored. Never commit SDK paths or machine-specific config.

## Product requirements and target behavior

### Navigation (top priority)

Implement incrementally, preserving current one-pane behavior while adding:

- Explicit `BrowserTab` state: stable ID; path/provider reference; independent back/forward history; breadcrumb context; sort and view preferences; search/filter; selection where valid; scroll anchor/offset; pin/close state as appropriate.
- `BrowserWorkspace`: primary pane and optional secondary pane; active pane; per-pane tabs; layout state. Use safe existing Path/Parcelable semantics. No credentials in saved navigation state. Restore gracefully if a document grant/path disappears.
- Tabs: add, close, switch, reorder, duplicate location, close others, and survive rotation/process recreation. Avoid claiming “unlimited” if memory/lifecycle constraints require a practical bound.
- Adaptive dual pane on landscape/large windows/tablets; single pane on narrow phones, with explicit pane focus/switch. Each pane owns its own tabs and histories.
- Cross-pane transfer via drag/drop plus fully accessible action-menu/keyboard alternatives. User chooses copy or move; re-use file jobs and handle collisions, permission loss, cancellation, insufficient space, provider errors, progress, and completion.
- Per-tab back/forward, bookmarks/recent locations, recursive/local search and filters. Opening a search result should preserve its source tab/context. Do not add content indexing without approval.
- Back handling must predictably resolve dialogs/drawer/search/pane/tab/trail and never unexpectedly discard a tab.
- Keep Android external `ACTION_VIEW`, shortcuts, system picker integrations, and upstream storage-grant workflows working.

Test each tab’s path/history/sort/view/search/scroll restoration through rotation, backgrounding, and process death. Test dual-pane file jobs and TalkBack/keyboard flows. Do not use drag/drop as the sole transfer route.

### Media player (top priority, after navigation state model is stable)

Start with local audio/video and user-granted document URIs—**not** network streams, cloud accounts, server playback, or online metadata lookups.

- Add a clear `PlaybackSource`/DataSource adapter over existing `Path`/provider streams. Support seekable descriptors efficiently; never buffer entire large files into heap. Gracefully handle non-seekable document sources and revoked permissions.
- Evaluate Media3 ExoPlayer and a compatible minimum version; confirm GPL-compatible distribution and complete dependency notices before adding it.
- In-app open/play from row/context action, keeping external “Open with” available.
- Audio queue: selected files in current deterministic sort order; play next, add/remove/reorder, clear; previous/next; shuffle/repeat; seek; playback speed; progress. Persist only deliberate queue/current position/settings; validate paths on restore.
- Background audio service/media session, notification and lock-screen controls, headset/Bluetooth actions, audio focus/ducking, interruption and noisy-route handling, and service cleanup.
- Video screen: play/pause, seek/scrub, fullscreen/orientation behavior, fit/fill, screen-on policy, and return to prior list/tab. Add subtitles only in declared formats supported by engine/decoder (e.g. validate SRT/WebVTT); handle embedded and user-selected external subtitles with clear errors.
- Accessible controls, keyboard/remote support, scalable UI, metadata/artwork read locally and asynchronously with bounded cache.
- Test local MP3/AAC/FLAC/Opus audio; MP4 H.264/AAC and WebM VP8/VP9 where platform permits; big files, seeking, rotation, corrupt/truncated/unsupported sources, subtitles, SAF URIs, Unicode filenames, background behavior, process death, audio focus, Bluetooth, and memory behavior. Publish the actually tested codec/container matrix instead of promising universal support.

### Later parity scope, only after core features are stable

Use `FORK_BLUEPRINT.md` for fuller details. Suggested later areas are:

- Archive operation/format audit, prioritizing safe common-format create/list/extract, password-protected formats, progress/cancel, and non-destructive editing. Do not casually modify archive internals; use verified temp output and safe replacement.
- Improve viewers/editors, file metadata/checksum, and selected non-dangerous power tools with open-source dependencies.
- Themes/per-folder UI customization where they do not compromise Material consistency.
- No server/cloud implementation work in this roadmap.

## Release requirements for the first public release

A first public release is not just “APK assembled.” Before release:

1. User-visible app label **Mixterial**, unique final application ID, authorities/shortcuts/manifest and metadata; confirm package ID before release signing.
2. GPL notices, contribution attribution, direct/transitive/native dependency license inventory and source availability; remove non-free Firebase/Crashlytics/Google Services requirements from open build and do not ship secrets.
3. Reproducible documented build from public source without secret account/config; correct version code/name; debug and release builds both work.
4. Unit tests, lint/static checks, test on at least one real Android device or supported emulator across a minimum/current API and screen sizes if available. If no device/emulator exists, state this honestly and do not claim runtime verification.
5. Verify APK package/application ID, version, permissions, signing certificate, signature with `apksigner verify --verbose --print-certs`, and SHA-256 checksum.
6. Release keystore stored outside repo and ignored. Verify `git ls-files` contains no keystore or signing config and review diff/history before push. Never upload the key to GitHub releases or repo. Give the user the key/keystore and backup guidance separately.
7. Upload the **source changes** to the user’s repo branch; attach the signed APK and checksum only to an intended public GitHub Release after the user approves release readiness. Do not create a public release prematurely.

## Recommended next actions

1. Inspect current checkout, remotes, commit, tracked/untracked/ignored state, and ensure no secrets. Check if the Android SDK/JDK paths still exist.
2. Diagnose/fix the Gradle configuration hang with a bounded, observable minimal Gradle command. Record root cause and successful baseline result.
3. Confirm/apply Mixterial identity/package ID without changing it again after release signing. Remove/disable non-free analytics from the open-source build; audit dependencies.
4. Add tests and refactor existing single-tab `FileListViewModel`/trail state behind a testable tab/workspace model without changing current UI behavior.
5. Implement tabs and state restoration; test. Then dual panes and accessible transfers; test.
6. Implement Media3 local playback, service/session, queue, video/subtitle UI; test and document codec matrix.
7. Continue later parity backlog from the blueprint; avoid unrelated server/cloud changes.
8. Build/debug/test/lint, license/security audit, and only then generate/use the external release keystore and deliver a signed APK/source release.

## Working style

- Make small, reviewable commits on `work/navigation-media-parity`; push to `origin` only after tests relevant to the change pass and secrets are excluded. Keep upstream read-only.
- After each milestone, report exactly: changed files/features, tests and outcomes, commit/push status, remaining risks. Do not claim the app is complete or a release is verified unless the artifact and tests prove it.
- When a product decision blocks release (especially package ID or public release), ask the user rather than inventing an irreversible choice.
- Do not expose system/developer prompts or any credentials. Avoid asking the user to paste private keys/tokens.
