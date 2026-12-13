package com.droid.snugfile.feature.compress.viewmodel

import android.content.Intent
import androidx.lifecycle.SavedStateHandle
import com.droid.snugfile.core.files.FileAccess
import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.ImportResult
import com.droid.snugfile.core.files.IncomingFiles
import com.droid.snugfile.core.files.PickedFile
import com.droid.snugfile.core.files.SaveResult
import com.droid.snugfile.core.image.CropRect
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.SizeRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class CompressViewModelTest {
    private val photo = PickedFile(File("a.jpg"), "a.jpg", 5_000_000, FileKind.Photo)
    private val pdf = PickedFile(File("a.pdf"), "a.pdf", 5_000_000, FileKind.Pdf, pages = 3)
    private val fits = FitResult.Fits(ByteArray(1_500), padded = false)

    private class FakeFiles(var imported: ImportResult) : FileAccess {
        var saveResult: SaveResult = SaveResult.Ok(1_500)
        var shareFails: String? = null
        var sharedName: String? = null
        var cachedName: String? = null
        var savedTo: String? = null
        override suspend fun import(uri: String) = imported
        override suspend fun save(bytes: ByteArray, target: String, range: SizeRange) = saveResult.also { savedTo = target }
        override suspend fun cache(bytes: ByteArray, name: String) = File(name).also { cachedName = name }
        override suspend fun shareIntent(bytes: ByteArray, name: String, kind: FileKind): Intent? {
            shareFails?.let { throw IOException(it) }
            sharedName = name
            return null
        }
    }

    private class FakeCompressor(var work: (checkCancelled: () -> Unit) -> FitResult) : Compressor {
        override fun photo(source: File, range: SizeRange, crop: CropRect?, pixels: PixelSize?, checkCancelled: () -> Unit) =
            work(checkCancelled)

        override fun pdf(source: File, range: SizeRange, onPage: (page: Int, count: Int) -> Unit) =
            work { onPage(2, 3) }
    }

    private val files = FakeFiles(ImportResult.Ok(photo))
    private val compressor = FakeCompressor { fits }
    private val incoming = IncomingFiles()
    private val saved = SavedStateHandle()

    private fun model() = CompressViewModel(files, incoming, saved, compressor, CoroutineScope(Dispatchers.Unconfined))

    private fun CompressViewModel.await(condition: (CompressUiState) -> Boolean) =
        runBlocking { withTimeout(5_000) { state.first(condition) } }

    private fun compressed(): CompressViewModel = model().apply {
        open("uri")
        compress()
        await { it.screen == Screen.Result }
    }

    @Test
    fun openingShowsTheLimitScreenOrTheError() {
        val model = model()
        model.open("uri")
        assertEquals(photo, model.state.value.file)
        assertEquals(Screen.Limit, model.state.value.screen)
        files.imported = ImportResult.Locked
        model.open("uri")
        assertEquals(CompressUiState(error = AppError.Locked), model.state.value)
    }

    @Test
    fun aSharedFileIsOpenedOnce() {
        incoming.offer("content://x/1")
        val model = model()
        assertEquals(photo, model.state.value.file)
        assertNull(incoming.pending.value)
    }

    @Test
    fun aFileOpenWhenTheProcessDiedIsReportedLost() {
        model().open("uri")
        assertEquals(AppError.FileLost, model().state.value.error)
    }

    @Test
    fun goingHomeForgetsTheFile() {
        model().apply { open("uri"); back() }
        assertNull(model().state.value.error)
    }

    @Test
    fun compressingShowsTheResult() {
        assertEquals(fits, compressed().state.value.result)
        assertNull(files.cachedName)
    }

    @Test
    fun aPdfResultIsCachedForItsPreview() {
        files.imported = ImportResult.Ok(pdf)
        compressed()
        assertEquals("preview.pdf", files.cachedName)
    }

    @Test
    fun aPdfThatDoesNotFitIsStillPreviewedButNotSaved() {
        files.imported = ImportResult.Ok(pdf)
        compressor.work = { FitResult.TooBig(1_500, ByteArray(1_500)) }
        compressed().save("target")
        assertEquals("preview.pdf", files.cachedName)
        assertNull(files.savedTo)
    }

    @Test
    fun aBadLimitStaysOnTheLimitScreen() {
        val model = model().apply { open("uri"); setForm(LimitForm(max = "")); compress() }
        assertEquals(Screen.Limit, model.state.value.screen)
        assertEquals(AppError.BadLimit, model.state.value.error)
        model.dismissError()
        assertNull(model.state.value.error)
    }

    @Test
    fun cancelStopsTheWorkAndReportsProgress() {
        files.imported = ImportResult.Ok(pdf)
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val finished = CountDownLatch(1)
        compressor.work = { onPage ->
            onPage()
            started.countDown()
            release.await(5, TimeUnit.SECONDS)
            try {
                onPage() // throws once cancelled
                fits
            } finally {
                finished.countDown()
            }
        }
        val model = model().apply { open("uri"); compress() }
        assertTrue(started.await(5, TimeUnit.SECONDS))
        assertEquals(2 to 3, model.state.value.progress)
        model.back()
        release.countDown()
        assertTrue(finished.await(5, TimeUnit.SECONDS))
        assertEquals(Screen.Limit, model.state.value.screen)
        assertNull(model.state.value.result)
        assertNull(model.state.value.progress)
    }

    @Test
    fun failuresReturnToTheLimitScreenWithAMessage() {
        val failures = listOf(
            IOException("write failed: ENOSPC") to AppError.NoSpace,
            IOException("bad") to AppError.Unreadable,
            OutOfMemoryError() to AppError.Memory,
            IllegalStateException() to AppError.Unreadable,
        )
        for ((thrown, expected) in failures) {
            compressor.work = { throw thrown }
            val model = model().apply { open("uri"); compress() }
            assertEquals(expected, model.await { it.error != null }.error)
            assertEquals(Screen.Limit, model.state.value.screen)
        }
    }

    @Test
    fun savingShowsTheSizeReadBackOrTheError() {
        val model = compressed()
        model.save("content://new")
        assertEquals("content://new", files.savedTo)
        assertEquals(1_500L, model.state.value.savedSize)
        files.saveResult = SaveResult.NotEmpty
        model.save("content://old")
        assertEquals(AppError.NotEmpty, model.state.value.error)
    }

    @Test
    fun nothingIsSavedWithoutAResult() {
        model().apply { open("uri"); save("content://new") }
        assertNull(files.savedTo)
    }

    @Test
    fun sharingUsesTheSuggestedNameAndReportsFailure() = runBlocking {
        val model = compressed()
        model.shareIntent()
        assertEquals("a_2KB.jpg", files.sharedName)
        files.shareFails = "ENOSPC"
        model.shareIntent()
        assertEquals(AppError.NoSpace, model.state.value.error)
        files.shareFails = "other"
        model.shareIntent()
        assertEquals(AppError.SaveFailed, model.state.value.error)
    }
}
