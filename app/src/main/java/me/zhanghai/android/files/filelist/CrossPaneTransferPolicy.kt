/*
 * Copyright (c) 2026 Mixterial contributors.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package me.zhanghai.android.files.filelist

import java8.nio.file.Path

/** Guards cross-pane transfers against empty jobs and recursive self-copy/self-move. */
internal object CrossPaneTransferPolicy {
    fun isValidTarget(sources: List<Path>, targetDirectory: Path): Boolean {
        if (sources.isEmpty()) return false
        return sources.none { source ->
            source == targetDirectory || runCatching {
                targetDirectory.startsWith(source)
            }.getOrDefault(true)
        }
    }
}
