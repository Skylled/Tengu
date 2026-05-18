package dev.skylled.tengu.ui.browser

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.skylled.tengu.data.RepoRepository
import dev.skylled.tengu.data.files.RepoFileNode
import dev.skylled.tengu.data.files.RepoFileSystem
import dev.skylled.tengu.git.RepoStatus
import dev.skylled.tengu.git.SyncResult
import dev.skylled.tengu.ui.common.Paths
import dev.skylled.tengu.ui.common.errorMessageOrNull
import dev.skylled.tengu.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class BrowserUiState(
    val repoName: String = "",
    val path: String = "",
    val entries: List<RepoFileNode> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val message: String? = null,
)

/** State of the Repository-status bottom sheet (null = closed). */
data class StatusSheetState(
    val loading: Boolean = true,
    val status: RepoStatus? = null,
    val error: String? = null,
    val busy: Boolean = false,
)

@HiltViewModel
class BrowserViewModel @Inject constructor(
    private val repoRepository: RepoRepository,
    private val fileSystem: RepoFileSystem,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val repoId: String =
        requireNotNull(savedStateHandle[Routes.ARG_REPO_ID]) { "repoId required" }
    private val path: String = savedStateHandle[Routes.ARG_PATH] ?: ""

    private val _state = MutableStateFlow(BrowserUiState(path = path))
    val state: StateFlow<BrowserUiState> = _state.asStateFlow()

    private val _statusSheet = MutableStateFlow<StatusSheetState?>(null)
    val statusSheet: StateFlow<StatusSheetState?> = _statusSheet.asStateFlow()

    init {
        viewModelScope.launch {
            _state.update { it.copy(repoName = repoRepository.getRepo(repoId)?.displayName.orEmpty()) }
        }
        loadEntries()
    }

    /** Reloads the directory listing (no network). */
    fun loadEntries() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val entries = runCatching { fileSystem.list(repoRepository.repoDir(repoId), path) }
                .onFailure { Timber.w(it, "list failed") }
                .getOrDefault(emptyList())
            _state.update { it.copy(entries = entries, loading = false) }
        }
    }

    /** Pull-to-refresh and the overflow "Sync" action both land here. */
    fun sync() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }

            // Sync (pull) is only allowed on a clean working tree.
            when (val status = repoRepository.status(repoId)) {
                is SyncResult.Success -> {
                    if (!status.value.isClean) {
                        _state.update {
                            it.copy(
                                refreshing = false,
                                message = "You have uncommitted changes. " +
                                    "Save or discard them before syncing.",
                            )
                        }
                        return@launch
                    }
                }
                else -> {
                    _state.update {
                        it.copy(refreshing = false, message = status.errorMessageOrNull())
                    }
                    return@launch
                }
            }

            val result = repoRepository.pull(repoId)
            val message = result.errorMessageOrNull()
                ?: if (result is SyncResult.Success) "Up to date" else null
            _state.update { it.copy(refreshing = false, message = message) }
            loadEntries()
        }
    }

    fun push() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            val result = repoRepository.push(repoId)
            val message = result.errorMessageOrNull()
                ?: if (result is SyncResult.Success) "Pushed" else null
            _state.update { it.copy(refreshing = false, message = message) }
        }
    }

    fun createFolder(name: String) {
        if (!Paths.isValidName(name)) {
            _state.update { it.copy(message = "Invalid folder name.") }
            return
        }
        viewModelScope.launch {
            val target = Paths.child(path, name)
            val repoDir = repoRepository.repoDir(repoId)
            if (fileSystem.exists(repoDir, target)) {
                _state.update { it.copy(message = "\"$name\" already exists.") }
                return@launch
            }
            fileSystem.createFolder(repoDir, target)
            loadEntries()
        }
    }

    /**
     * Validates a new file name and returns the repo-relative path to open in
     * the editor (the file is not created on disk until first save), or null.
     */
    suspend fun newFilePath(name: String): String? {
        val finalName = if ('.' in name) name else "$name.md"
        if (!Paths.isValidName(finalName)) {
            _state.update { it.copy(message = "Invalid file name.") }
            return null
        }
        val target = Paths.child(path, finalName)
        if (fileSystem.exists(repoRepository.repoDir(repoId), target)) {
            _state.update { it.copy(message = "\"$finalName\" already exists.") }
            return null
        }
        return target
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    // --- Repository status sheet -------------------------------------------

    fun openStatusSheet() {
        _statusSheet.value = StatusSheetState(loading = true)
        refreshStatus()
    }

    fun closeStatusSheet() {
        _statusSheet.value = null
    }

    private fun refreshStatus() {
        viewModelScope.launch {
            when (val result = repoRepository.status(repoId)) {
                is SyncResult.Success ->
                    _statusSheet.value = StatusSheetState(loading = false, status = result.value)
                else ->
                    _statusSheet.value =
                        StatusSheetState(loading = false, error = result.errorMessageOrNull())
            }
        }
    }

    fun statusPull() = runSheetAction { repoRepository.pull(repoId) }

    fun statusPush() = runSheetAction { repoRepository.push(repoId) }

    fun statusDiscardAll() = runSheetAction { repoRepository.discardAllChanges(repoId) }

    private fun runSheetAction(action: suspend () -> SyncResult<*>) {
        val sheet = _statusSheet.value ?: return
        if (sheet.busy) return
        viewModelScope.launch {
            _statusSheet.value = sheet.copy(busy = true)
            val result = action()
            val error = result.errorMessageOrNull()
            if (error != null) {
                _statusSheet.update { it?.copy(busy = false, error = error) }
            } else {
                _statusSheet.update { it?.copy(busy = false, error = null) }
                refreshStatus()
            }
            loadEntries()
        }
    }
}
