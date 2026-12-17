/*
 * Copyright (c) 2026 Mixterial contributors.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package me.zhanghai.android.files.filelist

import android.os.Parcelable
import java8.nio.file.Path
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.WriteWith
import me.zhanghai.android.files.util.ParcelableParceler

/** A location snapshot owned by one browser tab. */
@Parcelize
data class BrowserLocation(
    val path: @WriteWith<ParcelableParceler> Path,
    val scrollState: @WriteWith<ParcelableParceler> Parcelable? = null,
    val sortOptions: FileSortOptions? = null,
    val viewType: FileViewType? = null
) : Parcelable

/** Search UI and query state are scoped to a tab rather than the process-wide browser. */
@Parcelize
data class BrowserSearchState(
    val isSearching: Boolean = false,
    val query: String = "",
    val isViewExpanded: Boolean = false
) : Parcelable

/**
 * Immutable navigation snapshot for one independent browsing context.
 *
 * `history` is a back/forward list, not the breadcrumb ancestry; breadcrumbs remain derived
 * from the current Path. Do not put credentials or provider secrets in this state.
 */
@Parcelize
data class BrowserTab(
    val id: String,
    val history: List<BrowserLocation>,
    val currentIndex: Int = history.lastIndex,
    val search: BrowserSearchState = BrowserSearchState(),
    val selectedPaths: List<@WriteWith<ParcelableParceler> Path> = emptyList(),
    val isPinned: Boolean = false
) : Parcelable {
    init {
        require(id.isNotBlank()) { "A browser tab needs a stable, non-blank ID" }
        require(history.isNotEmpty()) { "A browser tab needs at least one location" }
        require(currentIndex in history.indices) { "Current history index is out of bounds" }
    }

    val currentLocation: BrowserLocation
        get() = history[currentIndex]

    fun navigateTo(location: BrowserLocation): BrowserTab {
        val newHistory = history.take(currentIndex + 1).toMutableList()
        if (newHistory.last().path == location.path) {
            newHistory[newHistory.lastIndex] = location
        } else {
            newHistory.add(location)
        }
        return copy(history = newHistory.toList(), currentIndex = newHistory.lastIndex)
    }

    fun navigateBack(): BrowserTab? =
        if (currentIndex == 0) null else copy(currentIndex = currentIndex - 1)

    fun navigateForward(): BrowserTab? =
        if (currentIndex == history.lastIndex) null else copy(currentIndex = currentIndex + 1)

    fun updateCurrentLocation(transform: (BrowserLocation) -> BrowserLocation): BrowserTab {
        val newHistory = history.toMutableList()
        newHistory[currentIndex] = transform(currentLocation)
        return copy(history = newHistory.toList())
    }

    fun duplicate(newId: String): BrowserTab = copy(
        id = newId,
        history = history.toList(),
        selectedPaths = emptyList()
    )

    companion object {
        fun create(id: String, location: BrowserLocation): BrowserTab =
            BrowserTab(id = id, history = listOf(location))
    }
}

/** Ordered tab collection for one independently browsable pane. */
@Parcelize
data class BrowserPane(
    val tabs: List<BrowserTab>,
    val activeTabId: String = tabs.firstOrNull()?.id.orEmpty()
) : Parcelable {
    init {
        require(tabs.isNotEmpty()) { "A browser pane must retain at least one tab" }
        require(tabs.map { it.id }.distinct().size == tabs.size) { "Tab IDs must be unique in a pane" }
        require(tabs.any { it.id == activeTabId }) { "Active tab must belong to the pane" }
    }

    val activeTab: BrowserTab
        get() = tabs.first { it.id == activeTabId }

    val canOpenTab: Boolean
        get() = tabs.size < MAX_TABS

    fun selectTab(id: String): BrowserPane {
        require(tabs.any { it.id == id }) { "Cannot select a tab outside this pane" }
        return if (id == activeTabId) this else copy(activeTabId = id)
    }

    fun openTab(tab: BrowserTab, activate: Boolean = true): BrowserPane {
        require(canOpenTab) { "A pane cannot contain more than $MAX_TABS tabs" }
        require(tabs.none { it.id == tab.id }) { "Tab ID already exists in this pane" }
        val newTabs = tabs.toMutableList().apply { add(tab) }
        return copy(tabs = newTabs, activeTabId = if (activate) tab.id else activeTabId)
    }

    fun updateTab(tab: BrowserTab): BrowserPane {
        require(tabs.any { it.id == tab.id }) { "Cannot update a tab outside this pane" }
        return copy(tabs = tabs.map { if (it.id == tab.id) tab else it })
    }

    fun closeOtherTabs(keepId: String): BrowserPane {
        require(tabs.any { it.id == keepId }) { "Cannot keep a tab outside this pane" }
        // Pinned tabs behave like a compact workspace: close-others must not discard them.
        val keptTabs = tabs.filter { it.id == keepId || it.isPinned }
        return copy(tabs = keptTabs, activeTabId = keepId)
    }

    fun pinTab(id: String, pinned: Boolean = true): BrowserPane {
        val tab = tabs.firstOrNull { it.id == id }
            ?: error("Cannot pin a tab outside this pane")
        if (tab.isPinned == pinned) return this
        val updatedTab = tab.copy(isPinned = pinned)
        val remainingTabs = tabs.filterNot { it.id == id }
        val insertionIndex = if (pinned) {
            remainingTabs.indexOfFirst { !it.isPinned }.takeIf { it >= 0 } ?: remainingTabs.size
        } else {
            remainingTabs.indexOfLast { it.isPinned } + 1
        }
        val newTabs = remainingTabs.toMutableList().apply { add(insertionIndex, updatedTab) }
        return copy(tabs = newTabs)
    }

    fun canMoveTab(id: String, toIndex: Int): Boolean {
        val index = tabs.indexOfFirst { it.id == id }
        if (index < 0 || toIndex !in tabs.indices) return false
        val tab = tabs[index]
        return tabs[toIndex].isPinned == tab.isPinned || index == toIndex
    }

    /** The final tab is kept; callers can close the pane or navigate that tab elsewhere. */
    fun closeTab(id: String): BrowserPane {
        require(tabs.any { it.id == id }) { "Cannot close a tab outside this pane" }
        if (tabs.size == 1) return this
        val closingIndex = tabs.indexOfFirst { it.id == id }
        val newTabs = tabs.filterNot { it.id == id }
        val newActiveId = if (id == activeTabId) {
            newTabs[minOf(closingIndex, newTabs.lastIndex)].id
        } else {
            activeTabId
        }
        return copy(tabs = newTabs, activeTabId = newActiveId)
    }

    fun moveTab(id: String, toIndex: Int): BrowserPane {
        require(tabs.any { it.id == id }) { "Cannot move a tab outside this pane" }
        require(toIndex in tabs.indices) { "Destination tab index is out of bounds" }
        require(canMoveTab(id, toIndex)) { "Pinned and unpinned tabs cannot cross their boundary" }
        val newTabs = tabs.toMutableList()
        val tab = newTabs.removeAt(newTabs.indexOfFirst { it.id == id })
        newTabs.add(toIndex, tab)
        return copy(tabs = newTabs)
    }

    companion object {
        const val MAX_TABS = 12

        fun single(tab: BrowserTab): BrowserPane = BrowserPane(listOf(tab), tab.id)
    }
}

enum class BrowserPaneId {
    PRIMARY,
    SECONDARY
}

/** Versioned saved-state root for one- or two-pane browsing. */
@Parcelize
data class BrowserWorkspace(
    val primaryPane: BrowserPane,
    val secondaryPane: BrowserPane? = null,
    val activePane: BrowserPaneId = BrowserPaneId.PRIMARY,
    val stateVersion: Int = CURRENT_STATE_VERSION
) : Parcelable {
    init {
        require(stateVersion == CURRENT_STATE_VERSION) { "Unsupported workspace state version" }
        require(activePane != BrowserPaneId.SECONDARY || secondaryPane != null) {
            "The secondary pane cannot be active when it is closed"
        }
    }

    fun pane(id: BrowserPaneId): BrowserPane? = when (id) {
        BrowserPaneId.PRIMARY -> primaryPane
        BrowserPaneId.SECONDARY -> secondaryPane
    }

    fun selectPane(id: BrowserPaneId): BrowserWorkspace {
        require(id != BrowserPaneId.SECONDARY || secondaryPane != null) {
            "Cannot activate a pane that is not open"
        }
        return if (id == activePane) this else copy(activePane = id)
    }

    fun openSecondaryPane(pane: BrowserPane): BrowserWorkspace =
        copy(secondaryPane = pane, activePane = BrowserPaneId.SECONDARY)

    fun closeSecondaryPane(): BrowserWorkspace =
        copy(secondaryPane = null, activePane = BrowserPaneId.PRIMARY)

    /** Promotes the secondary context to primary while retaining the old primary for later. */
    fun swapPanes(): BrowserWorkspace {
        val secondary = secondaryPane ?: return this
        return copy(
            primaryPane = secondary,
            secondaryPane = primaryPane,
            activePane = BrowserPaneId.PRIMARY
        )
    }

    fun updatePane(id: BrowserPaneId, transform: (BrowserPane) -> BrowserPane): BrowserWorkspace =
        when (id) {
            BrowserPaneId.PRIMARY -> copy(primaryPane = transform(primaryPane))
            BrowserPaneId.SECONDARY -> {
                val pane = secondaryPane ?: error("Cannot update a pane that is not open")
                copy(secondaryPane = transform(pane))
            }
        }

    companion object {
        const val CURRENT_STATE_VERSION = 1

        fun single(tab: BrowserTab): BrowserWorkspace =
            BrowserWorkspace(primaryPane = BrowserPane.single(tab))
    }
}
