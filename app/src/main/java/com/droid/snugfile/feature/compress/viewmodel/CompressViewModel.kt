package com.droid.snugfile.feature.compress.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.droid.snugfile.core.files.PickedFile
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CompressViewModel : ViewModel() {
    private val _state = MutableStateFlow(CompressUiState())
    val state: StateFlow<CompressUiState> = _state.asStateFlow()
    private var job: Job? = null

    fun open(file: PickedFile) {
        job?.cancel()
        _state.update { it.withFile(file) }
    }

    fun setForm(form: LimitForm) = _state.update { it.copy(form = form) }

    fun showCrop() = _state.update { it.copy(screen = Screen.Crop) }

    fun setCrop(crop: CropRect?) = _state.update { it.copy(crop = crop, screen = Screen.Limit) }

    fun compress() {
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
        _state.update {
            val screen = if (it.screen == Screen.Limit) Screen.Home else Screen.Limit
            it.copy(screen = screen, progress = null, result = null, savedSize = null)
        }
    }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun save() = _state.update { it.copy(savedSize = (it.result as? FitResult.Fits)?.bytes?.size?.toLong()) }
}
