package com.droid.snugfile.core.image

import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JpegFitTest {
    private val app0 = byteArrayOf(-1, -40, -1, -32, 0, 4, 9, 9) // FF D8, FF E0 with 2 bytes of data

    private val encoder = JpegEncoder { scale, quality ->
        ByteArray((quality * 1000 * scale * scale).toInt()).also { app0.copyInto(it, endIndex = minOf(app0.size, it.size)) }
    }

    private fun fits(range: SizeRange, allowShrink: Boolean = true) =
        fitJpeg(range, allowShrink, encoder) as FitResult.Fits

    @Test
    fun picksHighestQualityUnderMax() {
        val result = fits(SizeRange(0, 50_000))
        assertEquals(50_000, result.bytes.size)
        assertEquals(1f, result.scale)
    }

    @Test
    fun shrinksWhenQualityIsNotEnough() {
        val result = fits(SizeRange(0, 10_000))
        assertTrue(result.bytes.size <= 10_000 && result.scale < 1)
    }

    @Test
    fun doesNotShrinkWhenNotAllowed() {
        val result = fitJpeg(SizeRange(0, 10_000), false, encoder) as FitResult.TooBig
        assertEquals(20_000L, result.smallestBytes)
        assertEquals(20_000, result.bytes?.size)
    }

    @Test
    fun givesUpAtTheSmallestScale() {
        assertTrue(fitJpeg(SizeRange(0, 1), true, encoder) is FitResult.TooBig)
    }

    @Test
    fun padsUpToMinimum() {
        val range = SizeRange(150_000, 200_000)
        val result = fits(range)
        assertTrue(result.padded && result.bytes.size.toLong() in range)
    }

    @Test
    fun paddingThatPassesTheMaximumIsTooBig() {
        assertTrue(fitJpeg(SizeRange(100_001, 100_002), true, encoder) is FitResult.TooBig)
    }

    @Test
    fun padKeepsJpegStructure() {
        val input = encoder.encode(1f, 20)
        val padded = padJpeg(input, input.size + 200_000L)
        assertArrayEquals(app0, padded.copyOf(8))
        assertEquals(listOf(0xFF, 0xFE), listOf(padded[8], padded[9]).map { it.toInt() and 0xFF })
        assertTrue(padded.size >= input.size + 200_000)
        assertArrayEquals(input.copyOfRange(8, input.size), padded.copyOfRange(padded.size - input.size + 8, padded.size))
        var at = 8
        while (padded[at] == (-1).toByte() && padded[at + 1] == (-2).toByte()) {
            at += 2 + ((padded[at + 2].toInt() and 0xFF) shl 8 or (padded[at + 3].toInt() and 0xFF))
        }
        assertEquals(padded.size - (input.size - 8), at) // segment lengths add up
    }

    @Test
    fun padByOneByteStaysValid() {
        val input = encoder.encode(1f, 20)
        assertTrue(padJpeg(input, input.size + 1L).size >= input.size + 4)
    }
}
