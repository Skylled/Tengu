package dev.skylled.tengu.ui.addrepo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.skylled.tengu.data.RepoRepository
import dev.skylled.tengu.git.GitUrl
import dev.skylled.tengu.git.SyncResult
import dev.skylled.tengu.ui.common.errorMessageOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddRepoUiState(
    val displayName: String = "",
    val remoteUrl: String = "",
    val username: String = "",
    val token: String = "",
    val urlError: String? = null,
    val cloning: Boolean = false,
    val progressTask: String = "",
    val progressFraction: Float? = null,
    val errorMessage: String? = null,
    val clonedRepoId: String? = null,
) {
    val canClone: Boolean
        get() = !cloning && remoteUrl.isNotBlank() && username.isNotBlank() &&
            token.isNotBlank() && urlError == null
}

@HiltViewModel
class AddRepoViewModel @Inject constructor(
    private val repoRepository: RepoRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AddRepoUiState())
    val state: StateFlow<AddRepoUiState> = _state.asStateFlow()

    // Tracks whether the user typed their own display name; until they do, it
    // auto-fills from the URL.
    private var displayNameTouched = false

    fun onDisplayNameChange(value: String) {
        displayNameTouched = true
        _state.update { it.copy(displayName = value) }
    }

    fun onUrlChange(value: String) {
        _state.update { current ->
            val autoName = if (displayNameTouched) {
                current.displayName
            } else {
                GitUrl.repoNameFrom(value)
            }
            current.copy(
                remoteUrl = value,
                displayName = autoName,
                urlError = validateUrl(value),
            )
        }
    }

    fun onUsernameChange(value: String) = _state.update { it.copy(username = value) }

    fun onTokenChange(value: String) = _state.update { it.copy(token = value) }

    fun consumeError() = _state.update { it.copy(errorMessage = null) }

    /** Returns an inline error for the URL field, or null if acceptable. */
    private fun validateUrl(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null // don't nag before the user types
        if (GitUrl.isSsh(trimmed)) {
            return "SSH support is coming. Use an https:// URL for now."
        }
        if (!GitUrl.isHttps(trimmed)) {
            return "Enter an https:// repository URL."
        }
        return null
    }

    fun clone() {
        val current = _state.value
        val urlError = validateUrl(current.remoteUrl)
            ?: if (current.remoteUrl.isBlank()) "Remote URL is required." else null
        if (urlError != null) {
            _state.update { it.copy(urlError = urlError) }
            return
        }
        if (!current.canClone) return

        viewModelScope.launch {
            _state.update {
                it.copy(cloning = true, errorMessage = null, progressTask = "Starting…", progressFraction = null)
            }
            val displayName = current.displayName.ifBlank {
                GitUrl.repoNameFrom(current.remoteUrl)
            }
            val result = repoRepository.cloneAndRegister(
                displayName = displayName,
                remoteUrl = current.remoteUrl.trim(),
                username = current.username.trim(),
                token = current.token,
                onProgress = { progress ->
                    // JGit fires this off the main thread; StateFlow set is safe.
                    _state.update {
                        it.copy(
                            progressTask = progress.task,
                            progressFraction = progress.fraction,
                        )
                    }
                },
            )
            when (result) {
                is SyncResult.Success ->
                    _state.update { it.copy(cloning = false, clonedRepoId = result.value.id) }
                else ->
                    _state.update {
                        it.copy(cloning = false, errorMessage = result.errorMessageOrNull())
                    }
            }
        }
    }
}
