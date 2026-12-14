package com.example.data

import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.coroutines.coroutineContext

class FileRepository(
    private val context: Context,
    private val prefs: Prefs
) {
    private val docExtensions = setOf(
        "pdf", "doc", "docx", "txt", "md", "rtf", "odt", "xls", "xlsx", "csv", "ppt", "pptx"
    )

    fun toFileEntry(file: File): FileEntry {
        val isDir = file.isDirectory
        val ext = if (isDir) "" else file.extension.lowercase(Locale.US)
        val count = if (isDir) {
            try {
                file.list()?.size ?: 0
            } catch (_: Exception) {
                0
            }
        } else 0
        val mime = if (isDir) "resource/folder" else guessMimeType(ext)
        return FileEntry(
            path = file.absolutePath,
            name = file.name,
            isDirectory = isDir,
            sizeBytes = if (isDir) 0L else file.length(),
            lastModifiedMillis = file.lastModified(),
            itemCount = count,
            extension = ext,
            mimeType = mime,
            parentName = file.parentFile?.name ?: "Internal"
        )
    }

    fun guessMimeType(extension: String): String {
        val ext = extension.lowercase(Locale.US)
        if (ext == "apk") return "application/vnd.android.package-archive"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    suspend fun listDirectory(
        dirPath: String,
        showHidden: Boolean,
        sortOption: SortOption,
        foldersFirst: Boolean
    ): Result<List<FileEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(dirPath)
            if (!dir.exists() || !dir.isDirectory) {
                return@runCatching emptyList()
            }
            val raw = dir.listFiles() ?: emptyArray()
            val filtered = raw.filter { showHidden || !it.name.startsWith(".") }
                .map { toFileEntry(it) }
            sortEntries(filtered, sortOption, foldersFirst)
        }
    }

    suspend fun searchFiles(
        rootPath: String,
        query: String,
        wholeStorage: Boolean,
        showHidden: Boolean,
        sortOption: SortOption,
        foldersFirst: Boolean
    ): List<FileEntry> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val startDir = File(if (wholeStorage) Environment.getExternalStorageDirectory().absolutePath else rootPath)
        val results = mutableListOf<FileEntry>()
        val maxResults = 150

        suspend fun walk(dir: File, depth: Int) {
            coroutineContext.ensureActive()
            if (results.size >= maxResults || depth > 8) return
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                null
            } ?: return

            for (child in children) {
                coroutineContext.ensureActive()
                if (results.size >= maxResults) return
                if (!showHidden && child.name.startsWith(".")) continue
                // Never descend into restricted Android/data or Android/obb
                if (child.isDirectory && child.name.equals("Android", ignoreCase = true) &&
                    child.parentFile?.absolutePath == Environment.getExternalStorageDirectory().absolutePath
                ) {
                    continue
                }
                if (child.name.contains(trimmed, ignoreCase = true)) {
                    results.add(toFileEntry(child))
                }
                if (child.isDirectory && wholeStorage) {
                    walk(child, depth + 1)
                }
            }
        }

        walk(startDir, 0)
        sortEntries(results, sortOption, foldersFirst)
    }

    suspend fun getRecentFiles(limit: Int = 6, showHidden: Boolean = false): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val results = mutableListOf<FileEntry>()
            val seenPaths = HashSet<String>()

            // 1. Fast MediaStore query sorted by DATE_MODIFIED DESC
            val uri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.MediaColumns.DATA,
                MediaStore.MediaColumns.SIZE,
                MediaStore.MediaColumns.DATE_MODIFIED
            )
            try {
                context.contentResolver.query(
                    uri,
                    projection,
                    "${MediaStore.MediaColumns.SIZE} > 0",
                    null,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (dataCol >= 0) {
                        while (cursor.moveToNext() && results.size < limit) {
                            val path = cursor.getString(dataCol) ?: continue
                            if (path.contains("/Android/data/") || path.contains("/Android/obb/")) continue
                            val file = File(path)
                            if (!file.exists() || file.isDirectory) continue
                            if (!showHidden && file.name.startsWith(".")) continue
                            if (seenPaths.add(file.absolutePath)) {
                                results.add(toFileEntry(file))
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall back to direct folder scan below
            }

            // 2. Supplement from public directories if MediaStore returned few results
            if (results.size < limit) {
                val publicDirs = listOf(
                    Environment.DIRECTORY_DOWNLOADS,
                    Environment.DIRECTORY_PICTURES,
                    Environment.DIRECTORY_DOCUMENTS,
                    Environment.DIRECTORY_MOVIES,
                    Environment.DIRECTORY_MUSIC
                ).map { Environment.getExternalStoragePublicDirectory(it) }

                val scanned = mutableListOf<FileEntry>()
                for (dir in publicDirs) {
                    dir.listFiles()?.forEach { f ->
                        if (f.isFile && (showHidden || !f.name.startsWith(".")) && seenPaths.add(f.absolutePath)) {
                            scanned.add(toFileEntry(f))
                        }
                    }
                }
                results.addAll(scanned.sortedByDescending { it.lastModifiedMillis })
            }

            results.sortedByDescending { it.lastModifiedMillis }.take(limit)
        }

    suspend fun getDocumentFiles(showHidden: Boolean = false): List<FileEntry> = withContext(Dispatchers.IO) {
        val root = Environment.getExternalStorageDirectory()
        val found = mutableListOf<FileEntry>()

        suspend fun scan(dir: File, depth: Int) {
            coroutineContext.ensureActive()
            if (depth > 5 || found.size >= 200) return
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                null
            } ?: return
            for (child in children) {
                if (!showHidden && child.name.startsWith(".")) continue
                if (child.isDirectory && child.name.equals("Android", ignoreCase = true) &&
                    child.parentFile?.absolutePath == root.absolutePath
                ) continue
                if (child.isDirectory) {
                    scan(child, depth + 1)
                } else if (child.extension.lowercase(Locale.US) in docExtensions) {
                    found.add(toFileEntry(child))
                }
            }
        }

        scan(root, 0)
        found.sortedByDescending { it.lastModifiedMillis }
    }

    fun sortEntries(
        list: List<FileEntry>,
        sortOption: SortOption,
        foldersFirst: Boolean
    ): List<FileEntry> {
        val comparator: Comparator<FileEntry> = when (sortOption) {
            SortOption.NAME_ASC -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            SortOption.DATE_DESC -> compareByDescending { it.lastModifiedMillis }
            SortOption.SIZE_DESC -> compareByDescending { it.sizeBytes }
            SortOption.TYPE_ASC -> compareBy<FileEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.extension }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        }
        return if (foldersFirst) {
            list.sortedWith(compareByDescending<FileEntry> { it.isDirectory }.then(comparator))
        } else {
            list.sortedWith(comparator)
        }
    }

    suspend fun createFolder(parentPath: String, folderName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanName = folderName.trim()
                require(cleanName.isNotEmpty() && !cleanName.contains("/")) { "Invalid folder name" }
                val target = File(parentPath, cleanName)
                require(!target.exists()) { "A file or folder with that name already exists" }
                check(target.mkdirs()) { "Could not create folder (storage may be read-only)" }
                target
            }
        }

    suspend fun renameFile(path: String, newName: String): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val source = File(path)
                require(source.exists()) { "File no longer exists" }
                val clean = newName.trim()
                require(clean.isNotEmpty() && !clean.contains("/")) { "Invalid name" }
                val dest = File(source.parentFile, clean)
                require(!dest.exists()) { "An item named \"$clean\" already exists" }
                check(source.renameTo(dest)) { "Rename failed (permission or read-only volume)" }
                scanPaths(listOf(source.absolutePath, dest.absolutePath))
                dest
            }
        }

    suspend fun deleteFiles(paths: List<String>): Result<Pair<Int, Long>> =
        withContext(Dispatchers.IO) {
            runCatching {
                var deletedCount = 0
                var freedBytes = 0L
                val scannedPaths = mutableListOf<String>()

                for (p in paths) {
                    coroutineContext.ensureActive()
                    val file = File(p)
                    if (!file.exists()) continue
                    if (file.isDirectory) {
                        val size = computeDirSize(file)
                        if (file.deleteRecursively()) {
                            deletedCount++
                            freedBytes += size
                            scannedPaths.add(p)
                            prefs.recordRemovedBytes(size)
                        }
                    } else {
                        val size = file.length()
                        val ext = file.extension
                        if (file.delete()) {
                            deletedCount++
                            freedBytes += size
                            scannedPaths.add(p)
                            prefs.recordRemovedBytes(size, ext)
                        }
                    }
                }
                if (scannedPaths.isNotEmpty()) {
                    scanPaths(scannedPaths)
                }
                deletedCount to freedBytes
            }
        }

    suspend fun copyOrMoveFiles(
        paths: List<String>,
        destDirPath: String,
        move: Boolean,
        onProgress: (Float, String) -> Unit
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val destDir = File(destDirPath)
            require(destDir.exists() && destDir.isDirectory) { "Destination folder not found" }
            require(destDir.canWrite()) { "Destination storage is read-only" }

            var completed = 0
            val total = paths.size.coerceAtLeast(1)
            val updatedPaths = mutableListOf<String>()

            for ((index, sourcePath) in paths.withIndex()) {
                coroutineContext.ensureActive()
                val source = File(sourcePath)
                if (!source.exists()) continue
                onProgress(index.toFloat() / total.toFloat(), source.name)

                val target = resolveUniqueTarget(destDir, source.name)
                if (target.absolutePath.startsWith(source.absolutePath + File.separator)) {
                    throw IllegalArgumentException("Cannot copy a folder inside itself")
                }

                if (move && source.renameTo(target)) {
                    completed++
                    updatedPaths.add(source.absolutePath)
                    updatedPaths.add(target.absolutePath)
                } else {
                    if (source.isDirectory) {
                        source.copyRecursively(target, overwrite = false)
                    } else {
                        source.copyTo(target, overwrite = false)
                    }
                    if (move) {
                        source.deleteRecursively()
                        updatedPaths.add(source.absolutePath)
                    }
                    completed++
                    updatedPaths.add(target.absolutePath)
                }
            }
            onProgress(1f, "Done")
            if (updatedPaths.isNotEmpty()) scanPaths(updatedPaths)
            completed
        }
    }

    private fun resolveUniqueTarget(destDir: File, originalName: String): File {
        var candidate = File(destDir, originalName)
        if (!candidate.exists()) return candidate
        val dot = originalName.lastIndexOf('.')
        val base = if (dot > 0) originalName.substring(0, dot) else originalName
        val ext = if (dot > 0) originalName.substring(dot) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(destDir, "$base ($counter)$ext")
            counter++
        }
        return candidate
    }

    private fun computeDirSize(dir: File): Long {
        var total = 0L
        dir.walkTopDown().forEach { if (it.isFile) total += it.length() }
        return total
    }

    /**
     * Zips selected folders to a SAF output Uri chosen by the user.
     */
    suspend fun createBackupZip(
        folderPaths: Set<String>,
        destUri: Uri,
        onProgress: (String) -> Unit
    ): Result<Pair<Int, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val targets = folderPaths.map { File(it) }.filter { it.exists() }
            require(targets.isNotEmpty()) { "No valid folders selected for backup" }

            var fileCount = 0
            var totalBytes = 0L

            context.contentResolver.openOutputStream(destUri)?.use { rawOut ->
                ZipOutputStream(BufferedOutputStream(rawOut)).use { zos ->
                    val buffer = ByteArray(16 * 1024)
                    for (rootFolder in targets) {
                        val baseName = rootFolder.name
                        rootFolder.walkTopDown().forEach { file ->
                            coroutineContext.ensureActive()
                            if (file.isFile) {
                                onProgress(file.name)
                                val relPath = file.relativeTo(rootFolder).path
                                val entryName = "$baseName/$relPath"
                                zos.putNextEntry(ZipEntry(entryName))
                                FileInputStream(file).use { fis ->
                                    var len: Int
                                    while (fis.read(buffer).also { len = it } > 0) {
                                        zos.write(buffer, 0, len)
                                    }
                                }
                                zos.closeEntry()
                                fileCount++
                                totalBytes += file.length()
                            }
                        }
                    }
                }
            } ?: error("Unable to open destination file for writing")

            prefs.markFoldersBackedUp(folderPaths)
            fileCount to totalBytes
        }
    }

    /**
     * Imports shared Uri(s) from Android Share-to intents into Downloads.
     */
    suspend fun importSharedUris(uris: List<Uri>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloads.exists()) downloads.mkdirs()
            var imported = 0
            for (uri in uris) {
                val name = queryDisplayName(uri) ?: "shared_${System.currentTimeMillis()}"
                val dest = resolveUniqueTarget(downloads, name)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                }
                scanPaths(listOf(dest.absolutePath))
                imported++
            }
            imported
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    fun getContentUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun buildOpenIntent(file: File): Intent {
        val uri = getContentUri(file)
        val mime = guessMimeType(file.extension)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildShareIntent(files: List<File>): Intent {
        val uris = ArrayList(files.filter { it.isFile }.map { getContentUri(it) })
        return if (uris.size == 1) {
            val mime = guessMimeType(files.first().extension)
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }

    private fun scanPaths(paths: List<String>) {
        try {
            MediaScannerConnection.scanFile(context, paths.toTypedArray(), null, null)
        } catch (_: Exception) {
            // Non-fatal
        }
    }
}
