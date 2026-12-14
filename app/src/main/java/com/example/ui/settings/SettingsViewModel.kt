package com.example.ui.settings

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.FormatUtils
import com.example.data.FrostPreferences
import com.example.ui.theme.FrostAppearanceMode
import com.example.ui.theme.FrostThemePreset
import com.example.work.AutoCleanWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val prefs: FrostPreferences = FrostPreferences(),
    val isBackingUp: Boolean = false,
    val backupStatus: String = ""
)

class SettingsViewModel(
    private val container: AppContainer,
    private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.prefs.preferencesFlow.collect { p ->
                _uiState.update { it.copy(prefs = p) }
            }
        }
    }

    fun selectTheme(preset: FrostThemePreset) {
        viewModelScope.launch { container.prefs.setTheme(preset) }
    }

    fun setAppearanceMode(mode: FrostAppearanceMode) {
        viewModelScope.launch { container.prefs.setAppearanceMode(mode) }
    }

    fun setShowHidden(enabled: Boolean) {
        viewModelScope.launch { container.prefs.setShowHiddenFiles(enabled) }
    }

    fun setGlassBlur(enabled: Boolean) {
        viewModelScope.launch { container.prefs.setGlassBlurEnabled(enabled) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { container.prefs.setHapticsEnabled(enabled) }
    }

    fun setAutoCleanWeekly(enabled: Boolean) {
        viewModelScope.launch {
            container.prefs.setAutoCleanWeekly(enabled)
            AutoCleanWorker.schedule(appContext, enabled)
        }
    }

    fun getDefaultBackupFolders(): Set<String> {
        val current = _uiState.value.prefs.backupFolders
        if (current.isNotEmpty()) return current
        return setOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).absolutePath,
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
        )
    }

    fun runBackupToUri(folderPaths: Set<String>, destUri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBackingUp = true, backupStatus = "Archiving folders...") }
            val res = container.fileRepository.createBackupZip(folderPaths, destUri) { fileName ->
                _uiState.update { it.copy(backupStatus = "Zipping $fileName") }
            }
            _uiState.update { it.copy(isBackingUp = false, backupStatus = "") }
            res.fold(
                onSuccess = { (count, bytes) ->
                    onResult("Backed up $count files (${FormatUtils.formatSize(bytes)})")
                },
                onFailure = { onResult(it.message ?: "Backup failed") }
            )
        }
    }

    fun resetSettings(onDone: () -> Unit) {
        viewModelScope.launch {
            container.prefs.resetSettingsOnly()
            AutoCleanWorker.schedule(appContext, false)
            onDone()
        }
    }

    companion object {
        fun factory(container: AppContainer, appContext: Context) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SettingsViewModel(container, appContext) as T
        }
    }
}
