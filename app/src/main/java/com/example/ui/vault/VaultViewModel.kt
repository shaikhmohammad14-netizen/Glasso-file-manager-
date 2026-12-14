package com.example.ui.vault

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.VaultFileEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class VaultUiState(
    val isVaultCreated: Boolean = false,
    val isUnlocked: Boolean = false,
    val protectedCount: Int = 0,
    val entries: List<VaultFileEntry> = emptyList(),
    val isBusy: Boolean = false
)

class VaultViewModel(private val container: AppContainer) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.prefs.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(isVaultCreated = prefs.vaultCreated) }
            }
        }
        refreshCount()
    }

    fun refreshCount() {
        viewModelScope.launch {
            val count = container.vaultManager.getProtectedFileCount()
            _uiState.update { it.copy(protectedCount = count) }
        }
    }

    fun createVault(onResult: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = container.vaultManager.createVault()
            _uiState.update { it.copy(isBusy = false) }
            res.fold(
                onSuccess = {
                    refreshCount()
                    onResult("AES-256 Private Vault initialized")
                },
                onFailure = { onResult(it.message ?: "Failed to initialize vault") }
            )
        }
    }

    fun onAuthenticated() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            if (!_uiState.value.isVaultCreated) {
                container.vaultManager.createVault()
            }
            val list = container.vaultManager.listEntries().getOrDefault(emptyList())
            _uiState.update {
                it.copy(
                    isUnlocked = true,
                    isVaultCreated = true,
                    entries = list,
                    protectedCount = list.size,
                    isBusy = false
                )
            }
        }
    }

    fun lockVault() {
        container.vaultManager.wipeTempPreviews()
        _uiState.update { it.copy(isUnlocked = false, entries = emptyList()) }
        refreshCount()
    }

    fun importFiles(uris: List<Uri>, onResult: (String) -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            var added = 0
            for (uri in uris) {
                if (container.vaultManager.importUri(uri).isSuccess) added++
            }
            val list = container.vaultManager.listEntries().getOrDefault(emptyList())
            _uiState.update {
                it.copy(entries = list, protectedCount = list.size, isBusy = false)
            }
            onResult("Encrypted $added file${if (added == 1) "" else "s"} into Private Vault")
        }
    }

    fun openEntry(entry: VaultFileEntry, onDecrypted: (File) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = container.vaultManager.decryptToTempFile(entry)
            _uiState.update { it.copy(isBusy = false) }
            res.fold(
                onSuccess = onDecrypted,
                onFailure = { onError(it.message ?: "Decryption failed") }
            )
        }
    }

    fun exportEntry(entry: VaultFileEntry, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = container.vaultManager.exportToDownloads(entry)
            _uiState.update { it.copy(isBusy = false) }
            res.fold(
                onSuccess = { onResult("Exported ${it.name} to Downloads") },
                onFailure = { onResult(it.message ?: "Export failed") }
            )
        }
    }

    fun deleteEntry(entry: VaultFileEntry, onResult: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = container.vaultManager.deleteEntry(entry)
            val list = container.vaultManager.listEntries().getOrDefault(emptyList())
            _uiState.update {
                it.copy(entries = list, protectedCount = list.size, isBusy = false)
            }
            res.fold(
                onSuccess = { onResult("Deleted ${entry.originalName} from Vault") },
                onFailure = { onResult(it.message ?: "Delete failed") }
            )
        }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                VaultViewModel(container) as T
        }
    }
}
