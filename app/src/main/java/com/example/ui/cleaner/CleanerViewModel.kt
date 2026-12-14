package com.example.ui.cleaner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.JunkScanResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CleanerUiState(
    val isScanning: Boolean = false,
    val isCleaning: Boolean = false,
    val scanProgress: Float = 0f,
    val scanStatus: String = "",
    val scanResult: JunkScanResult = JunkScanResult(),
    val cleanCache: Boolean = true,
    val cleanDuplicates: Boolean = true,
    val cleanOldApks: Boolean = true,
    val cleanEmptyFolders: Boolean = false,
    val lastReclaimedBytes: Long? = null,
    val lastReclaimedCount: Int = 0
) {
    val selectedBytes: Long
        get() {
            var total = 0L
            if (cleanCache) total += scanResult.cacheBytes
            if (cleanDuplicates) total += scanResult.duplicateBytes
            if (cleanOldApks) total += scanResult.oldApkBytes
            if (cleanEmptyFolders) total += scanResult.emptyFolderBytes
            return total
        }

    val selectedItemCount: Int
        get() {
            var count = 0
            if (cleanCache) count += scanResult.cacheItems.size
            if (cleanDuplicates) count += scanResult.duplicatePhotos.size
            if (cleanOldApks) count += scanResult.oldApks.size
            if (cleanEmptyFolders) count += scanResult.emptyFolders.size
            return count
        }

    val cacheSharePercent: Int
        get() {
            val total = scanResult.totalBytes
            if (total <= 0L) return 0
            return ((scanResult.cacheBytes.toDouble() / total.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }
}

class CleanerViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CleanerUiState(
            scanResult = container.junkScanner.lastScan.value ?: JunkScanResult()
        )
    )
    val uiState: StateFlow<CleanerUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null

    init {
        if (container.junkScanner.lastScan.value == null) {
            startScan()
        }
    }

    fun startScan() {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanning = true,
                    scanProgress = 0.05f,
                    scanStatus = "Preparing safe scan...",
                    lastReclaimedBytes = null
                )
            }
            val res = container.junkScanner.scanAll { progress, label ->
                _uiState.update { it.copy(scanProgress = progress, scanStatus = label) }
            }
            _uiState.update {
                it.copy(
                    isScanning = false,
                    scanProgress = 1f,
                    scanStatus = "",
                    scanResult = res
                )
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        _uiState.update { it.copy(isScanning = false, scanStatus = "Scan cancelled") }
    }

    fun toggleCache(v: Boolean) = _uiState.update { it.copy(cleanCache = v) }
    fun toggleDuplicates(v: Boolean) = _uiState.update { it.copy(cleanDuplicates = v) }
    fun toggleOldApks(v: Boolean) = _uiState.update { it.copy(cleanOldApks = v) }
    fun toggleEmptyFolders(v: Boolean) = _uiState.update { it.copy(cleanEmptyFolders = v) }

    fun cleanSelected(onDone: (Int, Long) -> Unit) {
        val state = _uiState.value
        if (state.isCleaning || state.selectedItemCount == 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCleaning = true) }
            val (removedCount, freedBytes) = container.junkScanner.cleanSelected(
                scan = state.scanResult,
                cleanCache = state.cleanCache,
                cleanDuplicates = state.cleanDuplicates,
                cleanOldApks = state.cleanOldApks,
                cleanEmptyFolders = state.cleanEmptyFolders
            )
            // Refresh scan results to reflect actual remaining files
            val fresh = container.junkScanner.scanAll()
            _uiState.update {
                it.copy(
                    isCleaning = false,
                    scanResult = fresh,
                    lastReclaimedBytes = freedBytes,
                    lastReclaimedCount = removedCount
                )
            }
            onDone(removedCount, freedBytes)
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CleanerViewModel(container) as T
        }
    }
}
