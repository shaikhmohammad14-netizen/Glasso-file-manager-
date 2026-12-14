package com.example.data

import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Locale
import kotlin.coroutines.coroutineContext

/**
 * Finds real duplicate photos using a 3-stage pipeline:
 * 1. Group images by exact byte size (> 0)
 * 2. Compute fast partial SHA-256 hash (first 8KB + last 8KB) for size collisions
 * 3. Compute full SHA-256 hash on partial-hash collisions; keep 1 original per group
 */
class DuplicateFinder(private val context: Context) {

    private val imageExts = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp")

    suspend fun findDuplicatePhotos(onProgress: ((String) -> Unit)? = null): List<JunkItem> =
        withContext(Dispatchers.IO) {
            val candidates = mutableListOf<File>()
            val seenPaths = HashSet<String>()

            // Gather images via MediaStore first
            try {
                val projection = arrayOf(MediaStore.Images.Media.DATA, MediaStore.Images.Media.SIZE)
                context.contentResolver.query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    "${MediaStore.Images.Media.SIZE} > 0",
                    null,
                    null
                )?.use { cursor ->
                    val dataCol = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                    if (dataCol >= 0) {
                        while (cursor.moveToNext()) {
                            coroutineContext.ensureActive()
                            val path = cursor.getString(dataCol) ?: continue
                            if (path.contains("/Android/data/") || path.contains("/Android/obb/")) continue
                            val file = File(path)
                            if (file.exists() && file.isFile && file.length() > 0L && seenPaths.add(file.absolutePath)) {
                                candidates.add(file)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Supplement with direct public scan
            }

            // Supplement from Pictures, DCIM, Downloads
            val dirs = listOf(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM),
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            )
            for (dir in dirs) {
                if (!dir.exists()) continue
                dir.walkTopDown().maxDepth(5).forEach { file ->
                    coroutineContext.ensureActive()
                    if (file.isFile &&
                        !file.name.startsWith(".") &&
                        file.extension.lowercase(Locale.US) in imageExts &&
                        file.length() > 0L &&
                        seenPaths.add(file.absolutePath)
                    ) {
                        candidates.add(file)
                    }
                }
            }

            // Stage 1: Group by exact file size
            val bySize = candidates.groupBy { it.length() }.filterValues { it.size > 1 }
            if (bySize.isEmpty()) return@withContext emptyList()

            val duplicates = mutableListOf<JunkItem>()

            // Stage 2: Partial hash (first 8KB + last 8KB)
            for ((size, group) in bySize) {
                coroutineContext.ensureActive()
                onProgress?.invoke("Hashing ${group.size} photos...")
                val byPartial = group.groupBy { file -> partialSha256(file) }
                    .filterKeys { it != null }
                    .filterValues { it.size > 1 }

                // Stage 3: Full SHA-256 hash on partial matches
                for ((_, partialGroup) in byPartial) {
                    coroutineContext.ensureActive()
                    val byFull = partialGroup.groupBy { file -> fullSha256(file) }
                        .filterKeys { it != null }
                        .filterValues { it.size > 1 }

                    for ((_, exactCopies) in byFull) {
                        // Keep the oldest copy (original), mark the rest as safe redundant duplicates
                        val sorted = exactCopies.sortedBy { it.lastModified() }
                        val keptName = sorted.first().name
                        sorted.drop(1).forEach { dup ->
                            duplicates.add(
                                JunkItem(
                                    path = dup.absolutePath,
                                    name = dup.name,
                                    sizeBytes = size,
                                    detail = "Duplicate of $keptName"
                                )
                            )
                        }
                    }
                }
            }

            duplicates
        }

    private fun partialSha256(file: File): String? {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val chunk = 8192
            val len = file.length()
            RandomAccessFile(file, "r").use { raf ->
                val buf = ByteArray(chunk)
                val readHead = raf.read(buf, 0, minOf(chunk.toLong(), len).toInt())
                if (readHead > 0) md.update(buf, 0, readHead)
                if (len > chunk) {
                    val tailStart = (len - chunk).coerceAtLeast(chunk.toLong())
                    raf.seek(tailStart)
                    val readTail = raf.read(buf, 0, (len - tailStart).toInt())
                    if (readTail > 0) md.update(buf, 0, readTail)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }

    private fun fullSha256(file: File): String? {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(32 * 1024)
            file.inputStream().use { input ->
                var read: Int
                while (input.read(buf).also { read = it } > 0) {
                    md.update(buf, 0, read)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            null
        }
    }
}
