package com.droid.snugfile.core.files

private const val MAX_STEM = 80

fun suggestedName(original: String, size: Long, kind: FileKind): String {
    val stem = original.substringBeforeLast('.').replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), "_")
        .take(MAX_STEM).ifBlank { "file" }
    val extension = if (kind == FileKind.Pdf) "pdf" else "jpg"
    return "${stem}_${(size + 999) / 1000}KB.$extension"
}
