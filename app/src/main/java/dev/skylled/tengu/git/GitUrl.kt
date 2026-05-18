package dev.skylled.tengu.git

/** Helpers for parsing and validating remote URLs. HTTPS only in v1. */
object GitUrl {

    /** True for `http(s)://…` URLs. SSH (`git@…`, `ssh://…`) is rejected. */
    fun isHttps(url: String): Boolean {
        val u = url.trim().lowercase()
        return u.startsWith("https://") || u.startsWith("http://")
    }

    /** True for SSH-style remotes, which v1 does not support. */
    fun isSsh(url: String): Boolean {
        val u = url.trim().lowercase()
        return u.startsWith("git@") || u.startsWith("ssh://")
    }

    /**
     * Best-effort repo name from a URL — used to pre-fill the display-name
     * field. `https://github.com/user/my-notes.git` → `my-notes`.
     */
    fun repoNameFrom(url: String): String {
        val trimmed = url.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        val lastSegment = trimmed.substringAfterLast('/').substringAfterLast(':')
        return lastSegment.removeSuffix(".git").ifBlank { lastSegment }
    }

    /**
     * `host/user/repo` for display in the repo list, without scheme or `.git`.
     * Falls back to the raw URL if it cannot be parsed.
     */
    fun displayHost(url: String): String {
        val withoutScheme = url.trim()
            .substringAfter("://", url.trim())
            .removeSuffix(".git")
            .trimEnd('/')
        return withoutScheme.ifBlank { url }
    }
}
