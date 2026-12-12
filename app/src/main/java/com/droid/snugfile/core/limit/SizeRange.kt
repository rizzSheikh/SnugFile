package com.droid.snugfile.core.limit

import java.util.Locale

data class SizeRange(val minBytes: Long, val maxBytes: Long) {
    operator fun contains(size: Long): Boolean = size in minBytes..maxBytes
}

enum class SizeUnit { KB, MB }

sealed interface LimitParse {
    data class Ok(val range: SizeRange) : LimitParse
    data object MissingMax : LimitParse
    data object NotPositive : LimitParse
    data object MinAboveMax : LimitParse
}

/** 1000-based, as upload forms count. Rounds up so a shown size is never below the real one. */
fun formatSize(bytes: Long): String {
    val mb = bytes >= 999_500
    val value = bytes / if (mb) 1_000_000.0 else 1_000.0
    val decimals = if (mb || value < 100) 10 else 1
    val rounded = kotlin.math.ceil(value * decimals) / decimals
    val text = String.format(Locale.ROOT, "%.1f", rounded).removeSuffix(".0")
    return "$text ${if (mb) "MB" else "KB"}"
}

private const val MAX_LIMIT_BYTES = 1_000_000_000L
private val NUMBER = Regex("""\d+([.,]\d*)?|[.,]\d+""")
private val THOUSANDS = Regex(""",\d{3}$""") // "1,000" means one thousand in India

/** Max counts 1 KB as 1000 and min as 1024, so both readings of a form pass. */
fun parseRange(min: String, max: String, unit: SizeUnit): LimitParse {
    if (max.isBlank()) return LimitParse.MissingMax
    fun number(text: String): Double? {
        val trimmed = text.trim()
        if (!NUMBER.matches(trimmed) || THOUSANDS.containsMatchIn(trimmed)) return null
        return trimmed.replace(',', '.').toDouble()
    }
    val maxValue = number(max) ?: return LimitParse.NotPositive
    val minValue = (if (min.isBlank()) 0.0 else number(min)) ?: return LimitParse.NotPositive
    val low = if (unit == SizeUnit.MB) 1_000_000 else 1_000
    val high = if (unit == SizeUnit.MB) 1_048_576 else 1_024
    if (maxValue <= 0 || maxValue * low > MAX_LIMIT_BYTES) return LimitParse.NotPositive
    if (minValue > maxValue) return LimitParse.MinAboveMax
    val minBytes = (minValue * high).toLong()
    var maxBytes = (maxValue * low).toLong()
    if (minBytes > maxBytes) maxBytes = (maxValue * high).toLong()
    return LimitParse.Ok(SizeRange(minBytes, maxBytes))
}
