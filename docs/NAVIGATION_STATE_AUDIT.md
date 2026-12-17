# Navigation state audit (pre-refactor)

**Scope:** record the original single-browser state boundary and track the first tab integration. The basic tab manager now switches, duplicates, opens and closes primary-pane tabs (retaining one tab), stores path history plus scroll/sort/view/search/selection snapshots, and saves the workspace in Fragment saved state. It is an incremental foundation, not full tab-strip/two-pane parity.

## Current implementation status

- `BrowserWorkspace` is now owned by `FileListViewModel`; new tabs are capped at 12 to bound saved-state growth.
- The overflow **Tabs** dialog lists locations and supports switch/new/duplicate/close-current. The horizontal tab strip appears when multiple tabs exist; it supports switch, close, and add. A tab's long-press menu exposes Move left / Move right, Close, and Close other tabs. The last tab cannot be closed. Pinned tabs are not implemented.
- Navigation snapshots are stored per tab; back/forward actions operate on the active tab, separately from breadcrumb **Go up**. Current location scroll, sort/view settings, search state/query, and selected paths are snapshotted and restored when switching tabs.
- `FileListFragment` writes the `BrowserWorkspace` Parcelable into saved instance state and restores it after process recreation. Provider paths that have become invalid or lost permission still rely on the existing file-list error behavior; explicit stale-path recovery UI is not implemented.
- Tabs are currently limited to the primary pane. Adaptive two-pane state exists only in the pure model; no two-pane UI or cross-pane transfers are connected.
- CI for the initial user-facing tab manager passed on commit `71ae5de` (Android build and Android CI runs `49944698865` and `49944698963`). Per-tab Back/Forward controls are in `20ac513`; Android build `49945655492` and Android CI `49945655413` passed. Persistent tab strip/reordering is in `4918c9b`; Android build `49949102395` and Android CI `49949102432` passed. Close-other-tabs action/model test is in `f1216f9`; Android build `49951242624` and Android CI `49951242953` both passed. No emulator/instrumented interaction test has been run yet.

## Current ownership

| State / behavior | Current owner | Persistence / caveat |
|---|---|---|
| Current path and breadcrumb ancestry | `FileListViewModel.trailLiveData` → `TrailData` | ViewModel lifetime only; `FileListViewModel` has a `TODO` for `SavedStateHandle`. The trail is the current path's ancestor chain, not a general browser back/forward history. |
| Per-location list scroll state | `TrailData.states` | Stores Android `Parcelable` layout-manager state for trail entries. `pendingState` consumes and clears the selected entry when the list finishes loading. |
| Sort and view mode | `FileSortOptionsLiveData`, `FileViewTypeLiveData` | Falls back to global settings, with path-specific `PathSettings` overrides. Not currently an independent snapshot owned by a navigation context. |
| Search execution state | `FileListViewModel._searchStateLiveData` | In-memory `isSearching` and query. Search source is swapped when path/query changes. |
| Search widget expansion and text | `searchViewExpandedLiveData`, `_searchViewQueryLiveData` in the ViewModel | Survives a configuration change with the ViewModel, but not a process-death restore. |
| Selection | `_selectedFilesLiveData` in the ViewModel | One mutable set per ViewModel. No per-location/tab snapshot or explicit stale-item reconciliation. |
| Copy/cut paste buffer | Companion-object `_pasteStateLiveData` in `FileListViewModel` | Shared process-wide across ViewModel instances, not scoped to a browser context. |
| File picker mode/options | `_pickOptionsLiveData` in the ViewModel | Request/lifecycle state; must not accidentally leak between future tabs. |
| Breadcrumb presentation | `BreadcrumbLiveData` derives from `TrailLiveData` and `NavigationRootMapLiveData`; `BreadcrumbLayout` renders | No separate persisted model. Breadcrumb taps navigate by `Path`; long-press menus copy path or open a new task. |
| Navigation drawer | `NavigationFragment` and `NavigationItemListLiveData` | UI integration. It observes the current path through `FileListFragment`; it does not own the browser location. |
| File-operation execution | `FileJobService` and file-job classes | Separate service/job lifecycle. Future cross-pane actions should reuse this queue and conflict/cancel behavior rather than add a second transfer engine. |
| Initial route / external intent | `FileListFragment.onActivityCreated` and `Args` | Used only when the ViewModel has no trail; covers view/open-document/create-document and app-specific actions. Keep this route behavior when workspace restoration is added. |

## Navigation seam details

- `FileListFragment` obtains a `FileListViewModel` through its `viewModels` helper. On first creation it converts the incoming intent and default directory into a `Path`, then calls `resetTo`. On later configuration recreation it reuses the ViewModel and does not reapply the initial path.
- `FileListFragment.navigateTo` collapses search, takes `GridLayoutManager.onSaveInstanceState()`, and calls `viewModel.navigateTo(state, path)`. The current list observer restores the consumed `pendingState` after a successful file-list load.
- `TrailData.navigateTo` treats the new path's ancestor chain as a breadcrumb path: navigating to an ancestor keeps the descendant branch and its saved scroll state; a descendant extends the chain; a non-prefix/sibling route replaces the old branch. This does **not** implement the blueprint's desired independent back/forward history.
- Sort/view settings are path-keyed preferences where configured, but search, selection, expanded search UI, picker mode and clipboard state are not grouped into a reusable location snapshot.
- `app/src/test` did not exist in the baseline. `testDebugUnitTest` therefore had no navigation model tests. `TrailDataTest` is the first regression test seam; it covers the existing breadcrumb/scroll semantics before refactoring, not the future workspace model.

## Required model and migration guardrails

1. Introduce a pure, versioned navigation-state model (`BrowserTab`, `BrowserPane`, `BrowserWorkspace`) before adding UI tabs. Keep the first migration behavior-equivalent in single-tab mode.
2. Make state ownership explicit. At minimum decide how each tab retains its path trail, per-path scroll state, sort/view, search query and expansion, selection, and pane association. Avoid sharing mutable collections between tabs.
3. Treat path/provider references as potentially stale or permission-revoked during restore. Do not put remote credentials into navigation snapshots; validate serialization and avoid embedding secrets.
4. Define intent-opening, back-order, close-tab, and final-tab behavior before moving fragment callbacks.
5. Keep clipboard/file-job lifecycle distinct from tab selection where appropriate. Copy/move should continue through existing `FileJobService`; a tab switch must not cancel a valid running file job.
6. Add pure model tests first, then lifecycle/restoration tests, then UI/accessibility behavior tests. Do not extract/refactor `FileListViewModel` until the state-model tests specify restoration and independent-context expectations.

## Next test increments

- Pure tests for immutable `BrowserTab` mutations and stable IDs.
- Independent two-tab paths, sort/view/search state and saved scroll restoration.
- Active-tab/pane selection, close/reorder/duplicate semantics, and process restore with invalidated paths.
- Back stack precedence across dialogs, search, pane focus and per-tab path history.
- Existing-intent regression and same-provider/SAF transfer tests, including cancellation and provider failures.
