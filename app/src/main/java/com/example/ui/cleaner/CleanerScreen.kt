package com.example.ui.cleaner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FormatUtils
import com.example.ui.components.JellyButton
import com.example.ui.components.JellyButtonStyle
import com.example.ui.components.JellyDialog
import com.example.ui.components.JellySurface
import com.example.ui.components.JellyToggle
import com.example.ui.components.ProgressRing
import com.example.ui.components.jellyClick
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors

@Composable
fun CleanerScreen(
    viewModel: CleanerViewModel,
    onCleaned: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalFrostColors.current
    var showConfirmClean by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            item(key = "cleaner_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cleaner",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.onSurface
                    )
                    JellySurface(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .jellyClick { if (!state.isScanning) viewModel.startScan() },
                        shape = FrostRadii.Pill,
                        elevation = 6.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isScanning) Icons.Rounded.Refresh else Icons.Rounded.VerifiedUser,
                                contentDescription = "Safe scan",
                                tint = colors.mint,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Safe scan",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.mint
                            )
                        }
                    }
                }
            }

            // Reclaimed Success Card
            if (state.lastReclaimedBytes != null) {
                item(key = "reclaimed_banner") {
                    JellySurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = FrostRadii.ExtraLarge,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.mint.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.mint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cleanup complete",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.mint
                                )
                                Text(
                                    text = "Reclaimed ${FormatUtils.formatSize(state.lastReclaimedBytes ?: 0L)} (${FormatUtils.formatCount(state.lastReclaimedCount, "item", "items")})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Hero Junk Card (matches cleaner.html)
            item(key = "cleaner_hero") {
                JellySurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FrostRadii.ExtraLarge,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (state.isScanning) "Scanning storage..." else "Ready to reclaim",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accentLight
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatSize(state.scanResult.totalBytes),
                                        style = MaterialTheme.typography.displayMedium,
                                        color = colors.onSurface
                                    )
                                    Text(
                                        text = "junk",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 3.dp)
                                    )
                                }
                                Text(
                                    text = if (state.isScanning) {
                                        state.scanStatus
                                    } else {
                                        "4 categories scanned · 0 personal files"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }

                            ProgressRing(percent = state.cacheSharePercent, size = 80.dp)
                        }

                        if (state.isScanning) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { state.scanProgress },
                                    modifier = Modifier.weight(1f).clip(FrostRadii.Pill),
                                    color = colors.accent,
                                    trackColor = colors.surfaceHigh
                                )
                                Text(
                                    text = "Cancel",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.accent,
                                    modifier = Modifier
                                        .clip(FrostRadii.Pill)
                                        .jellyClick { viewModel.cancelScan() }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Four Toggle Rows
            item(key = "cleaner_categories") {
                val r = state.scanResult
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CleanerCategoryRow(
                        title = "Cache",
                        subtitle = "${FormatUtils.formatSize(r.cacheBytes)} · ${FormatUtils.formatCount(r.cacheItems.size, "temp file", "temp files")}",
                        icon = Icons.Rounded.Cached,
                        checked = state.cleanCache,
                        onCheckedChange = viewModel::toggleCache,
                        testTag = "cleaner_toggle_cache"
                    )
                    CleanerCategoryRow(
                        title = "Duplicate photos",
                        subtitle = "${FormatUtils.formatSize(r.duplicateBytes)} · ${FormatUtils.formatCount(r.duplicatePhotos.size, "copy", "copies")}",
                        icon = Icons.Rounded.PhotoLibrary,
                        checked = state.cleanDuplicates,
                        onCheckedChange = viewModel::toggleDuplicates,
                        testTag = "cleaner_toggle_duplicates"
                    )
                    CleanerCategoryRow(
                        title = "Old APKs",
                        subtitle = "${FormatUtils.formatSize(r.oldApkBytes)} · ${FormatUtils.formatCount(r.oldApks.size, "installer", "installers")}",
                        icon = Icons.Rounded.Android,
                        checked = state.cleanOldApks,
                        onCheckedChange = viewModel::toggleOldApks,
                        testTag = "cleaner_toggle_apks"
                    )
                    CleanerCategoryRow(
                        title = "Empty folders",
                        subtitle = FormatUtils.formatCount(r.emptyFolders.size, "directory", "directories"),
                        icon = Icons.Rounded.FolderOff,
                        checked = state.cleanEmptyFolders,
                        onCheckedChange = viewModel::toggleEmptyFolders,
                        testTag = "cleaner_toggle_empty"
                    )
                }
            }

            // Large Accent Clean Now Pill
            item(key = "clean_cta") {
                val canClean = !state.isScanning && !state.isCleaning && state.selectedItemCount > 0
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    JellyButton(
                        onClick = { showConfirmClean = true },
                        style = JellyButtonStyle.Accent,
                        enabled = canClean,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cleaner_clean_now_button")
                    ) {
                        val activeContent = if (colors.isDark) colors.onAccent else Color.White
                        if (state.isCleaning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = activeContent
                            )
                            Text(
                                text = "Cleaning...",
                                style = MaterialTheme.typography.labelLarge,
                                color = activeContent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoFixHigh,
                                contentDescription = null,
                                tint = activeContent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (state.selectedBytes > 0L) {
                                    "Clean now · ${FormatUtils.formatSize(state.selectedBytes)}"
                                } else if (state.selectedItemCount > 0) {
                                    "Clean now · ${FormatUtils.formatCount(state.selectedItemCount, "item", "items")}"
                                } else {
                                    "Storage is clean"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = activeContent
                            )
                        }
                    }

                    if (!state.isScanning && !state.isCleaning) {
                        JellyButton(
                            onClick = { viewModel.startScan() },
                            style = JellyButtonStyle.Glass,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cleaner_rescan_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Rescan storage",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfirmClean) {
        JellyDialog(
            title = "Clean selected junk?",
            highlightedLead = FormatUtils.formatCount(state.selectedItemCount, "item", "items"),
            bodyText = "(${FormatUtils.formatSize(state.selectedBytes)}) from your toggled categories will be permanently removed. Personal folders are untouched.",
            confirmLabel = "Clean now",
            cancelLabel = "Cancel",
            icon = Icons.Rounded.AutoFixHigh,
            onDismiss = { showConfirmClean = false },
            onConfirm = {
                showConfirmClean = false
                viewModel.cleanSelected { count, bytes ->
                    onCleaned()
                    onShowMessage("Reclaimed ${FormatUtils.formatSize(bytes)} ($count items)")
                }
            }
        )
    }
}

@Composable
private fun CleanerCategoryRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = LocalFrostColors.current
    JellySurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(FrostRadii.ExtraLarge)
            .jellyClick { onCheckedChange(!checked) }
            .testTag(testTag),
        shape = FrostRadii.ExtraLarge,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (checked) colors.accent.copy(alpha = 0.20f) else colors.surfaceHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (checked) colors.accent else colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            JellyToggle(
                checked = checked,
                onCheckedChange = onCheckedChange,
                contentDescription = "Toggle $title"
            )
        }
    }
}
