package com.droid.snugfile.core.pdf

import android.graphics.Bitmap
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.roundToInt

private const val MAX_PAGE_SIDE = 4000
// shortcut: all pages are held in memory (500 ran out on a phone); stream to a file to lift this.
private const val MAX_PDF_PAGES = 100

/** A PDF already in [range] is not rebuilt, so any length passes. */
fun tooManyPages(pages: Int, size: Long, range: SizeRange) = size !in range && pages > MAX_PDF_PAGES

fun pagePixels(widthPt: Int, heightPt: Int, dpi: Int): PixelSize {
    var scale = dpi / 72f
    val longest = maxOf(widthPt, heightPt) * scale
    if (longest > MAX_PAGE_SIDE) scale *= MAX_PAGE_SIDE / longest
    return PixelSize((widthPt * scale).roundToInt().coerceAtLeast(1), (heightPt * scale).roundToInt().coerceAtLeast(1))
}

/**
 * A PDF already in [range] is returned unchanged. Otherwise every page becomes a JPEG.
 * [onPage] may throw CancellationException to stop.
 */
fun compressPdf(
    source: File,
    range: SizeRange,
    pdf: PdfOpener = PlatformPdf,
    onPage: (page: Int, count: Int) -> Unit,
): FitResult {
    if (source.length() in range) {
        val pages = pdf.open(source).use { it.pageCount }
        return FitResult.Fits(source.readBytes(), padded = false, pages = pages)
    }
    return fitPdf(range) { quality ->
        pdf.open(source).use { doc ->
            List(doc.pageCount) { index ->
                onPage(index + 1, doc.pageCount)
                val points = doc.pageSize(index)
                val size = pagePixels(points.width, points.height, quality.dpi)
                val bitmap = doc.draw(index, size, forPrint = true)
                val out = ByteArrayOutputStream()
                bitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, out)
                bitmap.recycle()
                JpegPage(out.toByteArray(), size.width, size.height, points.width, points.height)
            }
        }
    }
}

/** One page for the screen, no longer than [maxSide]. */
fun renderPdfPage(file: File, index: Int, maxSide: Int, pdf: PdfOpener = PlatformPdf): Bitmap = pdf.open(file).use { doc ->
    val points = doc.pageSize(index)
    val dpi = 72 * maxSide / maxOf(points.width, points.height, 1)
    doc.draw(index, pagePixels(points.width, points.height, dpi), forPrint = false)
}
