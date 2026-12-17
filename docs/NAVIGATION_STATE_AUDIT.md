# Navigation and pane state audit

**Status:** adaptive navigation is implemented in source and build/CI checked. No emulator or physical-device interaction test has been performed; this is not a complete UI acceptance report.

## Current implementation

- `BrowserWorkspace`, `BrowserPane`, `BrowserTab`, and `BrowserLocation` provide a versioned, immutable model. The `FileListViewModel` owns a workspace, while each pane has its own active tab, bounded at 12 tabs.
- Tabs have stable IDs, independent path history with Back/Forward, sort/view/scroll snapshots, search state and selected paths. Duplicate tabs get a new identity and do not duplicate selection. Pinned tabs stay at the front, cannot be reordered across the pin boundary, and are preserved by Close other tabs.
- Primary and secondary panes are independently backed by keyed `FileListViewModel` instances. Wide windows show both lists; compact widths use pane switching instead of squeezed columns. The secondary pane has a separate tab strip with switch/new/close/pin/reorder/close-others actions, independent Back/Go up, and explicit cross-pane Copy selection / Move selection actions.
- Cross-pane transfers are routed through existing `FileJobService`. If both panes contain selections, the user chooses direction. Empty, self and descendant targets are rejected. Both lists refresh immediately and again after queued file jobs finish; transfer jobs themselves remain asynchronous and existing conflict/error handling applies.
- Workspace state is saved through Fragment saved state. Provider paths that become invalid or lose permission still depend on existing file-list error behavior; there is no explicit stale-path recovery UI.

## Automated coverage and CI

`app/src/test/java/me/zhanghai/android/files/filelist/BrowserWorkspaceTest.kt` covers per-tab history/search/snapshots, tab open/switch/close/duplicate/reorder/pin behavior, close-others preserving pins, tab limits, pane independence/swap/close, and cross-pane target policy. `TrailDataTest.kt` covers breadcrumb/scroll semantics. These are pure/model tests; no Activity, Fragment, provider, SAF or device UI interaction is simulated.

- Pinned tabs were implemented on `85eaa152` (Android build `49971643678`, Android CI `49971643812` passed).
- Initial adaptive UI was corrected on `9a4fde84`; Android build `50171267490` and Android CI `50171267426` passed.
- Separate secondary-pane tabs were added in `779b53c7`; Android build `50172620139` and Android CI `50172619888` passed.
- Transfer-completion refresh was added in `dd3812be`; Android build `50173785380` and Android CI `50173785227` passed.

These checks establish compilation, covered model invariants and the CI workflow's configured unit/lint/static checks only. They do not establish correct behavior across actual window sizes, Android versions or storage providers.

## Remaining navigation acceptance work

1. Instrument switching between tabs in both panes, preserving search/selection/scroll and restoring after rotation and process death.
2. Exercise compact/expanded resize and rotation, focus/active-pane switching, Back precedence, toolbar/menu actions, close/pin/reorder affordances, touch targets, TalkBack and hardware keyboard.
3. Verify primary-versus-secondary active context for file opening, contextual actions, clipboard, refresh, search and sort. Full file-operation menu parity and drag/drop are not implemented in the secondary pane.
4. Exercise stale/revoked SAF grants, unavailable roots/providers and restoration error recovery.
5. Validate transfer direction, provider combinations, conflict dialogs, partial failures, cancellation, progress, long-running completion refresh and large folder trees on devices or mock providers.

## Historical ownership notes

The original audit below this section used a pre-workspace ownership model and is superseded by the implementation/status above. The primary `FileListViewModel` still contains legacy single-list machinery and some state remains shared at process/settings scope; tab snapshots are the workspace's state contract, not a claim that every inherited viewer/provider state is isolated per tab. Continue auditing behavior rather than inferring it from model structure.
