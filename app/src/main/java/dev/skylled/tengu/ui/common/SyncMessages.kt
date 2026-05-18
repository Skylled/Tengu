package dev.skylled.tengu.ui.common

import dev.skylled.tengu.git.SyncResult

/**
 * User-facing message for a non-success [SyncResult], or null on success.
 * Centralised so every screen surfaces the same wording (see the spec's error
 * handling section).
 */
fun SyncResult<*>.errorMessageOrNull(): String? = when (this) {
    is SyncResult.Success -> null
    SyncResult.AuthFailed ->
        "Authentication failed. Check your username and token."
    SyncResult.NetworkError ->
        "Network error. Check your connection and try again."
    SyncResult.MergeConflict ->
        "Remote has changes that conflict with your local commits. " +
            "Conflict resolution is coming in a future release. For now, push " +
            "your changes from another git client or discard local commits."
    is SyncResult.Failure -> message
}
