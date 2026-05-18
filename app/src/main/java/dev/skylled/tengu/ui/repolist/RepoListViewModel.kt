package dev.skylled.tengu.ui.repolist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.skylled.tengu.data.RepoRepository
import dev.skylled.tengu.data.local.Repo
import dev.skylled.tengu.git.SyncResult
import dev.skylled.tengu.ui.common.errorMessageOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RepoListViewModel @Inject constructor(
    private val repoRepository: RepoRepository,
) : ViewModel() {

    val repos: StateFlow<List<Repo>> = repoRepository.observeRepos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Ids with a sync in flight, so the row can show a spinner. */
    private val _syncing = MutableStateFlow<Set<String>>(emptySet())
    val syncing: StateFlow<Set<String>> = _syncing.asStateFlow()

    /** One-shot snackbar message. */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun syncNow(repoId: String) {
        if (repoId in _syncing.value) return
        viewModelScope.launch {
            _syncing.update { it + repoId }
            val result = repoRepository.pull(repoId)
            _message.value = result.errorMessageOrNull()
                ?: if (result is SyncResult.Success) "Synced" else null
            _syncing.update { it - repoId }
        }
    }

    fun removeRepo(repo: Repo) {
        viewModelScope.launch {
            repoRepository.removeRepo(repo)
            _message.value = "Removed ${repo.displayName}"
        }
    }

    fun consumeMessage() {
        _message.value = null
    }
}
