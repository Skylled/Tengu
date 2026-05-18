package dev.skylled.tengu.data.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileTypeTest {

    @Test
    fun `markdown extensions open in the editor`() {
        assertTrue(FileType.isMarkdown("README.md"))
        assertTrue(FileType.isMarkdown("notes.markdown"))
        assertFalse(FileType.isMarkdown("photo.png"))
    }

    @Test
    fun `classification by extension`() {
        assertEquals(FileType.MARKDOWN, FileType.of("a.md", isDirectory = false))
        assertEquals(FileType.IMAGE, FileType.of("a.png", isDirectory = false))
        assertEquals(FileType.TEXT, FileType.of("a.json", isDirectory = false))
        assertEquals(FileType.TEXT, FileType.of("Main.kt", isDirectory = false))
        assertEquals(FileType.OTHER, FileType.of("a.bin", isDirectory = false))
        assertEquals(FileType.FOLDER, FileType.of("src", isDirectory = true))
    }
}
