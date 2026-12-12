package com.droid.snugfile.feature.compress

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.droid.snugfile.assumeRealPdfRenderer
import com.droid.snugfile.core.files.FileStore
import com.droid.snugfile.core.files.IncomingFiles
import com.droid.snugfile.core.pdf.JpegPage
import com.droid.snugfile.core.pdf.writeJpegPdf
import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import com.droid.snugfile.feature.compress.viewmodel.LimitForm
import com.droid.snugfile.feature.compress.viewmodel.Screen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File

/** The previews, through the real file store and compressor. */
@RunWith(AndroidJUnit4::class)
class PreviewTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun jpeg() = ByteArrayOutputStream().also {
        Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
    }.toByteArray()

    private fun compress(name: String, bytes: ByteArray, max: String = "200"): CompressViewModel = runBlocking {
        val source = File(context.cacheDir, name).apply { writeBytes(bytes) }
        val model = CompressViewModel(
            FileStore(context), IncomingFiles(), SavedStateHandle(), scope = CoroutineScope(Dispatchers.Unconfined),
        )
        assertNull(model.cropImage())
        assertNull(model.resultPage(0))
        model.open(Uri.fromFile(source).toString())
        withTimeout(20_000) { model.state.first { it.screen == Screen.Limit } }
        model.setForm(LimitForm(max = max))
        model.compress()
        withTimeout(20_000) { model.state.first { it.screen == Screen.Result } }
        model
    }

    @Test
    fun photoCropAndResultPreviews() = runBlocking {
        val model = compress("p.jpg", jpeg())
        assertEquals(80, model.cropImage()!!.width)
        assertEquals(60, model.resultPage(0)!!.height)
    }

    @Test
    fun pdfResultPagesAreRendered() = runBlocking {
        assumeRealPdfRenderer()
        val pages = List(2) { JpegPage(jpeg(), 80, 60, 400, 300) }
        val model = compress("p.pdf", writeJpegPdf(pages))
        assertNotNull(model.resultPage(1))
        assertNull(model.resultPage(5))
    }
}
