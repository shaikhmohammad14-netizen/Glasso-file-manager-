package com.example

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.DuplicateFinder
import com.example.data.FileRepository
import com.example.data.JunkScanner
import com.example.data.MediaScanner
import com.example.data.Prefs
import com.example.data.StorageStats
import com.example.data.VaultManager

class AppContainer(context: Context) {
    val prefs = Prefs(context)
    val storageStats = StorageStats(context, prefs)
    val fileRepository = FileRepository(context, prefs)
    val mediaScanner = MediaScanner(context, fileRepository)
    val duplicateFinder = DuplicateFinder(context)
    val junkScanner = JunkScanner(context, duplicateFinder, prefs)
    val vaultManager = VaultManager(context, prefs)
}

class FrostApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.28)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("frost_thumb_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(120)
            .build()
    }
}
