package com.droid.snugfile.core.pdf

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.droid.snugfile.core.image.PixelSize
import java.io.Closeable
import java.io.File

/** An open PDF. Page sizes are in points. */
interface PdfDoc : Closeable {
    val pageCount: Int
    fun pageSize(index: Int): PixelSize

    /** The page on white, [size] pixels large. */
    fun draw(index: Int, size: PixelSize, forPrint: Boolean): Bitmap
}

/** Throws SecurityException for a locked file. Replaced in unit tests, which cannot run the platform renderer. */
fun interface PdfOpener {
    fun open(file: File): PdfDoc
}

object PlatformPdf : PdfOpener {
    override fun open(file: File): PdfDoc {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = try {
            PdfRenderer(descriptor)
        } catch (e: Exception) {
            runCatching { descriptor.close() }
            throw e
        }
        return object : PdfDoc {
            override val pageCount get() = renderer.pageCount

            override fun pageSize(index: Int) = renderer.openPage(index).use { PixelSize(it.width, it.height) }

            override fun draw(index: Int, size: PixelSize, forPrint: Boolean): Bitmap {
                val bitmap = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                val mode = if (forPrint) PdfRenderer.Page.RENDER_MODE_FOR_PRINT else PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY
                renderer.openPage(index).use { it.render(bitmap, null, null, mode) }
                return bitmap
            }

            override fun close() {
                renderer.close()
                runCatching { descriptor.close() } // PdfRenderer may have closed it already
            }
        }
    }
}
