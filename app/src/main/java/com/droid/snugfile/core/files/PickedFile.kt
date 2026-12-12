package com.droid.snugfile.core.files

import java.io.File

enum class FileKind { Photo, Pdf }

data class PickedFile(
    val file: File,
    val name: String,
    val size: Long,
    val kind: FileKind,
    val pages: Int? = null,
    val widthPx: Int? = null,
    val heightPx: Int? = null,
)
