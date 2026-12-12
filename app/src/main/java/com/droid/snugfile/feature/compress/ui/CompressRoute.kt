package com.droid.snugfile.feature.compress.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.feature.compress.viewmodel.AppError
import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import com.droid.snugfile.feature.compress.viewmodel.Screen
import kotlinx.coroutines.delay

@Composable
fun CompressRoute(viewModel: CompressViewModel, onAbout: () -> Unit, modifier: Modifier = Modifier) {
    val initial by viewModel.state.collectAsState()
    // shortcut: sample flow lives here and resets on rotation; moves into the view model with the real logic.
    var state by remember { mutableStateOf(initial) }

    fun backToLimit() { state = state.copy(screen = Screen.Limit, progress = null, result = null, savedSize = null) }
    BackHandler(enabled = state.screen != Screen.Home) {
        if (state.screen == Screen.Limit) state = state.copy(screen = Screen.Home) else backToLimit()
    }
    LaunchedEffect(state.screen) {
        if (state.screen != Screen.Working) return@LaunchedEffect
        val pages = state.file?.pages ?: 1
        for (page in 1..pages) {
            if (pages > 1) state = state.copy(progress = page to pages)
            delay(2000L / pages)
        }
        state = state.copy(screen = Screen.Result, progress = null, result = SampleData.result(state))
    }

    val file = state.file
    when {
        state.screen == Screen.Limit && file != null -> LimitScreen(
            file = file,
            form = state.form,
            onFormChange = { state = state.copy(form = it) },
            onCrop = { state = state.copy(screen = Screen.Crop) },
            onCompress = {
                state = if (state.form.max.isBlank()) state.copy(error = AppError.BadLimit) else state.copy(screen = Screen.Working)
            },
            onBack = { state = state.copy(screen = Screen.Home) },
            modifier = modifier,
        )
        state.screen == Screen.Working -> WorkingScreen(state.progress, onCancel = ::backToLimit, modifier = modifier)
        state.screen == Screen.Result && file != null -> ResultScreen(
            state = state,
            preview = { ResultPreview(file.pages ?: 1, SampleData::page) },
            onSave = { (state.result as? FitResult.Fits)?.let { state = state.copy(savedSize = it.bytes.size.toLong()) } },
            onShare = {},
            onChangeLimit = ::backToLimit,
            modifier = modifier,
        )
        state.screen == Screen.Crop && file?.widthPx != null && file.heightPx != null -> {
            val width = state.form.width.toIntOrNull()?.takeIf { it in 1..10_000 }
            val height = state.form.height.toIntOrNull()?.takeIf { it in 1..10_000 }
            CropScreen(
                image = remember { SampleData.page(0) },
                source = PixelSize(file.widthPx, file.heightPx),
                initial = state.crop,
                target = if (width != null && height != null) PixelSize(width, height) else null,
                onUse = { state = state.copy(crop = it, screen = Screen.Limit) },
                onBack = ::backToLimit,
                modifier = modifier,
            )
        }
        else -> HomeScreen(
            onPickPhoto = { state = state.withFile(SampleData.photo) },
            onPickPdf = { state = state.withFile(SampleData.pdf) },
            onAbout = onAbout,
            modifier = modifier,
        )
    }

    state.error?.let { ErrorDialog(it, LimitParse.MissingMax) { state = state.copy(error = null) } }
}
