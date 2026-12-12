package com.droid.snugfile.core.pdf

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Random

@RunWith(AndroidJUnit4::class)
class PdfCompressorTest {
    private val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir

    private fun page(widthPt: Int, heightPt: Int): JpegPage {
        val random = Random(1)
        val noise = Bitmap.createBitmap(IntArray(300 * 300) { random.nextInt() or -0x1000000 }, 300, 300, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        noise.compress(Bitmap.CompressFormat.JPEG, 90, out)
        return JpegPage(out.toByteArray(), 300, 300, widthPt, heightPt)
    }

    private fun pdf(name: String, vararg pages: JpegPage) = File(cache, name).apply { writeBytes(writeJpegPdf(pages.toList())) }

    private fun sizes(bytes: ByteArray): List<Pair<Int, Int>> {
        val file = File(cache, "check.pdf").apply { writeBytes(bytes) }
        return PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { renderer ->
            (0 until renderer.pageCount).map { i -> renderer.openPage(i).use { it.width to it.height } }
        }
    }

    @Test
    fun fitsFivePagesAndReportsEach() {
        val source = pdf("five.pdf", *Array(5) { page(595, 842) })
        val range = SizeRange(0, 300_000)
        val seen = mutableSetOf<Pair<Int, Int>>()
        val result = compressPdf(source, range) { page, count -> seen += page to count } as FitResult.Fits
        assertTrue(result.bytes.size.toLong() in range)
        assertEquals(5, result.pages)
        assertEquals(5, sizes(result.bytes).size)
        assertEquals((1..5).map { it to 5 }.toSet(), seen)
    }

    @Test
    fun aPdfAlreadyInRangeIsUnchanged() {
        val source = pdf("ok.pdf", page(595, 842))
        val result = compressPdf(source, SizeRange(0, 5_000_000)) { _, _ -> } as FitResult.Fits
        assertArrayEquals(source.readBytes(), result.bytes)
    }

    @Test
    fun eachPageKeepsItsSizeAndDirection() {
        val source = pdf("mixed.pdf", page(595, 842), page(842, 595))
        val result = compressPdf(source, SizeRange(0, 200_000)) { _, _ -> } as FitResult.Fits
        assertEquals(listOf(595 to 842, 842 to 595), sizes(result.bytes))
    }
}
