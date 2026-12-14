package com.example.ui.viewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.WrapText
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.FormatUtils
import com.example.ui.components.JellyAccentSurface
import com.example.ui.components.JellyButton
import com.example.ui.components.JellyButtonStyle
import com.example.ui.components.JellyDialog
import com.example.ui.components.JellyIconButton
import com.example.ui.components.JellySurface
import com.example.ui.components.jellyClick
import com.example.ui.components.rememberFrostImageLoader
import com.example.ui.theme.FrostMonoSmall
import com.example.ui.theme.FrostRadii
import com.example.ui.theme.LocalFrostColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipFile

enum class ViewerType {
    IMAGE_GALLERY,
    VIDEO_PLAYER,
    AUDIO_PLAYER,
    PDF_READER,
    TEXT_VIEWER,
    ZIP_INSPECTOR,
    GENERIC_INFO
}

data class FrostViewerRequest(
    val file: File,
    val siblingImages: List<File> = emptyList(),
    val siblingVideos: List<File> = emptyList(),
    val allowDelete: Boolean = true
)

object ViewerClassifier {
    private val imageExts = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp")
    private val videoExts = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v")
    private val audioExts = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus")
    private val textExts = setOf(
        "txt", "md", "json", "xml", "csv", "log", "kt", "java", "py", "js", "ts",
        "html", "htm", "css", "yml", "yaml", "properties", "gradle", "kts", "sh",
        "ini", "conf", "cfg", "sql", "c", "cpp", "h", "rs", "go", "nomedia"
    )
    private val zipExts = setOf("zip", "jar")

    fun classify(file: File): ViewerType {
        val ext = file.extension.lowercase(Locale.US)
        return when {
            ext in imageExts -> ViewerType.IMAGE_GALLERY
            ext in videoExts -> ViewerType.VIDEO_PLAYER
            ext in audioExts -> ViewerType.AUDIO_PLAYER
            ext == "pdf" -> ViewerType.PDF_READER
            ext in textExts -> ViewerType.TEXT_VIEWER
            ext in zipExts -> ViewerType.ZIP_INSPECTOR
            else -> ViewerType.GENERIC_INFO
        }
    }

    fun isImage(file: File): Boolean = file.extension.lowercase(Locale.US) in imageExts
    fun isVideo(file: File): Boolean = file.extension.lowercase(Locale.US) in videoExts
}

/**
 * Full-screen in-app viewer suite so photos, videos, audio, PDFs, text/code, and ZIPs
 * open directly inside Frost Files without kicking users out to external apps.
 */
@Composable
fun FrostFileViewerOverlay(
    request: FrostViewerRequest,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit,
    onExtracted: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onClose)

    val type = remember(request.file.absolutePath) { ViewerClassifier.classify(request.file) }

    when (type) {
        ViewerType.IMAGE_GALLERY -> InAppGalleryViewer(
            request = request,
            onClose = onClose,
            onShareFile = onShareFile,
            onDeleteFile = onDeleteFile,
            onOpenExternal = onOpenExternal
        )
        ViewerType.VIDEO_PLAYER -> InAppVideoPlayer(
            request = request,
            onClose = onClose,
            onShareFile = onShareFile,
            onDeleteFile = onDeleteFile,
            onOpenExternal = onOpenExternal
        )
        ViewerType.AUDIO_PLAYER -> InAppAudioPlayer(
            file = request.file,
            allowDelete = request.allowDelete,
            onClose = onClose,
            onShareFile = onShareFile,
            onDeleteFile = onDeleteFile,
            onOpenExternal = onOpenExternal
        )
        ViewerType.PDF_READER -> InAppPdfReader(
            file = request.file,
            allowDelete = request.allowDelete,
            onClose = onClose,
            onShareFile = onShareFile,
            onDeleteFile = onDeleteFile,
            onOpenExternal = onOpenExternal
        )
        ViewerType.TEXT_VIEWER -> InAppTextViewer(
            file = request.file,
            allowDelete = request.allowDelete,
            onClose = onClose,
            onShareFile = onShareFile,
            onDeleteFile = onDeleteFile,
            onOpenExternal = onOpenExternal,
            onShowMessage = onShowMessage
        )
        ViewerType.ZIP_INSPECTOR -> InAppZipInspector(
            file = request.file,
            allowDelete = request.allowDelete,
            onClose = onClose,
            onShareFile = onShareFile,
            onDeleteFile = onDeleteFile,
            onOpenExternal = onOpenExternal,
            onExtracted = onExtracted,
            onShowMessage = onShowMessage
        )
        ViewerType.GENERIC_INFO -> InAppGenericPreview(
            file = request.file,
            allowDelete = request.allowDelete,
            onClose = onClose,
            onShareFile = onShareFile,
            onDeleteFile = onDeleteFile,
            onOpenExternal = onOpenExternal
        )
    }
}

@Composable
private fun ViewerTopBar(
    title: String,
    subtitle: String,
    allowDelete: Boolean,
    darkBackdrop: Boolean = false,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onOpenExternal: () -> Unit,
    extraAction: (@Composable () -> Unit)? = null
) {
    val colors = LocalFrostColors.current
    val textColor = if (darkBackdrop) Color.White else colors.onSurface
    val subColor = if (darkBackdrop) Color.White.copy(alpha = 0.72f) else colors.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        JellyIconButton(
            onClick = onClose,
            contentDescription = "Close viewer",
            size = 44.dp,
            modifier = Modifier.testTag("viewer_close_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = FrostMonoSmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        extraAction?.invoke()

        JellyIconButton(
            onClick = onShare,
            contentDescription = "Share file",
            size = 40.dp
        ) {
            Icon(Icons.Rounded.Share, null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
        }

        if (allowDelete) {
            JellyIconButton(
                onClick = onDelete,
                contentDescription = "Delete file",
                size = 40.dp,
                accent = true,
                modifier = Modifier.testTag("viewer_delete_button")
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    null,
                    tint = if (colors.isDark) colors.onAccent else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        JellyIconButton(
            onClick = onOpenExternal,
            contentDescription = "Open with another app",
            size = 40.dp
        ) {
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
        }
    }
}

/* ============================================================================
 * 1. BUILT-IN SWIPEABLE PHOTO GALLERY (Pinch-to-zoom, Double-tap, Pager)
 * ============================================================================ */
@Composable
private fun InAppGalleryViewer(
    request: FrostViewerRequest,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit
) {
    val context = LocalContext.current
    val imageLoader = rememberFrostImageLoader()

    var images by remember(request.file, request.siblingImages) {
        val list = if (request.siblingImages.isNotEmpty()) request.siblingImages else listOf(request.file)
        mutableStateOf(list.filter { it.exists() })
    }
    if (images.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val initialPage = remember(request.file, images) {
        images.indexOfFirst { it.absolutePath == request.file.absolutePath }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { images.size })
    var showChrome by remember { mutableStateOf(true) }
    var deleteCandidate by remember { mutableStateOf<File?>(null) }

    val activeFile = images[pagerState.currentPage.coerceIn(0, images.lastIndex)]

    var activeScale by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(pagerState.currentPage) {
        activeScale = 1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080706))
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            userScrollEnabled = activeScale <= 1.02f,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val photo = images[page]
            var scale by remember(photo.absolutePath) { mutableFloatStateOf(1f) }
            var offset by remember(photo.absolutePath) { mutableStateOf(Offset.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photo.absolutePath) {
                        detectTapGestures(
                            onTap = { showChrome = !showChrome },
                            onDoubleTap = {
                                if (scale > 1.1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                    activeScale = 1f
                                } else {
                                    scale = 2.6f
                                    activeScale = 2.6f
                                }
                            }
                        )
                    }
                    .pointerInput(photo.absolutePath) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val pointerCount = event.changes.count { it.pressed }
                                if (pointerCount >= 2 || scale > 1.02f) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = nextScale
                                    activeScale = nextScale
                                    if (nextScale > 1.02f) {
                                        offset = Offset(
                                            x = (offset.x + pan.x).coerceIn(-720f, 720f),
                                            y = (offset.y + pan.y).coerceIn(-720f, 720f)
                                        )
                                        event.changes.forEach { if (it.pressed) it.consume() }
                                    } else {
                                        offset = Offset.Zero
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(photo)
                        .crossfade(false)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = photo.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }
        }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
            ) {
                ViewerTopBar(
                    title = activeFile.name,
                    subtitle = "${pagerState.currentPage + 1} / ${images.size} · ${FormatUtils.formatSize(activeFile.length())}",
                    allowDelete = request.allowDelete,
                    darkBackdrop = true,
                    onClose = onClose,
                    onShare = { onShareFile(activeFile) },
                    onDelete = { deleteCandidate = activeFile },
                    onOpenExternal = { onOpenExternal(activeFile) }
                )
            }
        }

        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            JellySurface(
                shape = FrostRadii.Pill,
                useBlur = true,
                elevation = 10.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "${FormatUtils.formatTimestamp(activeFile.lastModified())} · Swipe left/right · Double-tap to zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = LocalFrostColors.current.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    deleteCandidate?.let { target ->
        JellyDialog(
            title = "Delete photo?",
            highlightedLead = target.name,
            bodyText = "(${FormatUtils.formatSize(target.length())}) will be permanently deleted. This cannot be undone.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { deleteCandidate = null },
            onConfirm = {
                deleteCandidate = null
                onDeleteFile(target)
                val remaining = images.filterNot { it.absolutePath == target.absolutePath }
                if (remaining.isEmpty()) onClose() else images = remaining
            }
        )
    }
}

/* ============================================================================
 * 2. BUILT-IN VIDEO PLAYER (Hardware VideoView + Custom Liquid Glass Controls)
 * ============================================================================ */
@Composable
private fun InAppVideoPlayer(
    request: FrostViewerRequest,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit
) {
    val colors = LocalFrostColors.current
    val videos = remember(request.file, request.siblingVideos) {
        val list = if (request.siblingVideos.isNotEmpty()) request.siblingVideos else listOf(request.file)
        list.filter { it.exists() }
    }
    var currentIndex by remember(request.file, videos) {
        mutableIntStateOf(videos.indexOfFirst { it.absolutePath == request.file.absolutePath }.coerceAtLeast(0))
    }
    val currentFile = videos.getOrNull(currentIndex) ?: request.file

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var durationMs by remember(currentFile.absolutePath) { mutableIntStateOf(0) }
    var positionMs by remember(currentFile.absolutePath) { mutableIntStateOf(0) }
    var showControls by remember { mutableStateOf(true) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(isPlaying, currentFile.absolutePath) {
        while (isActive) {
            val vv = videoViewRef
            if (vv != null && vv.isPlaying) {
                positionMs = vv.currentPosition
                if (durationMs <= 0) durationMs = vv.duration.coerceAtLeast(0)
            }
            delay(250L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { showControls = !showControls })
            }
    ) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setVideoURI(Uri.fromFile(currentFile))
                    setOnPreparedListener { mp ->
                        mediaPlayerRef = mp
                        durationMs = mp.duration.coerceAtLeast(0)
                        mp.setVolume(if (isMuted) 0f else 1f, if (isMuted) 0f else 1f)
                        start()
                        isPlaying = true
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        showControls = true
                    }
                }.also { videoViewRef = it }
            },
            update = { view ->
                if (view.tag != currentFile.absolutePath) {
                    view.tag = currentFile.absolutePath
                    view.setVideoURI(Uri.fromFile(currentFile))
                    view.start()
                    isPlaying = true
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.Center)
        )

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)))
            ) {
                ViewerTopBar(
                    title = currentFile.name,
                    subtitle = FormatUtils.formatSize(currentFile.length()),
                    allowDelete = request.allowDelete,
                    darkBackdrop = true,
                    onClose = {
                        runCatching { videoViewRef?.stopPlayback() }
                        onClose()
                    },
                    onShare = { onShareFile(currentFile) },
                    onDelete = {
                        videoViewRef?.pause()
                        isPlaying = false
                        showDelete = true
                    },
                    onOpenExternal = {
                        videoViewRef?.pause()
                        isPlaying = false
                        onOpenExternal(currentFile)
                    }
                )
            }
        }

        // Center Transport Controls
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (videos.size > 1) {
                    JellyIconButton(
                        onClick = { currentIndex = (currentIndex - 1 + videos.size) % videos.size },
                        contentDescription = "Previous video",
                        size = 48.dp
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, null, tint = colors.onSurface)
                    }
                }

                JellyIconButton(
                    onClick = {
                        val next = (positionMs - 10_000).coerceAtLeast(0)
                        videoViewRef?.seekTo(next)
                        positionMs = next
                    },
                    contentDescription = "Rewind 10 seconds",
                    size = 50.dp
                ) {
                    Icon(Icons.Rounded.Replay10, null, tint = colors.onSurface)
                }

                JellyAccentSurface(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .jellyClick {
                            val vv = videoViewRef
                            if (vv != null) {
                                if (vv.isPlaying) {
                                    vv.pause()
                                    isPlaying = false
                                } else {
                                    vv.start()
                                    isPlaying = true
                                }
                            }
                        },
                    shape = CircleShape
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = if (colors.isDark) colors.onAccent else Color.White,
                        modifier = Modifier.size(34.dp).align(Alignment.Center)
                    )
                }

                JellyIconButton(
                    onClick = {
                        val next = (positionMs + 10_000).coerceAtMost(durationMs)
                        videoViewRef?.seekTo(next)
                        positionMs = next
                    },
                    contentDescription = "Forward 10 seconds",
                    size = 50.dp
                ) {
                    Icon(Icons.Rounded.Forward10, null, tint = colors.onSurface)
                }

                if (videos.size > 1) {
                    JellyIconButton(
                        onClick = { currentIndex = (currentIndex + 1) % videos.size },
                        contentDescription = "Next video",
                        size = 48.dp
                    ) {
                        Icon(Icons.Rounded.SkipNext, null, tint = colors.onSurface)
                    }
                }
            }
        }

        // Bottom Seek Bar
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(formatDurationMs(positionMs), style = FrostMonoSmall, color = Color.White)
                Slider(
                    value = positionMs.toFloat(),
                    onValueChange = { newPos ->
                        positionMs = newPos.toInt()
                        videoViewRef?.seekTo(newPos.toInt())
                    },
                    valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.accent,
                        activeTrackColor = colors.accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(formatDurationMs(durationMs), style = FrostMonoSmall, color = Color.White)
                JellyIconButton(
                    onClick = {
                        isMuted = !isMuted
                        val vol = if (isMuted) 0f else 1f
                        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
                    },
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    size = 40.dp
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showDelete) {
        JellyDialog(
            title = "Delete video?",
            highlightedLead = currentFile.name,
            bodyText = "(${FormatUtils.formatSize(currentFile.length())}) will be permanently deleted.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                runCatching { videoViewRef?.stopPlayback() }
                onDeleteFile(currentFile)
                onClose()
            }
        )
    }
}

/* ============================================================================
 * 3. BUILT-IN AUDIO PLAYER (MediaPlayer + Glowing Glass Disc Card)
 * ============================================================================ */
@Composable
private fun InAppAudioPlayer(
    file: File,
    allowDelete: Boolean,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit
) {
    val colors = LocalFrostColors.current
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var positionMs by remember { mutableIntStateOf(0) }
    var showDelete by remember { mutableStateOf(false) }

    DisposableEffect(file.absolutePath) {
        val mp = MediaPlayer().apply {
            runCatching {
                setDataSource(file.absolutePath)
                prepare()
                durationMs = duration.coerceAtLeast(0)
                start()
                isPlaying = true
                setOnCompletionListener { isPlaying = false }
            }
        }
        player = mp
        onDispose {
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isActive && isPlaying) {
            positionMs = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
            delay(250L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.base)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ViewerTopBar(
                title = file.name,
                subtitle = FormatUtils.formatSize(file.length()),
                allowDelete = allowDelete,
                onClose = onClose,
                onShare = { onShareFile(file) },
                onDelete = { showDelete = true },
                onOpenExternal = { onOpenExternal(file) }
            )

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                JellySurface(
                    modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth(),
                    shape = FrostRadii.ExtraLarge,
                    elevation = 14.dp,
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(colors.cardGradient))
                                .border(2.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = colors.onAccent,
                                modifier = Modifier.size(62.dp)
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = file.nameWithoutExtension,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${file.extension.uppercase()} · ${FormatUtils.formatSize(file.length())}",
                                style = FrostMonoSmall,
                                color = colors.onSurfaceVariant
                            )
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Slider(
                                value = positionMs.toFloat(),
                                onValueChange = { v ->
                                    positionMs = v.toInt()
                                    runCatching { player?.seekTo(v.toInt()) }
                                },
                                valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.accent,
                                    activeTrackColor = colors.accent,
                                    inactiveTrackColor = colors.surfaceHigh
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(formatDurationMs(positionMs), style = FrostMonoSmall, color = colors.onSurfaceVariant)
                                Text(formatDurationMs(durationMs), style = FrostMonoSmall, color = colors.onSurfaceVariant)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            JellyIconButton(
                                onClick = {
                                    val next = (positionMs - 10_000).coerceAtLeast(0)
                                    runCatching { player?.seekTo(next) }
                                    positionMs = next
                                },
                                contentDescription = "Rewind 10s",
                                size = 48.dp
                            ) {
                                Icon(Icons.Rounded.Replay10, null, tint = colors.onSurface)
                            }

                            JellyAccentSurface(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .jellyClick {
                                        val mp = player ?: return@jellyClick
                                        if (mp.isPlaying) {
                                            mp.pause()
                                            isPlaying = false
                                        } else {
                                            mp.start()
                                            isPlaying = true
                                        }
                                    },
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = if (colors.isDark) colors.onAccent else Color.White,
                                    modifier = Modifier.size(32.dp).align(Alignment.Center)
                                )
                            }

                            JellyIconButton(
                                onClick = {
                                    val next = (positionMs + 10_000).coerceAtMost(durationMs)
                                    runCatching { player?.seekTo(next) }
                                    positionMs = next
                                },
                                contentDescription = "Forward 10s",
                                size = 48.dp
                            ) {
                                Icon(Icons.Rounded.Forward10, null, tint = colors.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDelete) {
        JellyDialog(
            title = "Delete audio?",
            highlightedLead = file.name,
            bodyText = "(${FormatUtils.formatSize(file.length())}) will be permanently deleted.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                onDeleteFile(file)
                onClose()
            }
        )
    }
}

/* ============================================================================
 * 4. BUILT-IN PDF READER (Android PdfRenderer on Dispatchers.IO + Zoom)
 * ============================================================================ */
@Composable
private fun InAppPdfReader(
    file: File,
    allowDelete: Boolean,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit
) {
    val colors = LocalFrostColors.current
    var pages by remember(file.absolutePath) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember(file.absolutePath) { mutableStateOf(true) }
    var errorMsg by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(file.absolutePath) {
        isLoading = true
        errorMsg = null
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val list = mutableListOf<Bitmap>()
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val maxPages = renderer.pageCount.coerceAtMost(40)
                        for (i in 0 until maxPages) {
                            renderer.openPage(i).use { page ->
                                val targetW = 1080
                                val targetH = ((page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()) * targetW)
                                    .toInt().coerceIn(200, 2400)
                                val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                list.add(bmp)
                            }
                        }
                    }
                }
                list
            }
        }
        rendered.fold(
            onSuccess = { pages = it },
            onFailure = { errorMsg = it.message ?: "Unable to render PDF" }
        )
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.base)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ViewerTopBar(
                title = file.name,
                subtitle = if (pages.isNotEmpty()) "${pages.size} pages · ${FormatUtils.formatSize(file.length())}" else FormatUtils.formatSize(file.length()),
                allowDelete = allowDelete,
                onClose = onClose,
                onShare = { onShareFile(file) },
                onDelete = { showDelete = true },
                onOpenExternal = { onOpenExternal(file) },
                extraAction = {
                    JellyIconButton(
                        onClick = { zoomScale = if (zoomScale >= 1.8f) 1f else (zoomScale + 0.4f) },
                        contentDescription = "Zoom PDF",
                        size = 40.dp
                    ) {
                        Icon(
                            imageVector = if (zoomScale > 1.2f) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            )

            when {
                isLoading -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = colors.accent)
                            Text("Rendering PDF pages...", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        }
                    }
                }
                errorMsg != null -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        JellySurface(shape = FrostRadii.ExtraLarge, contentPadding = PaddingValues(24.dp)) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Could not render PDF", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                                Text(errorMsg ?: "", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                                JellyButton(onClick = { onOpenExternal(file) }, style = JellyButtonStyle.Accent) {
                                    Text("Open externally", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(pages, key = { idx, _ -> idx }) { index, bitmap ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Page ${index + 1} of ${pages.size}",
                                    style = FrostMonoSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(FrostRadii.Medium)
                                        .background(Color.White)
                                        .horizontalScroll(rememberScrollState(), enabled = zoomScale > 1f)
                                ) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "PDF page ${index + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat())
                                            .graphicsLayer {
                                                scaleX = zoomScale
                                                scaleY = zoomScale
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDelete) {
        JellyDialog(
            title = "Delete PDF?",
            highlightedLead = file.name,
            bodyText = "(${FormatUtils.formatSize(file.length())}) will be permanently deleted.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                onDeleteFile(file)
                onClose()
            }
        )
    }
}

/* ============================================================================
 * 5. BUILT-IN TEXT / CODE / LOG VIEWER
 * ============================================================================ */
@Composable
private fun InAppTextViewer(
    file: File,
    allowDelete: Boolean,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val colors = LocalFrostColors.current
    val context = LocalContext.current
    var textContent by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var truncated by remember { mutableStateOf(false) }
    var wrapLines by remember { mutableStateOf(true) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(file.absolutePath) {
        withContext(Dispatchers.IO) {
            val maxBytes = 512 * 1024
            val raw = runCatching {
                file.inputStream().use { input ->
                    val buf = ByteArray(minOf(file.length(), maxBytes.toLong()).toInt().coerceAtLeast(0))
                    val read = if (buf.isNotEmpty()) input.read(buf) else 0
                    truncated = file.length() > maxBytes
                    if (read > 0) String(buf, 0, read, Charsets.UTF_8) else ""
                }
            }.getOrDefault("Unable to read text file.")
            textContent = raw
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.base)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ViewerTopBar(
                title = file.name,
                subtitle = FormatUtils.formatSize(file.length()),
                allowDelete = allowDelete,
                onClose = onClose,
                onShare = { onShareFile(file) },
                onDelete = { showDelete = true },
                onOpenExternal = { onOpenExternal(file) },
                extraAction = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        JellyIconButton(
                            onClick = { wrapLines = !wrapLines },
                            contentDescription = "Toggle line wrap",
                            size = 40.dp
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.WrapText,
                                null,
                                tint = if (wrapLines) colors.accent else colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        JellyIconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText(file.name, textContent ?: ""))
                                onShowMessage("Copied text to clipboard")
                            },
                            contentDescription = "Copy text",
                            size = 40.dp
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            )

            if (textContent == null) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent)
                }
            } else {
                JellySurface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 16.dp)
                        .navigationBarsPadding(),
                    shape = FrostRadii.ExtraLarge,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    val vScroll = rememberScrollState()
                    val hScroll = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(vScroll)
                            .then(if (!wrapLines) Modifier.horizontalScroll(hScroll) else Modifier)
                    ) {
                        if (truncated) {
                            Text(
                                text = "Showing first 512 KB of large file",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        Text(
                            text = textContent!!.ifEmpty { "(Empty file)" },
                            style = FrostMonoSmall,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showDelete) {
        JellyDialog(
            title = "Delete file?",
            highlightedLead = file.name,
            bodyText = "(${FormatUtils.formatSize(file.length())}) will be permanently deleted.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                onDeleteFile(file)
                onClose()
            }
        )
    }
}

/* ============================================================================
 * 6. BUILT-IN ZIP ARCHIVE INSPECTOR & EXTRACTOR
 * ============================================================================ */
@Composable
private fun InAppZipInspector(
    file: File,
    allowDelete: Boolean,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit,
    onExtracted: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val colors = LocalFrostColors.current
    val scope = rememberCoroutineScope()
    var entries by remember(file.absolutePath) { mutableStateOf<List<Pair<String, Long>>?>(null) }
    var isExtracting by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(file.absolutePath) {
        entries = withContext(Dispatchers.IO) {
            runCatching {
                ZipFile(file).use { zf ->
                    zf.entries().asSequence()
                        .take(300)
                        .map { it.name to it.size.coerceAtLeast(0L) }
                        .toList()
                }
            }.getOrDefault(emptyList())
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.base)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ViewerTopBar(
                title = file.name,
                subtitle = "${entries?.size ?: 0} entries · ${FormatUtils.formatSize(file.length())}",
                allowDelete = allowDelete,
                onClose = onClose,
                onShare = { onShareFile(file) },
                onDelete = { showDelete = true },
                onOpenExternal = { onOpenExternal(file) }
            )

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val list = entries
                if (list == null) {
                    CircularProgressIndicator(color = colors.accent, modifier = Modifier.align(Alignment.Center))
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(list, key = { it.first }) { (entryName, size) ->
                            JellySurface(
                                shape = FrostRadii.Pill,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.FolderZip, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = entryName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = FormatUtils.formatSize(size),
                                        style = FrostMonoSmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                JellyButton(
                    onClick = {
                        scope.launch {
                            isExtracting = true
                            val result = withContext(Dispatchers.IO) {
                                runCatching {
                                    val targetDir = File(file.parentFile, file.nameWithoutExtension)
                                    if (!targetDir.exists()) targetDir.mkdirs()
                                    val canonicalDest = targetDir.canonicalPath
                                    var extractedCount = 0
                                    ZipFile(file).use { zf ->
                                        val enumEntries = zf.entries()
                                        while (enumEntries.hasMoreElements()) {
                                            val ze = enumEntries.nextElement()
                                            val outFile = File(targetDir, ze.name)
                                            // Prevent zip-slip path traversal
                                            if (!outFile.canonicalPath.startsWith(canonicalDest + File.separator)) continue
                                            if (ze.isDirectory) {
                                                outFile.mkdirs()
                                            } else {
                                                outFile.parentFile?.mkdirs()
                                                zf.getInputStream(ze).use { input ->
                                                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                                                }
                                                extractedCount++
                                            }
                                        }
                                    }
                                    targetDir.absolutePath to extractedCount
                                }
                            }
                            isExtracting = false
                            result.fold(
                                onSuccess = { (dirPath, count) ->
                                    onShowMessage("Extracted $count files")
                                    onExtracted(dirPath)
                                },
                                onFailure = { onShowMessage(it.message ?: "Extraction failed") }
                            )
                        }
                    },
                    style = JellyButtonStyle.Accent,
                    enabled = !isExtracting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Rounded.Unarchive,
                        null,
                        tint = if (colors.isDark) colors.onAccent else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isExtracting) "Extracting..." else "Extract here",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (colors.isDark) colors.onAccent else Color.White
                    )
                }
            }
        }
    }

    if (showDelete) {
        JellyDialog(
            title = "Delete archive?",
            highlightedLead = file.name,
            bodyText = "(${FormatUtils.formatSize(file.length())}) will be permanently deleted.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                onDeleteFile(file)
                onClose()
            }
        )
    }
}

/* ============================================================================
 * 7. IN-APP GENERIC FILE INSPECTOR CARD (for binary/other files)
 * ============================================================================ */
@Composable
private fun InAppGenericPreview(
    file: File,
    allowDelete: Boolean,
    onClose: () -> Unit,
    onShareFile: (File) -> Unit,
    onDeleteFile: (File) -> Unit,
    onOpenExternal: (File) -> Unit
) {
    val colors = LocalFrostColors.current
    var showDelete by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(colors.base)) {
        Column(modifier = Modifier.fillMaxSize()) {
            ViewerTopBar(
                title = file.name,
                subtitle = FormatUtils.formatSize(file.length()),
                allowDelete = allowDelete,
                onClose = onClose,
                onShare = { onShareFile(file) },
                onDelete = { showDelete = true },
                onOpenExternal = { onOpenExternal(file) }
            )

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                JellySurface(
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    shape = FrostRadii.ExtraLarge,
                    elevation = 12.dp,
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(colors.accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.InsertDriveFile, null, tint = colors.accent, modifier = Modifier.size(38.dp))
                        }
                        Text(file.name, style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                        Text(
                            text = "Size: ${FormatUtils.formatSize(file.length())}\nModified: ${FormatUtils.formatTimestamp(file.lastModified())}\nPath: ${file.parent ?: ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        JellyButton(
                            onClick = { onOpenExternal(file) },
                            style = JellyButtonStyle.Accent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                null,
                                tint = if (colors.isDark) colors.onAccent else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Open with another app",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (colors.isDark) colors.onAccent else Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDelete) {
        JellyDialog(
            title = "Delete file?",
            highlightedLead = file.name,
            bodyText = "(${FormatUtils.formatSize(file.length())}) will be permanently deleted.",
            confirmLabel = "Delete",
            cancelLabel = "Cancel",
            onDismiss = { showDelete = false },
            onConfirm = {
                showDelete = false
                onDeleteFile(file)
                onClose()
            }
        )
    }
}

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
