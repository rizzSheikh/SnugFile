package com.droid.snugfile.core.image

import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange

private const val MIN_QUALITY = 20
private const val SCALE_STEP = 0.85f
private const val MIN_SCALE = 0.05f
private const val MAX_COMMENT = 65_535 // segment length, including its own two bytes

fun interface JpegEncoder {
    fun encode(scale: Float, quality: Int): ByteArray
}

/** The best quality that stays under the maximum; shrinks the picture only when quality is not enough. */
fun fitJpeg(range: SizeRange, allowShrink: Boolean, encoder: JpegEncoder): FitResult {
    var scale = 1f
    while (true) {
        val smallest = encoder.encode(scale, MIN_QUALITY)
        if (smallest.size <= range.maxBytes) {
            var best = smallest
            var low = MIN_QUALITY + 1
            var high = 100
            while (low <= high) {
                val quality = (low + high) / 2
                val bytes = encoder.encode(scale, quality)
                if (bytes.size <= range.maxBytes) {
                    best = bytes
                    low = quality + 1
                } else {
                    high = quality - 1
                }
            }
            if (best.size >= range.minBytes) return FitResult.Fits(best, padded = false, scale = scale)
            val padded = padJpeg(best, range.minBytes)
            return if (padded.size <= range.maxBytes) {
                FitResult.Fits(padded, padded = true, scale = scale)
            } else {
                FitResult.TooBig(padded.size.toLong(), padded)
            }
        }
        if (!allowShrink || scale * SCALE_STEP < MIN_SCALE) return FitResult.TooBig(smallest.size.toLong(), smallest)
        scale *= SCALE_STEP
    }
}

/** Adds comment segments after the JFIF header, so portals that check the file's start still accept it. */
fun padJpeg(jpeg: ByteArray, targetBytes: Long): ByteArray {
    var missing = (targetBytes - jpeg.size).toInt()
    if (missing <= 0) return jpeg
    val hasApp0 = jpeg.size > 6 && jpeg[2] == 0xFF.toByte() && jpeg[3] == 0xE0.toByte()
    val at = if (hasApp0) 4 + ((jpeg[4].toInt() and 0xFF) shl 8 or (jpeg[5].toInt() and 0xFF)) else 2
    val out = java.io.ByteArrayOutputStream(jpeg.size + missing + 1024)
    out.write(jpeg, 0, at)
    while (missing > 0) {
        // Marker and length take 4 bytes, so the smallest segment is 4.
        val length = (missing - 2).coerceIn(2, MAX_COMMENT)
        out.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte(), (length shr 8).toByte(), length.toByte()))
        out.write(ByteArray(length - 2))
        missing -= length + 2
    }
    out.write(jpeg, at, jpeg.size - at)
    return out.toByteArray()
}
