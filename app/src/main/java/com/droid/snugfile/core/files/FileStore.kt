package com.droid.snugfile.core.files

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.droid.snugfile.core.limit.SizeRange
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

sealed interface SaveResult {
    data class Ok(val size: Long) : SaveResult
    data object NotEmpty : SaveResult
    data object Mismatch : SaveResult
    data object NoSpace : SaveResult
    data object Failed : SaveResult
}

fun isSavedCorrectly(written: ByteArray, readBack: ByteArray, range: SizeRange): Boolean =
    readBack.size.toLong() in range && readBack.contentEquals(written)

class FileStore(private val context: Context) : FileAccess {
    private val inDir get() = File(context.cacheDir, "in").apply { mkdirs() }

    /** Copies the picked file into the cache; the original is only ever read. */
    override suspend fun import(uri: String): ImportResult = import(Uri.parse(uri))

    private suspend fun import(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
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

    /** Writes to a new, empty document and reads it back. A file with content is never touched. */
    override suspend fun save(bytes: ByteArray, target: String, range: SizeRange): SaveResult =
        save(bytes, Uri.parse(target), range)

    private suspend fun save(bytes: ByteArray, target: Uri, range: SizeRange): SaveResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var ours = false
        try {
            val first = resolver.openInputStream(target)?.use { it.read() } ?: return@withContext SaveResult.Failed
            if (first != -1) return@withContext SaveResult.NotEmpty
            ours = true
            (resolver.openOutputStream(target, "w") ?: throw IOException("No stream")).use { it.write(bytes) }
            val readBack = resolver.openInputStream(target)?.use { it.readBytes() } ?: ByteArray(0)
            if (isSavedCorrectly(bytes, readBack, range)) {
                SaveResult.Ok(readBack.size.toLong())
            } else {
                discard(target)
                SaveResult.Mismatch
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) { // other apps' providers can throw anything
            if (ours) discard(target)
            if (e.message.orEmpty().contains("ENOSPC")) SaveResult.NoSpace else SaveResult.Failed
        }
    }

    private fun discard(target: Uri) {
        runCatching { DocumentsContract.deleteDocument(context.contentResolver, target) }
    }

    /** Writes a finished file to the cache, for previews and sharing. */
    override suspend fun cache(bytes: ByteArray, name: String): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "out").apply { mkdirs() }
        File(dir, name).apply { writeBytes(bytes) }
    }

    /** A copy in the cache that the receiving app may read. */
    override suspend fun shareIntent(bytes: ByteArray, name: String, kind: FileKind): Intent = withContext(Dispatchers.IO) {
        val file = cache(bytes, name)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        Intent(Intent.ACTION_SEND)
            .setType(if (kind == FileKind.Pdf) "application/pdf" else "image/jpeg")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = ClipData.newRawUri(name, uri) }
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
