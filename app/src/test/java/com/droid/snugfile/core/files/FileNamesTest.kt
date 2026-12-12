package com.droid.snugfile.core.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNamesTest {
    @Test
    fun suggestsNames() {
        assertEquals("IMG_2041_187KB.jpg", suggestedName("IMG_2041.HEIC", 187_000, FileKind.Photo))
        assertEquals("a_b_c_181KB.pdf", suggestedName("a/b:c.pdf", 180_200, FileKind.Pdf))
        assertTrue(suggestedName("x".repeat(300) + ".jpg", 187_000, FileKind.Photo).length <= 100)
    }
}
