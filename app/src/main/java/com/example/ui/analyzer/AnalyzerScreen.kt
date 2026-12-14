package com.example.ui.analyzer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FileEntry
import com.example.data.FormatUtils
import com.example.ui.components.DonutSlice
import com.example.ui.components.FileRow
import com.example.ui.components.JellyIconButton
import com.example.ui.components.JellySurface
import com.example.ui.components.StorageDonutChart
import com.example.ui.components.rememberFrostImageLoader
import com.example.ui.theme.CategoryAmber
import com.example.ui.theme.CategoryGold
import com.example.ui.theme.CategoryGraphite
import com.example.ui.theme.CategoryLavender
import com.example.ui.theme.CategoryMint
import com.example.ui.theme.CategoryOcean
import com.example.ui.theme.FrostMonoSmall
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors

@Composable
fun AnalyzerScreen(
    viewModel: AnalyzerViewModel,
    onBack: () -> Unit,
    onOpenFile: (FileEntry) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalFrostColors.current
    val imageLoader = rememberFrostImageLoader()
    val b = state.breakdown

    val slices = listOf(
        DonutSlice("Images", b.imagesBytes, CategoryAmber),
        DonutSlice("Videos", b.videosBytes, CategoryGold),
        DonutSlice("Audio", b.audioBytes, CategoryMint),
        DonutSlice("Docs", b.docsBytes, CategoryOcean),
        DonutSlice("APKs", b.apksBytes, CategoryLavender),
        DonutSlice("Other", b.otherBytes, CategoryGraphite)
    )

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
            // Contextual Header
            item(key = "analyzer_header") {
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
                            onClick = onBack,
                            contentDescription = "Back to My Storage",
                            size = 48.dp,
                            modifier = Modifier.testTag("analyzer_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "Storage Analyzer",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        JellySurface(
                            shape = FrostRadii.Pill,
                            elevation = 4.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = FormatUtils.formatSize(b.usedBytes),
                                style = FrostMonoSmall,
                                color = colors.accentLight
                            )
                        }
                        JellyIconButton(
                            onClick = { viewModel.refresh(force = true) },
                            contentDescription = "Refresh storage scan",
                            size = 42.dp
                        ) {
                            if (state.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Donut Chart Panel
            item(key = "donut_card") {
                JellySurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = FrostRadii.ExtraLarge,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        StorageDonutChart(
                            slices = slices,
                            usedPercent = b.usedPercent,
                            totalLabel = "of ${FormatUtils.formatSize(b.totalBytes)}"
                        )

                        // 2-Column Category Legend Pills
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            slices.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { slice ->
                                        CategoryLegendPill(
                                            label = slice.label,
                                            sizeText = FormatUtils.formatSize(slice.bytes),
                                            dotColor = slice.color,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Largest Files Section
            item(key = "largest_header") {
                Text(
                    text = "Largest files",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onSurface
                )
            }

            if (b.largestFiles.isEmpty()) {
                item(key = "largest_empty") {
                    JellySurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = FrostRadii.ExtraLarge,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Text(
                            text = if (state.isScanning) {
                                "Scanning device storage for large files..."
                            } else {
                                "No accessible files found in shared storage"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(b.largestFiles, key = { _, item -> item.path }) { index, file ->
                    FileRow(
                        entry = file,
                        subtitle = "${file.parentName} · ${FormatUtils.formatTimestamp(file.lastModifiedMillis)}",
                        accentSizeBadge = index == 0,
                        imageLoader = imageLoader,
                        onClick = { onOpenFile(file) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryLegendPill(
    label: String,
    sizeText: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    JellySurface(
        modifier = modifier,
        shape = FrostRadii.Pill,
        elevation = 4.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface
                )
            }
            Text(
                text = sizeText,
                style = FrostMonoSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}
