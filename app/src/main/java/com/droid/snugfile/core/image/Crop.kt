package com.droid.snugfile.core.image

private const val MIN_SIDE = 0.05f

/** Fractions of the image, 0..1. */
data class CropRect(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width get() = right - left
    val height get() = bottom - top

    fun moved(dx: Float, dy: Float): CropRect {
        val x = dx.coerceIn(-left, 1 - right)
        val y = dy.coerceIn(-top, 1 - bottom)
        return CropRect(left + x, top + y, right + x, bottom + y)
    }

    /** Around the centre, keeping the shape. */
    fun resized(factor: Float): CropRect {
        val f = factor.coerceAtLeast(MIN_SIDE / minOf(width, height)).coerceAtMost(minOf(1 / width, 1 / height))
        val w = width * f
        val h = height * f
        val x = ((left + right - w) / 2).coerceIn(0f, maxOf(0f, 1 - w))
        val y = ((top + bottom - h) / 2).coerceIn(0f, maxOf(0f, 1 - h))
        return CropRect(x, y, x + w, y + h)
    }

    /** Moves one corner; the opposite one stays. */
    fun draggedCorner(right: Boolean, bottom: Boolean, dx: Float, dy: Float, keepShape: Boolean): CropRect {
        val anchorX = if (right) left else this.right
        val anchorY = if (bottom) top else this.bottom
        val roomX = if (right) 1 - anchorX else anchorX
        val roomY = if (bottom) 1 - anchorY else anchorY
        var w = width + if (right) dx else -dx
        var h = height + if (bottom) dy else -dy
        if (keepShape) {
            val ratio = height / width
            w = w.coerceAtLeast(maxOf(MIN_SIDE, MIN_SIDE / ratio)).coerceAtMost(minOf(roomX, roomY / ratio))
            h = w * ratio
        } else {
            w = w.coerceAtLeast(MIN_SIDE).coerceAtMost(roomX)
            h = h.coerceAtLeast(MIN_SIDE).coerceAtMost(roomY)
        }
        val x = if (right) anchorX else anchorX - w
        val y = if (bottom) anchorY else anchorY - h
        return CropRect(x, y, x + w, y + h)
    }

    companion object {
        val Full = CropRect(0f, 0f, 1f, 1f)

        /** The largest centred rectangle with this width/height [aspect] in pixels. */
        fun centered(aspect: Float, imageW: Int, imageH: Int): CropRect {
            val relative = aspect * imageH / imageW
            val w = minOf(1f, relative)
            val h = minOf(1f, 1 / relative)
            return CropRect((1 - w) / 2, (1 - h) / 2, (1 + w) / 2, (1 + h) / 2)
        }
    }
}

data class PixelSize(val width: Int, val height: Int)
