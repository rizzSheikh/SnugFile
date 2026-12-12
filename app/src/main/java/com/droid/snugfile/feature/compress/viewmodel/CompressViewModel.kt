package com.droid.snugfile.feature.compress.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Empty until the real logic arrives; CompressRoute fakes the flow with sample data. */
class CompressViewModel : ViewModel() {
    private val _state = MutableStateFlow(CompressUiState())
    val state: StateFlow<CompressUiState> = _state.asStateFlow()
}
