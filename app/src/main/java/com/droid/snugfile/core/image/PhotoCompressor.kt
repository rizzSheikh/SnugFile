package com.droid.snugfile.core.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

// shortcut: a tight crop of a photo above this is cut from the downsampled copy; decode by region if it looks soft.
private const val MAX_SIDE = 4096

/** Saves the photo upright, on white, without metadata, inside [range] where possible. */
fun compressPhoto(
    source: File,
    range: SizeRange,
    crop: CropRect?,
    pixels: PixelSize?,
    checkCancelled: () -> Unit = {},
): FitResult {
    val whole = crop == null || crop == CropRect.Full
    if (pixels == null && whole && source.length() in range) {
        val bytes = source.readBytes()
        if (isCleanJpeg(bytes)) {
            val bounds = bounds(source)
            return FitResult.Fits(bytes, padded = false, widthPx = bounds.outWidth, heightPx = bounds.outHeight)
        }
    }

    val picture = render(source, crop ?: CropRect.Full, pixels)
    checkCancelled()
    val result = fitJpeg(range, allowShrink = pixels == null) { scale, quality ->
        checkCancelled()
        val scaled = if (scale == 1f) picture else Bitmap.createScaledBitmap(
            picture, scaled(picture.width, scale), scaled(picture.height, scale), true,
        )
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (scaled !== picture) scaled.recycle()
        out.toByteArray()
    }
    val sized = if (result is FitResult.Fits) {
        result.copy(widthPx = scaled(picture.width, result.scale), heightPx = scaled(picture.height, result.scale))
    } else {
        result
    }
    picture.recycle()
    return sized
}

private fun scaled(side: Int, scale: Float) = (side * scale).roundToInt().coerceAtLeast(1)

/** The selected part, at its own size or at exactly [pixels], on white. */
private fun render(source: File, crop: CropRect, pixels: PixelSize?): Bitmap {
    val decoded = decodePreview(source, MAX_SIDE)
    var from = RectF(crop.left * decoded.width, crop.top * decoded.height, crop.right * decoded.width, crop.bottom * decoded.height)
    if (pixels != null) {
        val inside = CropRect.centered(
            pixels.width.toFloat() / pixels.height,
            from.width().roundToInt().coerceAtLeast(1),
            from.height().roundToInt().coerceAtLeast(1),
        )
        from = RectF(
            from.left + inside.left * from.width(), from.top + inside.top * from.height(),
            from.left + inside.right * from.width(), from.top + inside.bottom * from.height(),
        )
    }
    val width = pixels?.width ?: from.width().roundToInt().coerceAtLeast(1)
    val height = pixels?.height ?: from.height().roundToInt().coerceAtLeast(1)
    val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val area = Rect()
    from.round(area)
    Canvas(picture).apply {
        drawColor(Color.WHITE)
        drawBitmap(decoded, area, Rect(0, 0, width, height), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    decoded.recycle()
    return picture
}

private fun bounds(source: File) = BitmapFactory.Options().apply {
    inJustDecodeBounds = true
    BitmapFactory.decodeFile(source.path, this)
}

/** Upright (EXIF applied) and no longer than [maxSide]. */
fun decodePreview(source: File, maxSide: Int): Bitmap {
    val bounds = bounds(source)
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide) }
    val bitmap = BitmapFactory.decodeFile(source.path, options) ?: throw IOException("Cannot decode the photo")
    val turn = Matrix()
    when (runCatching { ExifInterface(source.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> turn.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_ROTATE_180 -> turn.postRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> turn.postScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> { turn.postRotate(90f); turn.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_90 -> turn.postRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE -> { turn.postRotate(270f); turn.postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_270 -> turn.postRotate(270f)
        else -> return bitmap
    }
    val upright = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, turn, true)
    if (upright !== bitmap) bitmap.recycle()
    return upright
}
