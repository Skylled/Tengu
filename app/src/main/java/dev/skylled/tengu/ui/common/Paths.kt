package dev.skylled.tengu.ui.common

/** Repo-relative path helpers. Paths are `/`-separated; "" is the repo root. */
object Paths {

    /** Joins a parent directory path with a child name. */
    fun child(parent: String, name: String): String {
        val cleanParent = parent.trim('/')
        val cleanName = name.trim().trim('/')
        return if (cleanParent.isEmpty()) cleanName else "$cleanParent/$cleanName"
    }

    /** Parent directory of a path, or "" if already at the root. */
    fun parent(path: String): String =
        path.trim('/').substringBeforeLast('/', missingDelimiterValue = "")

    /** Final segment (file or folder name) of a path. */
    fun name(path: String): String = path.trim('/').substringAfterLast('/')

    /**
     * Breadcrumb segments: each pair is (label, pathUpToAndIncludingIt).
     * The repo root is not included — callers prepend it themselves.
     */
    fun breadcrumbs(path: String): List<Pair<String, String>> {
        val parts = path.trim('/').split('/').filter { it.isNotEmpty() }
        var acc = ""
        return parts.map { part ->
            acc = if (acc.isEmpty()) part else "$acc/$part"
            part to acc
        }
    }

    /** Rejects names that would break out of the current directory. */
    fun isValidName(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.isNotEmpty() &&
            !trimmed.contains('/') &&
            !trimmed.contains('\\') &&
            trimmed != "." &&
            trimmed != ".." &&
            !trimmed.equals(".git", ignoreCase = true)
    }
}
