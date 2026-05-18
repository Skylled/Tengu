package dev.skylled.tengu.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PathsTest {

    @Test
    fun `child joins parent and name`() {
        assertEquals("notes/today.md", Paths.child("notes", "today.md"))
        assertEquals("today.md", Paths.child("", "today.md"))
        assertEquals("a/b/c", Paths.child("a/b", "c"))
    }

    @Test
    fun `parent and name split a path`() {
        assertEquals("a/b", Paths.parent("a/b/c.md"))
        assertEquals("", Paths.parent("c.md"))
        assertEquals("c.md", Paths.name("a/b/c.md"))
    }

    @Test
    fun `breadcrumbs accumulate path segments`() {
        val crumbs = Paths.breadcrumbs("docs/guides/intro.md")
        assertEquals(
            listOf(
                "docs" to "docs",
                "guides" to "docs/guides",
                "intro.md" to "docs/guides/intro.md",
            ),
            crumbs,
        )
    }

    @Test
    fun `traversal and reserved names are rejected`() {
        assertFalse(Paths.isValidName(".."))
        assertFalse(Paths.isValidName("a/b"))
        assertFalse(Paths.isValidName(".git"))
        assertFalse(Paths.isValidName(""))
        assertTrue(Paths.isValidName("notes.md"))
    }
}
