package com.droid.snugfile.core.files

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.IntentCompat
import com.droid.snugfile.core.limit.SizeRange
import org.junit.Assert.assertArrayEquals
import androidx.test.platform.app.InstrumentationRegistry
import com.droid.snugfile.assumeOnDevice
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

@RunWith(AndroidJUnit4::class)
class FileStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = FileStore(context)

    private fun uri(name: String, bytes: ByteArray) = Uri.fromFile(File(context.cacheDir, name).apply { writeBytes(bytes) }).toString()

    private fun import(name: String, bytes: ByteArray) = runBlocking { store.import(uri(name, bytes)) }

    @Test
    fun randomBytesAreUnreadable() {
        assertEquals(ImportResult.Unreadable, import("junk.jpg", ByteArray(1000) { (it * 31).toByte() }))
        assumeOnDevice()
        assertEquals(ImportResult.Unreadable, import("bad.pdf", "%PDF-1.4 nonsense".toByteArray()))
    }

    @Test
    fun encryptedPdfIsLocked() {
        assumeOnDevice()
        val hash = "0".repeat(64)
        val pdf = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n" +
            "2 0 obj\n<< /Type /Pages /Kids [] /Count 0 >>\nendobj\n" +
            "3 0 obj\n<< /Filter /Standard /V 1 /R 2 /O <$hash> /U <$hash> /P -4 >>\nendobj\n" +
            "trailer\n<< /Size 4 /Root 1 0 R /Encrypt 3 0 R /ID [<00> <00>] >>\n%%EOF\n"
        assertEquals(ImportResult.Locked, import("locked.pdf", pdf.toByteArray()))
    }

    @Test
    fun photoKeepsItsNameAndSize() {
        val source = File(context.cacheDir, "pic.png")
        source.outputStream().use { Bitmap.createBitmap(30, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val picked = (runBlocking { store.import(Uri.fromFile(source).toString()) } as ImportResult.Ok).picked
        assertEquals(listOf("pic.png", source.length(), FileKind.Photo, 30, 20),
            listOf(picked.name, picked.size, picked.kind, picked.widthPx, picked.heightPx))
    }

    @Test
    fun saveNeverWritesOverAFile() {
        val target = uri("taken.jpg", byteArrayOf(9, 9))
        assertEquals(SaveResult.NotEmpty, runBlocking { store.save(byteArrayOf(1), target, SizeRange(0, 10)) })
        assertArrayEquals(byteArrayOf(9, 9), File(Uri.parse(target).path!!).readBytes())
    }

    @Test
    fun saveReportsTheSizeItReadBack() {
        val source = uri("original.jpg", byteArrayOf(5, 5, 5))
        val target = uri("new.jpg", ByteArray(0))
        assertEquals(SaveResult.Ok(2), runBlocking { store.save(byteArrayOf(1, 2), target, SizeRange(0, 10)) })
        assertArrayEquals(byteArrayOf(5, 5, 5), File(Uri.parse(source).path!!).readBytes())
    }

    @Test
    fun shareSendsAReadableContentUri() {
        val intent = runBlocking { store.shareIntent(byteArrayOf(1, 2), "a_1KB.jpg", FileKind.Photo) }
        val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)!!
        assertEquals("content", uri.scheme)
        assertArrayEquals(byteArrayOf(1, 2), context.contentResolver.openInputStream(uri)!!.use { it.readBytes() })
    }

    @Test
    fun aGoneProviderIsLost() {
        assumeOnDevice()
        assertEquals(ImportResult.FileLost, runBlocking { store.import("content://nothing.here/1") })
    }

    @Test
    fun aMissingFileIsLost() {
        assertEquals(ImportResult.FileLost, runBlocking { store.import(Uri.fromFile(File(context.cacheDir, "gone")).toString()) })
    }
}
