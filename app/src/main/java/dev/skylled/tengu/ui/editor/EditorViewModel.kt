package dev.skylled.tengu.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.skylled.tengu.data.RepoRepository
import dev.skylled.tengu.data.files.RepoFileSystem
import dev.skylled.tengu.git.SyncResult
import dev.skylled.tengu.ui.common.Paths
import dev.skylled.tengu.ui.common.errorMessageOrNull
import dev.skylled.tengu.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class EditorMode { EDIT, PREVIEW }

data class EditorUiState(
    val loading: Boolean = true,
    val relativePath: String = "",
    val fileName: String = "",
    val isNew: Boolean = false,
    val mode: EditorMode = EditorMode.EDIT,
    val dirty: Boolean = false,
    val saving: Boolean = false,
    val commitMessage: String = "",
    val message: String? = null,
)

/**
 * Backs the markdown editor.
 *
 * The working buffer lives in [SavedStateHandle], so an in-progress edit
 * survives process death (acceptance criterion). The editor surface (an
 * `EditText` — see [MarkdownEditText]) is the live source of truth while
 * typing and reports every change back via [onTextChanged].
 */
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repoRepository: RepoRepository,
    private val fileSystem: RepoFileSystem,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val repoId: String =
        requireNotNull(savedStateHandle[Routes.ARG_REPO_ID]) { "repoId required" }
    private val relativePath: String =
        requireNotNull(savedStateHandle[Routes.ARG_PATH]) { "path required" }
    private val isNew: Boolean = savedStateHandle[Routes.ARG_IS_NEW] ?: false

    /** Live buffer — persisted across process death by SavedStateHandle. */
    val text: StateFlow<String> = savedStateHandle.getStateFlow(KEY_TEXT, "")

    /** Directory of the edited file — relative image links resolve against it. */
    val imageBaseDir: java.io.File =
        fileSystem.resolve(repoRepository.repoDir(repoId), Paths.parent(relativePath))

    private val _uiState = MutableStateFlow(
        EditorUiState(
            relativePath = relativePath,
            fileName = Paths.name(relativePath),
            isNew = isNew,
            commitMessage = defaultCommitMessage(),
        ),
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init {
        // Only load from disk the first time; on process-death recreation the
        // buffer is already restored from SavedStateHandle.
        if (savedStateHandle.get<Boolean>(KEY_LOADED) != true) {
            loadFile()
        } else {
            _uiState.update {
                it.copy(loading = false, dirty = text.value != originalText())
            }
        }
    }

    private fun loadFile() {
        viewModelScope.launch {
            val content = if (isNew) {
                ""
            } else {
                runCatching {
                    fileSystem.readText(repoRepository.repoDir(repoId), relativePath)
                }.getOrElse { "" }
            }
            savedStateHandle[KEY_TEXT] = content
            savedStateHandle[KEY_ORIGINAL] = content
            savedStateHandle[KEY_LOADED] = true
            _uiState.update { it.copy(loading = false, dirty = false) }
        }
    }

    fun onTextChanged(newText: String) {
        if (newText == text.value) return
        savedStateHandle[KEY_TEXT] = newText
        _uiState.update { it.copy(dirty = newText != originalText()) }
    }

    fun toggleMode() {
        _uiState.update {
            it.copy(mode = if (it.mode == EditorMode.EDIT) EditorMode.PREVIEW else EditorMode.EDIT)
        }
    }

    fun onCommitMessageChange(value: String) {
        _uiState.update { it.copy(commitMessage = value) }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    /**
     * Writes the buffer and auto-commits. Safe to call when not dirty (used by
     * the onPause autosave) — it simply no-ops.
     */
    fun save(onSaved: (() -> Unit)? = null) {
        val state = _uiState.value
        if (state.saving || !state.dirty) {
            onSaved?.invoke()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            val message = state.commitMessage.ifBlank { defaultCommitMessage() }
            val result = repoRepository.saveAndCommit(
                repoId = repoId,
                relativePath = relativePath,
                content = text.value,
                commitMessage = message,
            )
            when (result) {
                is SyncResult.Success -> {
                    savedStateHandle[KEY_ORIGINAL] = text.value
                    // A new file's commit message switches from "Add" to "Update"
                    // for any subsequent save.
                    _uiState.update {
                        it.copy(
                            saving = false,
                            dirty = false,
                            isNew = false,
                            commitMessage = "Update $relativePath",
                            message = "Saved",
                        )
                    }
                    onSaved?.invoke()
                }
                else -> _uiState.update {
                    it.copy(saving = false, message = result.errorMessageOrNull())
                }
            }
        }
    }

    private fun originalText(): String = savedStateHandle[KEY_ORIGINAL] ?: ""

    private fun defaultCommitMessage(): String =
        if (isNew) "Add $relativePath" else "Update $relativePath"

    companion object {
        private const val KEY_TEXT = "editor_text"
        private const val KEY_ORIGINAL = "editor_original"
        private const val KEY_LOADED = "editor_loaded"
    }
}
