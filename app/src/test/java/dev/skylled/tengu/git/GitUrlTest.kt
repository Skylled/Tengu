package dev.skylled.tengu.git

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitUrlTest {

    @Test
    fun `https urls are accepted`() {
        assertTrue(GitUrl.isHttps("https://github.com/user/repo.git"))
        assertTrue(GitUrl.isHttps("http://example.com/repo"))
    }

    @Test
    fun `ssh urls are rejected and detected`() {
        assertTrue(GitUrl.isSsh("git@github.com:user/repo.git"))
        assertTrue(GitUrl.isSsh("ssh://git@host/repo.git"))
        assertFalse(GitUrl.isHttps("git@github.com:user/repo.git"))
    }

    @Test
    fun `repo name is parsed from url`() {
        assertEquals("my-notes", GitUrl.repoNameFrom("https://github.com/user/my-notes.git"))
        assertEquals("repo", GitUrl.repoNameFrom("https://example.com/repo/"))
        assertEquals("skylled-web", GitUrl.repoNameFrom("https://github.com/skylled/skylled-web"))
    }

    @Test
    fun `display host strips scheme and git suffix`() {
        assertEquals(
            "github.com/user/repo",
            GitUrl.displayHost("https://github.com/user/repo.git"),
        )
    }
}
