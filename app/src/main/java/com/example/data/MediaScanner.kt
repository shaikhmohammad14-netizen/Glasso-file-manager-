package com.example.data

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.PriorityQueue
import kotlin.coroutines.coroutineContext

/**
 * Computes real storage breakdown by category (Images, Videos, Audio, Docs, APKs, Other)
 * and discovers the largest real files on the device via MediaStore + safe filesystem walk.
 * Caches results in memory and refreshes in the background.
 */
class MediaScanner(
    private val context: Context,
    private val fileRepository: FileRepository
) {
    private val imageExts = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "svg", "raw", "dng")
    private val videoExts = setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "flv", "wmv", "m4v")
    private val audioExts = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma", "amr")
    private val docExts = setOf("pdf", "doc", "docx", "txt", "md", "rtf", "odt", "xls", "xlsx", "csv", "ppt", "pptx", "epub")
    private val apkExts = setOf("apk", "apks", "xapk", "aab")

    private val _cachedBreakdown = MutableStateFlow<StorageCategoryBreakdown?>(null)
    val cachedBreakdown: StateFlow<StorageCategoryBreakdown?> = _cachedBreakdown.asStateFlow()

    suspend fun analyzeStorage(forceRefresh: Boolean = false): StorageCategoryBreakdown =
        withContext(Dispatchers.IO) {
            val existing = _cachedBreakdown.value
            if (!forceRefresh && existing != null && System.currentTimeMillis() - existing.lastScannedMillis < 45_000L) {
                return@withContext existing
            }

            val root = Environment.getExternalStorageDirectory()
            val (totalBytes, usedBytes) = try {
                val stat = StatFs(root.absolutePath)
                stat.totalBytes to (stat.totalBytes - stat.availableBytes).coerceAtLeast(0L)
            } catch (_: Exception) {
                0L to 0L
            }

            var images = 0L
            var videos = 0L
            var audio = 0L
            var docs = 0L
            var apks = 0L
            var other = 0L

            val seenPaths = HashSet<String>(4096)
            val topLargest = PriorityQueue<FileEntry>(24, compareBy { it.sizeBytes })

            fun recordFile(path: String, size: Long, modMillis: Long) {
                if (size <= 0L || !seenPaths.add(path)) return
                val ext = path.substringAfterLast('.', "").lowercase(Locale.US)
                when {
                    ext in imageExts -> images += size
                    ext in videoExts -> videos += size
                    ext in audioExts -> audio += size
                    ext in docExts -> docs += size
                    ext in apkExts -> apks += size
                    else -> other += size
                }
                if (topLargest.size < 20 || size > (topLargest.peek()?.sizeBytes ?: 0L)) {
                    val file = File(path)
                    val entry = FileEntry(
                        path = path,
                        name = file.name,
                        isDirectory = false,
                        sizeBytes = size,
                        lastModifiedMillis = modMillis,
                        extension = ext,
                        mimeType = fileRepository.guessMimeType(ext),
                        parentName = file.parentFile?.name ?: "Internal"
                    )
                    topLargest.offer(entry)
                    if (topLargest.size > 20) topLargest.poll()
                }
            }

            // 1. Fast MediaStore scan
            try {
                val uri = MediaStore.Files.getContentUri("external")
                val projection = arrayOf(
                    MediaStore.MediaColumns.DATA,
                    MediaStore.MediaColumns.SIZE,
                    MediaStore.MediaColumns.DATE_MODIFIED
                )
                context.contentResolver.query(
                    uri,
                    projection,
                    "${MediaStore.MediaColumns.SIZE} > 0",
                    null,
                    null
                )?.use { cursor ->
                    val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    val modCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    if (dataCol >= 0 && sizeCol >= 0) {
                        while (cursor.moveToNext()) {
                            coroutineContext.ensureActive()
                            val path = cursor.getString(dataCol) ?: continue
                            if (path.contains("/Android/data/") || path.contains("/Android/obb/")) continue
                            val size = cursor.getLong(sizeCol)
                            val modMillis = if (modCol >= 0) cursor.getLong(modCol) * 1000L else 0L
                            recordFile(path, size, modMillis)
                        }
                    }
                }
            } catch (_: Exception) {
                // Continue with filesystem walk
            }

            // 2. Safe filesystem walk for non-indexed files (e.g. Downloads, APKs, archives)
            suspend fun walkDir(dir: File, depth: Int) {
                coroutineContext.ensureActive()
                if (depth > 8) return
                val list = try {
                    dir.listFiles()
                } catch (_: Exception) {
                    null
                } ?: return

                for (child in list) {
                    coroutineContext.ensureActive()
                    if (child.isDirectory) {
                        if (child.name.equals("Android", ignoreCase = true) &&
                            child.parentFile?.absolutePath == root.absolutePath
                        ) continue
                        walkDir(child, depth + 1)
                    } else if (child.isFile) {
                        recordFile(child.absolutePath, child.length(), child.lastModified())
                    }
                }
            }
            walkDir(root, 0)

            val result = StorageCategoryBreakdown(
                totalBytes = totalBytes,
                usedBytes = usedBytes,
                imagesBytes = images,
                videosBytes = videos,
                audioBytes = audio,
                docsBytes = docs,
                apksBytes = apks,
                otherBytes = other,
                largestFiles = topLargest.sortedByDescending { it.sizeBytes },
                lastScannedMillis = System.currentTimeMillis()
            )
            _cachedBreakdown.value = result
            result
        }
}
