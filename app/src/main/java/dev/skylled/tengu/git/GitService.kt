package dev.skylled.tengu.git

import java.io.File

/**
 * All git operations behind one interface so it can be stubbed in tests.
 * Implementations must run blocking JGit work off the main thread and must
 * never log or retain the [token].
 */
interface GitService {

    /**
     * Clones [remoteUrl] into [destination] (which must not yet exist or must
     * be empty). On success returns the resolved default branch name.
     */
    suspend fun clone(
        remoteUrl: String,
        username: String,
        token: String,
        destination: File,
        onProgress: (CloneProgress) -> Unit,
    ): SyncResult<String>

    /** Working-tree + ahead/behind status. Does not touch the network. */
    suspend fun status(repoDir: File): SyncResult<RepoStatus>

    /**
     * Stages [relativePath] and creates one commit. Returns the new commit's
     * short SHA on success.
     */
    suspend fun commitFile(
        repoDir: File,
        relativePath: String,
        message: String,
        authorName: String,
        authorEmail: String,
    ): SyncResult<String>

    /**
     * Fetches and fast-forwards the current branch. Returns [SyncResult.MergeConflict]
     * if history diverged (no FF possible).
     */
    suspend fun pull(
        repoDir: File,
        username: String,
        token: String,
    ): SyncResult<Unit>

    /** Pushes committed-but-unpushed commits on the current branch. */
    suspend fun push(
        repoDir: File,
        username: String,
        token: String,
    ): SyncResult<Unit>

    /** Hard-resets the working tree and removes untracked files. */
    suspend fun discardAllChanges(repoDir: File): SyncResult<Unit>
}
