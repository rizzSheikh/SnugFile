package com.droid.snugfile.core.files

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class SniffTest {
    private fun bytes(vararg parts: Any) = parts.fold(ByteArray(0)) { all, part ->
        all + if (part is String) part.toByteArray(Charsets.ISO_8859_1) else byteArrayOf((part as Int).toByte())
    }

    @Test
    fun kindComesFromTheFirstBytes() {
        assertEquals(FileKind.Pdf, fileKind(bytes("%PDF-1.7")))
        assertEquals(FileKind.Photo, fileKind(bytes(0xFF, 0xD8, 0xFF, 0xE0)))
        assertEquals(FileKind.Photo, fileKind(bytes(0x89, "PNG\r\n")))
        assertEquals(FileKind.Photo, fileKind(bytes("RIFF1234WEBP")))
        assertEquals(FileKind.Photo, fileKind(bytes(0, 0, 0, 24, "ftypheic")))
        assertEquals(null, fileKind(bytes(0, 0, 0, 24, "ftypisom")))
        assertEquals(null, fileKind(bytes("RIFF1234WAVE")))
        assertEquals(null, fileKind(bytes("hello")))
        assertEquals(null, fileKind(ByteArray(0)))
    }

    @Test
    fun copyStopsAtTheLimit() {
        val input = ByteArray(200_000) { it.toByte() }
        val out = ByteArrayOutputStream()
        assertTrue(copyLimited(input.inputStream(), out, 200_000))
        assertArrayEquals(input, out.toByteArray())
        assertFalse(copyLimited(input.inputStream(), ByteArrayOutputStream(), 199_999))
    }
}
