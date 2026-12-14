package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.coroutineContext

/**
 * Scans device storage safely on Dispatchers.IO for 4 real reclaimable categories:
 * 1. Cache (app cache + leftover .tmp/.log/.bak/.thumbnails files in public storage)
 * 2. Duplicate photos (delegated to DuplicateFinder)
 * 3. Old APKs (installers already installed at that version or newer)
 * 4. Empty folders (bottom-up walk excluding protected system directories)
 *
 * Strictly NEVER touches Android/data, Android/obb, or personal media outside toggled categories.
 */
class JunkScanner(
    private val context: Context,
    private val duplicateFinder: DuplicateFinder,
    private val prefs: Prefs
) {
    private val tempExtensions = setOf("tmp", "temp", "log", "bak", "chk", "part")
    private val protectedFolderNames = setOf(
        "Android", "DCIM", "Pictures", "Downloads", "Download",
        "Documents", "Music", "Movies", "Notifications", "Ringtones", "Alarms", "Podcasts"
    )

    private val _lastScan = MutableStateFlow<JunkScanResult?>(null)
    val lastScan: StateFlow<JunkScanResult?> = _lastScan.asStateFlow()

    suspend fun scanAll(
        onProgress: ((Float, String) -> Unit)? = null
    ): JunkScanResult = withContext(Dispatchers.IO) {
        val root = Environment.getExternalStorageDirectory()

        onProgress?.invoke(0.15f, "Scanning cache & temp files...")
        val cacheItems = scanCacheAndTemp(root)

        onProgress?.invoke(0.45f, "Checking duplicate photos...")
        val duplicates = duplicateFinder.findDuplicatePhotos { status ->
            onProgress?.invoke(0.55f, status)
        }

        onProgress?.invoke(0.75f, "Inspecting APK installers...")
        val oldApks = scanOldApks(root)

        onProgress?.invoke(0.90f, "Finding empty folders...")
        val emptyFolders = scanEmptyFolders(root)

        val result = JunkScanResult(
            cacheItems = cacheItems,
            duplicatePhotos = duplicates,
            oldApks = oldApks,
            emptyFolders = emptyFolders,
            scannedAtMillis = System.currentTimeMillis()
        )
        _lastScan.value = result
        onProgress?.invoke(1f, "Scan complete")
        result
    }

    private suspend fun scanCacheAndTemp(root: File): List<JunkItem> {
        val items = mutableListOf<JunkItem>()
        val seen = HashSet<String>()

        // 1. App's own internal & external cache
        listOfNotNull(context.cacheDir, context.externalCacheDir).forEach { cacheRoot ->
            cacheRoot.walkTopDown().forEach { f ->
                coroutineContext.ensureActive()
                if (f.isFile && f.length() > 0L && seen.add(f.absolutePath)) {
                    items.add(JunkItem(f.absolutePath, f.name, f.length(), "App cache"))
                }
            }
        }

        // 2. Public storage temp/log/.thumbnails leftovers (never Android/data or Android/obb)
        suspend fun walk(dir: File, depth: Int) {
            coroutineContext.ensureActive()
            if (depth > 6) return
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                null
            } ?: return

            for (child in children) {
                coroutineContext.ensureActive()
                if (child.isDirectory) {
                    if (child.name.equals("Android", ignoreCase = true) &&
                        child.parentFile?.absolutePath == root.absolutePath
                    ) continue

                    if (child.name.equals(".thumbnails", ignoreCase = true)) {
                        child.listFiles()?.forEach { thumb ->
                            if (thumb.isFile && thumb.length() > 0L && seen.add(thumb.absolutePath)) {
                                items.add(JunkItem(thumb.absolutePath, thumb.name, thumb.length(), "Thumbnail cache"))
                            }
                        }
                    } else {
                        walk(child, depth + 1)
                    }
                } else if (child.isFile) {
                    val ext = child.extension.lowercase(Locale.US)
                    if (ext in tempExtensions && child.length() > 0L && seen.add(child.absolutePath)) {
                        items.add(JunkItem(child.absolutePath, child.name, child.length(), "Temp .$ext"))
                    }
                }
            }
        }
        walk(root, 0)
        return items
    }

    @Suppress("DEPRECATION")
    private suspend fun scanOldApks(root: File): List<JunkItem> {
        val pm = context.packageManager
        val oldApks = mutableListOf<JunkItem>()

        suspend fun walk(dir: File, depth: Int) {
            coroutineContext.ensureActive()
            if (depth > 6) return
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                null
            } ?: return

            for (child in children) {
                coroutineContext.ensureActive()
                if (child.isDirectory) {
                    if (child.name.equals("Android", ignoreCase = true) &&
                        child.parentFile?.absolutePath == root.absolutePath
                    ) continue
                    walk(child, depth + 1)
                } else if (child.isFile && child.extension.equals("apk", ignoreCase = true)) {
                    val archiveInfo = try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageArchiveInfo(child.absolutePath, PackageManager.PackageInfoFlags.of(0))
                        } else {
                            pm.getPackageArchiveInfo(child.absolutePath, 0)
                        }
                    } catch (_: Exception) {
                        null
                    }

                    if (archiveInfo != null) {
                        val pkgName = archiveInfo.packageName
                        val apkVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            archiveInfo.longVersionCode
                        } else {
                            archiveInfo.versionCode.toLong()
                        }

                        val installedInfo = try {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0))
                            } else {
                                pm.getPackageInfo(pkgName, 0)
                            }
                        } catch (_: PackageManager.NameNotFoundException) {
                            null
                        } catch (_: Exception) {
                            null
                        }

                        if (installedInfo != null) {
                            val installedVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                installedInfo.longVersionCode
                            } else {
                                installedInfo.versionCode.toLong()
                            }
                            if (installedVersion >= apkVersion) {
                                oldApks.add(
                                    JunkItem(
                                        path = child.absolutePath,
                                        name = child.name,
                                        sizeBytes = child.length(),
                                        detail = "Already installed"
                                    )
                                )
                            }
                        }
                    } else if (child.length() == 0L) {
                        oldApks.add(
                            JunkItem(
                                path = child.absolutePath,
                                name = child.name,
                                sizeBytes = child.length(),
                                detail = "Corrupted APK"
                            )
                        )
                    }
                }
            }
        }

        walk(root, 0)
        return oldApks
    }

    private suspend fun scanEmptyFolders(root: File): List<JunkItem> {
        val empties = mutableListOf<JunkItem>()

        suspend fun checkEmpty(dir: File, depth: Int): Boolean {
            coroutineContext.ensureActive()
            if (depth > 6) return false
            val children = try {
                dir.listFiles()
            } catch (_: Exception) {
                return false
            } ?: return false

            if (children.isEmpty()) {
                val isProtectedRoot = depth == 1 && dir.name in protectedFolderNames
                val isHidden = dir.name.startsWith(".")
                if (depth > 0 && !isProtectedRoot && !isHidden) {
                    empties.add(JunkItem(dir.absolutePath, dir.name, 0L, "Empty folder"))
                    return true
                }
                return false
            }

            var allEmptySubdirs = true
            for (child in children) {
                coroutineContext.ensureActive()
                if (child.isFile) {
                    allEmptySubdirs = false
                } else if (child.isDirectory) {
                    if (depth == 0 && child.name.equals("Android", ignoreCase = true)) {
                        allEmptySubdirs = false
                        continue
                    }
                    if (!checkEmpty(child, depth + 1)) {
                        allEmptySubdirs = false
                    }
                }
            }
            return allEmptySubdirs
        }

        checkEmpty(root, 0)
        return empties
    }

    suspend fun cleanSelected(
        scan: JunkScanResult,
        cleanCache: Boolean,
        cleanDuplicates: Boolean,
        cleanOldApks: Boolean,
        cleanEmptyFolders: Boolean
    ): Pair<Int, Long> = withContext(Dispatchers.IO) {
        var removedCount = 0
        var freedBytes = 0L

        suspend fun deleteItems(items: List<JunkItem>) {
            for (item in items) {
                coroutineContext.ensureActive()
                val f = File(item.path)
                if (!f.exists()) continue
                val size = if (f.isFile) f.length() else 0L
                val ext = f.extension
                val ok = if (f.isDirectory) {
                    (f.listFiles()?.isEmpty() == true) && f.delete()
                } else {
                    f.delete()
                }
                if (ok) {
                    removedCount++
                    freedBytes += size
                    if (size > 0L) prefs.recordRemovedBytes(size, ext)
                }
            }
        }

        if (cleanCache) deleteItems(scan.cacheItems)
        if (cleanDuplicates) deleteItems(scan.duplicatePhotos)
        if (cleanOldApks) deleteItems(scan.oldApks)
        if (cleanEmptyFolders) deleteItems(scan.emptyFolders)

        prefs.recordCleanedNow()
        removedCount to freedBytes
    }
}
