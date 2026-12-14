package com.example

import android.app.Application
import android.content.Context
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

class FrostApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext)
    }
}
