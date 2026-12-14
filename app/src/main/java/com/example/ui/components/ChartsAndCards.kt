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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.ui.draw.drawWithCache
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
import coil.Coil
import coil.ImageLoader
import coil.compose.AsyncImage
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
        StorageVolumeType.SD_CARD -> Color.White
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
                elevation = 12.dp,
                shape = FrostRadii.ExtraLarge,
                ambientColor = gradient[1].copy(alpha = 0.36f),
                spotColor = gradient[1].copy(alpha = 0.36f)
            )
            .clip(FrostRadii.ExtraLarge)
            .drawWithCache {
                val bg = Brush.linearGradient(colors = gradient)
                val glossH = size.height * 0.42f
                val gloss = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                    startY = 0f,
                    endY = glossH
                )
                val cornerPx = 24.dp.toPx()
                onDrawWithContent {
                    drawRect(bg)
                    drawContent()
                    drawRoundRect(
                        brush = gloss,
                        topLeft = Offset.Zero,
                        size = Size(size.width, glossH),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                }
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
                        .background(Color(0xA615100D))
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
                            .background(Color(0xB315100D))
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
 * Interactive 6-month Added (accent) vs Removed (contrasting line) cubic bezier line chart.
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

    val gridLineColor = colors.onSurface.copy(alpha = 0.10f)
    val removedLineColor = colors.onSurface.copy(alpha = 0.80f)

    Column(modifier = modifier.fillMaxWidth()) {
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
                    .border(1.dp, colors.outlineVariant.copy(alpha = 0.6f), FrostRadii.Pill)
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

            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            listOf(0f, 0.5f, 1f).forEach { ratio ->
                val y = padTop + chartH * ratio
                drawLine(
                    color = gridLineColor,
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
                    colors = listOf(colors.accent.copy(alpha = 0.30f), Color.Transparent),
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
                color = removedLineColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            val dot = addedOffsets[clampedIndex]
            drawCircle(
                color = colors.accent.copy(alpha = 0.30f),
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
    val trackColor = colors.onSurface.copy(alpha = 0.10f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val strokePx = 18.dp.toPx()
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

            drawArc(
                color = trackColor,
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

@Composable
fun ProgressRing(
    percent: Int,
    modifier: Modifier = Modifier,
    size: Dp = 78.dp,
    strokeWidth: Dp = 7.dp
) {
    val colors = LocalFrostColors.current
    val clamped = percent.coerceIn(0, 100)
    val trackColor = colors.onSurface.copy(alpha = 0.12f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(strokeWidth / 2)) {
            val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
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
 * Returns the singleton cached ImageLoader provided by FrostApp (zero per-screen allocation).
 */
@Composable
fun rememberFrostImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) { Coil.imageLoader(context) }
}

fun isVisualMediaExtension(ext: String): Boolean =
    ext.lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "mp4", "mkv", "webm", "mov", "3gp", "m4v")

fun isVideoExtension(ext: String): Boolean =
    ext.lowercase() in setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v")

fun fileIconFor(entry: FileEntry): ImageVector {
    if (entry.isDirectory) return Icons.Rounded.Folder
    return when (entry.extension.lowercase()) {
        "apk", "apks", "xapk" -> Icons.Rounded.Android
        "jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp" -> Icons.Rounded.Image
        "mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v" -> Icons.Rounded.Movie
        "mp3", "wav", "flac", "aac", "ogg", "m4a", "opus" -> Icons.Rounded.AudioFile
        "pdf" -> Icons.Rounded.PictureAsPdf
        "zip", "rar", "7z", "tar", "gz", "jar" -> Icons.Rounded.FolderZip
        "doc", "docx", "txt", "md", "csv", "xls", "xlsx", "ppt", "pptx", "json", "xml", "log" -> Icons.Rounded.Description
        else -> Icons.Rounded.InsertDriveFile
    }
}

/**
 * High-speed pill-shaped liquid jelly file/folder row with:
 * - Real cached Coil thumbnail (tap leading avatar/checkbox to immediately select!)
 * - Filename + timestamp/type metadata
 * - Tabular mono size badge
 * - Optional front Quick Delete button right on the row
 */
@Composable
fun FileRow(
    entry: FileEntry,
    subtitle: String,
    selected: Boolean = false,
    showQuickSelect: Boolean = false,
    accentSizeBadge: Boolean = false,
    imageLoader: ImageLoader? = null,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onToggleSelect: (() -> Unit)? = null,
    onQuickDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalFrostColors.current
    val context = LocalContext.current
    val isVisualMedia = !entry.isDirectory && isVisualMediaExtension(entry.extension)
    val activeContent = if (colors.isDark) colors.onAccent else Color.White

    JellySurface(
        modifier = modifier
            .fillMaxWidth()
            .clip(FrostRadii.Pill)
            .jellyClick(onLongClick = onLongClick, onClick = onClick),
        shape = FrostRadii.Pill,
        selected = selected,
        useBlur = false,
        elevation = if (colors.isDark) 0.dp else 2.dp,
        contentPadding = PaddingValues(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Leading thumbnail / icon / selection circle (tap directly to toggle select!)
            val leadingClickMod = if (onToggleSelect != null) {
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .jellyClick(onClick = onToggleSelect)
            } else {
                Modifier.size(44.dp)
            }

            if (selected) {
                JellyAccentSurface(
                    modifier = leadingClickMod,
                    shape = CircleShape,
                    elevation = 4.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = activeContent,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.Center)
                    )
                }
            } else if (isVisualMedia && imageLoader != null) {
                Box(modifier = leadingClickMod) {
                    val req = remember(entry.path, entry.lastModifiedMillis) {
                        ImageRequest.Builder(context)
                            .data(File(entry.path))
                            .size(128)
                            .memoryCacheKey("${entry.path}_${entry.lastModifiedMillis}")
                            .videoFrameMillis(1000L)
                            .build()
                    }
                    AsyncImage(
                        model = req,
                        imageLoader = imageLoader,
                        contentDescription = entry.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.16f))
                            .border(
                                width = if (showQuickSelect) 1.5.dp else 1.dp,
                                color = if (showQuickSelect) colors.accent.copy(alpha = 0.7f) else colors.glassBorder,
                                shape = CircleShape
                            )
                    )
                }
            } else {
                Box(
                    modifier = leadingClickMod
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = if (entry.isDirectory) 0.20f else 0.14f))
                        .then(
                            if (showQuickSelect) Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.65f), CircleShape)
                            else Modifier
                        ),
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

            if (!entry.isDirectory) {
                val sizeLabel = FormatUtils.formatSize(entry.sizeBytes)
                if (selected || accentSizeBadge) {
                    JellyAccentSurface(
                        shape = FrostRadii.Pill,
                        elevation = 4.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = sizeLabel,
                            style = FrostMonoSmall,
                            color = activeContent
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(FrostRadii.Pill)
                            .background(colors.surfaceHigh.copy(alpha = 0.75f))
                            .border(1.dp, colors.outlineVariant.copy(alpha = 0.55f), FrostRadii.Pill)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = sizeLabel,
                            style = FrostMonoSmall,
                            color = colors.onSurface
                        )
                    }
                }
            } else if (onQuickDelete == null) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open folder",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Front Quick-Delete button when provided
            if (onQuickDelete != null && !selected) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceHigh.copy(alpha = 0.55f))
                        .jellyClick(onClick = onQuickDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${entry.name}",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
