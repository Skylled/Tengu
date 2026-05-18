package dev.skylled.tengu.git

/** Working-tree + tracking-branch snapshot for a repo. */
data class RepoStatus(
    val branch: String,
    val ahead: Int,        // local commits not on the remote tracking branch
    val behind: Int,       // remote commits not yet pulled
    val changes: List<FileChange>,
) {
    val isClean: Boolean get() = changes.isEmpty()
    val hasUnpushedCommits: Boolean get() = ahead > 0
}

data class FileChange(
    val path: String,
    val type: ChangeType,
)

/** Maps onto the M / A / D / ?? badges shown in the status sheet. */
enum class ChangeType(val badge: String) {
    MODIFIED("M"),
    ADDED("A"),
    DELETED("D"),
    UNTRACKED("??"),
    CONFLICT("!"),
}
