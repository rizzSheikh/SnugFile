package com.droid.snugfile.core.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropTest {
    private val box = CropRect(0.2f, 0.2f, 0.6f, 0.4f)
    private val e = 0.001f

    @Test
    fun centeredCoversLargestSquare() {
        val crop = CropRect.centered(1f, 4000, 3000)
        assertEquals(3000f, crop.width * 4000, 1f)
        assertEquals(3000f, crop.height * 3000, 1f)
        assertEquals(0.125f, crop.left, e)
    }

    @Test
    fun movedStaysInside() {
        val crop = box.moved(5f, -5f)
        assertEquals(1f, crop.right, e)
        assertEquals(0f, crop.top, e)
        assertEquals(box.width, crop.width, e)
    }

    @Test
    fun resizedKeepsShapeAndLimits() {
        for (factor in listOf(0.001f, 100f)) {
            val crop = box.resized(factor)
            assertEquals(box.width / box.height, crop.width / crop.height, e)
            assertTrue(crop.left >= -e && crop.top >= -e && crop.right <= 1 + e && crop.bottom <= 1 + e)
            assertTrue(minOf(crop.width, crop.height) >= 0.05f - e)
        }
    }

    @Test
    fun dragCorner() {
        val free = box.draggedCorner(right = true, bottom = true, dx = 9f, dy = -9f, keepShape = false)
        assertEquals(1f, free.right, e)
        assertEquals(box.top + 0.05f, free.bottom, e)
        val locked = box.draggedCorner(right = false, bottom = false, dx = -9f, dy = 0f, keepShape = true)
        assertEquals(box.width / box.height, locked.width / locked.height, e)
        assertEquals(box.right, locked.right, e)
        assertEquals(box.bottom, locked.bottom, e)
        assertEquals(0f, locked.left, e)
    }
}
