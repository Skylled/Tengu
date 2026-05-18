package dev.skylled.tengu.ui.navigation

import android.net.Uri

/**
 * Navigation routes and argument keys.
 *
 * Repo-relative paths can contain `/`, so they are URL-encoded into a single
 * query parameter rather than embedded as path segments.
 */
object Routes {
    const val REPO_LIST = "repos"
    const val ADD_REPO = "add_repo"
    const val SETTINGS = "settings"
    const val BROWSER = "browser"
    const val EDITOR = "editor"
    const val VIEWER = "viewer"

    const val ARG_REPO_ID = "repoId"
    const val ARG_PATH = "path"
    const val ARG_IS_NEW = "isNew"

    fun browser(repoId: String, path: String = ""): String =
        "$BROWSER/$repoId?$ARG_PATH=${Uri.encode(path)}"

    fun editor(repoId: String, path: String, isNew: Boolean = false): String =
        "$EDITOR/$repoId?$ARG_PATH=${Uri.encode(path)}&$ARG_IS_NEW=$isNew"

    fun viewer(repoId: String, path: String): String =
        "$VIEWER/$repoId?$ARG_PATH=${Uri.encode(path)}"

    const val BROWSER_PATTERN = "$BROWSER/{$ARG_REPO_ID}?$ARG_PATH={$ARG_PATH}"
    const val EDITOR_PATTERN =
        "$EDITOR/{$ARG_REPO_ID}?$ARG_PATH={$ARG_PATH}&$ARG_IS_NEW={$ARG_IS_NEW}"
    const val VIEWER_PATTERN = "$VIEWER/{$ARG_REPO_ID}?$ARG_PATH={$ARG_PATH}"
}
