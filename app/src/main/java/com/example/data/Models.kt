package com.example.data

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class FileEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val itemCount: Int = 0,
    val extension: String = "",
    val mimeType: String = "*/*",
    val parentName: String = ""
) {
    val typeLabel: String
        get() = when {
            isDirectory -> "Folder"
            extension.isNotBlank() -> extension.uppercase(Locale.US)
            else -> "File"
        }
}

enum class StorageVolumeType { INTERNAL, SD_CARD, CLOUD }

data class StorageVolumeInfo(
    val id: String,
    val label: String,
    val type: StorageVolumeType,
    val rootPath: String?,
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long,
    val isConnected: Boolean = true,
    val isReadOnly: Boolean = false
) {
    val usedPercent: Int
        get() = if (totalBytes > 0L) {
            ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
}

data class FolderSummary(
    val name: String,
    val path: String,
    val itemCount: Int,
    val iconKey: String
)

enum class StatFilter(val label: String) {
    ALL("All files"),
    IMAGES("Images"),
    VIDEOS("Videos")
}

data class MonthlyStatPoint(
    val yearMonthKey: String,
    val monthLabel: String,
    val addedBytes: Long,
    val removedBytes: Long
)

enum class SortOption(val label: String) {
    NAME_ASC("Name (A–Z)"),
    DATE_DESC("Newest first"),
    SIZE_DESC("Largest first"),
    TYPE_ASC("File type")
}

data class StorageCategoryBreakdown(
    val totalBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val imagesBytes: Long = 0L,
    val videosBytes: Long = 0L,
    val audioBytes: Long = 0L,
    val docsBytes: Long = 0L,
    val apksBytes: Long = 0L,
    val otherBytes: Long = 0L,
    val largestFiles: List<FileEntry> = emptyList(),
    val lastScannedMillis: Long = 0L
) {
    val usedPercent: Int
        get() = if (totalBytes > 0L) {
            ((usedBytes.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
}

data class JunkItem(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val detail: String = ""
)

data class JunkScanResult(
    val cacheItems: List<JunkItem> = emptyList(),
    val duplicatePhotos: List<JunkItem> = emptyList(),
    val oldApks: List<JunkItem> = emptyList(),
    val emptyFolders: List<JunkItem> = emptyList(),
    val scannedAtMillis: Long = 0L
) {
    val cacheBytes: Long get() = cacheItems.sumOf { it.sizeBytes }
    val duplicateBytes: Long get() = duplicatePhotos.sumOf { it.sizeBytes }
    val oldApkBytes: Long get() = oldApks.sumOf { it.sizeBytes }
    val emptyFolderBytes: Long get() = emptyFolders.sumOf { it.sizeBytes }
    val totalBytes: Long get() = cacheBytes + duplicateBytes + oldApkBytes + emptyFolderBytes
}

data class VaultFileEntry(
    val id: String,
    val originalName: String,
    val sizeBytes: Long,
    val addedMillis: Long,
    val mimeType: String
)

object FormatUtils {
    private val oneDecimal = DecimalFormat("0.#")

    fun formatSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        val tb = gb * 1024.0
        return when {
            bytes >= tb -> "${oneDecimal.format(bytes / tb)} TB"
            bytes >= gb -> "${oneDecimal.format(bytes / gb)} GB"
            bytes >= mb -> "${oneDecimal.format(bytes / mb)} MB"
            bytes >= kb -> "${oneDecimal.format(bytes / kb)} KB"
            else -> "$bytes B"
        }
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Unknown"
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = millis }

        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
        val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)

        return when {
            sameYear && dayDiff == 0 -> {
                val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                "Today ${timeFmt.format(Date(millis))}"
            }
            sameYear && dayDiff == 1 -> "Yesterday"
            sameYear -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(Date(millis))
            else -> SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(millis))
        }
    }

    fun formatCount(count: Int, singular: String, plural: String): String {
        val formatted = DecimalFormat("#,###").format(count)
        return "$formatted ${if (count == 1) singular else plural}"
    }
}
