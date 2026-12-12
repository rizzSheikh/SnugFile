package com.droid.snugfile.core.files

import android.graphics.Bitmap
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class FileStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store = FileStore(context)

    private fun uri(name: String, bytes: ByteArray) = Uri.fromFile(File(context.cacheDir, name).apply { writeBytes(bytes) })

    private fun import(name: String, bytes: ByteArray) = runBlocking { store.import(uri(name, bytes)) }

    @Test
    fun randomBytesAreUnreadable() {
        assertEquals(ImportResult.Unreadable, import("junk.jpg", ByteArray(1000) { (it * 31).toByte() }))
        assertEquals(ImportResult.Unreadable, import("bad.pdf", "%PDF-1.4 nonsense".toByteArray()))
    }

    @Test
    fun encryptedPdfIsLocked() {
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
        val picked = (runBlocking { store.import(Uri.fromFile(source)) } as ImportResult.Ok).picked
        assertEquals(listOf("pic.png", source.length(), FileKind.Photo, 30, 20),
            listOf(picked.name, picked.size, picked.kind, picked.widthPx, picked.heightPx))
    }

    @Test
    fun aMissingFileIsLost() {
        assertEquals(ImportResult.FileLost, runBlocking { store.import(Uri.parse("content://nothing.here/1")) })
    }
}
