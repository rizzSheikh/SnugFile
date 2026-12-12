package com.droid.snugfile.core.pdf

import java.io.ByteArrayOutputStream
import java.util.Locale

/** One page that is a single JPEG stretched over it. Sizes in points are the page's own. */
class JpegPage(val jpeg: ByteArray, val widthPx: Int, val heightPx: Int, val widthPt: Int, val heightPt: Int)

/** A minimal PDF, written by hand because the platform writer gives no control of image compression. */
fun writeJpegPdf(pages: List<JpegPage>, padToBytes: Long = 0): ByteArray {
    val out = ByteArrayOutputStream()
    val offsets = mutableListOf<Int>()
    fun text(s: String) = out.write(s.toByteArray(Charsets.ISO_8859_1))
    fun obj(body: String, stream: ByteArray? = null) {
        offsets += out.size()
        text("${offsets.size} 0 obj\n$body\n")
        if (stream != null) {
            text("stream\n")
            out.write(stream)
            text("\nendstream\n")
        }
        text("endobj\n")
    }
    text("%PDF-1.4\n")
    obj("<< /Type /Catalog /Pages 2 0 R >>")
    val kids = pages.indices.joinToString(" ") { "${3 + it * 3} 0 R" }
    obj("<< /Type /Pages /Kids [$kids] /Count ${pages.size} >>")
    pages.forEachIndexed { i, p ->
        val id = 3 + i * 3
        obj(
            "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${p.widthPt} ${p.heightPt}] " +
                "/Resources << /XObject << /Im ${id + 2} 0 R >> >> /Contents ${id + 1} 0 R >>",
        )
        val draw = "q ${p.widthPt} 0 0 ${p.heightPt} 0 0 cm /Im Do Q".toByteArray()
        obj("<< /Length ${draw.size} >>", draw)
        obj(
            "<< /Type /XObject /Subtype /Image /Width ${p.widthPx} /Height ${p.heightPx} " +
                "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${p.jpeg.size} >>",
            p.jpeg,
        )
    }
    fun tail(xrefAt: Int) = buildString {
        append("xref\n0 ${offsets.size + 1}\n0000000000 65535 f \n")
        offsets.forEach { append("%010d 00000 n \n".format(Locale.ROOT, it)) }
        append("trailer\n<< /Size ${offsets.size + 1} /Root 1 0 R >>\nstartxref\n$xrefAt\n%%EOF\n")
    }
    // Padding is PDF comment lines before the cross-reference table.
    val missing = (padToBytes - out.size() - tail(out.size()).length).toInt()
    if (missing > 0) " ".repeat(missing).chunked(254).forEach { text("%$it\n") }
    text(tail(out.size()))
    return out.toByteArray()
}
