package com.droid.snugfile.core.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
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

private fun <T> withRenderer(file: File, block: (PdfRenderer) -> T): T {
    val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    return try {
        PdfRenderer(descriptor).use(block)
    } finally {
        runCatching { descriptor.close() } // PdfRenderer may have closed it already
    }
}

private fun PdfRenderer.Page.draw(size: PixelSize, mode: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(Color.WHITE)
    render(bitmap, null, null, mode)
    return bitmap
}

/**
 * A PDF already in [range] is returned unchanged. Otherwise every page becomes a JPEG.
 * [onPage] may throw CancellationException to stop.
 */
fun compressPdf(source: File, range: SizeRange, onPage: (page: Int, count: Int) -> Unit): FitResult {
    if (source.length() in range) {
        val pages = withRenderer(source) { it.pageCount }
        return FitResult.Fits(source.readBytes(), padded = false, pages = pages)
    }
    return fitPdf(range) { quality ->
        withRenderer(source) { renderer ->
            List(renderer.pageCount) { index ->
                onPage(index + 1, renderer.pageCount)
                renderer.openPage(index).use { page ->
                    val size = pagePixels(page.width, page.height, quality.dpi)
                    val bitmap = page.draw(size, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    val out = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, quality.jpegQuality, out)
                    bitmap.recycle()
                    JpegPage(out.toByteArray(), size.width, size.height, page.width, page.height)
                }
            }
        }
    }
}

/** One page for the screen, no longer than [maxSide]. */
fun renderPdfPage(file: File, index: Int, maxSide: Int): Bitmap = withRenderer(file) { renderer ->
    renderer.openPage(index).use { page ->
        val dpi = 72 * maxSide / maxOf(page.width, page.height, 1)
        page.draw(pagePixels(page.width, page.height, dpi), PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
    }
}
