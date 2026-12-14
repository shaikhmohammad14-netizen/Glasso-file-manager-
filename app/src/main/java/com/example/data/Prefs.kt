package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.FrostAppearanceMode
import com.example.ui.theme.FrostThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.frostDataStore: DataStore<Preferences> by preferencesDataStore(name = "frost_files_prefs")

data class FrostPreferences(
    val theme: FrostThemePreset = FrostThemePreset.AMBER,
    val appearanceMode: FrostAppearanceMode = FrostAppearanceMode.DARK,
    val showHiddenFiles: Boolean = false,
    val glassBlurEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoCleanWeekly: Boolean = false,
    val freeSpaceGoalGb: Int = 50,
    val backupFolders: Set<String> = emptySet(),
    val backedUpFolders: Set<String> = emptySet(),
    val vaultCreated: Boolean = false,
    val lastCleanedMillis: Long = 0L
)

class Prefs(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden_files")
        val GLASS_BLUR = booleanPreferencesKey("glass_blur_enabled")
        val HAPTICS = booleanPreferencesKey("jelly_haptics_enabled")
        val AUTO_CLEAN = booleanPreferencesKey("auto_clean_weekly")
        val FREE_GOAL_GB = intPreferencesKey("free_space_goal_gb")
        val BACKUP_FOLDERS = stringSetPreferencesKey("backup_folder_paths")
        val BACKED_UP_FOLDERS = stringSetPreferencesKey("backed_up_folder_paths")
        val VAULT_CREATED = booleanPreferencesKey("vault_created")
        val LAST_CLEANED = longPreferencesKey("last_cleaned_millis")
    }

    private fun removedKey(yearMonth: String, filter: StatFilter): Preferences.Key<Long> {
        val suffix = when (filter) {
            StatFilter.ALL -> "all"
            StatFilter.IMAGES -> "images"
            StatFilter.VIDEOS -> "videos"
        }
        return longPreferencesKey("removed_${yearMonth}_$suffix")
    }

    val preferencesFlow: Flow<FrostPreferences> = context.frostDataStore.data.map { prefs ->
        FrostPreferences(
            theme = FrostThemePreset.fromId(prefs[Keys.THEME_ID]),
            appearanceMode = FrostAppearanceMode.fromId(prefs[Keys.APPEARANCE_MODE]),
            showHiddenFiles = prefs[Keys.SHOW_HIDDEN] ?: false,
            glassBlurEnabled = prefs[Keys.GLASS_BLUR] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            autoCleanWeekly = prefs[Keys.AUTO_CLEAN] ?: false,
            freeSpaceGoalGb = (prefs[Keys.FREE_GOAL_GB] ?: 50).coerceIn(5, 1024),
            backupFolders = prefs[Keys.BACKUP_FOLDERS] ?: emptySet(),
            backedUpFolders = prefs[Keys.BACKED_UP_FOLDERS] ?: emptySet(),
            vaultCreated = prefs[Keys.VAULT_CREATED] ?: false,
            lastCleanedMillis = prefs[Keys.LAST_CLEANED] ?: 0L
        )
    }

    suspend fun setTheme(preset: FrostThemePreset) {
        context.frostDataStore.edit { it[Keys.THEME_ID] = preset.id }
    }

    suspend fun setAppearanceMode(mode: FrostAppearanceMode) {
        context.frostDataStore.edit { it[Keys.APPEARANCE_MODE] = mode.id }
    }

    suspend fun toggleLightDark(currentlyDark: Boolean) {
        val next = if (currentlyDark) FrostAppearanceMode.LIGHT else FrostAppearanceMode.DARK
        setAppearanceMode(next)
    }

    suspend fun cycleTheme(): FrostThemePreset {
        val current = preferencesFlow.first().theme
        val next = current.next()
        setTheme(next)
        return next
    }

    suspend fun setShowHiddenFiles(enabled: Boolean) {
        context.frostDataStore.edit { it[Keys.SHOW_HIDDEN] = enabled }
    }

    suspend fun setGlassBlurEnabled(enabled: Boolean) {
        context.frostDataStore.edit { it[Keys.GLASS_BLUR] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.frostDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setAutoCleanWeekly(enabled: Boolean) {
        context.frostDataStore.edit { it[Keys.AUTO_CLEAN] = enabled }
    }

    suspend fun setFreeSpaceGoalGb(gb: Int) {
        context.frostDataStore.edit { it[Keys.FREE_GOAL_GB] = gb.coerceIn(5, 1024) }
    }

    suspend fun setBackupFolders(paths: Set<String>) {
        context.frostDataStore.edit { it[Keys.BACKUP_FOLDERS] = paths }
    }

    suspend fun markFoldersBackedUp(paths: Set<String>) {
        context.frostDataStore.edit { prefs ->
            val current = prefs[Keys.BACKED_UP_FOLDERS] ?: emptySet()
            prefs[Keys.BACKED_UP_FOLDERS] = current + paths
            val targets = prefs[Keys.BACKUP_FOLDERS] ?: emptySet()
            if (targets.isEmpty()) {
                prefs[Keys.BACKUP_FOLDERS] = paths
            }
        }
    }

    suspend fun setVaultCreated(created: Boolean) {
        context.frostDataStore.edit { it[Keys.VAULT_CREATED] = created }
    }

    suspend fun recordCleanedNow() {
        context.frostDataStore.edit { it[Keys.LAST_CLEANED] = System.currentTimeMillis() }
    }

    suspend fun recordRemovedBytes(bytes: Long, extension: String = "") {
        if (bytes <= 0L) return
        val ym = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        val ext = extension.lowercase(Locale.US)
        val isImage = ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp")
        val isVideo = ext in setOf("mp4", "mkv", "webm", "mov", "avi", "3gp")

        context.frostDataStore.edit { prefs ->
            val allKey = removedKey(ym, StatFilter.ALL)
            prefs[allKey] = (prefs[allKey] ?: 0L) + bytes
            if (isImage) {
                val imgKey = removedKey(ym, StatFilter.IMAGES)
                prefs[imgKey] = (prefs[imgKey] ?: 0L) + bytes
            }
            if (isVideo) {
                val vidKey = removedKey(ym, StatFilter.VIDEOS)
                prefs[vidKey] = (prefs[vidKey] ?: 0L) + bytes
            }
        }
    }

    suspend fun getRemovedBytesForMonths(
        yearMonths: List<String>,
        filter: StatFilter
    ): Map<String, Long> {
        val prefs = context.frostDataStore.data.first()
        return yearMonths.associateWith { ym ->
            prefs[removedKey(ym, filter)] ?: 0L
        }
    }

    /**
     * Resets Frost Files settings and theme back to defaults without touching any user files or vault data.
     */
    suspend fun resetSettingsOnly() {
        context.frostDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = FrostThemePreset.AMBER.id
            prefs[Keys.APPEARANCE_MODE] = FrostAppearanceMode.DARK.id
            prefs[Keys.SHOW_HIDDEN] = false
            prefs[Keys.GLASS_BLUR] = true
            prefs[Keys.HAPTICS] = true
            prefs[Keys.AUTO_CLEAN] = false
            prefs[Keys.FREE_GOAL_GB] = 50
            prefs.remove(Keys.BACKUP_FOLDERS)
            prefs.remove(Keys.BACKED_UP_FOLDERS)
        }
    }
}
