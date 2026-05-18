package dev.skylled.tengu.git

/**
 * A single progress tick from a clone operation, derived from JGit's
 * [org.eclipse.jgit.lib.ProgressMonitor].
 *
 * @param task human-readable phase ("Receiving objects", "Resolving deltas"…)
 * @param fraction 0f..1f for the current task, or null if the task is
 *        indeterminate (JGit reports `UNKNOWN` total work).
 */
data class CloneProgress(
    val task: String,
    val fraction: Float?,
)
