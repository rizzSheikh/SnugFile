package com.droid.snugfile.core.files

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

private const val MAX_INPUT_BYTES = 100_000_000L

sealed interface ImportResult {
    data class Ok(val picked: PickedFile) : ImportResult
    data object Unreadable : ImportResult
    data object Locked : ImportResult
    data object NoSpace : ImportResult
    data object TooLarge : ImportResult
    data object FileLost : ImportResult
    data object Memory : ImportResult
}

class FileStore(private val context: Context) {
    private val inDir get() = File(context.cacheDir, "in").apply { mkdirs() }

    /** Copies the picked file into the cache; the original is only ever read. */
    suspend fun import(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        var copy: File? = null
        var kept = false
        try {
            // A new name each time, so a file shared back from our own cache is read before it is cleared.
            val target = File.createTempFile("source", null, inDir).also { copy = it }
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext ImportResult.FileLost
            val complete = input.use { source ->
                target.outputStream().use { copyLimited(source, it, MAX_INPUT_BYTES) { ensureActive() } }
            }
            if (!complete) return@withContext ImportResult.TooLarge
            val result = inspect(target, displayName(uri))
            if (result is ImportResult.Ok) {
                kept = true
                inDir.listFiles()?.filter { it != target }?.forEach { it.delete() }
                File(context.cacheDir, "out").deleteRecursively()
            }
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: FileNotFoundException) {
            if (e.message.orEmpty().contains("ENOSPC")) ImportResult.NoSpace else ImportResult.FileLost
        } catch (e: SecurityException) {
            ImportResult.FileLost
        } catch (e: IOException) {
            if (e.message.orEmpty().contains("ENOSPC")) ImportResult.NoSpace else ImportResult.Unreadable
        } catch (e: OutOfMemoryError) {
            ImportResult.Memory
        } catch (e: RuntimeException) {
            ImportResult.Unreadable // other apps' providers can throw anything
        } finally {
            if (!kept) copy?.delete()
        }
    }

    private fun inspect(file: File, name: String): ImportResult {
        val header = ByteArray(12)
        val read = file.inputStream().use { it.read(header) }
        val kind = fileKind(header.copyOf(maxOf(read, 0))) ?: return ImportResult.Unreadable
        val picked = PickedFile(file, name, file.length(), kind)
        return if (kind == FileKind.Pdf) inspectPdf(picked) else inspectPhoto(picked)
    }

    private fun inspectPdf(picked: PickedFile): ImportResult {
        val descriptor = ParcelFileDescriptor.open(picked.file, ParcelFileDescriptor.MODE_READ_ONLY)
        return try {
            PdfRenderer(descriptor).use {
                if (it.pageCount > 0) ImportResult.Ok(picked.copy(pages = it.pageCount)) else ImportResult.Unreadable
            }
        } catch (e: SecurityException) {
            ImportResult.Locked
        } finally {
            runCatching { descriptor.close() } // PdfRenderer may have closed it already
        }
    }

    private fun inspectPhoto(picked: PickedFile): ImportResult {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(picked.file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return ImportResult.Unreadable
        val orientation = runCatching {
            ExifInterface(picked.file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
        }.getOrDefault(1)
        val sideways = orientation in ExifInterface.ORIENTATION_TRANSPOSE..ExifInterface.ORIENTATION_ROTATE_270
        return ImportResult.Ok(
            picked.copy(
                widthPx = if (sideways) bounds.outHeight else bounds.outWidth,
                heightPx = if (sideways) bounds.outWidth else bounds.outHeight,
            ),
        )
    }

    private fun displayName(uri: Uri): String {
        val fromProvider = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull()
        return fromProvider ?: uri.lastPathSegment ?: "file"
    }
}
