package com.droid.snugfile.core.files

import java.io.InputStream
import java.io.OutputStream

private val HEIF_BRANDS = setOf("heic", "heix", "heim", "heis", "hevc", "mif1", "msf1", "avif")

/** The kind by content, never by name or MIME type. Null when unsupported. */
fun fileKind(header: ByteArray): FileKind? {
    val text = String(header, 0, minOf(header.size, 12), Charsets.ISO_8859_1)
    fun at(from: Int, to: Int) = if (text.length >= to) text.substring(from, to) else ""
    return when {
        text.startsWith("%PDF") -> FileKind.Pdf
        text.startsWith("ÿØÿ") || text.startsWith("\u0089PNG") -> FileKind.Photo
        at(0, 4) == "RIFF" && at(8, 12) == "WEBP" -> FileKind.Photo
        at(4, 8) == "ftyp" && at(8, 12) in HEIF_BRANDS -> FileKind.Photo
        else -> null
    }
}

/** False, with the copy incomplete, when [input] holds more than [limit] bytes. */
fun copyLimited(input: InputStream, output: OutputStream, limit: Long, onChunk: () -> Unit = {}): Boolean {
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        onChunk()
        val read = input.read(buffer)
        if (read < 0) return true
        total += read
        if (total > limit) return false
        output.write(buffer, 0, read)
    }
}
