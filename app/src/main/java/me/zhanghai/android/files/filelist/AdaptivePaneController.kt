/*
 * Copyright (c) 2026 Mixterial contributors.
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package me.zhanghai.android.files.filelist

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.text.TextUtils
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.setPadding
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java8.nio.file.Path
import me.zhanghai.android.files.R
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.filelist.FileSortOptions.By
import me.zhanghai.android.files.filelist.FileSortOptions.Order
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.util.Failure
import me.zhanghai.android.files.util.Success
import me.zhanghai.android.files.util.valueCompat

/** A lightweight, independently restorable listing pane embedded in the adaptive browser. */
internal class AdaptivePaneController(
    private val context: Context,
    fragment: androidx.fragment.app.Fragment,
    private val onPaneChanged: (BrowserPane) -> Unit,
    private val onOpenFile: (FileItem) -> Unit,
    private val onTransferRequested: (move: Boolean) -> Unit
) : FileListAdapter.Listener {
    private val viewModel = ViewModelProvider(fragment).get(
        VIEW_MODEL_KEY, FileListViewModel::class.java
    )
    private var isPaneSyncEnabled = false
    private var latestPane: BrowserPane? = null
    private val layoutManager = GridLayoutManager(context, 1)
    private val adapter = FileListAdapter(this).apply {
        isContextMenuEnabled = false
        viewType = FileViewType.LIST
        sortOptions = FileSortOptions(By.NAME, Order.ASCENDING, isDirectoriesFirst = true)
        nameEllipsize = TextUtils.TruncateAt.END
    }
    private val pathText = TextView(context).apply {
        textSize = 14f
        maxLines = 2
        gravity = Gravity.CENTER_VERTICAL
        val padding = (12 * context.resources.displayMetrics.density).toInt()
        setPadding(padding, padding / 2, padding, padding / 2)
    }
    private val backButton = Button(context).apply { text = context.getString(R.string.file_list_action_browser_back) }
    private val upButton = Button(context).apply { text = context.getString(R.string.file_list_action_navigate_up) }
    private val copyButton = Button(context).apply { text = context.getString(R.string.file_list_action_copy_between_panes) }
    private val moveButton = Button(context).apply { text = context.getString(R.string.file_list_action_move_between_panes) }
    val root: View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val navigation = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(backButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(upButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            val transfers = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                addView(copyButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(moveButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            addView(pathText, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            addView(navigation, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            addView(transfers, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        addView(header, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val recyclerView = RecyclerView(context).apply {
            layoutManager = this@AdaptivePaneController.layoutManager
            adapter = this@AdaptivePaneController.adapter
            setHasFixedSize(true)
        }
        addView(recyclerView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
    }

    val currentPath: Path
        get() = viewModel.currentPath

    val selectedFiles: FileItemSet
        get() = viewModel.selectedFiles

    init {
        backButton.setOnClickListener {
            viewModel.navigateBackInTab(layoutManager.onSaveInstanceState() ?: Bundle())
        }
        upButton.setOnClickListener { viewModel.navigateUp() }
        copyButton.setOnClickListener { onTransferRequested(false) }
        moveButton.setOnClickListener { onTransferRequested(true) }
        viewModel.currentPathLiveData.observe(fragment.viewLifecycleOwner) { path ->
            pathText.text = path.toUserFriendlyString()
        }
        viewModel.fileListLiveData.observe(fragment.viewLifecycleOwner) { stateful ->
            updateFiles(stateful.value)
            if (stateful is Success) {
                viewModel.restoreSelectedFiles(stateful.value)
                viewModel.pendingState?.let(layoutManager::onRestoreInstanceState)
            }
            if (stateful is Failure) pathText.text = context.getString(
                R.string.file_list_pane_error, viewModel.currentPath.toUserFriendlyString(),
                stateful.throwable.localizedMessage ?: stateful.throwable.javaClass.simpleName
            )
        }
        Settings.FILE_LIST_SHOW_HIDDEN_FILES.observe(fragment.viewLifecycleOwner) {
            updateFiles(viewModel.fileListStateful.value)
        }
        viewModel.selectedFilesLiveData.observe(fragment.viewLifecycleOwner) {
            adapter.replaceSelectedFiles(it)
        }
        viewModel.viewTypeLiveData.observe(fragment.viewLifecycleOwner) { adapter.viewType = FileViewType.LIST }
        viewModel.sortOptionsLiveData.observe(fragment.viewLifecycleOwner) { adapter.sortOptions = it }
        viewModel.browserWorkspaceLiveData.observe(fragment.viewLifecycleOwner) { workspace ->
            latestPane = workspace?.primaryPane
            if (isPaneSyncEnabled) latestPane?.let(onPaneChanged)
            val tab = workspace?.primaryPane?.activeTab
            backButton.isEnabled = tab?.currentIndex?.let { it > 0 } == true
        }
        viewModel.breadcrumbLiveData.observe(fragment.viewLifecycleOwner) {
            upButton.isEnabled = viewModel.canNavigateUpBreadcrumb
        }
        viewModel.applyPendingLocationPreferences()
    }

    private fun updateFiles(files: List<FileItem>?) {
        if (files == null) {
            adapter.clear()
            return
        }
        val visibleFiles = if (Settings.FILE_LIST_SHOW_HIDDEN_FILES.valueCompat) {
            files
        } else {
            files.filterNot { it.isHidden }
        }
        adapter.replaceListAndIsSearching(visibleFiles, viewModel.searchState.isSearching)
    }

    fun restorePane(pane: BrowserPane) {
        if (!viewModel.hasTrail) {
            viewModel.restoreBrowserWorkspace(BrowserWorkspace(primaryPane = pane))
        } else if (viewModel.browserWorkspace?.primaryPane != pane) {
            viewModel.restoreBrowserWorkspace(BrowserWorkspace(primaryPane = pane))
        }
    }

    fun enablePaneSync() {
        isPaneSyncEnabled = true
        latestPane?.let(onPaneChanged)
    }

    fun resetTo(path: Path) {
        if (viewModel.hasTrail) {
            viewModel.navigateTo(layoutManager.onSaveInstanceState() ?: Bundle(), path)
        } else {
            viewModel.resetTo(path)
        }
    }

    fun snapshot(): BrowserPane? = viewModel.snapshotBrowserWorkspace(
        layoutManager.onSaveInstanceState()
    )?.primaryPane

    fun reload() = viewModel.reload()

    fun clearSelection() = viewModel.clearSelectedFiles()

    override fun clearSelectedFiles() = viewModel.clearSelectedFiles()
    override fun selectFile(file: FileItem, selected: Boolean) = viewModel.selectFile(file, selected)
    override fun selectFiles(files: FileItemSet, selected: Boolean) = viewModel.selectFiles(files, selected)

    override fun openFile(file: FileItem) {
        if (file.isListable) {
            viewModel.navigateTo(layoutManager.onSaveInstanceState() ?: Bundle(), file.listablePath)
        } else {
            onOpenFile(file)
        }
    }

    // Context actions are intentionally hidden in this secondary listing. File operations are
    // routed through the primary browser's existing actions or the explicit cross-pane controls.
    override fun openFileWith(file: FileItem) = onOpenFile(file)
    override fun cutFile(file: FileItem) = Unit
    override fun copyFile(file: FileItem) = Unit
    override fun confirmDeleteFile(file: FileItem) = Unit
    override fun showRenameFileDialog(file: FileItem) = Unit
    override fun extractFile(file: FileItem) = Unit
    override fun showCreateArchiveDialog(file: FileItem) = Unit
    override fun shareFile(file: FileItem) = Unit
    override fun copyPath(file: FileItem) = Unit
    override fun addBookmark(file: FileItem) = Unit
    override fun createShortcut(file: FileItem) = Unit
    override fun showPropertiesDialog(file: FileItem) = Unit

    companion object {
        private const val VIEW_MODEL_KEY = "mixterial.adaptive.secondary.pane"
    }
}
