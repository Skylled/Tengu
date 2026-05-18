package dev.skylled.tengu.data.files

/**
 * One entry in the file browser.
 *
 * @param relativePath path from the repo root, `/`-separated. Empty string is
 *        the repo root itself.
 */
data class RepoFileNode(
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val type: FileType,
)
