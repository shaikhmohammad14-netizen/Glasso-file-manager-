package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.FileEntry
import com.example.data.FolderSummary
import com.example.data.FrostPreferences
import com.example.data.MonthlyStatPoint
import com.example.data.StatFilter
import com.example.data.StorageVolumeInfo
import com.example.data.StorageVolumeType
import com.example.ui.theme.FrostThemePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val volumes: List<StorageVolumeInfo> = emptyList(),
    val folders: List<FolderSummary> = emptyList(),
    val recentFiles: List<FileEntry> = emptyList(),
    val statFilter: StatFilter = StatFilter.ALL,
    val chartPoints: List<MonthlyStatPoint> = emptyList(),
    val freeSpaceGoalGb: Int = 50,
    val backupFolders: Set<String> = emptySet(),
    val backedUpFolders: Set<String> = emptySet(),
    val junkBytes: Long = 0L,
    val theme: FrostThemePreset = FrostThemePreset.AMBER
) {
    val internalVolume: StorageVolumeInfo?
        get() = volumes.firstOrNull { it.type == StorageVolumeType.INTERNAL }

    val freeGoalPercent: Int
        get() {
            val freeBytes = internalVolume?.freeBytes ?: 0L
            val targetBytes = freeSpaceGoalGb.toLong() * 1024L * 1024L * 1024L
            if (targetBytes <= 0L) return 0
            return ((freeBytes.toDouble() / targetBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }

    val backupCoveragePercent: Int
        get() {
            if (backupFolders.isEmpty()) return 0
            val covered = backupFolders.count { it in backedUpFolders }
            return ((covered.toDouble() / backupFolders.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }

    val cleanupPercent: Int
        get() {
            val used = internalVolume?.usedBytes ?: 0L
            if (used <= 0L || junkBytes <= 0L) return 0
            return ((junkBytes.toDouble() / used.toDouble()) * 100.0).toInt().coerceIn(1, 100)
        }
}

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var latestPrefs: FrostPreferences = FrostPreferences()

    init {
        viewModelScope.launch {
            combine(
                container.prefs.preferencesFlow,
                container.junkScanner.lastScan
            ) { prefs, junk -> prefs to junk }.collect { (prefs, junk) ->
                val hiddenChanged = prefs.showHiddenFiles != latestPrefs.showHiddenFiles
                latestPrefs = prefs
                _uiState.update {
                    it.copy(
                        freeSpaceGoalGb = prefs.freeSpaceGoalGb,
                        backupFolders = prefs.backupFolders,
                        backedUpFolders = prefs.backedUpFolders,
                        junkBytes = junk?.totalBytes ?: it.junkBytes,
                        theme = prefs.theme
                    )
                }
                if (hiddenChanged) refresh()
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.volumes.isEmpty()) }
            val volumes = container.storageStats.getStorageVolumes()
            val folders = container.storageStats.getFolderSummaries(latestPrefs.showHiddenFiles)
            val recent = container.fileRepository.getRecentFiles(limit = 5, showHidden = latestPrefs.showHiddenFiles)
            val chart = container.storageStats.getSixMonthActivity(_uiState.value.statFilter)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    volumes = volumes,
                    folders = folders,
                    recentFiles = recent,
                    chartPoints = chart
                )
            }
        }
    }

    fun setStatFilter(filter: StatFilter) {
        _uiState.update { it.copy(statFilter = filter) }
        viewModelScope.launch {
            val chart = container.storageStats.getSixMonthActivity(filter)
            _uiState.update { it.copy(chartPoints = chart) }
        }
    }

    fun cycleTheme(onSwitched: (FrostThemePreset) -> Unit) {
        viewModelScope.launch {
            val next = container.prefs.cycleTheme()
            onSwitched(next)
        }
    }

    fun toggleLightDark(currentlyDark: Boolean, onToggled: (Boolean) -> Unit) {
        viewModelScope.launch {
            container.prefs.toggleLightDark(currentlyDark)
            onToggled(!currentlyDark)
        }
    }

    fun updateGoals(freeGoalGb: Int, backupFolderPaths: Set<String>) {
        viewModelScope.launch {
            container.prefs.setFreeSpaceGoalGb(freeGoalGb)
            container.prefs.setBackupFolders(backupFolderPaths)
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                HomeViewModel(container) as T
        }
    }
}
