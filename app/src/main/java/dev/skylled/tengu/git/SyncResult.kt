package dev.skylled.tengu.git

/**
 * Outcome of a git operation, surfaced to the UI.
 *
 * Network failures, auth failures and merge failures are deliberately distinct
 * cases so the UI can show the right message (see the spec's error-handling
 * section). Raw JGit exception text never reaches this type — it goes to logs.
 */
sealed interface SyncResult<out T> {

    data class Success<T>(val value: T) : SyncResult<T>

    /** Credentials rejected by the remote (HTTP 401/403). */
    data object AuthFailed : SyncResult<Nothing>

    /** No network / host unreachable / timeout. */
    data object NetworkError : SyncResult<Nothing>

    /**
     * Remote history diverged and a fast-forward pull was not possible. This is
     * the day-one merge-conflict story: punt cleanly, no resolution UI in v1.
     */
    data object MergeConflict : SyncResult<Nothing>

    /** Anything else — message is already user-safe (no credentials, no stack). */
    data class Failure(val message: String) : SyncResult<Nothing>
}

/** Convenience: run [block] only on success, preserving non-success cases. */
inline fun <T, R> SyncResult<T>.map(block: (T) -> R): SyncResult<R> = when (this) {
    is SyncResult.Success -> SyncResult.Success(block(value))
    SyncResult.AuthFailed -> SyncResult.AuthFailed
    SyncResult.NetworkError -> SyncResult.NetworkError
    SyncResult.MergeConflict -> SyncResult.MergeConflict
    is SyncResult.Failure -> this
}
