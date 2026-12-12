package com.droid.snugfile.feature.compress.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.feature.compress.viewmodel.AppError
import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import com.droid.snugfile.feature.compress.viewmodel.Screen

@Composable
fun CompressRoute(viewModel: CompressViewModel, onAbout: () -> Unit, modifier: Modifier = Modifier) {
    val initial by viewModel.state.collectAsState()
    // shortcut: sample flow lives here and resets on rotation; moves into the view model with the real logic.
    var state by remember { mutableStateOf(initial) }

    BackHandler(enabled = state.screen != Screen.Home) { state = state.copy(screen = Screen.Home) }

    val file = state.file
    when {
        state.screen == Screen.Limit && file != null -> LimitScreen(
            file = file,
            form = state.form,
            onFormChange = { state = state.copy(form = it) },
            onCrop = {},
            onCompress = { if (state.form.max.isBlank()) state = state.copy(error = AppError.BadLimit) },
            onBack = { state = state.copy(screen = Screen.Home) },
            modifier = modifier,
        )
        else -> HomeScreen(
            onPickPhoto = { state = state.withFile(SampleData.photo) },
            onPickPdf = { state = state.withFile(SampleData.pdf) },
            onAbout = onAbout,
            modifier = modifier,
        )
    }

    state.error?.let { ErrorDialog(it, LimitParse.MissingMax) { state = state.copy(error = null) } }
}
