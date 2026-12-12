package com.droid.snugfile.core.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JpegPdfWriterTest {
    private val pages = listOf(
        JpegPage("first-jpeg".toByteArray(), 10, 20, 595, 842),
        JpegPage("second-jpeg".toByteArray(), 20, 10, 842, 595),
    )

    private fun text(bytes: ByteArray) = String(bytes, Charsets.ISO_8859_1)

    private fun assertOffsetsPointAtObjects(pdf: String) {
        val xrefAt = pdf.substringAfterLast("startxref\n").substringBefore('\n').toInt()
        assertTrue(pdf.startsWith("xref\n", xrefAt))
        val offsets = Regex("""(\d{10}) 00000 n """).findAll(pdf.substring(xrefAt)).map { it.groupValues[1].toInt() }.toList()
        assertEquals(8, offsets.size)
        offsets.forEachIndexed { i, at -> assertTrue("object ${i + 1}", pdf.startsWith("${i + 1} 0 obj", at)) }
    }

    @Test
    fun writesEveryPage() {
        val pdf = text(writeJpegPdf(pages))
        assertTrue(pdf.startsWith("%PDF-1.4\n") && pdf.endsWith("%%EOF\n"))
        for (part in listOf("/Count 2", "/MediaBox [0 0 595 842]", "/MediaBox [0 0 842 595]", "first-jpeg", "second-jpeg")) {
            assertTrue(part, part in pdf)
        }
        assertOffsetsPointAtObjects(pdf)
    }

    @Test
    fun writerPads() {
        val bytes = writeJpegPdf(pages, padToBytes = 50_000)
        assertTrue(bytes.size in 50_000..50_600)
        val pdf = text(bytes)
        assertTrue(pdf.lines().all { it.length <= 255 })
        assertOffsetsPointAtObjects(pdf)
    }
}
