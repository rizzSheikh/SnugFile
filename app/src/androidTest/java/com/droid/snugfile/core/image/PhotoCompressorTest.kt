package com.droid.snugfile.core.image

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.ExifInterface
import androidx.test.platform.app.InstrumentationRegistry
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random

@RunWith(AndroidJUnit4::class)
class PhotoCompressorTest {
    private val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir

    private fun noisy(width: Int, height: Int): Bitmap {
        val random = Random(1)
        val small = Bitmap.createBitmap(IntArray(200 * 150) { random.nextInt() or -0x1000000 }, 200, 150, Bitmap.Config.ARGB_8888)
        return Bitmap.createScaledBitmap(small, width, height, true)
    }

    private fun file(name: String, bitmap: Bitmap, format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG) =
        File(cache, name).apply { outputStream().use { bitmap.compress(format, 95, it) } }

    private fun fits(source: File, range: SizeRange, crop: CropRect? = null, pixels: PixelSize? = null) =
        compressPhoto(source, range, crop, pixels) as FitResult.Fits

    private fun decode(bytes: ByteArray) = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

    @Test
    fun landsInTheRangeAndShrinksForSmallLimits() {
        val source = file("big.jpg", noisy(4000, 3000))
        val range = SizeRange(20_480, 50_000)
        assertTrue(fits(source, range).bytes.size.toLong() in range)
        val small = fits(source, SizeRange(0, 10_000))
        assertTrue(small.bytes.size <= 10_000 && decode(small.bytes).width < 4000)
        assertEquals(decode(small.bytes).width, small.widthPx)
    }

    @Test
    fun appliesRotationAndDropsLocation() {
        val source = file("rotated.jpg", noisy(400, 300))
        ExifInterface(source.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, "6")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "12/1,0/1,0/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
            saveAttributes()
        }
        val result = fits(source, SizeRange(0, 500_000))
        assertEquals(listOf(300, 400), decode(result.bytes).let { listOf(it.width, it.height) })
        val out = File(cache, "out.jpg").apply { writeBytes(result.bytes) }
        val exif = ExifInterface(out.path)
        assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE))
        assertEquals(0, exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0))
    }

    @Test
    fun cleanJpegInRangeIsKeptAsItIs() {
        val source = file("clean.jpg", noisy(400, 300))
        assertArrayEquals(source.readBytes(), fits(source, SizeRange(0, 500_000)).bytes)
    }

    @Test
    fun transparencyBecomesWhite() {
        val source = file("clear.png", Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888), Bitmap.CompressFormat.PNG)
        val pixel = decode(fits(source, SizeRange(0, 100_000)).bytes).getPixel(0, 0)
        assertTrue(Color.red(pixel) > 250 && Color.green(pixel) > 250 && Color.blue(pixel) > 250)
    }

    @Test
    fun exactPixelSizeIsKept() {
        val source = file("big.jpg", noisy(1200, 900))
        val result = fits(source, SizeRange(0, 200_000), pixels = PixelSize(600, 600))
        assertEquals(listOf(600, 600), decode(result.bytes).let { listOf(it.width, it.height) })
        assertTrue(compressPhoto(source, SizeRange(0, 1_000), null, PixelSize(600, 600)) is FitResult.TooBig)
    }

    @Test
    fun cropKeepsOnlyTheSelection() {
        val source = file("wide.png", noisy(400, 300), Bitmap.CompressFormat.PNG)
        val result = fits(source, SizeRange(0, 200_000), crop = CropRect(0f, 0f, 0.5f, 1f))
        assertEquals(listOf(200, 300), listOf(result.widthPx, result.heightPx))
    }

    @Test
    fun hugePhotoDoesNotRunOutOfMemory() {
        val source = file("huge.jpg", Bitmap.createBitmap(12_000, 9_000, Bitmap.Config.RGB_565))
        assertEquals(3000, fits(source, SizeRange(0, 1_000_000), crop = CropRect(0f, 0f, 1f, 0.99f)).widthPx)
    }

    @Test
    fun webpComesOutAsJpeg() {
        @Suppress("DEPRECATION")
        val source = file("a.webp", noisy(200, 150), Bitmap.CompressFormat.WEBP)
        assertEquals(0xD8.toByte(), fits(source, SizeRange(0, 100_000)).bytes[1])
    }
}
