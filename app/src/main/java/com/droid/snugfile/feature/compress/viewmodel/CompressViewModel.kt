package com.droid.snugfile.feature.compress.viewmodel

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.FileStore
import com.droid.snugfile.core.files.ImportResult
import com.droid.snugfile.core.files.IncomingFiles
import com.droid.snugfile.core.files.SaveResult
import com.droid.snugfile.core.files.suggestedName
import com.droid.snugfile.core.image.CropRect
import com.droid.snugfile.core.image.compressPhoto
import com.droid.snugfile.core.image.decodePreview
import com.droid.snugfile.core.image.parsePixelSize
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.core.limit.parseRange
import com.droid.snugfile.core.pdf.compressPdf
import com.droid.snugfile.core.pdf.renderPdfPage
import com.droid.snugfile.core.pdf.tooManyPages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

private const val FILE_OPEN = "file_open"

class CompressViewModel(
    private val files: FileStore,
    incoming: IncomingFiles,
    private val saved: SavedStateHandle,
) : ViewModel() {
    // The process died with a file open: the new one can no longer reach it.
    private val _state = MutableStateFlow(
        CompressUiState(error = if (saved.get<Boolean>(FILE_OPEN) == true) AppError.FileLost else null),
    )
    val state: StateFlow<CompressUiState> = _state.asStateFlow()
    private var job: Job? = null
    private var preview: File? = null // the finished PDF, to render its pages from
    private val rendering = Mutex() // PdfRenderer is not thread-safe

    init {
        saved[FILE_OPEN] = false
        viewModelScope.launch {
            incoming.pending.filterNotNull().collect {
                incoming.pending.value = null
                open(it)
            }
        }
    }

    fun open(uri: Uri) {
        val previous = job
        previous?.cancel()
        // Leaves a running compression or a result of the old file.
        _state.update { if (it.screen == Screen.Home) it else it.copy(screen = Screen.Limit, progress = null, result = null) }
        job = viewModelScope.launch {
            previous?.join()
            val result = files.import(uri)
            saved[FILE_OPEN] = result is ImportResult.Ok
            _state.update {
                when (result) {
                    is ImportResult.Ok -> it.withFile(result.picked)
                    else -> CompressUiState(form = it.form, error = result.toError())
                }
            }
        }
    }

    private fun ImportResult.toError() = when (this) {
        is ImportResult.Ok -> null
        ImportResult.Unreadable -> AppError.Unreadable
        ImportResult.Locked -> AppError.Locked
        ImportResult.NoSpace -> AppError.NoSpace
        ImportResult.TooLarge -> AppError.TooLarge
        ImportResult.FileLost -> AppError.FileLost
        ImportResult.Memory -> AppError.Memory
    }

    fun setForm(form: LimitForm) = _state.update { it.copy(form = form) }

    fun showCrop() = _state.update { it.copy(screen = Screen.Crop) }

    fun setCrop(crop: CropRect?) = _state.update { it.copy(crop = crop, screen = Screen.Limit) }

    fun compress() {
        if (job?.isActive == true) return // still opening a file
        val form = _state.value.form
        val parsed = parseRange(form.min, form.max, form.unit)
        if (parsed !is LimitParse.Ok) {
            _state.update { it.copy(error = AppError.BadLimit, limitError = parsed) }
            return
        }
        _state.update { it.copy(screen = Screen.Working, range = parsed.range) }
        val pixels = parsePixelSize(form.width, form.height)
        val file = _state.value.file ?: return
        val crop = _state.value.crop
        val photo = file.kind == FileKind.Photo
        if (photo && pixels.isFailure) {
            _state.update { it.copy(screen = Screen.Limit, error = AppError.BadPixels) }
            return
        }
        if (!photo && tooManyPages(file.pages ?: 0, file.size, parsed.range)) {
            _state.update { it.copy(screen = Screen.Limit, error = AppError.TooManyPages) }
            return
        }
        val previous = job // a cancelled run may still be using the file
        job = viewModelScope.launch {
            previous?.join()
            try {
                val result = withContext(Dispatchers.Default) {
                    if (photo) {
                        compressPhoto(file.file, parsed.range, crop, pixels.getOrNull()) { ensureActive() }
                    } else {
                        compressPdf(file.file, parsed.range) { page, count ->
                            ensureActive()
                            if (count > 1) _state.update { it.copy(progress = page to count) }
                        }
                    }
                }
                preview = if (!photo && result is FitResult.Fits) files.cache(result.bytes, "preview.pdf") else null
                _state.update { it.copy(screen = Screen.Result, progress = null, result = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                fail(if (e.message.orEmpty().contains("ENOSPC")) AppError.NoSpace else AppError.Unreadable)
            } catch (e: OutOfMemoryError) {
                fail(AppError.Memory)
            } catch (e: RuntimeException) {
                fail(AppError.Unreadable) // damaged pages fail only when rendered
            }
        }
    }

    private fun fail(error: AppError) = _state.update { it.copy(screen = Screen.Limit, progress = null, error = error) }

    /** The photo to crop, or null when it cannot be decoded. */
    suspend fun cropImage(): ImageBitmap? = decoding { state.value.file?.let { decodePreview(it.file, 1600) } }

    /** A page of the finished file. */
    suspend fun resultPage(index: Int): ImageBitmap? = decoding {
        preview?.let { return@decoding rendering.withLock { renderPdfPage(it, index, 2000) } }
        val bytes = (state.value.result as? FitResult.Fits)?.bytes ?: return@decoding null
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private suspend fun decoding(decode: suspend () -> Bitmap?): ImageBitmap? = withContext(Dispatchers.Default) {
        try {
            decode()?.asImageBitmap()
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    fun back() {
        job?.cancel()
        if (_state.value.screen == Screen.Limit) saved[FILE_OPEN] = false
        _state.update {
            val screen = if (it.screen == Screen.Limit) Screen.Home else Screen.Limit
            it.copy(screen = screen, progress = null, result = null, savedSize = null)
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun save(target: Uri) {
        val fits = _state.value.result as? FitResult.Fits ?: return
        val range = _state.value.range ?: return
        viewModelScope.launch {
            val saved = files.save(fits.bytes, target, range)
            _state.update {
                when (saved) {
                    is SaveResult.Ok -> it.copy(savedSize = saved.size)
                    SaveResult.NotEmpty -> it.copy(error = AppError.NotEmpty)
                    SaveResult.NoSpace -> it.copy(error = AppError.NoSpace)
                    SaveResult.Mismatch, SaveResult.Failed -> it.copy(error = AppError.SaveFailed)
                }
            }
        }
    }

    /** Null when there is nothing to share or the copy cannot be written. */
    suspend fun shareIntent(): Intent? {
        val fits = _state.value.result as? FitResult.Fits ?: return null
        val file = _state.value.file ?: return null
        return try {
            files.shareIntent(fits.bytes, suggestedName(file.name, fits.bytes.size.toLong(), file.kind), file.kind)
        } catch (e: IOException) {
            _state.update { it.copy(error = if (e.message.orEmpty().contains("ENOSPC")) AppError.NoSpace else AppError.SaveFailed) }
            null
        }
    }
}
