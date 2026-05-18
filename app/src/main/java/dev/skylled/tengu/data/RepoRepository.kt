package dev.skylled.tengu.data

import dev.skylled.tengu.data.files.RepoFileSystem
import dev.skylled.tengu.data.files.RepoStorage
import dev.skylled.tengu.data.local.Repo
import dev.skylled.tengu.data.registry.RepoRegistry
import dev.skylled.tengu.data.secrets.PatStore
import dev.skylled.tengu.data.settings.SettingsStore
import dev.skylled.tengu.git.CloneProgress
import dev.skylled.tengu.git.GitService
import dev.skylled.tengu.git.RepoStatus
import dev.skylled.tengu.git.SyncResult
import dev.skylled.tengu.git.map
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Domain coordinator tying together the registry (Room), PAT store (encrypted
 * prefs), on-disk working trees and the git service. ViewModels talk to this
 * for any operation that spans more than one of those layers.
 */
@Singleton
class RepoRepository @Inject constructor(
    private val registry: RepoRegistry,
    private val patStore: PatStore,
    private val storage: RepoStorage,
    private val gitService: GitService,
    private val fileSystem: RepoFileSystem,
    private val settingsStore: SettingsStore,
) {
    fun observeRepos(): Flow<List<Repo>> = registry.observeAll()

    fun observeRepo(id: String): Flow<Repo?> = registry.observe(id)

    suspend fun getRepo(id: String): Repo? = registry.find(id)

    fun repoDir(id: String): File = storage.repoDir(id)

    /**
     * Clones [remoteUrl], stores the PAT and registers the repo. On any failure
     * the partial clone is deleted and nothing is registered — no orphaned
     * directories, no orphaned tokens.
     */
    suspend fun cloneAndRegister(
        displayName: String,
        remoteUrl: String,
        username: String,
        token: String,
        onProgress: (CloneProgress) -> Unit,
    ): SyncResult<Repo> {
        val id = UUID.randomUUID().toString()
        val dir = storage.prepareCloneDir(id)

        return when (val result = gitService.clone(remoteUrl, username, token, dir, onProgress)) {
            is SyncResult.Success -> {
                val now = System.currentTimeMillis()
                val repo = Repo(
                    id = id,
                    displayName = displayName.trim(),
                    remoteUrl = remoteUrl.trim(),
                    defaultBranch = result.value,
                    username = username.trim(),
                    lastSyncAt = now,
                    createdAt = now,
                )
                patStore.put(id, token)
                registry.add(repo)
                SyncResult.Success(repo)
            }

            else -> {
                storage.deleteRepo(id)
                // Non-success cases carry no value; map never runs its lambda.
                result.map { error("unreachable") }
            }
        }
    }

    /** Deletes the registry row, the local clone and the stored PAT. */
    suspend fun removeRepo(repo: Repo) {
        registry.remove(repo)
        patStore.remove(repo.id)
        storage.deleteRepo(repo.id)
    }

    suspend fun status(repoId: String): SyncResult<RepoStatus> =
        gitService.status(storage.repoDir(repoId))

    /** Fetch + fast-forward. Updates `lastSyncAt` on success. */
    suspend fun pull(repoId: String): SyncResult<Unit> {
        val repo = registry.find(repoId)
            ?: return SyncResult.Failure("Repository not found.")
        val token = patStore.get(repoId)
            ?: return SyncResult.AuthFailed
        val result = gitService.pull(storage.repoDir(repoId), repo.username, token)
        if (result is SyncResult.Success) {
            registry.markSynced(repoId, System.currentTimeMillis())
        }
        return result
    }

    /** Pushes committed-but-unpushed commits. Updates `lastSyncAt` on success. */
    suspend fun push(repoId: String): SyncResult<Unit> {
        val repo = registry.find(repoId)
            ?: return SyncResult.Failure("Repository not found.")
        val token = patStore.get(repoId)
            ?: return SyncResult.AuthFailed
        val result = gitService.push(storage.repoDir(repoId), repo.username, token)
        if (result is SyncResult.Success) {
            registry.markSynced(repoId, System.currentTimeMillis())
        }
        return result
    }

    suspend fun discardAllChanges(repoId: String): SyncResult<Unit> =
        gitService.discardAllChanges(storage.repoDir(repoId))

    /**
     * Writes [content] to [relativePath] then auto-commits it — the editor's
     * save path. Returns the new commit's short SHA (empty if nothing changed).
     */
    suspend fun saveAndCommit(
        repoId: String,
        relativePath: String,
        content: String,
        commitMessage: String,
    ): SyncResult<String> {
        val repoDir = storage.repoDir(repoId)
        fileSystem.writeText(repoDir, relativePath, content)
        val (name, email) = authorIdentity()
        return gitService.commitFile(repoDir, relativePath, commitMessage, name, email)
    }

    /** Commit identity from settings, with non-blank fallbacks JGit requires. */
    private fun authorIdentity(): Pair<String, String> {
        val settings = settingsStore.settings.value
        val name = settings.authorName.ifBlank { "Tengu" }
        val email = settings.authorEmail.ifBlank { "tengu@localhost" }
        return name to email
    }
}
