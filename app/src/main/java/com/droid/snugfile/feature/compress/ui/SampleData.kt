package com.droid.snugfile.feature.compress.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.PickedFile
import java.io.File

/** Fake values for previews. Nothing here touches a real file. */
internal object SampleData {
    val photo = PickedFile(File("sample.jpg"), "IMG_2041.jpg", 3_400_000, FileKind.Photo, widthPx = 3000, heightPx = 4000)
    val pdf = PickedFile(File("sample.pdf"), "passport_scan.pdf", 2_100_000, FileKind.Pdf, pages = 5)

    /** Placeholder picture for a page. */
    fun page(index: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.LTGRAY)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 64f; textAlign = Paint.Align.CENTER }
        canvas.drawText("Sample ${index + 1}", 300f, 400f, paint)
        return bitmap.asImageBitmap()
    }
}
