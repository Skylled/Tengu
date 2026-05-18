package dev.skylled.tengu.git

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.api.MergeCommand
import org.eclipse.jgit.api.ResetCommand
import org.eclipse.jgit.api.errors.EmptyCommitException
import org.eclipse.jgit.lib.BranchTrackingStatus
import org.eclipse.jgit.lib.ProgressMonitor
import org.eclipse.jgit.transport.RemoteRefUpdate
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider
import timber.log.Timber
import java.io.File
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Real [GitService] backed by JGit.
 *
 * Every method runs blocking JGit work on [io] and wraps it in [runCatching];
 * exceptions are translated to [SyncResult] by [classify]. The PAT is used only
 * to build a [UsernamePasswordCredentialsProvider] for the duration of the call
 * — never logged, never retained.
 */
@Singleton
class JGitService @Inject constructor() : GitService {

    private val io: CoroutineDispatcher = Dispatchers.IO

    override suspend fun clone(
        remoteUrl: String,
        username: String,
        token: String,
        destination: File,
        onProgress: (CloneProgress) -> Unit,
    ): SyncResult<String> = run("clone", io) {
        Git.cloneRepository()
            .setURI(remoteUrl)
            .setDirectory(destination)
            .setCredentialsProvider(UsernamePasswordCredentialsProvider(username, token))
            .setProgressMonitor(ProgressMonitorAdapter(onProgress))
            .call()
            .use { git -> git.repository.branch }
    }

    override suspend fun status(repoDir: File): SyncResult<RepoStatus> = run("status", io) {
        Git.open(repoDir).use { git ->
            val branch = git.repository.branch
            val jgitStatus = git.status().call()

            val changes = LinkedHashMap<String, ChangeType>()
            fun add(paths: Set<String>, type: ChangeType) {
                for (p in paths) changes.putIfAbsent(p, type)
            }
            // Conflicts first so they win the dedup.
            add(jgitStatus.conflicting, ChangeType.CONFLICT)
            add(jgitStatus.added, ChangeType.ADDED)
            add(jgitStatus.changed, ChangeType.MODIFIED)
            add(jgitStatus.modified, ChangeType.MODIFIED)
            add(jgitStatus.removed, ChangeType.DELETED)
            add(jgitStatus.missing, ChangeType.DELETED)
            add(jgitStatus.untracked, ChangeType.UNTRACKED)

            val tracking = BranchTrackingStatus.of(git.repository, branch)
            RepoStatus(
                branch = branch,
                ahead = tracking?.aheadCount ?: 0,
                behind = tracking?.behindCount ?: 0,
                changes = changes.map { (path, type) -> FileChange(path, type) }
                    .sortedBy { it.path },
            )
        }
    }

    override suspend fun commitFile(
        repoDir: File,
        relativePath: String,
        message: String,
        authorName: String,
        authorEmail: String,
    ): SyncResult<String> = run("commit", io) {
        Git.open(repoDir).use { git ->
            // git paths always use '/', regardless of platform.
            git.add().addFilepattern(relativePath.replace('\\', '/')).call()
            try {
                val commit = git.commit()
                    .setMessage(message)
                    .setAuthor(authorName, authorEmail)
                    .setCommitter(authorName, authorEmail)
                    .setSign(false)
                    .setAllowEmpty(false)
                    .call()
                commit.abbreviate(7).name()
            } catch (_: EmptyCommitException) {
                // Saving a file whose content is byte-identical to HEAD — nothing
                // to commit. Treat as a benign no-op rather than an error.
                ""
            }
        }
    }

    override suspend fun pull(
        repoDir: File,
        username: String,
        token: String,
    ): SyncResult<Unit> = run("pull", io) {
        Git.open(repoDir).use { git ->
            val result = git.pull()
                .setRemote(DEFAULT_REMOTE)
                .setCredentialsProvider(UsernamePasswordCredentialsProvider(username, token))
                .setFastForward(MergeCommand.FastForwardMode.FF_ONLY)
                .call()

            if (result.isSuccessful) {
                Unit
            } else {
                // Day-one merge story: a non-fast-forward pull is reported as a
                // conflict; v1 has no resolution UI.
                throw NonFastForwardException()
            }
        }
    }

    override suspend fun push(
        repoDir: File,
        username: String,
        token: String,
    ): SyncResult<Unit> = run("push", io) {
        Git.open(repoDir).use { git ->
            val results = git.push()
                .setRemote(DEFAULT_REMOTE)
                .setCredentialsProvider(UsernamePasswordCredentialsProvider(username, token))
                .call()

            for (pushResult in results) {
                for (update in pushResult.remoteUpdates) {
                    when (update.status) {
                        RemoteRefUpdate.Status.OK,
                        RemoteRefUpdate.Status.UP_TO_DATE -> Unit

                        RemoteRefUpdate.Status.REJECTED_NONFASTFORWARD ->
                            throw NonFastForwardException()

                        else -> throw PushRejectedException(
                            update.status.name,
                            update.message,
                        )
                    }
                }
            }
        }
    }

    override suspend fun discardAllChanges(repoDir: File): SyncResult<Unit> =
        run("discard", io) {
            Git.open(repoDir).use { git ->
                git.reset().setMode(ResetCommand.ResetType.HARD).call()
                git.clean().setCleanDirectories(true).setForce(true).call()
            }
            // Explicit Unit so the generic infers SyncResult<Unit>, not the
            // CleanCommand result type.
            Unit
        }

    /**
     * Runs blocking [block] on [dispatcher], translating any throwable into a
     * [SyncResult]. Raw exceptions go to logs (debug builds only); never the UI.
     */
    private suspend inline fun <T> run(
        op: String,
        dispatcher: CoroutineDispatcher,
        crossinline block: () -> T,
    ): SyncResult<T> = withContext(dispatcher) {
        runCatching { block() }.fold(
            onSuccess = { SyncResult.Success(it) },
            onFailure = { throwable ->
                // Exception text may carry the remote URL but never the token
                // (we pass credentials via CredentialsProvider, not in the URL).
                Timber.w(throwable, "git %s failed", op)
                classify(throwable)
            },
        )
    }

    companion object {
        private const val DEFAULT_REMOTE = "origin"
    }
}

/** Marker thrown internally to funnel non-FF pull/push into MergeConflict. */
private class NonFastForwardException : Exception("non-fast-forward")

private class PushRejectedException(status: String, detail: String?) :
    Exception("push rejected ($status): ${detail.orEmpty()}")

/** Translates a JGit/IO throwable into a user-safe [SyncResult]. */
private fun classify(t: Throwable): SyncResult<Nothing> {
    // distinct() guards against a (rare) self-referential cause chain.
    val chain = generateSequence<Throwable>(t) { it.cause }
        .distinct()
        .toList()

    if (chain.any { it is NonFastForwardException }) return SyncResult.MergeConflict

    if (chain.any {
            it is UnknownHostException || it is ConnectException ||
                it is SocketTimeoutException || it is NoRouteToHostException
        }
    ) {
        return SyncResult.NetworkError
    }

    val msg = chain.mapNotNull { it.message }.joinToString(" | ").lowercase()
    return when {
        AUTH_HINTS.any { it in msg } -> SyncResult.AuthFailed
        NETWORK_HINTS.any { it in msg } -> SyncResult.NetworkError
        "push rejected" in msg ->
            SyncResult.Failure("Push rejected by the remote. Pull, then push again.")
        else -> SyncResult.Failure("Git operation failed. Check the repository and try again.")
    }
}

private val AUTH_HINTS = listOf(
    "not authorized", "authentication", "unauthorized", "invalid credentials",
    "401", "403", "bad credentials",
)

private val NETWORK_HINTS = listOf(
    "unable to resolve host", "unknown host", "connection refused", "timed out",
    "network is unreachable", "failed to connect", "no route to host",
)

/**
 * Bridges JGit's [ProgressMonitor] to [CloneProgress]. JGit reports work as a
 * series of tasks; we emit a fraction per task (or null when the task total is
 * unknown — JGit signals that with totalWork == 0).
 */
private class ProgressMonitorAdapter(
    private val emit: (CloneProgress) -> Unit,
) : ProgressMonitor {

    private var taskTitle: String = ""
    private var totalWork: Int = 0
    private var completed: Int = 0

    override fun start(totalTasks: Int) = Unit

    override fun beginTask(title: String?, totalWork: Int) {
        taskTitle = title.orEmpty()
        this.totalWork = totalWork
        completed = 0
        publish()
    }

    override fun update(completed: Int) {
        this.completed += completed
        publish()
    }

    override fun endTask() {
        if (totalWork > 0) {
            completed = totalWork
            publish()
        }
    }

    override fun isCancelled(): Boolean = false

    // Default interface method in JGit 6.x; nothing to do for a non-CLI monitor.
    override fun showDuration(enabled: Boolean) = Unit

    private fun publish() {
        val fraction = if (totalWork > 0) {
            (completed.toFloat() / totalWork).coerceIn(0f, 1f)
        } else {
            null
        }
        emit(CloneProgress(taskTitle, fraction))
    }
}
