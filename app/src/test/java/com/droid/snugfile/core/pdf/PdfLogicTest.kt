package com.droid.snugfile.core.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.droid.snugfile.core.files.FileStore
import com.droid.snugfile.core.files.ImportResult
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Random

@RunWith(AndroidJUnit4::class)
class PdfLogicTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private class FakeDoc(private vararg val pages: PixelSize) : PdfDoc {
        var closed = 0
        val printed = mutableListOf<Boolean>()
        override val pageCount = pages.size
        override fun pageSize(index: Int) = pages[index]

        override fun draw(index: Int, size: PixelSize, forPrint: Boolean): Bitmap {
            printed += forPrint
            val random = Random(1)
            val noise = IntArray(size.width * size.height) { random.nextInt() or Color.BLACK }
            return Bitmap.createBitmap(noise, size.width, size.height, Bitmap.Config.ARGB_8888)
        }

        override fun close() {
            closed++
        }
    }

    private val doc = FakeDoc(PixelSize(200, 300), PixelSize(300, 200))
    private fun source(size: Int) = File(context.cacheDir, "s.pdf").apply { writeBytes("%PDF".toByteArray().copyOf(maxOf(size, 4))) }

    @Test
    fun aPdfInRangeIsUnchangedAndNotDrawn() {
        val file = source(1_000)
        val result = compressPdf(file, SizeRange(0, 2_000), { doc }) { _, _ -> } as FitResult.Fits
        assertArrayEquals(file.readBytes(), result.bytes)
        assertEquals(2, result.pages)
        assertTrue(doc.printed.isEmpty() && doc.closed == 1)
    }

    @Test
    fun eachPageIsDrawnForPrintAndKeepsItsSize() {
        val seen = mutableSetOf<Pair<Int, Int>>()
        val result = compressPdf(source(900_000), SizeRange(0, 200_000), { doc }) { page, count -> seen += page to count }
        val pdf = String((result as FitResult.Fits).bytes, Charsets.ISO_8859_1)
        assertTrue("/MediaBox [0 0 200 300]" in pdf && "/MediaBox [0 0 300 200]" in pdf)
        assertEquals(setOf(1 to 2, 2 to 2), seen)
        assertTrue(result.bytes.size <= 200_000 && doc.printed.all { it } && doc.closed > 0)
    }

    @Test
    fun previewPagesFitTheScreen() {
        val bitmap = renderPdfPage(source(1), 1, 600, { doc })
        assertEquals(600 to 400, bitmap.width to bitmap.height)
        assertEquals(listOf(false), doc.printed)
    }

    private fun import(opener: PdfOpener): ImportResult = runBlocking {
        FileStore(context, opener).import(Uri.fromFile(source(100)).toString())
    }

    @Test
    fun importReadsThePageCountOrSaysWhyNot() {
        assertEquals(2, (import { doc } as ImportResult.Ok).picked.pages)
        assertEquals(ImportResult.Unreadable, import { FakeDoc() })
        assertEquals(ImportResult.Locked, import { throw SecurityException() })
        assertEquals(ImportResult.Unreadable, import { throw java.io.IOException("damaged") })
    }
}
