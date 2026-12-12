package com.droid.snugfile.core.image

/** Fractions of the image, 0..1. */
data class CropRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    companion object {
        val Full = CropRect(0f, 0f, 1f, 1f)
    }
}

data class PixelSize(val width: Int, val height: Int)
