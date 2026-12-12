package com.droid.snugfile.core.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoSizeTest {
    @Test
    fun parsesPixelSizes() {
        assertEquals(Result.success(null), parsePixelSize("", " "))
        assertEquals(Result.success(PixelSize(600, 600)), parsePixelSize(" 600", "600"))
        for ((w, h) in listOf("600" to "", "" to "600", "0" to "1", "abc" to "1", "20000" to "1", "-1" to "1")) {
            assertTrue("$w x $h", parsePixelSize(w, h).isFailure)
        }
    }

    @Test
    fun samplesDownHugePhotos() {
        assertEquals(4, sampleSize(12_000, 9_000, 4096))
        assertEquals(1, sampleSize(4000, 3000, 4096))
    }

    private fun jpeg(vararg segments: Pair<Int, String>): ByteArray {
        var out = byteArrayOf(-1, -40)
        for ((marker, data) in segments) {
            out += byteArrayOf(-1, marker.toByte(), 0, (data.length + 2).toByte()) + data.toByteArray()
        }
        return out + byteArrayOf(-1, -38, 0, 2, 5, 5, -1, -39)
    }

    @Test
    fun onlyAJpegWithoutMetadataIsClean() {
        assertTrue(isCleanJpeg(jpeg(0xE0 to "JFIF", 0xE2 to "ICC_PROFILE")))
        assertFalse(isCleanJpeg(jpeg(0xE1 to "Exif")))
        assertFalse(isCleanJpeg(jpeg(0xE2 to "MPF")))
        assertFalse(isCleanJpeg(jpeg(0xFE to "comment")))
        assertFalse(isCleanJpeg(jpeg(0xE0 to "JFIF") + "appended video".toByteArray()))
        assertFalse(isCleanJpeg("not a jpeg".toByteArray()))
        assertFalse(isCleanJpeg(byteArrayOf(-1, -40, -1, -32, 127, 0, -1, -39)))
    }
}
