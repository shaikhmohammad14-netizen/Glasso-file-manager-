package com.example.ui.files

import android.os.Environment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.FileEntry
import com.example.data.SortOption
import com.example.ui.components.BreadcrumbSegment
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class FilesUiState(
    val currentPath: String = Environment.getExternalStorageDirectory().absolutePath,
    val entries: List<FileEntry> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val searchAllStorage: Boolean = false,
    val sortOption: SortOption = SortOption.NAME_ASC,
    val foldersFirst: Boolean = true,
    val isGridView: Boolean = false,
    val showHidden: Boolean = false,
    val docsFilterActive: Boolean = false,
    val selectedPaths: Set<String> = emptySet(),
    val selectModeForced: Boolean = false,
    val jobProgress: Float? = null,
    val jobLabel: String = "",
    val errorMessage: String? = null
) {
    val isSelectionMode: Boolean get() = selectModeForced || selectedPaths.isNotEmpty()
    val selectedEntries: List<FileEntry> get() = entries.filter { it.path in selectedPaths }
}

class FilesViewModel(private val container: AppContainer) : ViewModel() {

    private val internalRoot = Environment.getExternalStorageDirectory().absolutePath

    private val _uiState = MutableStateFlow(FilesUiState(currentPath = internalRoot))
    val uiState: StateFlow<FilesUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            container.prefs.preferencesFlow.collect { prefs ->
                val changed = prefs.showHiddenFiles != _uiState.value.showHidden
                _uiState.update { it.copy(showHidden = prefs.showHiddenFiles) }
                if (changed) reload()
            }
        }
        reload()
    }

    fun openDirectory(path: String, sortByNewest: Boolean = false) {
        _uiState.update {
            it.copy(
                currentPath = path,
                searchQuery = "",
                docsFilterActive = false,
                selectedPaths = emptySet(),
                selectModeForced = false,
                sortOption = if (sortByNewest) SortOption.DATE_DESC else it.sortOption
            )
        }
        reload()
    }

    fun openDocumentsFilter() {
        _uiState.update {
            it.copy(
                docsFilterActive = true,
                searchQuery = "",
                selectedPaths = emptySet(),
                selectModeForced = false
            )
        }
        reload()
    }

    fun clearDocsFilter() {
        _uiState.update { it.copy(docsFilterActive = false) }
        reload()
    }

    fun navigateUp(): Boolean {
        val state = _uiState.value
        if (state.isSelectionMode) {
            clearSelection()
            return true
        }
        if (state.docsFilterActive) {
            clearDocsFilter()
            return true
        }
        if (state.searchQuery.isNotEmpty()) {
            onSearchQueryChange("")
            return true
        }
        val current = File(state.currentPath)
        val parent = current.parentFile ?: return false
        if (state.currentPath == internalRoot || !parent.canRead()) {
            return false
        }
        openDirectory(parent.absolutePath)
        return true
    }

    fun buildBreadcrumbs(): List<BreadcrumbSegment> {
        val path = _uiState.value.currentPath
        if (path == internalRoot || !path.startsWith(internalRoot)) {
            val f = File(path)
            val label = if (path == internalRoot) "Internal" else f.name.ifBlank { "Storage" }
            return listOf(BreadcrumbSegment(label, path))
        }
        val segments = mutableListOf(BreadcrumbSegment("Internal", internalRoot))
        val relative = path.removePrefix(internalRoot).trimStart(File.separatorChar)
        if (relative.isNotEmpty()) {
            var acc = internalRoot
            relative.split(File.separatorChar).forEach { part ->
                if (part.isNotBlank()) {
                    acc = "$acc${File.separatorChar}$part"
                    segments.add(BreadcrumbSegment(part, acc))
                }
            }
        }
        return segments
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        reload(debounceMs = if (query.isNotEmpty()) 180L else 0L)
    }

    fun toggleSearchAllStorage() {
        _uiState.update { it.copy(searchAllStorage = !it.searchAllStorage) }
        if (_uiState.value.searchQuery.isNotBlank()) {
            reload()
        }
    }

    fun setSortOption(option: SortOption) {
        _uiState.update { it.copy(sortOption = option) }
        reload()
    }

    fun toggleFoldersFirst() {
        _uiState.update { it.copy(foldersFirst = !it.foldersFirst) }
        reload()
    }

    fun toggleGridView() {
        _uiState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun enterSelectionMode() {
        _uiState.update { it.copy(selectModeForced = true) }
    }

    fun toggleSelection(path: String) {
        _uiState.update { state ->
            val next = if (path in state.selectedPaths) state.selectedPaths - path else state.selectedPaths + path
            state.copy(
                selectedPaths = next,
                selectModeForced = if (next.isEmpty()) state.selectModeForced else true
            )
        }
    }

    fun selectAll() {
        _uiState.update { state ->
            val allPaths = state.entries.map { it.path }.toSet()
            val next = if (state.selectedPaths.size == allPaths.size) emptySet() else allPaths
            state.copy(selectedPaths = next, selectModeForced = true)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPaths = emptySet(), selectModeForced = false) }
    }

    fun reload(debounceMs: Long = 0L) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val s = _uiState.value
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val listResult: Result<List<FileEntry>> = when {
                s.searchQuery.isNotBlank() -> runCatching {
                    container.fileRepository.searchFiles(
                        rootPath = s.currentPath,
                        query = s.searchQuery,
                        wholeStorage = s.searchAllStorage,
                        showHidden = s.showHidden,
                        sortOption = s.sortOption,
                        foldersFirst = s.foldersFirst
                    )
                }
                s.docsFilterActive -> runCatching {
                    container.fileRepository.sortEntries(
                        container.fileRepository.getDocumentFiles(s.showHidden),
                        s.sortOption,
                        s.foldersFirst
                    )
                }
                else -> container.fileRepository.listDirectory(
                    dirPath = s.currentPath,
                    showHidden = s.showHidden,
                    sortOption = s.sortOption,
                    foldersFirst = s.foldersFirst
                )
            }

            listResult.fold(
                onSuccess = { items ->
                    _uiState.update { it.copy(entries = items, isLoading = false) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            entries = emptyList(),
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to read folder"
                        )
                    }
                }
            )
        }
    }

    fun createFolder(name: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = container.fileRepository.createFolder(_uiState.value.currentPath, name)
            res.fold(
                onSuccess = {
                    reload()
                    onResult("Created folder \"${it.name}\"")
                },
                onFailure = { onResult(it.message ?: "Failed to create folder") }
            )
        }
    }

    fun renameSelected(newName: String, onResult: (String) -> Unit) {
        val target = _uiState.value.selectedPaths.firstOrNull() ?: return
        viewModelScope.launch {
            val res = container.fileRepository.renameFile(target, newName)
            res.fold(
                onSuccess = {
                    clearSelection()
                    reload()
                    onResult("Renamed to \"${it.name}\"")
                },
                onFailure = { onResult(it.message ?: "Rename failed") }
            )
        }
    }

    fun deleteSelected(onResult: (String) -> Unit) {
        val paths = _uiState.value.selectedPaths.toList()
        if (paths.isEmpty()) return
        viewModelScope.launch {
            val res = container.fileRepository.deleteFiles(paths)
            res.fold(
                onSuccess = { (count, bytes) ->
                    clearSelection()
                    reload()
                    val sizeTxt = com.example.data.FormatUtils.formatSize(bytes)
                    onResult("Deleted $count item${if (count == 1) "" else "s"} ($sizeTxt)")
                },
                onFailure = { onResult(it.message ?: "Delete failed") }
            )
        }
    }

    fun deleteSingle(entry: FileEntry, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val res = container.fileRepository.deleteFiles(listOf(entry.path))
            res.fold(
                onSuccess = { (_, bytes) ->
                    _uiState.update { state ->
                        state.copy(selectedPaths = state.selectedPaths - entry.path)
                    }
                    reload()
                    val sizeTxt = com.example.data.FormatUtils.formatSize(bytes)
                    onResult("Deleted \"${entry.name}\" ($sizeTxt)")
                },
                onFailure = { onResult(it.message ?: "Delete failed") }
            )
        }
    }

    fun copyOrMoveSelected(destDirPath: String, move: Boolean, onResult: (String) -> Unit) {
        val paths = _uiState.value.selectedPaths.toList()
        if (paths.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(jobProgress = 0f, jobLabel = if (move) "Moving..." else "Copying...") }
            val res = container.fileRepository.copyOrMoveFiles(
                paths = paths,
                destDirPath = destDirPath,
                move = move
            ) { progress, name ->
                _uiState.update { it.copy(jobProgress = progress, jobLabel = name) }
            }
            _uiState.update { it.copy(jobProgress = null, jobLabel = "") }
            res.fold(
                onSuccess = { count ->
                    clearSelection()
                    reload()
                    val verb = if (move) "Moved" else "Copied"
                    onResult("$verb $count item${if (count == 1) "" else "s"}")
                },
                onFailure = { onResult(it.message ?: "Transfer failed") }
            )
        }
    }

    fun moveSelectedToVault(onResult: (String) -> Unit) {
        val files = _uiState.value.selectedEntries.filter { !it.isDirectory }
        if (files.isEmpty()) {
            onResult("Select at least one file to encrypt into Vault")
            return
        }
        viewModelScope.launch {
            var count = 0
            for (entry in files) {
                val res = container.vaultManager.moveFileIntoVault(File(entry.path), entry.mimeType)
                if (res.isSuccess) count++
            }
            clearSelection()
            reload()
            onResult("Encrypted $count file${if (count == 1) "" else "s"} into Private Vault")
        }
    }

    suspend fun listFoldersForPicker(path: String): List<FileEntry> {
        val res = container.fileRepository.listDirectory(
            dirPath = path,
            showHidden = false,
            sortOption = SortOption.NAME_ASC,
            foldersFirst = true
        )
        return res.getOrDefault(emptyList()).filter { it.isDirectory }
    }

    companion object {
        fun factory(container: AppContainer) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FilesViewModel(container) as T
        }
    }
}
