package com.droid.snugfile.core.pdf

import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange

data class PdfQuality(val dpi: Int, val jpegQuality: Int)

private val LADDER = listOf(
    50 to 25, 60 to 30, 72 to 35, 85 to 40, 100 to 50, 120 to 60, 150 to 65, 150 to 80, 200 to 85, 300 to 90,
).map { PdfQuality(it.first, it.second) }

/** The best step of the ladder that stays under the maximum. */
fun fitPdf(range: SizeRange, render: (PdfQuality) -> List<JpegPage>): FitResult {
    var best: List<JpegPage>? = null
    var bytes = ByteArray(0)
    var smallest: ByteArray? = null
    var low = 0
    var high = LADDER.lastIndex
    while (low <= high) {
        val step = (low + high) / 2
        val pages = render(LADDER[step])
        val pdf = writeJpegPdf(pages)
        if (pdf.size <= range.maxBytes) {
            best = pages
            bytes = pdf
            smallest = null // not needed once one fits; long PDFs are tight on memory
            low = step + 1
        } else {
            if (best == null && (smallest == null || pdf.size < smallest.size)) smallest = pdf
            high = step - 1
        }
    }
    // The ladder is never empty, so something was rendered.
    val pages = best ?: return smallest!!.let { FitResult.TooBig(it.size.toLong(), it) }
    if (bytes.size >= range.minBytes) return FitResult.Fits(bytes, padded = false, pages = pages.size)
    val padded = writeJpegPdf(pages, padToBytes = range.minBytes)
    return if (padded.size <= range.maxBytes) {
        FitResult.Fits(padded, padded = true, pages = pages.size)
    } else {
        FitResult.TooBig(padded.size.toLong(), padded)
    }
}
