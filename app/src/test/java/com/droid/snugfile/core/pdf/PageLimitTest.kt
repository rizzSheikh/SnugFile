package com.droid.snugfile.core.pdf

import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageLimitTest {
    @Test
    fun onlyPdfsThatMustBeRebuiltAreLimited() {
        val range = SizeRange(0, 1_000)
        assertFalse(tooManyPages(100, 5_000, range))
        assertTrue(tooManyPages(101, 5_000, range))
        assertFalse(tooManyPages(500, 1_000, range))
    }
}
