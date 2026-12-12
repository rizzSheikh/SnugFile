package com.droid.snugfile.core.pdf

import com.droid.snugfile.core.image.PixelSize
import org.junit.Assert.assertEquals
import org.junit.Test

class PagePixelsTest {
    @Test
    fun pointsBecomePixelsWithACap() {
        assertEquals(PixelSize(595, 842), pagePixels(595, 842, 72))
        assertEquals(PixelSize(1190, 1684), pagePixels(595, 842, 144))
        assertEquals(PixelSize(4000, 2000), pagePixels(2000, 1000, 300))
        assertEquals(PixelSize(1, 1), pagePixels(0, 0, 72))
    }
}
