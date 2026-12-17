# Mixterial application audit — in progress

**Scope:** broad source/build audit of the Mixterial app, including adaptive navigation, cross-pane file jobs, inherited file/provider workflows, permissions, viewers, privacy and packaging. This document distinguishes checks actually run from behavior still needing real-device/provider testing. It is not a certification that every feature is correct.

**Audited source:** branch `work/navigation-media-parity`, latest source commit `dd3812be` (`fix: refresh panes after transfer jobs complete`). The latest Android build and Android CI both passed; broad behavioral/device audit remains open.

## Checks completed

- The adaptive pane compile correction passed [Android build 50171267490](https://github.com/PeterJenkins98/Mixterial/actions/runs/50171267490) and [Android CI 50171267426](https://github.com/PeterJenkins98/Mixterial/actions/runs/50171267426). The secondary-pane tabs commit passed [build 50172620139](https://github.com/PeterJenkins98/Mixterial/actions/runs/50172620139) and [CI 50172619888](https://github.com/PeterJenkins98/Mixterial/actions/runs/50172619888). Latest transfer-completion refresh commit `dd3812be` passed [build 50173785380](https://github.com/PeterJenkins98/Mixterial/actions/runs/50173785380) and [CI 50173785227](https://github.com/PeterJenkins98/Mixterial/actions/runs/50173785227).
- CI runs `assembleDebug`, `testDebugUnitTest`, and `lintDebug`; it also inspects the debug runtime dependency graph and merged manifest for Firebase / Google Play Services entries, verifies expected provider authorities, and checks app identity.
- Pure model tests cover breadcrumb history, per-tab navigation/snapshots, open/switch/close/reorder/close-others, tab limits, pin/unpin ordering and movement boundaries, pane independence and swapping, and cross-pane self/descendant target protection.
- `git diff --check` and XML parsing/reference checks were run for the adaptive-pane edits. No emulator or physical-device test was performed.
- Public privacy documentation was corrected to describe the published stable 0.1.0 release rather than referring to it as a preview.

## Feature-area review and remaining verification

| Area | Current evidence / implementation | Status and next audit action |
|---|---|---|
| Browser navigation / tabs | `BrowserWorkspace`, `FileListViewModel`, saved Fragment workspace; model tests for path history, restoration snapshots, pins, close and reorder behavior. | Build/model checks pass. Still needs activity recreation and UI interaction tests: process death, search/sort/scroll/selection restore, stale provider permission, multi-window resize, TalkBack and keyboard navigation. |
| Adaptive panes | Split appears at large width; secondary list uses a separately keyed `FileListViewModel`; compact mode offers pane switching instead of squeezed columns. Secondary pane has its own tab strip and switch/new/close/pin/reorder/close-others actions. | Build/CI pass for the current implementation; no real tablet/foldable/landscape test. No real tablet/foldable/landscape test. Full file-operation menu parity, drag/drop, and consistent focus/active-pane behavior remain gaps. |
| Cross-pane copy/move | Copy/move controls accept selection from either pane, resolve direction when both are selected, use existing `FileJobService`, reject empty/self/descendant targets, refresh both lists after running jobs finish. | Model guard and current completion-refresh code pass CI. Still needs same-provider, cross-provider, SAF, read-only, collision, cancellation, partial-failure, large tree, and permission-revocation tests on devices/providers. No UI progress listener was added; existing service notifications remain the progress surface. |
| File jobs (copy, move, delete, rename, create, archive) | Existing `FileJobService` and job classes remain the execution path; no parallel transfer engine was introduced. | Static pathway inspected only for cross-pane routing. No full regression suite; inherited source still contains retry/skip/abort TODOs and a TODO about replacing a directory with a file. Audit destructive-operation atomicity, collision handling, cancellation, progress, and recovery before release. |
| Storage providers | App includes local, document/SAF, root/Linux, archive, FTP/SFTP/SMB/WebDAV and related provider code. | Not behavior-certified. Build coverage does not exercise providers. Need a provider matrix for read/write/list/rename/move/watch/large files, URI grants and revocation, offline/timeout, and malformed content. |
| Search, sort, view, selection, clipboard | Existing UI/ViewModel/LiveData implementations plus per-tab snapshots. | No comprehensive behavioral or UI automation. Check filtering scopes, hidden files, stale selections after refresh, selection actions, clipboard across paths/tabs/panes, and sorting stability. |
| Navigation drawer, bookmarks, recent/default locations | Existing navigation fragment/settings; project roadmap still calls for richer bookmark/recent support. | Source presence is not proof of correct behavior. Need checks for saved locations, unavailable roots, paths with Unicode/space/URI encoding, and accessibility. |
| Image viewer, text editor, metadata/open-with | Existing inherited viewer/editor flows. | No device or file-fixture audit. Test large files, encodings, save/replace/permission failures, external changes, EXIF/rotation, MIME dispatch and external-app absence. |
| Audio/video | Images and video thumbnail/metadata code exist; no general in-app Media3 player. | Known product limitation, not a failed audit; no playback parity claim. |
| Permissions, intents, lifecycle, accessibility | Existing permission rationale flows, picker intents, saved state and notification/storage permission paths. | No instrumentation/device matrix. Test API 23/current API, first run/denial/permanent denial, picker return, notification permission, process recreation, large text, TalkBack and hardware keyboard. |
| Security/privacy/network | `PRIVACY.md` describes inherited remote storage/LAN/file-server behavior and SMB startup-resolution uncertainty. Debug CI checks selected Firebase/Play Services dependency and manifest patterns. | Runtime packet capture has not been performed; do not claim no network traffic or Google-free until capture and full variant/dependency review. Test secrets in logs, URI grants, path traversal, archive extraction and intent exposure. |
| Licenses / notices / release | GPL-3.0-or-later and upstream notices retained; selected notices shown under About > Licenses. | Complete direct/transitive/native license inventory, notices and source correspondence are not audited. Do not claim complete compliance until generated SBOM and every shipped component are checked. |

## Audit gaps that block the next public release

1. Add instrumentation/interaction tests for compact and expanded navigation, especially rotation/window resizing, pane switching, saved state and accessibility.
2. Add file-operation integration coverage using temporary local storage and mock/document providers; test copy/move collision, cancellation, error recovery, descendant rejection and refresh after long-running jobs.
3. Run a device/provider matrix (minimum API 23 plus current Android; local storage and granted SAF; large-screen/landscape; TalkBack/keyboard). Record actual device/build IDs and results.
4. Perform a runtime network capture from fresh install through idle/startup and each network feature; document all hosts/traffic and distinguish user-initiated provider traffic from startup/background traffic.
5. Generate an SBOM and full direct/transitive/native license inventory for the release variant; verify source availability, bundled notices and GPL corresponding-source obligations.
6. Triage inherited file-job/provider TODOs and fix any data-loss, security, privacy, or release-blocking issues found. Document accepted residual bugs and limitations.
7. Only after these gates, bump the application version/code, run signed release CI, verify certificate and APK hash, publish the next stable APK/source tag, and update release notes with exact test coverage.

## Current conclusion

The adaptive pane/cross-pane model and compile fixes passed build/unit/lint CI in prior commits; separate secondary-pane tabs passed both workflows. The latest transfer-completion refresh change passed both workflows. Even after CI passes, these checks establish compilability and covered unit-level invariants only. They do **not** establish that every app feature behaves correctly on devices or across all storage providers. The broad audit is therefore **in progress**, not complete; do not publish the next version yet.
