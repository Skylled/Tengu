package dev.skylled.tengu.data.files

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Plain-filesystem operations over a repo's working tree. No git here — staging
 * and committing live in [dev.skylled.tengu.git.GitService].
 *
 * All paths are repo-relative, `/`-separated. Every resolve is bounds-checked
 * so a crafted `../` path cannot escape the repo directory.
 */
@Singleton
class RepoFileSystem @Inject constructor() {

    /** Lists [relativePath] within [repoDir]: folders first, then files, A–Z. */
    suspend fun list(repoDir: File, relativePath: String): List<RepoFileNode> =
        withContext(Dispatchers.IO) {
            val dir = resolve(repoDir, relativePath)
            val children = dir.listFiles().orEmpty()
            children
                // The .git directory is plumbing, never shown in the browser.
                .filterNot { it.name == ".git" }
                .map { it.toNode(repoDir) }
                .sortedWith(
                    compareByDescending<RepoFileNode> { it.isDirectory }
                        .thenBy { it.name.lowercase() },
                )
        }

    suspend fun readText(repoDir: File, relativePath: String): String =
        withContext(Dispatchers.IO) { resolve(repoDir, relativePath).readText() }

    /** Writes [content], creating parent directories as needed. */
    suspend fun writeText(repoDir: File, relativePath: String, content: String) =
        withContext(Dispatchers.IO) {
            val file = resolve(repoDir, relativePath)
            file.parentFile?.mkdirs()
            file.writeText(content)
        }

    /**
     * Creates an empty folder. Note: git does not track empty directories, so a
     * new folder will not appear in `status` or any commit until it contains a
     * committed file. This is expected v1 behaviour.
     */
    suspend fun createFolder(repoDir: File, relativePath: String): Boolean =
        withContext(Dispatchers.IO) { resolve(repoDir, relativePath).mkdirs() }

    suspend fun exists(repoDir: File, relativePath: String): Boolean =
        withContext(Dispatchers.IO) { resolve(repoDir, relativePath).exists() }

    suspend fun node(repoDir: File, relativePath: String): RepoFileNode =
        withContext(Dispatchers.IO) { resolve(repoDir, relativePath).toNode(repoDir) }

    /**
     * Resolves a repo-relative path to an absolute [File], guaranteeing the
     * result stays inside [repoDir]. Throws on traversal attempts.
     */
    fun resolve(repoDir: File, relativePath: String): File {
        val clean = relativePath.trim().trim('/')
        val target = if (clean.isEmpty()) repoDir else File(repoDir, clean)
        val canonicalRoot = repoDir.canonicalFile
        val canonicalTarget = target.canonicalFile
        val inside = canonicalTarget == canonicalRoot ||
            canonicalTarget.path.startsWith(canonicalRoot.path + File.separator)
        require(inside) { "Path '$relativePath' escapes the repository root" }
        return canonicalTarget
    }

    private fun File.toNode(repoDir: File): RepoFileNode {
        // `this` always arrives canonicalised (via resolve() or listFiles() of a
        // canonical dir). Relativise against the canonical repo root too, or a
        // symlinked root component — e.g. Android's /data/data -> /data/user/0,
        // or /var -> /private/var on macOS — yields a bogus `../../` path.
        val relative = toRelativeString(repoDir.canonicalFile)
            .replace(File.separatorChar, '/')
        return RepoFileNode(
            name = name,
            relativePath = relative,
            isDirectory = isDirectory,
            sizeBytes = if (isDirectory) 0L else length(),
            type = FileType.of(name, isDirectory),
        )
    }
}
