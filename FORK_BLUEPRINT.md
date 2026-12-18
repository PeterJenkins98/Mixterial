# Fork Blueprint: Material Files → navigation and media parity

**Status:** Stable `0.1.0` first public release is at https://github.com/PeterJenkins98/Mixterial/releases/tag/v0.1.0 (tag `v0.1.0`, versionCode 42); it predates the current navigation work. The current stable release, `0.1.1` / versionCode 43, is published at https://github.com/PeterJenkins98/Mixterial/releases/tag/v0.1.1. `BrowserWorkspace` provides bounded, independently restorable tabs, Back/Forward, pin/reorder/close-others, and per-tab location/search/selection/scroll snapshots. Adaptive two-pane browsing, secondary-pane tabs, and cross-pane copy/move controls are implemented; transfer completion now triggers a refresh after file jobs finish. The backup-hardening source is in `ce099595` and the packaged-policy CI check is in `4101e7bb` on `work/navigation-media-parity`. The `ce099595` Android build `50183640202` and Android CI `50183640289` passed. For `4101e7bb`, Android build `50184234410` and Android CI `50184234239` also passed, including the check against the packaged APK manifest. The preceding transfer-refresh commit `dd3812be` passed build/CI (`50173785380`, `50173785227`), as did separate secondary-pane tabs `779b53c7` (`50172620139`, `50172619888`). No emulator/physical-device interaction testing has occurred. This backup choice means settings and saved locations will not automatically migrate via Android backup. Published `v0.1.0` predates the backup fix and still has backup enabled; published `v0.1.1` disables backup and its release notes/`PRIVACY.md` disclose the migration tradeoff. Full file-operation menu parity, drag/drop, enhanced bookmarks/search, and in-app media playback remain incomplete. The broad app audit is in progress; runtime network and complete dependency/native license audits remain unfinished and must be disclosed. The user explicitly authorized and the project published `v0.1.1` despite those known gaps. This does not waive truthful disclosures or the need to complete the audit; do not claim device/provider certification.
**Working app name:** **Mixterial** (chosen); **application ID:** `io.github.peterjenkins98.mixterial` (confirmed by the user on 2026-12-16). The Gradle source namespace remains `me.zhanghai.android.files` for compatibility with inherited source packages.
**Upstream base:** Material Files `master` at `93c333960aa897836ba3f215a19d0cb0de494db` (source version 1.7.5; full Git history fetched).  
**Working branch:** `work/navigation-media-parity`  
**License goal:** keep the derivative project GPL-3.0-or-later, keep all inherited copyright/license notices, and ship no proprietary app code, closed-source plugin, or non-free bundled media codec.  
**Scope exclusion:** no new cloud-account integrations or file-server features. Existing inherited storage/server code is left intact for now; this plan does not expand or depend on it. Removal from future builds would be a separate product decision because it changes existing functionality.

## 1. Product intent

Build a GPL-licensed Material Files derivative that preserves its clean Material interface and Linux-aware file engine while bringing its **local file navigation** and **on-device media playback** much closer to MiXplorer’s power-user workflows. The app should remain useful without network access, cloud accounts, proprietary services, or a backend.

### Google-free requirement

Mixterial is intended to run without Google Play Services, Firebase, Google accounts, Google APIs, proprietary Google analytics, or a Google-hosted runtime service. Google Play must not be required for installation or use; F-Droid and direct source/release distribution are the intended open channels. “Google-free” here means independent of Google proprietary services, not that Android itself or every open-source library was created outside Google. The existing upstream build contains optional Firebase/Google Services integration; remove it from the public Mixterial build and audit all runtime dependencies before publicly claiming Google-free status.

### Primary success criteria

1. Users can work in multiple independent folder contexts without losing each context’s location, sort/view state, selection, search, or scroll position.
2. On larger screens/landscape, users can browse two local locations side-by-side and transfer selections between them.
3. Tapping a supported audio/video item plays it inside the app; audio can continue in the background with system media controls.
4. Media actions work through Material Files’ existing file abstraction (ordinary local files and granted SAF/document paths); playback never requires reading an entire large file into memory.
5. New implementation and distributable dependencies are auditable and compatible with the GPL distribution model; builds do not require Firebase, a proprietary service, or a secret API key.

### Non-goals for this roadmap

- New cloud providers, Google Drive/Dropbox/MEGA integrations, or OAuth/account work.
- New FTP/SFTP/SMB/WebDAV server implementations or file sharing servers.
- Reimplementing proprietary MiXplorer internals, UI assets, source code, branding, or unique expression. We implement user-visible workflows independently.
- DRM playback or a promise to decode every codec/container. Supported formats will be declared and tested by device/decoder matrix.
- Replacing Android DocumentsUI, root/Shizuku design, or the existing storage-provider architecture as a prerequisite for navigation/media work.

## 2. Repository baseline and architecture observations

This is a complete clone of the upstream repository, including Git history and tags—not merely a copied APK. The Mixterial repo is `https://github.com/PeterJenkins98/Mixterial`; the working branch is `work/navigation-media-parity`. `origin` points to the Mixterial repo and `upstream` to the original Material Files repo (fetch-only). The stable 0.1.0 release is tagged at `f275a07`; current navigation implementation and test gaps are summarized in `docs/NAVIGATION_STATE_AUDIT.md`. Adaptive panes and cross-pane workflows are present in source; device/provider validation and broad app audit remain open.

- **Language/UI:** Kotlin, Android Views, Fragments, ViewBinding, Material Components, ViewModels/LiveData and coroutines. The codebase is not Compose-first; follow its established UI patterns unless a later architecture decision justifies otherwise.
- **Build identity:** `app/build.gradle` keeps the source namespace `me.zhanghai.android.files` and uses the distinct application ID `io.github.peterjenkins98.mixterial`, min SDK 23, target SDK 36, first public Mixterial version `0.1.0` / code 42, and compile SDK 37. The upstream source baseline was version 1.7.5 / code 40. The app label and static shortcut targets are Mixterial-specific so it installs beside upstream rather than replacing it.
- **File engine:** `FileItem` and the Java NIO2 `Path` abstraction sit above local, document, root/Linux, archive, and remote providers. File jobs already handle foreground/background copy/move and file conflicts. Playback must use streams/descriptors supplied by this abstraction and must not assume every path can be converted to a raw `java.io.File`.
- **Navigation today:** `BrowserWorkspace` now models primary/secondary panes and independent bounded tab state; `FileListViewModel` owns the workspace and per-pane list ViewModels provide the displayed paths. `FileListFragment` hosts drawer/navigation and transfer routing. `NavigationFragment` is the side drawer; `BreadcrumbLayout` renders the primary trail. Model coverage exists, but lifecycle, accessibility, provider and device interaction tests remain outstanding. See `docs/NAVIGATION_STATE_AUDIT.md`.
- **Media today:** the code has image viewing, video frame/metadata extraction (`VideoFrameFetcher`, `MediaMetadataRetriever`), MIME classification, and file-open intent dispatch. These are previews/metadata and external handoff, **not an in-app general audio/video player**. Add a separate playback subsystem rather than overloading thumbnail fetchers or the file-list Fragment.
- **Open-source review:** upstream includes conditional `NONFREE` Firebase/Crashlytics hooks and a `google-services.json`. The fork’s community/open build must not require or silently include those services. Audit build variants and all direct/transitive/native dependency licenses before the first release. Keep license inventory and notices generated/updated as dependencies change.

## 3. Target functional blueprint

### A. Navigation and file workflow (highest priority)

#### A1. Navigation state model

Introduce an explicit saved `BrowserWorkspace` state, persisted through Android saved state initially and a small versioned local store only if needed for durable tabs:

- `BrowserTab`: stable ID, current `Path`/provider identity, back/forward trail, breadcrumb position, sort/view preferences, search query/filter, selected item IDs where still valid, scroll anchor/offset, and optional pinned status.
- `BrowserPane`: ordered tabs plus active tab ID.
- `BrowserWorkspace`: primary pane and optional secondary pane; active pane; last-used layout mode.
- Provider/path references must use the project’s existing serialization/parceling semantics. Do not persist raw credentials in navigation state. If path serialization cannot safely cover every provider, make restoration resilient: restore supported local/document paths and gracefully report stale/unavailable locations.
- A location opened from external `ACTION_VIEW`/shortcut intents should open or replace a tab according to user preference, not destroy unrelated browsing state.

Migrate incrementally: first extract existing one-location browsing state behind a `BrowserTab` interface; preserve current behavior as a single-tab mode; then add the tab strip and workspace restore.

#### A2. User-facing navigation feature set

- **Tabs:** create, close, switch, reorder, duplicate current location, close others, and restore last workspace after process death. Keep tab count practical and test memory behavior; do not hard-code “unlimited” if Android lifecycle/resource constraints make that misleading.
- **Independent per-tab history:** back/forward within the active tab, breadcrumb jump, root jump, and restore each tab’s filter/sort/view/scroll state.
- **Two-pane layout:** available in landscape and adaptive large-window layouts, with independent tab sets in each pane. A compact phone stays single-pane; provide an explicit pane switcher rather than forcing cramped columns.
- **Cross-pane transfers:** drag selected files/folders to the other pane, with explicit copy vs move choice, same-provider move optimization where safe, collision handling, cancel/retry, progress, and clear completion feedback. Also retain accessible action-menu and keyboard alternatives; drag cannot be the only route.
- **Selection and file actions:** predictable multi-select, select-all/invert, copy/cut/paste, create, rename, delete/trash policy, share/open/properties, and job progress. Existing file-job/conflict handling is reused.
- **Bookmarks/recent locations:** user-managed local-path bookmarks, recent locations, and quick access to common folders. Since the upstream drawer already models navigation items, extend its UI/state rather than replacing it wholesale.
- **Search:** current-folder and recursive search, filters by file kind/extension, and a result-opening flow that preserves the originating tab. Defer content indexing unless separately approved; it has privacy, battery, and performance costs.
- **Keyboard/accessibility:** keyboard shortcuts for tab switching, back/forward, new tab, pane focus, selection and file actions; content descriptions, focus order, large text, touch targets, TalkBack labels, and RTL behavior.

#### A3. Navigation acceptance tests

- Two tabs maintain distinct paths, history, sort/view, query, and scroll anchor through rotation, background/foreground, and process recreation.
- Back navigation consumes drawer/dialog/search/tab/pane states in a documented order and never unexpectedly exits a tab’s trail.
- In dual-pane mode, copy/move across local folders handles duplicate names, permissions, cancelled jobs, insufficient space, and provider errors without losing selection or corrupting the tab workspace.
- External file-open intents and launcher shortcuts continue working.
- Screen reader and keyboard can perform every essential navigation/transfer action without drag-and-drop.
- Small-screen layout remains readable and does not regress the existing Material Files browsing flow.

### B. In-app media playback (highest priority)

#### B1. Playback engine and GPL-compatible choices

- Evaluate AndroidX **Media3 ExoPlayer** as the primary playback engine: it is a well-used open-source Android media stack, and its Apache-2.0 license is compatible with a GPL-3.0-or-later distribution when notices/conditions are met. Confirm the exact version and all transitive licenses during implementation.
- Add a custom Media3 `DataSource` adapter for supported project `Path`/provider streams. Use seekable file descriptors/channels when available; gracefully disclose non-seekable sources. Never buffer a whole video into heap memory.
- Keep a narrow `PlaybackSource`/`MediaSourceFactory` boundary so provider-specific path logic stays out of UI. First release focuses on local files and user-granted document URIs. Do not introduce cloud/server support as a player requirement.
- Prefer platform decoders and Media3-supported formats. Do not bundle VLC codecs or FFmpeg GPL/LGPL binaries without explicit license, patent, binary/source, and relinking review. A future optional codec component must itself be open-source, source-available, reproducibly built, and cleanly separated.

#### B2. Minimum player experience

- Open audio/video inside the app from a file row, context menu, or “Open with” choice; keep normal Android external-app handoff available.
- Dedicated player screen with play/pause, seek/scrub, elapsed/remaining time, duration, next/previous, queue view, repeat modes, shuffle, playback speed, volume route/system controls, and clear error states.
- **Audio queue:** play selected files in deterministic current sort order; add to queue, play next, remove/reorder, clear; persist queue and last position with user-visible controls. Never silently autoplay an entire folder without an explainable setting.
- **Video:** orientation/full-screen behavior, fit/fill, seek gestures, playback controls, screen-on policy, and return-to-file-list state. Support embedded subtitles where Media3/platform formats allow and an external subtitle picker for declared formats (start with SRT/WebVTT if compatible); unsupported subtitle tracks fail visibly, not silently.
- **Background audio:** foreground media session/service, notification, lock-screen controls, headset/wired/Bluetooth buttons, audio focus/ducking, noisy-route pause, interruption handling, and service cleanup. Playback must continue through activity recreation and be stoppable from notification/system UI.
- **Metadata/artwork:** read tags safely and asynchronously; no network lookup or cloud artwork scraping in this scope. Artwork cache must be bounded and removable.
- **Accessibility:** labelled controls, keyboard/remote control support, audio description for controls (not auto-transcription), captions track selection, and scalable player UI.

#### B3. Player state and failure handling

Persist only intentional playback state: queue item references, queue order, current item, seek position, repeat/shuffle/speed. Validate paths/permissions at restore; discard unavailable entries with a clear notice. Handle deleted/renamed sources, document permission revocation, malformed media, decoder failure, background restrictions, audio focus loss, and Bluetooth route changes. Report recoverable errors with retry/open externally actions.

#### B4. Media acceptance tests

Test a small reproducible local corpus: MP3/AAC/FLAC/Opus audio, MP4/H.264/AAC and WebM/VP9 or VP8 clips, variable-bitrate seeking, large files, rotation metadata, embedded artwork, embedded/external subtitles, corrupt/truncated files, unsupported codecs, Unicode and unusual paths, SAF URIs, and storage permission revocation. Record actual outcomes per Android API level/emulator/device decoder; publish supported containers/codecs rather than promising “all formats.” Verify background play, notification controls, headset/Bluetooth, focus changes, interruption, process death, battery restrictions, and no memory growth proportional to media file size.

## 4. Secondary parity roadmap (after navigation + player are stable)

This list aims toward MiXplorer-like breadth without the excluded clouds/servers. It is intentionally staged so core architecture is not sacrificed to a checklist.

### Phase 0 — Fork hygiene and reproducible baseline

- Keep complete upstream attribution and GPL-3.0-or-later licensing; add fork-specific README/credits and a change log.
- Rename app display name and `applicationId` after product name is chosen; update authorities, deep links, shortcuts, manifest declarations, store metadata, and tests. Never sign as upstream or impersonate upstream.
- Verify clean debug build, unit tests, lint, and an F-Droid-style build. Identify the non-free Firebase/Crashlytics conditional code and ensure the open build excludes it; remove secrets/config requirements from open build.
- Generate direct/transitive/native dependency license inventory. Keep source/offline build instructions and notices; pin dependencies; document signing/release process. Confirm every bundled font/icon/image is distributable under compatible terms.

### Phase 1 — Navigation parity foundation

- Model extraction and restoration; multiple tabs; per-tab history.
- Adaptive two-pane browser; cross-pane copy/move/drag-and-drop plus keyboard/accessibility alternatives.
- Bookmarks/recent locations, richer search/filter, clear settings and onboarding.

**Exit gate:** navigation acceptance tests pass on phone, tablet/large window, landscape, Android TV/remote where relevant, and supported min/current API devices. Existing file operations remain intact.

### Phase 2 — Media player foundation

- Add Media3/player service/session with local file and SAF path adapter.
- Audio queue and background playback; player UI and video mode; subtitles/metadata basics.
- Publish tested support matrix, codec/format caveats, privacy/data behavior, and dependency notices.

**Exit gate:** player acceptance matrix passes; media operations do not stall browsing; no proprietary codec/service dependency; no regressions in file/provider access.

### Phase 3 — Archive workflow breadth

- Audit current archive provider and native libarchive integration first. Map create/read/extract/edit support by format, encryption, split archives, compression settings, progress/cancel, large-file behavior, and failure recovery.
- Prioritize common create/extract formats and safe browsing-inside-archive UX; expand format support only after compatibility and licensing tests.
- In-archive editing/modification is an explicit later milestone because it has rewrite/atomicity/data-loss risk. Use temp output + verify + atomic replacement where provider supports it.

### Phase 4 — Editors, viewers, metadata, power tools

- Expand text/code editing (encoding, large files, save-as/backup, external changes).
- Add document/image inspection and media metadata support where open-source dependencies allow.
- Consider checksum/duplicate detection, APK inspection/signing only with a security review and no proprietary signing service; do not add root app-management or dangerous cleanup by default.
- Add optional customizations (per-folder display rules, toolbar actions, themes) while preserving Material consistency.

### Phase 5 — Hardening and release

- Privacy/security threat model; no analytics by default. Any crash reporting must be optional, open-source, documented, and absent from F-Droid build if it needs proprietary SDKs.
- Static analysis, dependency scanning/SBOM, license checks, accessibility testing, localization, and signed reproducible release process.
- Document how community contributions are licensed; maintain upstream notices and distinguish upstream code from fork changes.

## 5. Feature parity matrix for this project

| Area | Baseline in Material Files 1.7.5 | Target | Priority |
|---|---|---|---|
| Single-pane local browsing + breadcrumbs | Present | Preserve and polish | P0 |
| Multiple tabs + isolated tab state | Not currently the core browsing model | Add; persistent/restorable | P1 |
| Two-pane landscape/large screen | Not advertised/current baseline | Add adaptive two-pane | P1 |
| Drag/drop between panes | Not present in current browser flow | Add, with accessible action equivalents | P1 |
| Advanced navigation history/bookmarks | Some quick navigation, not MiX-scale | Add history, bookmarks, per-tab back/forward | P1 |
| Search/filter | Existing search basics | Recursive/local filters and scoped results | P1 |
| In-app audio player | Not present (external handoff) | Queue, controls, background media session | P1 |
| In-app video player | Not present as a full player (thumbnail extraction exists) | Seek/fullscreen/subtitles/playback controls | P1 |
| Image viewer | Present | Preserve; integrate navigation/metadata carefully | P0 |
| Archive tools | Present for common formats | Explicit format/operation matrix; strengthen workflows | P2 |
| Text editor | Present | Preserve; improve only after core | P2 |
| Cloud accounts | Some indirect WebDAV possibility; no vendor list | No development planned | Out of scope |
| Network clients/servers | FTP/SFTP/SMB/WebDAV + FTP server exist upstream | No expansion planned; inherited code untouched initially | Out of scope |
| GPL/open source | GPL-3.0-or-later project | Preserve and audit all shipped dependencies/build variants | P0 |

## 6. Licensing and project stewardship rules

1. Keep the upstream `LICENSE`, copyright notices, and attribution. Add copyright headers for new work and clearly mark modifications where practical. Do not delete upstream attribution.
2. Keep this fork under **GPL-3.0-or-later** unless a qualified legal review advises otherwise. A derivative cannot erase upstream authors’ copyright; the fork can license its contributions under the same terms and must provide corresponding source when distributing binaries.
3. “Completely open source” requires more than a GPL header: inspect every dependency, native library, codec, font, image, and build-time/downloaded binary. Preserve each component’s notices and source offer/links. Avoid proprietary SDKs and closed-source codec plugins in the distributable build.
4. The upstream build contains `NONFREE`-guarded Firebase/Crashlytics integration and a Google services config file. The fork’s default/community build should be independent of these, contain no secrets, and have a documented, reproducible build path. Do not make privacy claims until runtime network traffic has been tested.
5. Make the new app identity distinct before installing alongside upstream. Do not upload or publish under the original app ID, signing key, icon/brand identity, or misleading store metadata.
6. Before using “fully open source” in public, complete a dependency/license audit and build a release from the public source tree without accessing secret credentials or proprietary services.

## 7. Immediate implementation sequence

1. **Baseline CI/build:** run the existing debug build, unit tests, and lint; record toolchain/SDK gaps before modifying functionality.
2. **Map current navigation seams:** document `FileListViewModel`, `TrailLiveData`, `FileListFragment`, `NavigationFragment`, `BreadcrumbLayout`, file-job queue, and path serialization. Add navigation state tests before refactor.
3. **Define `BrowserTab` and workspace state:** refactor single-tab without visible behavior change; then add new/switch/close tabs and restoration.
4. **Adaptive two-pane:** implement only after tab state is stable; reuse existing `FileItem`, provider and file-job abstractions for transfers.
5. **Media spike:** verify Media3 can read a `FileItem`/Path efficiently, especially seekable SAF documents; decide a min SDK-compatible version and dependency license set; prototype local audio/video before designing final player UI.
6. **Player service/UI:** session, notification, audio focus, queue, then video/subtitles; add test fixtures and device matrix.
7. **License/release audit:** open-source-only flavor, app ID/branding, dependency notices, automated checks and F-Droid-compatible packaging.

No implementation milestone is considered done by a screenshot alone: acceptance tests, error handling, accessibility, license review, and regression tests are required.

## 8. Decisions to confirm before implementation

These do not block the fork or blueprint, but affect branding and player behavior:

- Icon/visual identity (the app name **Mixterial** and application ID `io.github.peterjenkins98.mixterial` are chosen; icon/brand work remains open).
- Whether cloud/server code inherited from upstream should remain in the eventual app or be removed from product builds later. This blueprint leaves it untouched and does not expand it.
- Whether “media player” should include only audio/video, or also playlists, podcasts/radio streams, image slideshow, and media-library scanning. Default plan: local audio/video plus queue/subtitles, no network streams or library indexing initially.
- Whether to keep Material Files’ current minimum Android API 23 or raise it if a required open-source playback feature forces that decision. Prefer preserving API 23 until proven incompatible.
