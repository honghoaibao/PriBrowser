package io.github.honghoaibao.pribrowser.downloads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNamesTest {
    @Test
    fun pathSeparatorsCannotEscapeTheFolder() {
        assertEquals("_.._etc_passwd", FileNames.sanitize("../../etc/passwd"))
    }

    @Test
    fun hiddenAndEmptyNamesAreReplaced() {
        assertEquals("bashrc", FileNames.sanitize(".bashrc"))
        assertEquals("download", FileNames.sanitize(" ... "))
    }

    @Test
    fun bidiOverridesAreRemoved() {
        assertEquals("photo_gpj.apk", FileNames.sanitize("photo\u202Egpj.apk"))
    }

    @Test
    fun truncationKeepsTheExtension() {
        val result = FileNames.sanitize("a".repeat(300) + ".pdf")
        assertEquals(120, result.length)
        assertTrue(result.endsWith(".pdf"))
    }
}
