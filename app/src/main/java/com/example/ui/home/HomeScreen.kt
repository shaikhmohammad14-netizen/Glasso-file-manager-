package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FileEntry
import com.example.data.FolderSummary
import com.example.data.FormatUtils
import com.example.data.StatFilter
import com.example.data.StorageVolumeType
import com.example.ui.components.ActivityLineChart
import com.example.ui.components.FileRow
import com.example.ui.components.JellyAccentSurface
import com.example.ui.components.JellyButton
import com.example.ui.components.JellyButtonStyle
import com.example.ui.components.JellyIconButton
import com.example.ui.components.JellySurface
import com.example.ui.components.JellyToggle
import com.example.ui.components.ProgressRing
import com.example.ui.components.StorageCard
import com.example.ui.components.jellyClick
import com.example.ui.components.rememberFrostImageLoader
import com.example.ui.theme.FrostMonoSmall
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    hasStoragePermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenFolder: (String, Boolean) -> Unit,
    onOpenDocs: () -> Unit,
    onOpenCleaner: () -> Unit,
    onSendFiles: () -> Unit,
    onOpenCloudDrive: () -> Unit,
    onOpenFile: (FileEntry) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalFrostColors.current
    val imageLoader = rememberFrostImageLoader()

    var showFilterMenu by remember { mutableStateOf(false) }
    var showGoalsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(hasStoragePermission) {
        viewModel.refresh()
    }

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
            // Top Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "My Storage",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        JellyIconButton(
                            onClick = {
                                viewModel.toggleLightDark(colors.isDark) { nowDark ->
                                    onShowMessage(if (nowDark) "Dark mode enabled" else "Light mode enabled")
                                }
                            },
                            contentDescription = if (colors.isDark) "Switch to light mode" else "Switch to dark mode",
                            size = 46.dp,
                            modifier = Modifier.testTag("home_appearance_toggle")
                        ) {
                            Icon(
                                imageVector = if (colors.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        JellyIconButton(
                            onClick = onOpenSearch,
                            contentDescription = "Search storage",
                            size = 46.dp,
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        // Glossy theme-cycle avatar orb
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .testTag("home_theme_avatar")
                                .clip(CircleShape)
                                .background(Brush.linearGradient(colors.cardGradient))
                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .jellyClick {
                                    viewModel.cycleTheme { next ->
                                        onShowMessage("${next.displayName} theme active")
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = "Cycle Frost color theme",
                                tint = if (colors.isDark) colors.onAccent else Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }

            // Optional inline storage permission prompt if user deferred
            if (!hasStoragePermission) {
                item(key = "perm_banner") {
                    JellySurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(FrostRadii.ExtraLarge)
                            .jellyClick(onClick = onRequestPermission),
                        shape = FrostRadii.ExtraLarge,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Limited storage view",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "Tap to allow full device file access",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            JellyAccentSurface(
                                shape = FrostRadii.Pill,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Allow",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (colors.isDark) colors.onAccent else Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Stats Strip (Total / Used / Free)
            item(key = "stats_strip") {
                val internal = state.internalVolume
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_stats_strip"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatStripPill(
                        label = "Total",
                        value = FormatUtils.formatSize(internal?.totalBytes ?: 0L),
                        icon = Icons.Rounded.Storage,
                        iconTint = colors.accent,
                        onClick = onOpenAnalyzer,
                        modifier = Modifier.weight(1f)
                    )
                    StatStripPill(
                        label = "Used",
                        value = FormatUtils.formatSize(internal?.usedBytes ?: 0L),
                        icon = Icons.Rounded.PieChart,
                        iconTint = colors.accent,
                        onClick = onOpenAnalyzer,
                        modifier = Modifier.weight(1f)
                    )
                    StatStripPill(
                        label = "Free",
                        value = FormatUtils.formatSize(internal?.freeBytes ?: 0L),
                        icon = Icons.Rounded.CheckCircle,
                        iconTint = colors.mint,
                        onClick = onOpenAnalyzer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Swipeable Storage Cards
            if (state.volumes.isNotEmpty()) {
                item(key = "storage_pager") {
                    val pagerState = rememberPagerState(pageCount = { state.volumes.size })
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        contentPadding = PaddingValues(end = 36.dp),
                        pageSpacing = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val vol = state.volumes[page]
                        StorageCard(
                            volume = vol,
                            onClick = {
                                when (vol.type) {
                                    StorageVolumeType.INTERNAL -> onOpenAnalyzer()
                                    StorageVolumeType.SD_CARD -> vol.rootPath?.let { onOpenFolder(it, false) }
                                    StorageVolumeType.CLOUD -> onOpenCloudDrive()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Four Round Quick Actions
            item(key = "quick_actions") {
                val downloadsPath = state.folders.firstOrNull { it.iconKey == "downloads" }?.path
                    ?: android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_DOWNLOADS
                    ).absolutePath

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickActionItem(
                        label = "Send",
                        icon = Icons.Rounded.NorthEast,
                        accent = false,
                        testTag = "quick_send",
                        onClick = onSendFiles,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionItem(
                        label = "Receive",
                        icon = Icons.Rounded.SouthWest,
                        accent = false,
                        testTag = "quick_receive",
                        onClick = { onOpenFolder(downloadsPath, true) },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionItem(
                        label = "Docs",
                        icon = Icons.Rounded.Description,
                        accent = false,
                        testTag = "quick_docs",
                        onClick = onOpenDocs,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionItem(
                        label = "Clean",
                        icon = Icons.Rounded.AutoFixHigh,
                        accent = true,
                        testTag = "quick_clean",
                        onClick = onOpenCleaner,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Folders Horizontal Row
            item(key = "folders_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Folders",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "See all",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(FrostRadii.Pill)
                                .jellyClick {
                                    onOpenFolder(
                                        android.os.Environment.getExternalStorageDirectory().absolutePath,
                                        false
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(state.folders, key = { it.path }) { folder ->
                            FolderTile(
                                folder = folder,
                                onClick = { onOpenFolder(folder.path, false) }
                            )
                        }
                    }
                }
            }

            // Recent Files
            item(key = "recent_header") {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
            }

            if (state.recentFiles.isEmpty()) {
                item(key = "recent_empty") {
                    JellySurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = FrostRadii.ExtraLarge,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No recent files found",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Downloaded and newly saved files appear here automatically",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.recentFiles, key = { it.path }) { file ->
                    FileRow(
                        entry = file,
                        subtitle = "${FormatUtils.formatTimestamp(file.lastModifiedMillis)} · ${file.parentName}",
                        accentSizeBadge = true,
                        imageLoader = imageLoader,
                        onClick = { onOpenFile(file) }
                    )
                }
            }

            // Statistic Bezier Chart Panel
            item(key = "statistic_panel") {
                JellySurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FrostRadii.ExtraLarge,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Statistic",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = "Added vs removed · 6 months",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Box {
                                JellySurface(
                                    modifier = Modifier
                                        .clip(FrostRadii.Pill)
                                        .jellyClick { showFilterMenu = true }
                                        .testTag("stat_filter_button"),
                                    shape = FrostRadii.Pill,
                                    elevation = 4.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = state.statFilter.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = "Filter statistic",
                                            tint = colors.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showFilterMenu,
                                    onDismissRequest = { showFilterMenu = false },
                                    containerColor = colors.surfaceContainer
                                ) {
                                    StatFilter.entries.forEach { f ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = f.label,
                                                    color = if (f == state.statFilter) colors.accent else colors.onSurface
                                                )
                                            },
                                            onClick = {
                                                showFilterMenu = false
                                                viewModel.setStatFilter(f)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Legend
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            LegendDot(color = colors.accent, label = "Added")
                            LegendDot(color = colors.onSurface, label = "Removed")
                        }

                        ActivityLineChart(points = state.chartPoints)
                    }
                }
            }

            // Goals + Cleanup Ring Row
            item(key = "goals_cleanup_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Goals Tile (2/3)
                    JellySurface(
                        modifier = Modifier
                            .weight(2f)
                            .height(152.dp)
                            .clip(FrostRadii.ExtraLarge)
                            .jellyClick { showGoalsSheet = true }
                            .testTag("home_goals_card"),
                        shape = FrostRadii.ExtraLarge,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Goals",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onSurface
                                )
                                Icon(
                                    imageVector = Icons.Rounded.TrackChanges,
                                    contentDescription = "Edit goals",
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                GoalBar(
                                    label = "Free ${state.freeSpaceGoalGb} GB",
                                    percent = state.freeGoalPercent,
                                    barColor = colors.accent,
                                    valueColor = colors.onSurface
                                )
                                GoalBar(
                                    label = "Backup",
                                    percent = state.backupCoveragePercent,
                                    barColor = colors.mint,
                                    valueColor = colors.mint
                                )
                            }
                        }
                    }

                    // Cleanup Ring Tile (1/3)
                    JellySurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(152.dp)
                            .clip(FrostRadii.ExtraLarge)
                            .jellyClick(onClick = onOpenCleaner)
                            .testTag("home_cleanup_tile"),
                        shape = FrostRadii.ExtraLarge,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            ProgressRing(percent = state.cleanupPercent, size = 76.dp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Cleanup",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    // Editable Goals Bottom Sheet
    if (showGoalsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var goalSlider by remember(state.freeSpaceGoalGb) { mutableFloatStateOf(state.freeSpaceGoalGb.toFloat()) }
        var selectedBackupPaths by remember(state.backupFolders) { mutableStateOf(state.backupFolders) }

        ModalBottomSheet(
            onDismissRequest = { showGoalsSheet = false },
            sheetState = sheetState,
            containerColor = colors.surfaceLow,
            contentColor = colors.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Storage goals",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Free space target",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "${goalSlider.roundToInt()} GB",
                            style = FrostMonoSmall,
                            color = colors.accent
                        )
                    }
                    Slider(
                        value = goalSlider,
                        onValueChange = { goalSlider = it },
                        valueRange = 10f..256f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceHigh
                        )
                    )
                }

                Text(
                    text = "Folders tracked for backup",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )

                state.folders.forEach { folder ->
                    val checked = folder.path in selectedBackupPaths
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurface
                            )
                            Text(
                                text = FormatUtils.formatCount(folder.itemCount, "item", "items"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                        JellyToggle(
                            checked = checked,
                            onCheckedChange = { on ->
                                selectedBackupPaths = if (on) selectedBackupPaths + folder.path else selectedBackupPaths - folder.path
                            },
                            contentDescription = "Track ${folder.name} for backup"
                        )
                    }
                }

                JellyButton(
                    onClick = {
                        viewModel.updateGoals(goalSlider.roundToInt(), selectedBackupPaths)
                        showGoalsSheet = false
                        onShowMessage("Storage goals updated")
                    },
                    style = JellyButtonStyle.Accent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Save goals",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (colors.isDark) colors.onAccent else Color.White
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatStripPill(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    JellySurface(
        modifier = modifier
            .clip(FrostRadii.Pill)
            .jellyClick(onClick = onClick),
        shape = FrostRadii.Pill,
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = FrostMonoSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickActionItem(
    label: String,
    icon: ImageVector,
    accent: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        JellyIconButton(
            onClick = onClick,
            contentDescription = label,
            size = 56.dp,
            accent = accent,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accent) (if (colors.isDark) colors.onAccent else Color.White) else colors.accent,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface
        )
    }
}

@Composable
private fun FolderTile(
    folder: FolderSummary,
    onClick: () -> Unit
) {
    val colors = LocalFrostColors.current
    val icon = when (folder.iconKey) {
        "downloads" -> Icons.Rounded.Download
        "pictures" -> Icons.Rounded.Image
        "documents" -> Icons.AutoMirrored.Rounded.Article
        "music" -> Icons.Rounded.MusicNote
        "videos" -> Icons.Rounded.Movie
        else -> Icons.Rounded.Download
    }

    JellySurface(
        modifier = Modifier
            .width(136.dp)
            .clip(FrostRadii.ExtraLarge)
            .jellyClick(onClick = onClick)
            .testTag("folder_tile_${folder.iconKey}"),
        shape = FrostRadii.ExtraLarge,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = folder.name,
                tint = colors.accent,
                modifier = Modifier.size(26.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = FormatUtils.formatCount(folder.itemCount, "item", "items"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val colors = LocalFrostColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun GoalBar(
    label: String,
    percent: Int,
    barColor: Color,
    valueColor: Color
) {
    val colors = LocalFrostColors.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Text(
                text = "$percent%",
                style = FrostMonoSmall,
                color = valueColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(FrostRadii.Pill)
                .background(colors.surfaceHigh)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(FrostRadii.Pill)
                    .background(barColor)
            )
        }
    }
}
