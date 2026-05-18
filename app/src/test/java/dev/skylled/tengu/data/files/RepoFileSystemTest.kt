package dev.skylled.tengu.data.files

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class RepoFileSystemTest {

    private val fs = RepoFileSystem()
    private lateinit var repoDir: File

    @Before
    fun setUp() {
        repoDir = File.createTempFile("tengu-test", "").apply {
            delete()
            mkdirs()
        }
    }

    @Test
    fun `list sorts folders first then files alphabetically and hides git`() = runTest {
        File(repoDir, "zeta.md").writeText("z")
        File(repoDir, "alpha.md").writeText("a")
        File(repoDir, "docs").mkdirs()
        File(repoDir, ".git").mkdirs()

        val names = fs.list(repoDir, "").map { it.name }

        assertEquals(listOf("docs", "alpha.md", "zeta.md"), names)
    }

    @Test
    fun `write then read round-trips`() = runTest {
        fs.writeText(repoDir, "notes/today.md", "# Hello")
        assertEquals("# Hello", fs.readText(repoDir, "notes/today.md"))
        assertTrue(fs.exists(repoDir, "notes/today.md"))
    }

    @Test
    fun `createFolder makes a directory`() = runTest {
        assertTrue(fs.createFolder(repoDir, "images"))
        assertTrue(fs.exists(repoDir, "images"))
    }

    @Test
    fun `path traversal is rejected`() = runTest {
        assertThrows(IllegalArgumentException::class.java) {
            fs.resolve(repoDir, "../escape.txt")
        }
    }

    @Test
    fun `relative path is repo-relative with forward slashes`() = runTest {
        fs.writeText(repoDir, "a/b/c.md", "x")
        val node = fs.node(repoDir, "a/b/c.md")
        assertEquals("a/b/c.md", node.relativePath)
        assertFalse(node.isDirectory)
    }
}
