/*
 * Copyright (c) 2026 Mixterial contributors.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package me.zhanghai.android.files.filelist

import android.os.Parcel
import android.os.Parcelable
import java.lang.reflect.Proxy
import java8.nio.file.Path
import me.zhanghai.android.files.filelist.FileSortOptions.By
import me.zhanghai.android.files.filelist.FileSortOptions.Order
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserWorkspaceTest {
    @Test
    fun navigationKeepsIndependentBackForwardHistoryAndTruncatesForwardBranch() {
        val start = BrowserLocation(path("/start"))
        val atFirst = BrowserTab.create("tab-a", start)
            .navigateTo(BrowserLocation(path("/first")))
        val atSecond = atFirst.navigateTo(BrowserLocation(path("/second")))

        val backAtFirst = atSecond.navigateBack()!!
        assertEquals("/first", backAtFirst.currentLocation.path.toString())
        assertEquals("/second", atSecond.currentLocation.path.toString())

        val atReplacement = backAtFirst.navigateTo(BrowserLocation(path("/replacement")))
        assertEquals(listOf("/start", "/first", "/replacement"), paths(atReplacement))
        assertNull(atReplacement.navigateForward())
        assertEquals(listOf("/start", "/first", "/second"), paths(atSecond))
    }

    @Test
    fun tabLocationSnapshotsAndSearchStateDoNotLeakAcrossTabs() {
        val sortOptions = FileSortOptions(By.SIZE, Order.DESCENDING, true)
        val scrollState = TestParcelable()
        val first = BrowserTab.create("tab-a", BrowserLocation(path("/alpha")))
            .updateCurrentLocation { it.copy(scrollState = scrollState, sortOptions = sortOptions) }
            .copy(
                search = BrowserSearchState(isSearching = true, query = "report", isViewExpanded = true),
                selectedPaths = listOf(path("/alpha/report.txt"))
            )
        val second = BrowserTab.create("tab-b", BrowserLocation(path("/beta")))

        assertEquals("/alpha", first.currentLocation.path.toString())
        assertSame(scrollState, first.currentLocation.scrollState)
        assertEquals(sortOptions, first.currentLocation.sortOptions)
        assertEquals("report", first.search.query)
        assertTrue(first.search.isViewExpanded)
        assertEquals("/beta", second.currentLocation.path.toString())
        assertFalse(second.search.isSearching)
        assertTrue(second.selectedPaths.isEmpty())
    }

    @Test
    fun paneOpenSelectMoveAndClosePreserveStableActiveTab() {
        val first = BrowserTab.create("one", BrowserLocation(path("/one")))
        val second = BrowserTab.create("two", BrowserLocation(path("/two")))
        val third = BrowserTab.create("three", BrowserLocation(path("/three")))
        val pane = BrowserPane.single(first)
            .openTab(second)
            .openTab(third, activate = false)

        assertEquals("two", pane.activeTabId)
        val reordered = pane.moveTab("three", 0)
        assertEquals(listOf("three", "one", "two"), reordered.tabs.map { it.id })
        assertEquals("two", reordered.activeTabId)

        val closedActive = reordered.closeTab("two")
        assertEquals(listOf("three", "one"), closedActive.tabs.map { it.id })
        assertEquals("one", closedActive.activeTabId)
        assertEquals(BrowserPane.single(first), BrowserPane.single(first).closeTab("one"))
    }

    @Test
    fun closeOtherTabsKeepsRequestedTabAndActivatesIt() {
        val first = BrowserTab.create("one", BrowserLocation(path("/one")))
        val second = BrowserTab.create("two", BrowserLocation(path("/two")))
        val third = BrowserTab.create("three", BrowserLocation(path("/three")))
        val pane = BrowserPane.single(first)
            .openTab(second)
            .openTab(third)
            .closeOtherTabs("one")

        assertEquals(listOf("one"), pane.tabs.map { it.id })
        assertEquals("one", pane.activeTabId)
        assertEquals("/one", pane.activeTab.currentLocation.path.toString())
    }

    @Test
    fun pinningKeepsPinnedTabsAtFrontAndPreventsCrossBoundaryReordering() {
        val pane = BrowserPane.single(BrowserTab.create("one", BrowserLocation(path("/one"))))
            .openTab(BrowserTab.create("two", BrowserLocation(path("/two"))))
            .openTab(BrowserTab.create("three", BrowserLocation(path("/three"))))
        val pinned = pane.pinTab("two")

        assertEquals(listOf("two", "one", "three"), pinned.tabs.map { it.id })
        assertTrue(pinned.tabs.first().isPinned)
        assertFalse(pinned.canMoveTab("one", 0))
        assertTrue(pinned.canMoveTab("one", 2))
        try {
            pinned.moveTab("one", 0)
            throw AssertionError("Expected pinned boundary to be enforced")
        } catch (_: IllegalArgumentException) {
        }

        val unpinned = pinned.pinTab("two", pinned = false)
        assertEquals(listOf("two", "one", "three"), unpinned.tabs.map { it.id })
        assertFalse(unpinned.tabs.any { it.isPinned })
    }

    @Test
    fun closeOtherTabsRetainsPinnedTabsAndKeepsRequestedTabActive() {
        val pane = BrowserPane.single(BrowserTab.create("pinned", BrowserLocation(path("/pinned"))))
            .pinTab("pinned")
            .openTab(BrowserTab.create("keep", BrowserLocation(path("/keep"))))
            .openTab(BrowserTab.create("discard", BrowserLocation(path("/discard"))))

        val result = pane.closeOtherTabs("keep")
        assertEquals(listOf("pinned", "keep"), result.tabs.map { it.id })
        assertEquals("keep", result.activeTabId)
    }

    @Test
    fun paneEnforcesPracticalTabLimit() {
        var pane = BrowserPane.single(
            BrowserTab.create("tab-0", BrowserLocation(path("/folder-0")))
        )
        for (index in 1 until BrowserPane.MAX_TABS) {
            pane = pane.openTab(
                BrowserTab.create("tab-$index", BrowserLocation(path("/folder-$index"))),
                activate = false
            )
        }

        assertFalse(pane.canOpenTab)
        assertEquals(BrowserPane.MAX_TABS, pane.tabs.size)
    }

    @Test
    fun paneTransferPolicyRejectsSelfAndDescendantDestinations() {
        val source = path("/storage/photos")
        assertFalse(CrossPaneTransferPolicy.isValidTarget(listOf(source), source))
        assertFalse(CrossPaneTransferPolicy.isValidTarget(
            listOf(source), path("/storage/photos/2026")
        ))
        assertTrue(CrossPaneTransferPolicy.isValidTarget(
            listOf(source), path("/storage/archive")
        ))
        assertFalse(CrossPaneTransferPolicy.isValidTarget(emptyList(), path("/storage/archive")))
    }

    @Test
    fun workspaceTracksActivePaneAndFallsBackToPrimaryWhenSecondaryCloses() {
        val primaryTab = BrowserTab.create("primary-tab", BrowserLocation(path("/primary")))
        val secondaryTab = BrowserTab.create("secondary-tab", BrowserLocation(path("/secondary")))
        val single = BrowserWorkspace.single(primaryTab)
        val split = single.openSecondaryPane(BrowserPane.single(secondaryTab))

        assertEquals(BrowserPaneId.SECONDARY, split.activePane)
        assertEquals("/secondary", split.pane(split.activePane)!!.activeTab.currentLocation.path.toString())
        assertEquals(BrowserWorkspace.CURRENT_STATE_VERSION, split.stateVersion)

        val independent = split.updatePane(BrowserPaneId.SECONDARY) { pane ->
            pane.updateTab(pane.activeTab.navigateTo(BrowserLocation(path("/secondary/child"))))
        }
        assertEquals("/primary", independent.primaryPane.activeTab.currentLocation.path.toString())
        assertEquals("/secondary/child", independent.secondaryPane!!.activeTab.currentLocation.path.toString())

        val swapped = split.swapPanes()
        assertEquals("/secondary", swapped.primaryPane.activeTab.currentLocation.path.toString())
        assertEquals("/primary", swapped.secondaryPane!!.activeTab.currentLocation.path.toString())
        assertEquals(BrowserPaneId.PRIMARY, swapped.activePane)

        val collapsed = split.closeSecondaryPane()
        assertEquals(BrowserPaneId.PRIMARY, collapsed.activePane)
        assertNull(collapsed.secondaryPane)
        assertEquals("/primary", collapsed.primaryPane.activeTab.currentLocation.path.toString())
    }

    @Test
    fun duplicateTabGetsNewIdentityAndDoesNotCarrySelection() {
        val source = BrowserTab.create("source", BrowserLocation(path("/folder")))
            .copy(selectedPaths = listOf(path("/folder/item")))
        val duplicate = source.duplicate("copy")

        assertEquals("copy", duplicate.id)
        assertEquals("/folder", duplicate.currentLocation.path.toString())
        assertTrue(duplicate.selectedPaths.isEmpty())
        assertEquals(listOf("/folder/item"), source.selectedPaths.map { it.toString() })
    }

    private fun paths(tab: BrowserTab) = tab.history.map { it.path.toString() }

    private class TestParcelable : Parcelable {
        override fun describeContents(): Int = 0
        override fun writeToParcel(dest: Parcel, flags: Int) = Unit
    }

    private fun path(value: String): Path {
        val normalized = "/" + value.split('/').filter { it.isNotEmpty() }.joinToString("/")
        return Proxy.newProxyInstance(
            Path::class.java.classLoader,
            arrayOf(Path::class.java)
        ) { _, method, args ->
            when (method.name) {
                "toString" -> normalized
                "hashCode" -> normalized.hashCode()
                "equals" -> args?.firstOrNull()?.toString() == normalized
                "startsWith" -> {
                    val other = args?.firstOrNull()?.toString() ?: return@newProxyInstance false
                    normalized == other || normalized.startsWith(
                        if (other == "/") "/" else "$other/"
                    )
                }
                "getParent" -> {
                    if (normalized == "/") {
                        null
                    } else {
                        val parent = normalized.substringBeforeLast('/', "")
                        path(if (parent.isEmpty()) "/" else parent)
                    }
                }
                else -> error("Unexpected Path method: ${method.name}")
            }
        } as Path
    }
}
