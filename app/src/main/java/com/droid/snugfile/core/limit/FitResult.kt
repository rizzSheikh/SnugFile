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

    /** [bytes] is the smallest attempt, for the preview only; never save or share it. */
    data class TooBig(val smallestBytes: Long, val bytes: ByteArray? = null) : FitResult
}
