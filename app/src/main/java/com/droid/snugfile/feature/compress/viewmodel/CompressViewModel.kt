package com.droid.snugfile.feature.compress.viewmodel

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droid.snugfile.core.files.FileStore
import com.droid.snugfile.core.files.ImportResult
import com.droid.snugfile.core.files.IncomingFiles
import com.droid.snugfile.core.image.CropRect
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.core.limit.parseRange
import com.droid.snugfile.feature.compress.ui.SampleData
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
        job = viewModelScope.launch {
            delay(2000)
            _state.update { it.copy(screen = Screen.Result, progress = null, result = SampleData.result(it)) }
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

    fun save() = _state.update { it.copy(savedSize = (it.result as? FitResult.Fits)?.bytes?.size?.toLong()) }
}
