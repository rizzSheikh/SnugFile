package com.droid.snugfile.core.files

import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckSavedTest {
    @Test
    fun onlyTheSameBytesInRangeCountAsSaved() {
        val bytes = byteArrayOf(1, 2, 3)
        assertTrue(isSavedCorrectly(bytes, byteArrayOf(1, 2, 3), SizeRange(0, 3)))
        assertFalse(isSavedCorrectly(bytes, byteArrayOf(1, 2), SizeRange(0, 3)))
        assertFalse(isSavedCorrectly(bytes, byteArrayOf(1, 2, 4), SizeRange(0, 3)))
        assertFalse(isSavedCorrectly(bytes, byteArrayOf(1, 2, 3), SizeRange(0, 2)))
        assertFalse(isSavedCorrectly(bytes, byteArrayOf(1, 2, 3), SizeRange(4, 9)))
    }
}
