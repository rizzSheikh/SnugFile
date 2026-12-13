package com.droid.snugfile.core.pdf

import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfFitTest {
    private fun page(quality: PdfQuality) =
        listOf(JpegPage(ByteArray(quality.dpi * quality.jpegQuality * 10), 1, 1, 595, 842))

    @Test
    fun fitPicksBestQualityUnderMax() {
        val result = fitPdf(SizeRange(0, 60_000), ::page) as FitResult.Fits
        assertTrue(result.bytes.size <= 60_000)
        assertEquals(1, result.pages)
        // (100, 50) is 50,000 bytes of picture; the next step, (120, 60), would be 72,000.
        assertTrue(result.bytes.size > 50_000)
    }

    @Test
    fun fitReportsSmallest() {
        val smallest = writeJpegPdf(page(PdfQuality(50, 25))).size
        val result = fitPdf(SizeRange(0, 1_000), ::page) as FitResult.TooBig
        assertEquals(smallest.toLong(), result.smallestBytes)
        assertEquals(smallest, result.bytes?.size)
    }

    @Test
    fun fitPads() {
        val range = SizeRange(500_000, 600_000)
        val result = fitPdf(range, ::page) as FitResult.Fits
        assertTrue(result.padded && result.bytes.size.toLong() in range)
    }

    @Test
    fun paddingThatPassesTheMaximumIsTooBig() {
        assertTrue(fitPdf(SizeRange(500_000, 500_000), ::page) is FitResult.TooBig)
    }
}
