package com.droid.snugfile.feature.compress.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.PickedFile
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeUnit
import com.droid.snugfile.feature.compress.viewmodel.CompressUiState
import java.io.File

/** Fake values for previews and the sample flow. Nothing here touches a real file. */
internal object SampleData {
    val photo = PickedFile(File("sample.jpg"), "IMG_2041.jpg", 3_400_000, FileKind.Photo, widthPx = 3000, heightPx = 4000)
    val pdf = PickedFile(File("sample.pdf"), "passport_scan.pdf", 2_100_000, FileKind.Pdf, pages = 5)

    /** Fake outcome: a max under 100 KB does not fit; a typed minimum shows the padded note. */
    fun result(state: CompressUiState): FitResult {
        val max = state.form.max.toDoubleOrNull() ?: 0.0
        val maxBytes = (max * if (state.form.unit == SizeUnit.MB) 1_000_000 else 1_000).toLong().coerceIn(0, 2_000_000)
        if (maxBytes < 100_000) return FitResult.TooBig(maxBytes + 12_000)
        val pdf = state.file?.kind == FileKind.Pdf
        return FitResult.Fits(
            ByteArray((maxBytes * 93 / 100).toInt()),
            padded = state.form.min.isNotBlank(),
            widthPx = if (pdf) null else state.form.width.toIntOrNull() ?: 1200,
            heightPx = if (pdf) null else state.form.height.toIntOrNull() ?: 1600,
            pages = state.file?.pages,
        )
    }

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
