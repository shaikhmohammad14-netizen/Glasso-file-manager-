package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import com.example.data.FileEntry
import com.example.data.FormatUtils
import com.example.data.MonthlyStatPoint
import com.example.data.StorageVolumeInfo
import com.example.data.StorageVolumeType
import com.example.ui.theme.FrostMonoSmall
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors
import java.io.File
import kotlin.math.roundToInt

/**
 * Glossy 24dp swipeable storage card for Internal, SD Card, or Cloud.
 */
@Composable
fun StorageCard(
    volume: StorageVolumeInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    val gradient = when (volume.type) {
        StorageVolumeType.INTERNAL -> colors.cardGradient
        StorageVolumeType.SD_CARD -> colors.sdCardGradient
        StorageVolumeType.CLOUD -> colors.cloudCardGradient
    }
    val textColor = when (volume.type) {
        StorageVolumeType.SD_CARD -> colors.onSurface
        else -> colors.onAccent
    }
    val icon = when (volume.type) {
        StorageVolumeType.INTERNAL -> Icons.Rounded.Smartphone
        StorageVolumeType.SD_CARD -> Icons.Rounded.SdCard
        StorageVolumeType.CLOUD -> Icons.Rounded.Cloud
    }

    Box(
        modifier = modifier
            .height(166.dp)
            .shadow(
                elevation = 16.dp,
                shape = FrostRadii.ExtraLarge,
                ambientColor = gradient[1].copy(alpha = 0.45f),
                spotColor = gradient[1].copy(alpha = 0.45f)
            )
            .clip(FrostRadii.ExtraLarge)
            .background(Brush.linearGradient(colors = gradient))
            .drawWithContent {
                drawContent()
                // Crisp top gloss reflection
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.42f
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height * 0.42f),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.34f), FrostRadii.ExtraLarge)
            .jellyClick(onClick = onClick)
            .padding(22.dp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = volume.label,
                        tint = textColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = volume.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = textColor
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(FrostRadii.Pill)
                        .background(colors.base.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Frost",
                        style = MaterialTheme.typography.labelMedium.copy(fontStyle = FontStyle.Italic),
                        color = Color.White
                    )
                }
            }

            if (volume.isConnected) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "Used",
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor.copy(alpha = 0.80f)
                        )
                        Text(
                            text = "${FormatUtils.formatSize(volume.usedBytes)} of ${FormatUtils.formatSize(volume.totalBytes)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = textColor
                        )
                    }
                    Text(
                        text = "${volume.usedPercent}%",
                        style = MaterialTheme.typography.displayMedium,
                        color = textColor
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Not connected",
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor.copy(alpha = 0.82f)
                        )
                        Text(
                            text = "Connect Google Drive",
                            style = MaterialTheme.typography.titleLarge,
                            color = textColor
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .background(colors.base.copy(alpha = 0.70f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Open",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive 6-month Added (accent) vs Removed (white) cubic bezier line chart.
 */
@Composable
fun ActivityLineChart(
    points: List<MonthlyStatPoint>,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    val hasData = points.any { it.addedBytes > 0L || it.removedBytes > 0L }

    if (!hasData || points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "No activity history yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Text(
                    text = "Files added or deleted through Frost Files appear here",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
        return
    }

    val defaultIndex = remember(points) {
        points.indices.maxByOrNull { points[it].addedBytes } ?: points.lastIndex
    }
    var selectedIndex by remember(points) { mutableIntStateOf(defaultIndex) }
    val clampedIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val activePoint = points[clampedIndex]

    val maxBytes = remember(points) {
        points.maxOf { maxOf(it.addedBytes, it.removedBytes) }.coerceAtLeast(1L)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Floating tooltip summary for selected month
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .clip(FrostRadii.Pill)
                    .background(colors.surfaceContainer)
                    .border(1.dp, Color.White.copy(alpha = 0.22f), FrostRadii.Pill)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${activePoint.monthLabel}: +${FormatUtils.formatSize(activePoint.addedBytes)} · -${FormatUtils.formatSize(activePoint.removedBytes)}",
                    style = FrostMonoSmall,
                    color = colors.onSurface
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size > 1) {
                            val padX = 16.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            val frac = ((offset.x - padX) / usableW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (points.size - 1)).roundToInt()
                        }
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        if (points.size > 1) {
                            val padX = 16.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            val frac = ((change.position.x - padX) / usableW).coerceIn(0f, 1f)
                            selectedIndex = (frac * (points.size - 1)).roundToInt()
                        }
                    }
                }
        ) {
            val padX = 16.dp.toPx()
            val padTop = 14.dp.toPx()
            val padBottom = 14.dp.toPx()
            val chartW = (size.width - padX * 2).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val baseY = padTop + chartH

            // Dashed horizontal grid lines
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            listOf(0f, 0.5f, 1f).forEach { ratio ->
                val y = padTop + chartH * ratio
                drawLine(
                    color = Color.White.copy(alpha = 0.09f),
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }

            fun xFor(i: Int): Float =
                if (points.size <= 1) padX + chartW / 2f
                else padX + chartW * (i.toFloat() / (points.size - 1).toFloat())

            fun yFor(bytes: Long): Float =
                baseY - (bytes.toFloat() / maxBytes.toFloat()).coerceIn(0f, 1f) * chartH

            val addedOffsets = points.mapIndexed { i, p -> Offset(xFor(i), yFor(p.addedBytes)) }
            val removedOffsets = points.mapIndexed { i, p -> Offset(xFor(i), yFor(p.removedBytes)) }

            fun smoothPath(pts: List<Offset>): Path {
                val path = Path()
                if (pts.isEmpty()) return path
                path.moveTo(pts.first().x, pts.first().y)
                for (i in 0 until pts.lastIndex) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
                return path
            }

            val addedLine = smoothPath(addedOffsets)
            val addedArea = Path().apply {
                addPath(addedLine)
                lineTo(addedOffsets.last().x, baseY)
                lineTo(addedOffsets.first().x, baseY)
                close()
            }

            drawPath(
                path = addedArea,
                brush = Brush.verticalGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.34f), Color.Transparent),
                    startY = padTop,
                    endY = baseY
                )
            )
            drawPath(
                path = addedLine,
                color = colors.accent,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            val removedLine = smoothPath(removedOffsets)
            drawPath(
                path = removedLine,
                color = Color.White.copy(alpha = 0.85f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active indicator dot on selected month
            val dot = addedOffsets[clampedIndex]
            drawCircle(
                color = colors.accent.copy(alpha = 0.32f),
                radius = 10.dp.toPx(),
                center = dot
            )
            drawCircle(
                color = Color.White,
                radius = 5.5.dp.toPx(),
                center = dot
            )
            drawCircle(
                color = colors.accent,
                radius = 3.5.dp.toPx(),
                center = dot
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { index, point ->
                val isSelected = index == clampedIndex
                Text(
                    text = point.monthLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) colors.accent else colors.onSurfaceVariant,
                    modifier = Modifier
                        .clip(FrostRadii.Small)
                        .jellyClick { selectedIndex = index }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

data class DonutSlice(
    val label: String,
    val bytes: Long,
    val color: Color
)

/**
 * Multi-segment rounded-cap Donut Chart for Storage Analyzer.
 */
@Composable
fun StorageDonutChart(
    slices: List<DonutSlice>,
    usedPercent: Int,
    totalLabel: String,
    modifier: Modifier = Modifier,
    size: Dp = 184.dp
) {
    val colors = LocalFrostColors.current
    val totalSliceBytes = slices.sumOf { it.bytes }.coerceAtLeast(1L)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val strokePx = 18.dp.toPx()
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

            // Track ring
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )

            var startAngle = -90f
            val nonZeroSlices = slices.filter { it.bytes > 0L }
            val gapDegrees = if (nonZeroSlices.size > 1) 7f else 0f

            nonZeroSlices.forEach { slice ->
                val fraction = slice.bytes.toFloat() / totalSliceBytes.toFloat()
                val rawSweep = (fraction * 360f).coerceAtLeast(4f)
                val sweep = (rawSweep - gapDegrees).coerceAtLeast(2f)
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = stroke
                )
                startAngle += rawSweep
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$usedPercent%",
                style = MaterialTheme.typography.displayMedium,
                color = colors.onSurface
            )
            Text(
                text = totalLabel,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

/**
 * Circular ring progress indicator used on Home Cleanup tile and Cleaner Hero card.
 */
@Composable
fun ProgressRing(
    percent: Int,
    modifier: Modifier = Modifier,
    size: Dp = 78.dp,
    strokeWidth: Dp = 7.dp
) {
    val colors = LocalFrostColors.current
    val clamped = percent.coerceIn(0, 100)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            if (clamped > 0) {
                drawArc(
                    color = colors.accent,
                    startAngle = -90f,
                    sweepAngle = (clamped / 100f) * 360f,
                    useCenter = false,
                    style = stroke
                )
            }
        }
        Text(
            text = "$clamped%",
            style = FrostMonoSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface
        )
    }
}

/**
 * Shared Coil ImageLoader configured with VideoFrameDecoder for real media thumbnails.
 */
@Composable
fun rememberFrostImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        ImageLoader.Builder(context)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .crossfade(true)
            .build()
    }
}

fun fileIconFor(entry: FileEntry): ImageVector {
    if (entry.isDirectory) return Icons.Rounded.Folder
    return when (entry.extension.lowercase()) {
        "apk", "apks", "xapk" -> Icons.Rounded.Android
        "jpg", "jpeg", "png", "webp", "gif", "heic", "bmp" -> Icons.Rounded.Image
        "mp4", "mkv", "webm", "mov", "avi", "3gp" -> Icons.Rounded.Movie
        "mp3", "wav", "flac", "aac", "ogg", "m4a" -> Icons.Rounded.AudioFile
        "pdf" -> Icons.Rounded.PictureAsPdf
        "zip", "rar", "7z", "tar", "gz" -> Icons.Rounded.FolderZip
        "doc", "docx", "txt", "md", "csv", "xls", "xlsx", "ppt", "pptx" -> Icons.Rounded.Description
        else -> Icons.Rounded.InsertDriveFile
    }
}

/**
 * Pill-shaped liquid jelly file/folder row with real thumbnails, selection check state,
 * and tabular mono size badge.
 */
@Composable
fun FileRow(
    entry: FileEntry,
    subtitle: String,
    selected: Boolean = false,
    accentSizeBadge: Boolean = false,
    imageLoader: ImageLoader? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    val context = LocalContext.current
    val isVisualMedia = !entry.isDirectory && entry.extension.lowercase() in setOf(
        "jpg", "jpeg", "png", "webp", "gif", "heic", "mp4", "mkv", "webm", "mov"
    )

    JellySurface(
        modifier = modifier
            .fillMaxWidth()
            .clip(FrostRadii.Pill)
            .jellyClick(onLongClick = onLongClick, onClick = onClick),
        shape = FrostRadii.Pill,
        selected = selected,
        elevation = 8.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Leading icon or thumbnail or selection check
            if (selected) {
                JellyAccentSurface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = colors.onAccent,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.Center)
                    )
                }
            } else if (isVisualMedia && imageLoader != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(entry.path))
                        .size(96)
                        .videoFrameMillis(1000L)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = entry.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = if (entry.isDirectory) 0.22f else 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fileIconFor(entry),
                        contentDescription = if (entry.isDirectory) "Folder" else entry.typeLabel,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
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
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.isDirectory) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open folder",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                val sizeLabel = FormatUtils.formatSize(entry.sizeBytes)
                if (selected || accentSizeBadge) {
                    JellyAccentSurface(
                        shape = FrostRadii.Pill,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = sizeLabel,
                            style = FrostMonoSmall,
                            color = colors.onAccent
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), FrostRadii.Pill)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = sizeLabel,
                            style = FrostMonoSmall,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }
}
