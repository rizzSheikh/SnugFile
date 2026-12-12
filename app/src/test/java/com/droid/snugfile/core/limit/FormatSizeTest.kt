package com.droid.snugfile.core.limit

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatSizeTest {
    @Test
    fun formatsSizes() {
        assertEquals("3.4 MB", formatSize(3_400_000))
        assertEquals("187 KB", formatSize(187_000))
        assertEquals("10.5 KB", formatSize(10_500))
        assertEquals("1 MB", formatSize(1_000_000))
        assertEquals("1 MB", formatSize(999_999))
    }
}
