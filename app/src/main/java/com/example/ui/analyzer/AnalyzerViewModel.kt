package com.example.ui.analyzer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.StorageCategoryBreakdown
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnalyzerUiState(
    val isScanning: Boolean = true,
    val breakdown: StorageCategoryBreakdown = StorageCategoryBreakdown()
)

class AnalyzerViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AnalyzerUiState(
            isScanning = container.mediaScanner.cachedBreakdown.value == null,
            breakdown = container.mediaScanner.cachedBreakdown.value ?: StorageCategoryBreakdown()
        )
    )
    val uiState: StateFlow<AnalyzerUiState> = _uiState.asStateFlow()

    init {
        refresh(force = false)
    }

    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            val result = container.mediaScanner.analyzeStorage(forceRefresh = force)
            _uiState.update { it.copy(isScanning = false, breakdown = result) }
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AnalyzerViewModel(container) as T
        }
    }
}
