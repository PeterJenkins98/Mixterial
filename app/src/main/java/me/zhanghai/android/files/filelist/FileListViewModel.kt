/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.os.Parcelable
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import java8.nio.file.Path
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.filelist.FileSortOptions.By
import me.zhanghai.android.files.filelist.FileSortOptions.Order
import me.zhanghai.android.files.provider.archive.archiveRefresh
import me.zhanghai.android.files.provider.archive.isArchivePath
import me.zhanghai.android.files.util.CloseableLiveData
import me.zhanghai.android.files.util.Stateful
import me.zhanghai.android.files.util.valueCompat
import java.io.Closeable
import java.util.UUID

class FileListViewModel : ViewModel() {
    private val trailLiveData = TrailLiveData()
    val hasTrail: Boolean
        get() = trailLiveData.value != null

    private var tabRestoreState: Parcelable? = null
    val pendingState: Parcelable?
        get() = tabRestoreState?.also { tabRestoreState = null }
            ?: trailLiveData.valueCompat.pendingState

    private val _browserWorkspaceLiveData = MutableLiveData<BrowserWorkspace?>()
    val browserWorkspaceLiveData: LiveData<BrowserWorkspace?> = _browserWorkspaceLiveData
    val browserWorkspace: BrowserWorkspace?
        get() = _browserWorkspaceLiveData.value

    private var pendingSelectedPaths: List<Path>? = null
    private var pendingLocationPreferences: BrowserLocation? = null

    fun applyPendingLocationPreferences() {
        val location = pendingLocationPreferences ?: return
        if (_sortOptionsLiveData.value == null || _viewTypeLiveData.value == null) return
        pendingLocationPreferences = null
        location.sortOptions?.let { _sortOptionsLiveData.putValue(it) }
        location.viewType?.let { _viewTypeLiveData.putValue(it) }
    }

    fun snapshotBrowserWorkspace(scrollState: Parcelable?): BrowserWorkspace? {
        saveActiveTab(scrollState)
        return browserWorkspace
    }

    fun restoreBrowserWorkspace(workspace: BrowserWorkspace) {
        if (workspace.stateVersion != BrowserWorkspace.CURRENT_STATE_VERSION) {
            return
        }
        _browserWorkspaceLiveData.value = workspace
        val tab = workspace.primaryPane.activeTab
        val location = tab.currentLocation
        trailLiveData.resetTo(location.path)
        restoreTabState(tab)
    }

    fun openSecondaryPane(path: Path) {
        val workspace = browserWorkspace ?: run {
            ensureWorkspace(currentPath)
            requireNotNull(browserWorkspace)
        }
        if (workspace.secondaryPane != null) return
        val tab = BrowserTab.create(newTabId(), newLocation(path))
        _browserWorkspaceLiveData.value = workspace.openSecondaryPane(BrowserPane.single(tab))
    }

    fun updateSecondaryPane(pane: BrowserPane) {
        val workspace = browserWorkspace ?: return
        if (workspace.secondaryPane == pane) return
        _browserWorkspaceLiveData.value = workspace.copy(secondaryPane = pane)
    }

    fun closeSecondaryPane() {
        val workspace = browserWorkspace ?: return
        if (workspace.secondaryPane == null) return
        _browserWorkspaceLiveData.value = workspace.closeSecondaryPane()
    }

    fun switchWorkspacePane(scrollState: Parcelable?) {
        val workspace = browserWorkspace ?: return
        if (workspace.secondaryPane == null) return
        saveActiveTab(scrollState)
        val updatedWorkspace = requireNotNull(browserWorkspace)
        _browserWorkspaceLiveData.value = updatedWorkspace.swapPanes()
        restoreActiveTab()
    }

    fun openNewTab(scrollState: Parcelable?): String {
        saveActiveTab(scrollState)
        val workspace = requireNotNull(browserWorkspace)
        val pane = workspace.primaryPane
        val tab = pane.activeTab.duplicate(newTabId())
        _browserWorkspaceLiveData.value = workspace.copy(
            primaryPane = pane.openTab(tab)
        )
        restoreActiveTab()
        return tab.id
    }

    fun duplicateActiveTab(scrollState: Parcelable?): String = openNewTab(scrollState)

    fun switchTab(id: String, scrollState: Parcelable?) {
        val workspace = requireNotNull(browserWorkspace)
        if (workspace.primaryPane.activeTabId == id) {
            saveActiveTab(scrollState)
            return
        }
        saveActiveTab(scrollState)
        val updatedWorkspace = requireNotNull(browserWorkspace)
        val updatedPane = updatedWorkspace.primaryPane.selectTab(id)
        _browserWorkspaceLiveData.value = updatedWorkspace.copy(primaryPane = updatedPane)
        restoreActiveTab()
    }

    fun closeActiveTab(scrollState: Parcelable?): Boolean {
        val activeTabId = browserWorkspace?.primaryPane?.activeTabId ?: return false
        return closeTab(activeTabId, scrollState)
    }

    fun closeTab(id: String, scrollState: Parcelable?): Boolean {
        val initialWorkspace = browserWorkspace ?: return false
        if (initialWorkspace.primaryPane.tabs.size == 1) return false
        saveActiveTab(scrollState)
        val workspace = requireNotNull(browserWorkspace)
        val wasActive = workspace.primaryPane.activeTabId == id
        val pane = workspace.primaryPane.closeTab(id)
        _browserWorkspaceLiveData.value = workspace.copy(primaryPane = pane)
        if (wasActive) restoreActiveTab()
        return true
    }

    fun moveTab(id: String, toIndex: Int, scrollState: Parcelable?) {
        if (browserWorkspace == null) return
        saveActiveTab(scrollState)
        val workspace = requireNotNull(browserWorkspace)
        _browserWorkspaceLiveData.value = workspace.copy(
            primaryPane = workspace.primaryPane.moveTab(id, toIndex)
        )
    }

    fun setTabPinned(id: String, pinned: Boolean, scrollState: Parcelable?) {
        if (browserWorkspace == null) return
        saveActiveTab(scrollState)
        val workspace = requireNotNull(browserWorkspace)
        _browserWorkspaceLiveData.value = workspace.copy(
            primaryPane = workspace.primaryPane.pinTab(id, pinned)
        )
    }

    fun closeOtherTabs(keepId: String, scrollState: Parcelable?): Boolean {
        val initialWorkspace = browserWorkspace ?: return false
        if (initialWorkspace.primaryPane.tabs.size <= 1) return false
        saveActiveTab(scrollState)
        val workspace = requireNotNull(browserWorkspace)
        val pane = workspace.primaryPane.closeOtherTabs(keepId)
        val wasActive = workspace.primaryPane.activeTabId == keepId
        _browserWorkspaceLiveData.value = workspace.copy(primaryPane = pane)
        if (!wasActive) restoreActiveTab()
        return true
    }

    val canNavigateBack: Boolean
        get() = browserWorkspace?.primaryPane?.activeTab?.currentIndex?.let { it > 0 } == true

    val canNavigateForward: Boolean
        get() = browserWorkspace?.primaryPane?.activeTab?.let {
            it.currentIndex < it.history.lastIndex
        } == true

    fun navigateBackInTab(scrollState: Parcelable?): Boolean = navigateHistory(scrollState, back = true)

    fun navigateForwardInTab(scrollState: Parcelable?): Boolean =
        navigateHistory(scrollState, back = false)

    private fun navigateHistory(scrollState: Parcelable?, back: Boolean): Boolean {
        if (browserWorkspace == null) return false
        saveActiveTab(scrollState)
        val workspace = requireNotNull(browserWorkspace)
        val tab = workspace.primaryPane.activeTab
        val navigatedTab = (if (back) tab.navigateBack() else tab.navigateForward())
            ?: return false
        _browserWorkspaceLiveData.value = workspace.copy(
            primaryPane = workspace.primaryPane.updateTab(navigatedTab)
        )
        restoreActiveTab()
        return true
    }

    fun navigateTo(lastState: Parcelable, path: Path) {
        ensureWorkspace(path)
        saveActiveTab(lastState)
        trailLiveData.navigateTo(lastState, path)
        updateActiveTab { it.navigateTo(newLocation(path)) }
    }

    fun resetTo(path: Path) {
        val hadWorkspace = browserWorkspace != null
        ensureWorkspace(path)
        trailLiveData.resetTo(path)
        if (hadWorkspace) {
            updateActiveTab { it.navigateTo(newLocation(path)) }
        }
    }

    fun navigateUp(): Boolean {
        ensureWorkspace(currentPath)
        saveActiveTab(null)
        if (!trailLiveData.navigateUp()) return false
        val path = trailLiveData.valueCompat.currentPath
        updateActiveTab { it.navigateTo(newLocation(path)) }
        return true
    }

    fun restoreSelectedFiles(files: List<FileItem>) {
        val paths = pendingSelectedPaths ?: return
        pendingSelectedPaths = null
        replaceSelectedFiles(fileItemSetOf().apply {
            addAll(files.filter { it.path in paths })
        })
    }

    private fun ensureWorkspace(path: Path) {
        if (browserWorkspace != null) return
        val tab = BrowserTab.create(newTabId(), newLocation(path))
        _browserWorkspaceLiveData.value = BrowserWorkspace.single(tab)
    }

    private fun newLocation(path: Path, scrollState: Parcelable? = null) = BrowserLocation(
        path = path,
        scrollState = scrollState,
        sortOptions = _sortOptionsLiveData.value,
        viewType = _viewTypeLiveData.value
    )

    private fun saveActiveTab(scrollState: Parcelable?) {
        val workspace = browserWorkspace ?: return
        val tab = workspace.primaryPane.activeTab
        val location = tab.currentLocation.copy(
            path = currentPath,
            scrollState = scrollState ?: tab.currentLocation.scrollState,
            sortOptions = _sortOptionsLiveData.value ?: tab.currentLocation.sortOptions,
            viewType = _viewTypeLiveData.value ?: tab.currentLocation.viewType
        )
        val searchState = searchStateLiveData.value
        val updatedTab = tab.updateCurrentLocation { location }.copy(
            search = BrowserSearchState(
                isSearching = searchState?.isSearching == true,
                query = searchViewQuery,
                isViewExpanded = isSearchViewExpanded
            ),
            selectedPaths = selectedFiles.map { it.path }
        )
        _browserWorkspaceLiveData.value = workspace.copy(
            primaryPane = workspace.primaryPane.updateTab(updatedTab)
        )
    }

    private fun updateActiveTab(transform: (BrowserTab) -> BrowserTab) {
        val workspace = browserWorkspace ?: return
        val tab = transform(workspace.primaryPane.activeTab)
        _browserWorkspaceLiveData.value = workspace.copy(
            primaryPane = workspace.primaryPane.updateTab(tab)
        )
    }

    private fun restoreActiveTab() {
        val tab = requireNotNull(browserWorkspace).primaryPane.activeTab
        val location = tab.currentLocation
        trailLiveData.resetTo(location.path)
        restoreTabState(tab)
        applyPendingLocationPreferences()
    }

    private fun restoreTabState(tab: BrowserTab) {
        tabRestoreState = tab.currentLocation.scrollState
        pendingSelectedPaths = tab.selectedPaths
        clearSelectedFiles()
        _searchStateLiveData.value = SearchState(tab.search.isSearching, tab.search.query)
        searchViewQuery = tab.search.query
        isSearchViewExpanded = tab.search.isViewExpanded
        pendingLocationPreferences = tab.currentLocation
    }

    private fun newTabId(): String = UUID.randomUUID().toString()

    val currentPathLiveData = trailLiveData.map { it.currentPath }
    val currentPath: Path
        get() = currentPathLiveData.valueCompat

    private val _searchStateLiveData = MutableLiveData(SearchState(false, ""))
    val searchStateLiveData: LiveData<SearchState> = _searchStateLiveData
    val searchState: SearchState
        get() = _searchStateLiveData.valueCompat

    fun search(query: String) {
        val searchState = _searchStateLiveData.valueCompat
        if (searchState.isSearching && searchState.query == query) {
            return
        }
        _searchStateLiveData.value = SearchState(true, query)
    }

    fun stopSearching() {
        val searchState = _searchStateLiveData.valueCompat
        if (!searchState.isSearching) {
            return
        }
        _searchStateLiveData.value = SearchState(false, "")
    }

    private val _fileListLiveData =
        FileListSwitchMapLiveData(currentPathLiveData, _searchStateLiveData)
    val fileListLiveData: LiveData<Stateful<List<FileItem>>>
        get() = _fileListLiveData
    val fileListStateful: Stateful<List<FileItem>>
        get() = _fileListLiveData.valueCompat

    fun reload() {
        val path = currentPath
        if (path.isArchivePath) {
            path.archiveRefresh()
        }
        _fileListLiveData.reload()
    }

    val searchViewExpandedLiveData = MutableLiveData(false)
    var isSearchViewExpanded: Boolean
        get() = searchViewExpandedLiveData.valueCompat
        set(value) {
            if (searchViewExpandedLiveData.valueCompat == value) {
                return
            }
            searchViewExpandedLiveData.value = value
        }

    private val _searchViewQueryLiveData = MutableLiveData("")
    var searchViewQuery: String
        get() = _searchViewQueryLiveData.valueCompat
        set(value) {
            if (_searchViewQueryLiveData.valueCompat == value) {
                return
            }
            _searchViewQueryLiveData.value = value
        }

    val breadcrumbLiveData: LiveData<BreadcrumbData> = BreadcrumbLiveData(trailLiveData)
    val canNavigateUpBreadcrumb: Boolean
        get() = breadcrumbLiveData.valueCompat.selectedIndex > 0

    private val _viewTypeLiveData = FileViewTypeLiveData(currentPathLiveData)
    val viewTypeLiveData: LiveData<FileViewType> = _viewTypeLiveData
    var viewType: FileViewType
        get() = _viewTypeLiveData.valueCompat
        set(value) {
            _viewTypeLiveData.putValue(value)
        }

    private val _sortOptionsLiveData = FileSortOptionsLiveData(currentPathLiveData)
    val sortOptionsLiveData: LiveData<FileSortOptions> = _sortOptionsLiveData
    val sortOptions: FileSortOptions
        get() = _sortOptionsLiveData.valueCompat

    fun setSortBy(by: By) = _sortOptionsLiveData.putBy(by)

    fun setSortOrder(order: Order) = _sortOptionsLiveData.putOrder(order)

    fun setSortDirectoriesFirst(isDirectoriesFirst: Boolean) =
        _sortOptionsLiveData.putIsDirectoriesFirst(isDirectoriesFirst)

    private val _viewSortPathSpecificLiveData =
        FileViewSortPathSpecificLiveData(currentPathLiveData)
    val viewSortPathSpecificLiveData: LiveData<Boolean>
        get() = _viewSortPathSpecificLiveData
    var isViewSortPathSpecific: Boolean
        get() = _viewSortPathSpecificLiveData.valueCompat
        set(value) {
            _viewSortPathSpecificLiveData.putValue(value)
        }

    private val _pickOptionsLiveData = MutableLiveData<PickOptions?>()
    val pickOptionsLiveData: LiveData<PickOptions?>
        get() = _pickOptionsLiveData
    var pickOptions: PickOptions?
        get() = _pickOptionsLiveData.value
        set(value) {
            _pickOptionsLiveData.value = value
        }

    var isCreateFileNameEditInitialized: Boolean = false

    private val _selectedFilesLiveData = MutableLiveData(fileItemSetOf())
    val selectedFilesLiveData: LiveData<FileItemSet>
        get() = _selectedFilesLiveData
    val selectedFiles: FileItemSet
        get() = _selectedFilesLiveData.valueCompat

    fun selectFile(file: FileItem, selected: Boolean) {
        selectFiles(fileItemSetOf(file), selected)
    }

    fun selectFiles(files: FileItemSet, selected: Boolean) {
        val selectedFiles = _selectedFilesLiveData.valueCompat
        if (selectedFiles === files) {
            if (!selected && selectedFiles.isNotEmpty()) {
                selectedFiles.clear()
                _selectedFilesLiveData.value = selectedFiles
            }
            return
        }
        var changed = false
        for (file in files) {
            changed = changed or if (selected) {
                selectedFiles.add(file)
            } else {
                selectedFiles.remove(file)
            }
        }
        if (changed) {
            _selectedFilesLiveData.value = selectedFiles
        }
    }

    fun replaceSelectedFiles(files: FileItemSet) {
        val selectedFiles = _selectedFilesLiveData.valueCompat
        if (selectedFiles == files) {
            return
        }
        selectedFiles.clear()
        selectedFiles.addAll(files)
        _selectedFilesLiveData.value = selectedFiles
    }

    fun clearSelectedFiles() {
        val selectedFiles = _selectedFilesLiveData.valueCompat
        if (selectedFiles.isEmpty()) {
            return
        }
        selectedFiles.clear()
        _selectedFilesLiveData.value = selectedFiles
    }

    val pasteStateLiveData: LiveData<PasteState> = _pasteStateLiveData
    val pasteState: PasteState
        get() = _pasteStateLiveData.valueCompat

    fun addToPasteState(copy: Boolean, files: FileItemSet) {
        val pasteState = _pasteStateLiveData.valueCompat
        var changed = false
        if (pasteState.copy != copy) {
            changed = pasteState.files.isNotEmpty()
            pasteState.files.clear()
            pasteState.copy = copy
        }
        changed = changed or pasteState.files.addAll(files)
        if (changed) {
            _pasteStateLiveData.value = pasteState
        }
    }

    fun clearPasteState() {
        val pasteState = _pasteStateLiveData.valueCompat
        if (pasteState.files.isEmpty()) {
            return
        }
        pasteState.files.clear()
        _pasteStateLiveData.value = pasteState
    }

    private val _isRequestingStorageAccessLiveData = MutableLiveData(false)
    var isStorageAccessRequested: Boolean
        get() = _isRequestingStorageAccessLiveData.valueCompat
        set(value) {
            _isRequestingStorageAccessLiveData.value = value
        }

    private val _isRequestingNotificationPermissionLiveData = MutableLiveData(false)
    var isNotificationPermissionRequested: Boolean
        get() = _isRequestingNotificationPermissionLiveData.valueCompat
        set(value) {
            _isRequestingNotificationPermissionLiveData.value = value
        }

    override fun onCleared() {
        _fileListLiveData.close()
    }

    companion object {
        private val _pasteStateLiveData = MutableLiveData(PasteState())
    }

    private class FileListSwitchMapLiveData(
        private val pathLiveData: LiveData<Path>,
        private val searchStateLiveData: LiveData<SearchState>
    ) : MediatorLiveData<Stateful<List<FileItem>>>(), Closeable {
        private var liveData: CloseableLiveData<Stateful<List<FileItem>>>? = null

        init {
            addSource(pathLiveData) { updateSource() }
            addSource(searchStateLiveData) { updateSource() }
        }

        private fun updateSource() {
            liveData?.let {
                removeSource(it)
                it.close()
            }
            val path = pathLiveData.valueCompat
            val searchState = searchStateLiveData.valueCompat
            val liveData = if (searchState.isSearching) {
                SearchFileListLiveData(path, searchState.query)
            } else {
                FileListLiveData(path)
            }
            this.liveData = liveData
            addSource(liveData) { value = it }
        }

        fun reload() {
            when (val liveData = liveData) {
                is FileListLiveData -> liveData.loadValue()
                is SearchFileListLiveData -> liveData.loadValue()
            }
        }

        override fun close() {
            liveData?.let {
                removeSource(it)
                it.close()
                this.liveData = null
            }
        }
    }
}
