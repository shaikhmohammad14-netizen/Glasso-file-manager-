package com.example.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StorageStats(
    private val context: Context,
    private val prefs: Prefs
) {
    fun internalRootPath(): String = Environment.getExternalStorageDirectory().absolutePath

    suspend fun getStorageVolumes(): List<StorageVolumeInfo> = withContext(Dispatchers.IO) {
        val volumes = mutableListOf<StorageVolumeInfo>()

        // 1. Real Internal shared storage via StatFs
        val internalDir = Environment.getExternalStorageDirectory()
        val internalStat = safeStatFs(internalDir.absolutePath)
        volumes.add(
            StorageVolumeInfo(
                id = "internal",
                label = "Internal",
                type = StorageVolumeType.INTERNAL,
                rootPath = internalDir.absolutePath,
                totalBytes = internalStat.first,
                usedBytes = internalStat.second,
                freeBytes = internalStat.third,
                isConnected = true
            )
        )

        // 2. Real mounted removable SD Card(s) via StorageManager.storageVolumes
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        storageManager?.storageVolumes?.forEachIndexed { index, vol ->
            if (vol.isRemovable && vol.state == Environment.MEDIA_MOUNTED) {
                val dir = resolveVolumeDirectory(vol)
                if (dir != null && dir.exists()) {
                    val stat = safeStatFs(dir.absolutePath)
                    if (stat.first > 0L) {
                        volumes.add(
                            StorageVolumeInfo(
                                id = "sd_$index",
                                label = vol.getDescription(context)?.takeIf { it.isNotBlank() } ?: "SD Card",
                                type = StorageVolumeType.SD_CARD,
                                rootPath = dir.absolutePath,
                                totalBytes = stat.first,
                                usedBytes = stat.second,
                                freeBytes = stat.third,
                                isConnected = true,
                                isReadOnly = !dir.canWrite()
                            )
                        )
                    }
                }
            }
        }

        // 3. Cloud storage card (never fake sizes — explicit Connect Google Drive state)
        volumes.add(
            StorageVolumeInfo(
                id = "cloud",
                label = "Cloud",
                type = StorageVolumeType.CLOUD,
                rootPath = null,
                totalBytes = 0L,
                usedBytes = 0L,
                freeBytes = 0L,
                isConnected = false
            )
        )

        volumes
    }

    private fun resolveVolumeDirectory(volume: StorageVolume): File? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            volume.directory
        } else {
            try {
                val method = StorageVolume::class.java.getMethod("getPathFile")
                method.invoke(volume) as? File
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun safeStatFs(path: String): Triple<Long, Long, Long> {
        return try {
            val stat = StatFs(path)
            val total = stat.totalBytes
            val free = stat.availableBytes
            val used = (total - free).coerceAtLeast(0L)
            Triple(total, used, free)
        } catch (_: Exception) {
            Triple(0L, 0L, 0L)
        }
    }

    suspend fun getFolderSummaries(showHidden: Boolean): List<FolderSummary> = withContext(Dispatchers.IO) {
        val folders = listOf(
            Triple("Downloads", Environment.DIRECTORY_DOWNLOADS, "downloads"),
            Triple("Pictures", Environment.DIRECTORY_PICTURES, "pictures"),
            Triple("Documents", Environment.DIRECTORY_DOCUMENTS, "documents"),
            Triple("Music", Environment.DIRECTORY_MUSIC, "music"),
            Triple("Videos", Environment.DIRECTORY_MOVIES, "videos")
        )
        folders.map { (title, envDir, iconKey) ->
            val dir = Environment.getExternalStoragePublicDirectory(envDir)
            val count = try {
                val list = dir.listFiles() ?: emptyArray()
                if (showHidden) list.size else list.count { !it.name.startsWith(".") }
            } catch (_: Exception) {
                0
            }
            FolderSummary(
                name = title,
                path = dir.absolutePath,
                itemCount = count,
                iconKey = iconKey
            )
        }
    }

    /**
     * Computes real 6-month Added vs Removed storage activity.
     * Added comes from MediaStore file modified timestamps & sizes; Removed comes from persisted Frost Files deletions.
     */
    suspend fun getSixMonthActivity(filter: StatFilter): List<MonthlyStatPoint> = withContext(Dispatchers.IO) {
        val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthLabelFmt = SimpleDateFormat("MMM", Locale.getDefault())

        // Build last 6 months ending at current month
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, -5)
        }
        val sixMonthsStartSec = cal.timeInMillis / 1000L

        val months = mutableListOf<Pair<String, String>>()
        val iterCal = cal.clone() as Calendar
        repeat(6) {
            months.add(monthKeyFmt.format(iterCal.time) to monthLabelFmt.format(iterCal.time))
            iterCal.add(Calendar.MONTH, 1)
        }

        val addedMap = mutableMapOf<String, Long>()
        months.forEach { (k, _) -> addedMap[k] = 0L }

        val uri = when (filter) {
            StatFilter.ALL -> MediaStore.Files.getContentUri("external")
            StatFilter.IMAGES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            StatFilter.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED
        )
        val selection = "${MediaStore.MediaColumns.DATE_MODIFIED} >= ? AND ${MediaStore.MediaColumns.SIZE} > 0"
        val selectionArgs = arrayOf(sixMonthsStartSec.toString())

        try {
            context.contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                val dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                if (sizeCol >= 0 && dateCol >= 0) {
                    val tempDate = Date()
                    while (cursor.moveToNext()) {
                        val size = cursor.getLong(sizeCol)
                        val modSec = cursor.getLong(dateCol)
                        if (size > 0L && modSec >= sixMonthsStartSec) {
                            tempDate.time = modSec * 1000L
                            val key = monthKeyFmt.format(tempDate)
                            if (addedMap.containsKey(key)) {
                                addedMap[key] = (addedMap[key] ?: 0L) + size
                            }
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            // Permission not granted yet; leave zeroed so clean empty state shows
        } catch (_: Exception) {
            // Safe fallback
        }

        val removedMap = prefs.getRemovedBytesForMonths(months.map { it.first }, filter)

        months.map { (key, label) ->
            MonthlyStatPoint(
                yearMonthKey = key,
                monthLabel = label,
                addedBytes = addedMap[key] ?: 0L,
                removedBytes = removedMap[key] ?: 0L
            )
        }
    }
}
