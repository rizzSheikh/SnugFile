package com.droid.snugfile

import android.app.Activity
import android.app.Instrumentation
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.OutputStream
import kotlin.random.Random

/** Drives the real app; only the system's pickers, save dialog and share sheet are answered by the test. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class EndToEndTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext
    private val made = mutableListOf<Uri>()

    private var toPick: Uri? = null
    private var savedTo: Uri? = null
    private var shared: Uri? = null
    private var monitor: Instrumentation.ActivityMonitor? = null
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun answerSystemScreens() {
        assumeOnDevice()
        assumeTrue(Build.VERSION.SDK_INT >= 29) // MediaStore.Downloads
        monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? = when (intent.action) {
                Intent.ACTION_CREATE_DOCUMENT -> {
                    val target = newDownload("saved", intent.type!!) {}
                    savedTo = target
                    ok(Intent().setData(target))
                }
                Intent.ACTION_CHOOSER -> {
                    @Suppress("DEPRECATION")
                    shared = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)?.getParcelableExtra(Intent.EXTRA_STREAM)
                    ok(Intent())
                }
                Intent.ACTION_MAIN, Intent.ACTION_SEND -> null // the app itself
                else -> toPick?.let { ok(Intent().setData(it)) }
            }
        }.also(instrumentation::addMonitor)
    }

    @After
    fun close() {
        scenario?.close()
        monitor?.let(instrumentation::removeMonitor)
        made.forEach { context.contentResolver.delete(it, null, null) }
    }

    @Test
    fun pickCropCompressSaveAndShareAPhoto() {
        val photo = noisyJpeg(1200, 1600)
        val original = read(photo)
        toPick = photo
        launch()

        click(R.string.pick_photo)
        waitFor(string(R.string.set_limit))
        compose.onNodeWithText(string(R.string.crop)).performScrollTo().performClick()
        waitFor(string(R.string.use_crop))
        compose.onNodeWithText(string(R.string.crop_square)).performClick()
        click(R.string.use_crop)
        chooseKb("100")
        click(R.string.make_it_fit)
        waitFor(string(R.string.fits_max, "100", string(R.string.unit_kb)))

        click(R.string.save)
        val saved = awaitSaved()
        assertTrue("saved ${saved.size} bytes", saved.size <= 100_000)
        val bitmap = BitmapFactory.decodeByteArray(saved, 0, saved.size)
        assertEquals("cropped square", bitmap.width, bitmap.height)
        assertArrayEquals("the original is untouched", original, read(photo))

        click(R.string.share)
        compose.waitUntil(TIMEOUT) { shared != null }
        assertArrayEquals(saved, read(shared!!))
    }

    @Test
    fun pickCompressAndSaveAPdf() {
        toPick = pdf(pages = 2)
        val original = read(toPick!!)
        assertTrue("starts over the limit: ${original.size}", original.size > 300_000)
        launch()

        click(R.string.pick_pdf)
        waitFor(string(R.string.pdf_warning))
        chooseKb("300")
        click(R.string.make_it_fit)
        waitFor(string(R.string.fits_max, "300", string(R.string.unit_kb)))

        click(R.string.save)
        val saved = awaitSaved()
        assertTrue("saved ${saved.size} bytes", saved.size <= 300_000)
        assertArrayEquals("the original is untouched", original, read(toPick!!))
        context.contentResolver.openFileDescriptor(savedTo!!, "r")!!.use { file ->
            PdfRenderer(file).use { assertEquals(2, it.pageCount) }
        }
    }

    @Test
    fun aFileThatDoesNotFitCannotBeSaved() {
        toPick = noisyJpeg(2000, 2000)
        launch()

        click(R.string.pick_photo)
        waitFor(string(R.string.set_limit))
        chooseKb("50")
        type(R.string.width_px, "2000")
        type(R.string.height_px, "2000")
        click(R.string.make_it_fit)

        waitFor(string(R.string.does_not_fit))
        compose.onNodeWithText(string(R.string.save)).assertDoesNotExist()
        compose.onNodeWithText(string(R.string.share)).assertDoesNotExist()
        click(R.string.change_limit)
        waitFor(string(R.string.set_limit))
    }

    @Test
    fun aShareThatStartsTheAppOpensOnTheLimitScreen() {
        val photo = noisyJpeg(400, 300)
        launch(
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_SEND).setType("image/jpeg")
                .putExtra(Intent.EXTRA_STREAM, photo),
        )

        waitFor(string(R.string.set_limit))
        compose.onNodeWithText("400 × 300 px", substring = true).assertIsDisplayed()

        // A recreated screen must not treat the old share as new and close About.
        compose.onNodeWithContentDescription(string(R.string.back)).performClick()
        click(R.string.about)
        waitFor(string(R.string.about_privacy))
        scenario!!.recreate()
        waitFor(string(R.string.about_privacy))
    }

    @Test
    fun aboutOpensAndGoesBack() {
        launch()

        click(R.string.about)
        waitFor(string(R.string.about_privacy))
        compose.onNodeWithContentDescription(string(R.string.back)).performClick()
        waitFor(string(R.string.pick_photo))
    }

    private fun launch(intent: Intent? = null) {
        scenario = if (intent == null) ActivityScenario.launch(MainActivity::class.java) else ActivityScenario.launch(intent)
    }

    private fun string(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun click(id: Int) = compose.onNodeWithText(string(id)).performClick()

    private fun chooseKb(value: String) =
        compose.onNodeWithText(string(R.string.size_with_unit, value, string(R.string.unit_kb))).performScrollTo().performClick()

    private fun type(label: Int, value: String) =
        compose.onNode(hasSetTextAction() and hasText(string(label))).performScrollTo().performTextInput(value)

    private fun waitFor(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), TIMEOUT)

    private fun ok(data: Intent) = Instrumentation.ActivityResult(Activity.RESULT_OK, data)

    /** A new file in Downloads; this app may read and delete what it made there, with no permission. */
    private fun newDownload(name: String, type: String, write: (OutputStream) -> Unit): Uri {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "snugfile-test-$name-${System.nanoTime()}")
            put(MediaStore.MediaColumns.MIME_TYPE, type)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
        made += uri
        context.contentResolver.openOutputStream(uri)!!.use(write)
        return uri
    }

    private fun read(uri: Uri) = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }

    private fun awaitSaved(): ByteArray {
        compose.waitUntil(TIMEOUT) { savedTo != null }
        // The app's own check of the saved file has finished when it says so.
        compose.waitUntilAtLeastOneExists(hasText(string(R.string.saved_checked, "").substringBefore(":"), substring = true), TIMEOUT)
        return read(savedTo!!)
    }

    /** Noise barely compresses, so the file starts well over every limit used here. */
    private fun noise(width: Int, height: Int): Bitmap {
        val random = Random(1)
        val pixels = IntArray(width * height) { random.nextInt() or (0xFF shl 24) }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun noisyJpeg(width: Int, height: Int): Uri {
        val bitmap = noise(width, height)
        return newDownload("photo", "image/jpeg") { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    }

    private fun pdf(pages: Int): Uri {
        val document = PdfDocument()
        repeat(pages) {
            val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, it + 1).create())
            page.canvas.drawBitmap(noise(595, 842), 0f, 0f, null)
            document.finishPage(page)
        }
        return newDownload("form", "application/pdf", document::writeTo).also { document.close() }
    }

    private companion object {
        const val TIMEOUT = 30_000L
    }
}
