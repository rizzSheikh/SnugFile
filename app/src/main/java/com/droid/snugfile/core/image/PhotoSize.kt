package com.droid.snugfile.core.image

private const val MAX_PIXELS = 10_000

/** Both blank means "no pixel size". */
fun parsePixelSize(width: String, height: String): Result<PixelSize?> {
    if (width.isBlank() && height.isBlank()) return Result.success(null)
    val w = width.trim().toIntOrNull()
    val h = height.trim().toIntOrNull()
    if (w == null || h == null || w !in 1..MAX_PIXELS || h !in 1..MAX_PIXELS) {
        return Result.failure(IllegalArgumentException("Bad pixel size"))
    }
    return Result.success(PixelSize(w, h))
}

/** The power of two that brings the longer side within [maxSide]. */
fun sampleSize(width: Int, height: Int, maxSide: Int): Int {
    var sample = 1
    while (maxOf(width, height) / sample > maxSide) sample *= 2
    return sample
}

/**
 * True when the file carries nothing private: only JFIF, colour profile and Adobe blocks, and no data
 * appended after the picture (motion photos). Only such a file may be passed on unchanged.
 */
fun isCleanJpeg(bytes: ByteArray): Boolean {
    fun at(i: Int) = bytes[i].toInt() and 0xFF
    if (bytes.size < 4 || at(0) != 0xFF || at(1) != 0xD8) return false
    if (at(bytes.size - 2) != 0xFF || at(bytes.size - 1) != 0xD9) return false
    var i = 2
    while (i + 4 <= bytes.size && at(i) == 0xFF) {
        val marker = at(i + 1)
        if (marker == 0xDA) return true // start of the picture data
        if (marker == 0xFE) return false
        if (marker in 0xE1..0xEF && marker != 0xEE) {
            val name = String(bytes, i + 4, minOf(11, bytes.size - i - 4), Charsets.ISO_8859_1)
            if (marker != 0xE2 || name != "ICC_PROFILE") return false
        }
        i += 2 + (at(i + 2) shl 8 or at(i + 3))
    }
    return false
}
