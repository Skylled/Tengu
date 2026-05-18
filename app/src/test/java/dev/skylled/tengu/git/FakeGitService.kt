package dev.skylled.tengu.git

import java.io.File

/**
 * Test double for [GitService]. Each operation returns a configurable result
 * and records its arguments, so ViewModels / repositories can be exercised
 * without JGit or a network.
 */
class FakeGitService : GitService {

    var cloneResult: SyncResult<String> = SyncResult.Success("main")
    var statusResult: SyncResult<RepoStatus> =
        SyncResult.Success(RepoStatus("main", 0, 0, emptyList()))
    var commitResult: SyncResult<String> = SyncResult.Success("abc1234")
    var pullResult: SyncResult<Unit> = SyncResult.Success(Unit)
    var pushResult: SyncResult<Unit> = SyncResult.Success(Unit)
    var discardResult: SyncResult<Unit> = SyncResult.Success(Unit)

    val committedPaths = mutableListOf<String>()
    var lastCloneToken: String? = null
    var cloneCount = 0
    var pullCount = 0
    var pushCount = 0

    override suspend fun clone(
        remoteUrl: String,
        username: String,
        token: String,
        destination: File,
        onProgress: (CloneProgress) -> Unit,
    ): SyncResult<String> {
        cloneCount++
        lastCloneToken = token
        onProgress(CloneProgress("Cloning", 0.5f))
        onProgress(CloneProgress("Cloning", 1f))
        if (cloneResult is SyncResult.Success) destination.mkdirs()
        return cloneResult
    }

    override suspend fun status(repoDir: File): SyncResult<RepoStatus> = statusResult

    override suspend fun commitFile(
        repoDir: File,
        relativePath: String,
        message: String,
        authorName: String,
        authorEmail: String,
    ): SyncResult<String> {
        committedPaths += relativePath
        return commitResult
    }

    override suspend fun pull(repoDir: File, username: String, token: String): SyncResult<Unit> {
        pullCount++
        return pullResult
    }

    override suspend fun push(repoDir: File, username: String, token: String): SyncResult<Unit> {
        pushCount++
        return pushResult
    }

    override suspend fun discardAllChanges(repoDir: File): SyncResult<Unit> = discardResult
}
