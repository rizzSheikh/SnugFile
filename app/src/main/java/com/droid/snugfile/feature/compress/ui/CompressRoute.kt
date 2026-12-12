package com.droid.snugfile.feature.compress.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import com.droid.snugfile.feature.compress.viewmodel.Screen

@Composable
fun CompressRoute(viewModel: CompressViewModel, onAbout: () -> Unit, modifier: Modifier = Modifier) {
    val initial by viewModel.state.collectAsState()
    // shortcut: sample flow lives here and resets on rotation; moves into the view model with the real logic.
    var state by remember { mutableStateOf(initial) }

    when (state.screen) {
        else -> HomeScreen(
            onPickPhoto = { state = state.withFile(SampleData.photo) },
            onPickPdf = { state = state.withFile(SampleData.pdf) },
            onAbout = onAbout,
            modifier = modifier,
        )
    }
}
