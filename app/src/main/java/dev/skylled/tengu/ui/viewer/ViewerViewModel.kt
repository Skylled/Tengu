package dev.skylled.tengu.ui.viewer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.skylled.tengu.data.RepoRepository
import dev.skylled.tengu.data.files.FileType
import dev.skylled.tengu.data.files.RepoFileSystem
import dev.skylled.tengu.ui.common.Paths
import dev.skylled.tengu.ui.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.File
import javax.inject.Inject

/** What the viewer should render for the opened file. */
sealed interface ViewerContent {
    data object Loading : ViewerContent
    data class Image(val file: File) : ViewerContent
    data class TextFile(val content: String) : ViewerContent
    data class Unsupported(val sizeBytes: Long) : ViewerContent
    data class Error(val message: String) : ViewerContent
}

data class ViewerUiState(
    val fileName: String = "",
    val content: ViewerContent = ViewerContent.Loading,
)

@HiltViewModel
class ViewerViewModel @Inject constructor(
    private val repoRepository: RepoRepository,
    private val fileSystem: RepoFileSystem,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val repoId: String =
        requireNotNull(savedStateHandle[Routes.ARG_REPO_ID]) { "repoId required" }
    private val relativePath: String =
        requireNotNull(savedStateHandle[Routes.ARG_PATH]) { "path required" }

    private val _state = MutableStateFlow(ViewerUiState(fileName = Paths.name(relativePath)))
    val state: StateFlow<ViewerUiState> = _state.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val repoDir = repoRepository.repoDir(repoId)
            val content = runCatching {
                val node = fileSystem.node(repoDir, relativePath)
                when (node.type) {
                    FileType.IMAGE -> ViewerContent.Image(fileSystem.resolve(repoDir, relativePath))
                    // A non-markdown file routed here that happens to be text
                    // (or markdown opened read-only) shows in the monospace view.
                    FileType.TEXT, FileType.MARKDOWN ->
                        ViewerContent.TextFile(fileSystem.readText(repoDir, relativePath))
                    else -> ViewerContent.Unsupported(node.sizeBytes)
                }
            }.getOrElse {
                Timber.w(it, "viewer load failed")
                ViewerContent.Error("Could not open this file.")
            }
            _state.value = _state.value.copy(content = content)
        }
    }
}
