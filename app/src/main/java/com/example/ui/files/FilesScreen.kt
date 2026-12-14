package com.example.ui.files

import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.data.FileEntry
import com.example.data.FormatUtils
import com.example.data.SortOption
import com.example.ui.components.BreadcrumbBar
import com.example.ui.components.BreadcrumbSegment
import com.example.ui.components.FileRow
import com.example.ui.components.GlassSearch
import com.example.ui.components.JellyAccentSurface
import com.example.ui.components.JellyButton
import com.example.ui.components.JellyButtonStyle
import com.example.ui.components.JellyDialog
import com.example.ui.components.JellyIconButton
import com.example.ui.components.JellySurface
import com.example.ui.components.fileIconFor
import com.example.ui.components.isVideoExtension
import com.example.ui.components.isVisualMediaExtension
import com.example.ui.components.jellyClick
import com.example.ui.components.rememberFrostImageLoader
import com.example.ui.theme.FrostMonoSmall
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors
import java.io.File

@Composable
fun FilesScreen(
    viewModel: FilesViewModel,
    autoFocusSearch: Boolean,
    onConsumeAutoFocus: () -> Unit,
    onOpenFile: (FileEntry, List<FileEntry>) -> Unit,
    onShareFiles: (List<FileEntry>) -> Unit,
    onFilesChanged: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalFrostColors.current
    val accentContent = if (colors.isDark) colors.onAccent else Color.White
    val imageLoader = rememberFrostImageLoader()
    val searchFocus = remember { FocusRequester() }

    var showSortMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var quickDeleteTarget by remember { mutableStateOf<FileEntry?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf<FileEntry?>(null) }
    var pickerMode by remember { mutableStateOf<Boolean?>(null) } // false = copy, true = move

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch) {
            runCatching { searchFocus.requestFocus() }
            onConsumeAutoFocus()
        }
    }

    BackHandler(enabled = state.isSelectionMode || state.docsFilterActive || state.searchQuery.isNotEmpty() || state.currentPath != Environment.getExternalStorageDirectory().absolutePath) {
        viewModel.navigateUp()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header (Normal vs Selection Mode)
            if (state.isSelectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JellyIconButton(
                            onClick = { viewModel.clearSelection() },
                            contentDescription = "Clear selection",
                            size = 44.dp,
                            modifier = Modifier.testTag("files_clear_selection")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (state.selectedPaths.isEmpty()) "Select files" else "${state.selectedPaths.size} selected",
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onSurface
                        )
                    }

                    JellySurface(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .jellyClick { viewModel.selectAll() }
                            .testTag("files_select_all"),
                        shape = FrostRadii.Pill,
                        elevation = 4.dp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (state.selectedPaths.size == state.entries.size && state.entries.isNotEmpty()) {
                                "Deselect all"
                            } else "Select all",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.docsFilterActive) "Documents" else "Files",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JellyIconButton(
                            onClick = { viewModel.enterSelectionMode() },
                            contentDescription = "Select files",
                            size = 48.dp,
                            modifier = Modifier.testTag("files_select_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        JellyIconButton(
                            onClick = { viewModel.toggleGridView() },
                            contentDescription = if (state.isGridView) "Switch to list view" else "Switch to grid view",
                            size = 48.dp,
                            modifier = Modifier.testTag("files_view_toggle")
                        ) {
                            Icon(
                                imageVector = if (state.isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Box {
                            JellyIconButton(
                                onClick = { showSortMenu = true },
                                contentDescription = "Sort and filter files",
                                size = 48.dp,
                                modifier = Modifier.testTag("files_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                containerColor = colors.surfaceContainer
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                color = if (option == state.sortOption) colors.accent else colors.onSurface
                                            )
                                        },
                                        trailingIcon = if (option == state.sortOption) {
                                            { Icon(Icons.Rounded.Check, null, tint = colors.accent, modifier = Modifier.size(18.dp)) }
                                        } else null,
                                        onClick = {
                                            showSortMenu = false
                                            viewModel.setSortOption(option)
                                        }
                                    )
                                }
                                HorizontalDivider(color = colors.outlineVariant)
                                DropdownMenuItem(
                                    text = { Text("Folders first", color = colors.onSurface) },
                                    trailingIcon = if (state.foldersFirst) {
                                        { Icon(Icons.Rounded.Check, null, tint = colors.mint, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        showSortMenu = false
                                        viewModel.toggleFoldersFirst()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New folder", color = colors.onSurface) },
                                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, tint = colors.accent) },
                                    onClick = {
                                        showSortMenu = false
                                        showNewFolderDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Glass Search Pill
            GlassSearch(
                query = state.searchQuery,
                onQueryChange = viewModel::onSearchQueryChange,
                focusRequester = searchFocus,
                searchAllStorage = state.searchAllStorage,
                onToggleSearchAll = viewModel::toggleSearchAllStorage
            )

            // Breadcrumbs or Docs Filter Chip
            if (state.docsFilterActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JellyAccentSurface(
                        shape = FrostRadii.Pill,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Filtered: Documents",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentContent
                        )
                    }
                    JellySurface(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .jellyClick { viewModel.clearDocsFilter() },
                        shape = FrostRadii.Pill,
                        elevation = 4.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Show all folders",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            } else {
                val breadcrumbs = remember(state.currentPath) { viewModel.buildBreadcrumbs() }
                BreadcrumbBar(
                    segments = breadcrumbs,
                    onSegmentClick = { seg -> viewModel.openDirectory(seg.path) }
                )
            }

            // Copy / Move active job progress bar
            if (state.jobProgress != null) {
                JellySurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FrostRadii.Large,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = state.jobLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { state.jobProgress ?: 0f },
                            modifier = Modifier.fillMaxWidth().clip(FrostRadii.Pill),
                            color = colors.accent,
                            trackColor = colors.surfaceHigh
                        )
                    }
                }
            }

            // File list / grid
            val bottomContentPadding = if (state.isSelectionMode) 186.dp else 108.dp

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                }
                state.entries.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        JellySurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = FrostRadii.ExtraLarge,
                            contentPadding = PaddingValues(28.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = if (state.searchQuery.isNotBlank()) "No matches found" else "Folder is empty",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = state.errorMessage ?: "Files and folders in this directory appear here",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                state.isGridView -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = bottomContentPadding),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.entries, key = { it.path }) { entry ->
                            val isSelected = entry.path in state.selectedPaths
                            FileGridTile(
                                entry = entry,
                                selected = isSelected,
                                showQuickSelect = state.isSelectionMode,
                                imageLoader = imageLoader,
                                onClick = {
                                    if (state.isSelectionMode) {
                                        viewModel.toggleSelection(entry.path)
                                    } else if (entry.isDirectory) {
                                        viewModel.openDirectory(entry.path)
                                    } else {
                                        onOpenFile(entry, state.entries)
                                    }
                                },
                                onLongClick = { viewModel.toggleSelection(entry.path) },
                                onToggleSelect = { viewModel.toggleSelection(entry.path) },
                                onQuickDelete = { quickDeleteTarget = entry },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = bottomContentPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.entries, key = { it.path }) { entry ->
                            val isSelected = entry.path in state.selectedPaths
                            val subtitle = if (entry.isDirectory) {
                                "${FormatUtils.formatCount(entry.itemCount, "item", "items")} · Folder"
                            } else {
                                "${FormatUtils.formatTimestamp(entry.lastModifiedMillis)} · ${entry.typeLabel}"
                            }
                            FileRow(
                                entry = entry,
                                subtitle = subtitle,
                                selected = isSelected,
                                showQuickSelect = state.isSelectionMode,
                                accentSizeBadge = entry.extension.equals("apk", ignoreCase = true),
                                imageLoader = imageLoader,
                                onClick = {
                                    if (state.isSelectionMode) {
                                        viewModel.toggleSelection(entry.path)
                                    } else if (entry.isDirectory) {
                                        viewModel.openDirectory(entry.path)
                                    } else {
                                        onOpenFile(entry, state.entries)
                                    }
                                },
                                onLongClick = { viewModel.toggleSelection(entry.path) },
                                onToggleSelect = { viewModel.toggleSelection(entry.path) },
                                onQuickDelete = { quickDeleteTarget = entry },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }

        // Floating Action Pill Above Bottom Bar
        AnimatedVisibility(
            visible = state.selectedPaths.isNotEmpty(),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 88.dp)
        ) {
            JellySurface(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .testTag("selection_action_pill"),
                shape = FrostRadii.Pill,
                useBlur = true,
                elevation = 18.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionActionItem(
                        label = "Share",
                        icon = Icons.Rounded.Share,
                        accent = false,
                        enabled = state.selectedEntries.any { !it.isDirectory },
                        onClick = { onShareFiles(state.selectedEntries) }
                    )
                    SelectionActionItem(
                        label = "Rename",
                        icon = Icons.Rounded.Edit,
                        accent = false,
                        enabled = state.selectedPaths.size == 1,
                        onClick = { showRenameDialog = true }
                    )
                    SelectionActionItem(
                        label = "Copy",
                        icon = Icons.Rounded.ContentCopy,
                        accent = false,
                        enabled = state.selectedPaths.isNotEmpty(),
                        onClick = { pickerMode = false }
                    )
                    SelectionActionItem(
                        label = "Delete",
                        icon = Icons.Rounded.Delete,
                        accent = true,
                        enabled = state.selectedPaths.isNotEmpty(),
                        onClick = { showDeleteDialog = true }
                    )
                    Box {
                        SelectionActionItem(
                            label = "More",
                            icon = Icons.Rounded.MoreVert,
                            accent = false,
                            enabled = state.selectedPaths.isNotEmpty(),
                            onClick = { showOverflowMenu = true }
                        )
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = colors.surfaceContainer
                        ) {
                            DropdownMenuItem(
                                text = { Text("Move to...", color = colors.onSurface) },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.DriveFileMove, null, tint = colors.accent) },
                                onClick = {
                                    showOverflowMenu = false
                                    pickerMode = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move to Vault", color = colors.onSurface) },
                                leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = colors.mint) },
                                onClick = {
                                    showOverflowMenu = false
                                    viewModel.moveSelectedToVault { msg ->
                                        onFilesChanged()
                                        onShowMessage(msg)
                                    }
                                }
                            )
                            if (state.selectedEntries.size == 1) {
                                DropdownMenuItem(
                                    text = { Text("Details", color = colors.onSurface) },
                                    leadingIcon = { Icon(Icons.Rounded.Info, null, tint = colors.onSurfaceVariant) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDetailsDialog = state.selectedEntries.first()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Single-Item Delete Confirmation Dialog
    quickDeleteTarget?.let { target ->
        val sizeText = if (target.isDirectory) {
            FormatUtils.formatCount(target.itemCount, "item", "items")
        } else {
            FormatUtils.formatSize(target.sizeBytes)
        }
        JellyDialog(
            title = if (target.isDirectory) "Delete folder?" else "Delete file?",
            highlightedLead = target.name,
            bodyText = "($sizeText) will be permanently deleted from ${target.parentName}. This cannot be undone.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { quickDeleteTarget = null },
            onConfirm = {
                quickDeleteTarget = null
                viewModel.deleteSingle(target) { msg ->
                    onFilesChanged()
                    onShowMessage(msg)
                }
            }
        )
    }

    // Batch Delete Confirmation Dialog
    if (showDeleteDialog) {
        val selected = state.selectedEntries
        val totalSize = FormatUtils.formatSize(selected.sumOf { it.sizeBytes })
        val isSingle = selected.size == 1
        val lead = if (isSingle) selected.first().name else "${selected.size} items"
        val body = if (isSingle) {
            "($totalSize) will be permanently deleted from ${selected.first().parentName}. This cannot be undone."
        } else {
            "($totalSize total) will be permanently deleted. This cannot be undone."
        }

        JellyDialog(
            title = if (isSingle) "Delete file?" else "Delete files?",
            highlightedLead = lead,
            bodyText = body,
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                viewModel.deleteSelected { msg ->
                    onFilesChanged()
                    onShowMessage(msg)
                }
            }
        )
    }

    // Rename Dialog
    if (showRenameDialog) {
        val target = state.selectedEntries.firstOrNull()
        if (target != null) {
            TextInputJellyDialog(
                title = "Rename item",
                initialValue = target.name,
                confirmLabel = "Rename",
                onDismiss = { showRenameDialog = false },
                onConfirm = { newName ->
                    showRenameDialog = false
                    viewModel.renameSelected(newName) { msg ->
                        onFilesChanged()
                        onShowMessage(msg)
                    }
                }
            )
        }
    }

    // New Folder Dialog
    if (showNewFolderDialog) {
        TextInputJellyDialog(
            title = "New folder",
            initialValue = "",
            placeholder = "Folder name",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = { name ->
                showNewFolderDialog = false
                viewModel.createFolder(name) { msg ->
                    onFilesChanged()
                    onShowMessage(msg)
                }
            }
        )
    }

    // Destination Picker for Copy / Move
    val isMove = pickerMode
    if (isMove != null) {
        DestinationPickerDialog(
            title = if (isMove) "Move to folder" else "Copy to folder",
            confirmLabel = if (isMove) "Move here" else "Copy here",
            initialPath = state.currentPath,
            loadFolders = { path -> viewModel.listFoldersForPicker(path) },
            onDismiss = { pickerMode = null },
            onConfirm = { destPath ->
                pickerMode = null
                viewModel.copyOrMoveSelected(destPath, move = isMove) { msg ->
                    onFilesChanged()
                    onShowMessage(msg)
                }
            }
        )
    }

    // Details Dialog
    showDetailsDialog?.let { detailEntry ->
        JellyDialog(
            title = "File details",
            highlightedLead = detailEntry.name,
            bodyText = "\nType: ${detailEntry.typeLabel} (${detailEntry.mimeType})\nSize: ${FormatUtils.formatSize(detailEntry.sizeBytes)}\nModified: ${FormatUtils.formatTimestamp(detailEntry.lastModifiedMillis)}\nPath: ${detailEntry.path}",
            confirmLabel = "Close",
            cancelLabel = "Share",
            icon = Icons.Rounded.Info,
            onDismiss = {
                showDetailsDialog = null
                if (!detailEntry.isDirectory) onShareFiles(listOf(detailEntry))
            },
            onConfirm = { showDetailsDialog = null }
        )
    }
}

@Composable
private fun SelectionActionItem(
    label: String,
    icon: ImageVector,
    accent: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalFrostColors.current
    val activeContent = if (colors.isDark) colors.onAccent else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(FrostRadii.Medium)
            .jellyClick(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        if (accent) {
            JellyAccentSurface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = activeContent,
                    modifier = Modifier.size(20.dp).align(Alignment.Center)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh.copy(alpha = if (enabled) 0.85f else 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) colors.onSurface else colors.outline,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) colors.accent else if (enabled) colors.onSurface else colors.outline
        )
    }
}

@Composable
private fun FileGridTile(
    entry: FileEntry,
    selected: Boolean,
    showQuickSelect: Boolean,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onQuickDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    val context = LocalContext.current
    val activeContent = if (colors.isDark) colors.onAccent else Color.White
    val isVisualMedia = !entry.isDirectory && isVisualMediaExtension(entry.extension)
    val isVideo = !entry.isDirectory && isVideoExtension(entry.extension)

    JellySurface(
        modifier = modifier
            .fillMaxWidth()
            .clip(FrostRadii.ExtraLarge)
            .jellyClick(onLongClick = onLongClick, onClick = onClick),
        shape = FrostRadii.ExtraLarge,
        selected = selected,
        useBlur = false,
        elevation = if (colors.isDark) 0.dp else 3.dp,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Preview Area: Full-bleed Coil thumbnail for media, or styled icon box for folders/docs
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.22f)
                    .clip(FrostRadii.Large)
                    .background(colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                if (isVisualMedia) {
                    val req = remember(entry.path, entry.lastModifiedMillis) {
                        ImageRequest.Builder(context)
                            .data(File(entry.path))
                            .size(360)
                            .memoryCacheKey("grid_${entry.path}_${entry.lastModifiedMillis}")
                            .videoFrameMillis(1000L)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        imageLoader = imageLoader,
                        contentDescription = entry.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isVideo) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = fileIconFor(entry),
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Top-left front Quick Select circle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) colors.accent
                            else Color.Black.copy(alpha = if (isVisualMedia) 0.45f else 0.22f)
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (selected) colors.accentLight
                            else if (showQuickSelect) colors.accent
                            else Color.White.copy(alpha = 0.65f),
                            shape = CircleShape
                        )
                        .jellyClick(onClick = onToggleSelect),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = activeContent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Top-right front Quick Delete button
                if (!selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = if (isVisualMedia) 0.48f else 0.25f))
                            .jellyClick(onClick = onQuickDelete),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${entry.name}",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Bottom-right size pill on preview
                if (!entry.isDirectory) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(FrostRadii.Pill)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = FormatUtils.formatSize(entry.sizeBytes),
                            style = FrostMonoSmall,
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (entry.isDirectory) {
                        FormatUtils.formatCount(entry.itemCount, "item", "items")
                    } else {
                        entry.typeLabel
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TextInputJellyDialog(
    title: String,
    initialValue: String,
    placeholder: String = "Enter name",
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = LocalFrostColors.current
    var text by remember(initialValue) { mutableStateOf(initialValue) }

    Dialog(onDismissRequest = onDismiss) {
        JellySurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FrostRadii.ExtraLarge,
            useBlur = true,
            elevation = 24.dp,
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    placeholder = { Text(placeholder, color = colors.onSurfaceVariant) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.outlineVariant,
                        focusedTextColor = colors.onSurface,
                        unfocusedTextColor = colors.onSurface,
                        cursorColor = colors.accent
                    ),
                    shape = FrostRadii.Medium,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    JellyButton(
                        onClick = onDismiss,
                        style = JellyButtonStyle.Glass,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                    }
                    JellyButton(
                        onClick = { onConfirm(text) },
                        style = JellyButtonStyle.Accent,
                        enabled = text.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            confirmLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (colors.isDark) colors.onAccent else Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationPickerDialog(
    title: String,
    confirmLabel: String,
    initialPath: String,
    loadFolders: suspend (String) -> List<FileEntry>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = LocalFrostColors.current
    val internalRoot = Environment.getExternalStorageDirectory().absolutePath
    var currentPath by remember { mutableStateOf(initialPath) }
    var folders by remember { mutableStateOf<List<FileEntry>>(emptyList()) }

    LaunchedEffect(currentPath) {
        folders = loadFolders(currentPath)
    }

    val segments = remember(currentPath) {
        if (!currentPath.startsWith(internalRoot)) {
            listOf(BreadcrumbSegment(File(currentPath).name.ifBlank { "Storage" }, currentPath))
        } else {
            val out = mutableListOf(BreadcrumbSegment("Internal", internalRoot))
            val rel = currentPath.removePrefix(internalRoot).trimStart(File.separatorChar)
            var acc = internalRoot
            rel.split(File.separatorChar).forEach { part ->
                if (part.isNotBlank()) {
                    acc = "$acc${File.separatorChar}$part"
                    out.add(BreadcrumbSegment(part, acc))
                }
            }
            out
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        JellySurface(
            modifier = Modifier.fillMaxWidth(),
            shape = FrostRadii.ExtraLarge,
            elevation = 24.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
                BreadcrumbBar(
                    segments = segments,
                    onSegmentClick = { currentPath = it.path }
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (folders.isEmpty()) {
                        item {
                            Text(
                                text = "No subfolders here",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(folders, key = { it.path }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(FrostRadii.Pill)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), FrostRadii.Pill)
                                    .jellyClick { currentPath = folder.path }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Folder, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    JellyButton(
                        onClick = onDismiss,
                        style = JellyButtonStyle.Glass,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                    }
                    JellyButton(
                        onClick = { onConfirm(currentPath) },
                        style = JellyButtonStyle.Accent,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            confirmLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (colors.isDark) colors.onAccent else Color.White
                        )
                    }
                }
            }
        }
    }
}
