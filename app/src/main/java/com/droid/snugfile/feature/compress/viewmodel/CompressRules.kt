package com.droid.snugfile.feature.compress.viewmodel

import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.ImportResult
import com.droid.snugfile.core.files.PickedFile
import com.droid.snugfile.core.files.SaveResult
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.image.parsePixelSize
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.core.limit.SizeRange
import com.droid.snugfile.core.limit.parseRange
import com.droid.snugfile.core.pdf.tooManyPages

/** What "Make it fit" asks for, or why it cannot start. */
sealed interface Request {
    data class Ok(val range: SizeRange, val pixels: PixelSize?) : Request
    data class Refused(val error: AppError, val limitError: LimitParse? = null) : Request
}

fun checkRequest(file: PickedFile, form: LimitForm): Request {
    val parsed = parseRange(form.min, form.max, form.unit)
    if (parsed !is LimitParse.Ok) return Request.Refused(AppError.BadLimit, parsed)
    if (file.kind == FileKind.Pdf) {
        val tooLong = tooManyPages(file.pages ?: 0, file.size, parsed.range)
        return if (tooLong) Request.Refused(AppError.TooManyPages) else Request.Ok(parsed.range, null)
    }
    val pixels = parsePixelSize(form.width, form.height)
    if (pixels.isFailure) return Request.Refused(AppError.BadPixels)
    return Request.Ok(parsed.range, pixels.getOrNull())
}

fun ImportResult.toError(): AppError? = when (this) {
    is ImportResult.Ok -> null
    ImportResult.Unreadable -> AppError.Unreadable
    ImportResult.Locked -> AppError.Locked
    ImportResult.NoSpace -> AppError.NoSpace
    ImportResult.TooLarge -> AppError.TooLarge
    ImportResult.FileLost -> AppError.FileLost
    ImportResult.Memory -> AppError.Memory
}

fun SaveResult.toError(): AppError? = when (this) {
    is SaveResult.Ok -> null
    SaveResult.NotEmpty -> AppError.NotEmpty
    SaveResult.NoSpace -> AppError.NoSpace
    SaveResult.Mismatch, SaveResult.Failed -> AppError.SaveFailed
}

fun CompressUiState.afterBack() = copy(
    screen = if (screen == Screen.Limit) Screen.Home else Screen.Limit,
    progress = null,
    result = null,
    savedSize = null,
)
