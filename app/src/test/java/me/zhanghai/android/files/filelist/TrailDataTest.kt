/*
 * Copyright (c) 2026 Mixterial contributors.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package me.zhanghai.android.files.filelist

import android.os.Parcel
import android.os.Parcelable
import java.lang.reflect.Proxy
import java8.nio.file.Path
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class TrailDataTest {
    @Test
    fun navigatingToDescendantKeepsParentScrollState() {
        val parentScrollState = TestParcelable()
        val trail = TrailData.of(path("/root"))

        val atChild = trail.navigateTo(parentScrollState, path("/root/child"))
        assertEquals(listOf("/", "/root", "/root/child"), atChild.trail.map { it.toString() })

        val backAtParent = atChild.navigateUp()!!
        assertEquals("/root", backAtParent.currentPath.toString())
        assertSame(parentScrollState, backAtParent.pendingState)
        assertNull(backAtParent.pendingState)
    }

    @Test
    fun navigatingToAncestorRetainsDescendantAndItsScrollState() {
        val childScrollState = TestParcelable()
        val atChild = TrailData.of(path("/root/child"))

        val atParent = atChild.navigateTo(childScrollState, path("/root"))
        assertEquals("/root", atParent.currentPath.toString())

        val restoredChild = atParent.navigateTo(TestParcelable(), path("/root/child"))
        assertEquals("/root/child", restoredChild.currentPath.toString())
        assertSame(childScrollState, restoredChild.pendingState)
    }

    @Test
    fun navigatingToSiblingReplacesTheOldBreadcrumbBranch() {
        val trail = TrailData.of(path("/root/first/child"))

        val atSibling = trail.navigateTo(TestParcelable(), path("/root/second"))

        assertEquals(listOf("/", "/root", "/root/second"), atSibling.trail.map { it.toString() })
        assertEquals("/root", atSibling.navigateUp()!!.currentPath.toString())
    }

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
