package com.droid.snugfile.core.limit

sealed interface FitResult {
    data class Fits(
        val bytes: ByteArray,
        val padded: Boolean,
        val scale: Float = 1f,
        val widthPx: Int? = null,
        val heightPx: Int? = null,
        val pages: Int? = null,
    ) : FitResult

    data class TooBig(val smallestBytes: Long) : FitResult
}
