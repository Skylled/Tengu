package dev.skylled.tengu.data.files

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves on-disk locations for cloned repos.
 *
 * Everything lives under `filesDir/repos/<repo-id>/`. This is app-private
 * internal storage (not getExternalFilesDir): other apps can't read it, and
 * uninstalling the app wipes every local clone. Git is the export path — see
 * the README / onboarding.
 */
@Singleton
class RepoStorage @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val reposRoot: File = File(context.filesDir, "repos")

    /** Working-tree directory for [repoId]. May not exist yet. */
    fun repoDir(repoId: String): File = File(reposRoot, repoId)

    /** Creates a fresh, empty directory for a clone target. */
    fun prepareCloneDir(repoId: String): File {
        reposRoot.mkdirs()
        val dir = repoDir(repoId)
        if (dir.exists()) dir.deleteRecursively()
        return dir
    }

    /** Removes a repo's entire working tree (including `.git`). */
    fun deleteRepo(repoId: String) {
        repoDir(repoId).deleteRecursively()
    }
}
