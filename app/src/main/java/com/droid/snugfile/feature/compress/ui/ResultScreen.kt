package com.droid.snugfile.feature.compress.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.droid.snugfile.R
import com.droid.snugfile.core.designsystem.components.Note
import com.droid.snugfile.core.designsystem.components.TopBar
import com.droid.snugfile.core.files.suggestedName
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.core.limit.formatSize
import com.droid.snugfile.feature.compress.viewmodel.CompressUiState
import com.droid.snugfile.feature.compress.viewmodel.Screen
import com.droid.snugfile.ui.theme.SnugFileTheme

@Composable
fun ResultScreen(
    state: CompressUiState,
    preview: @Composable () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onChangeLimit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val file = state.file ?: return
    val form = state.form
    Column(modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.result), onChangeLimit)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(280.dp)) { preview() }
            when (val result = state.result) {
                is FitResult.Fits -> {
                    val size = result.bytes.size.toLong()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_check), null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (form.min.isBlank()) stringResource(R.string.fits_max, form.max.trim(), unitLabel(form.unit))
                            else stringResource(R.string.fits_range, form.min.trim(), form.max.trim(), unitLabel(form.unit)),
                            Modifier.semantics {
                                heading()
                                liveRegion = LiveRegionMode.Polite
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    Text(stringResource(R.string.size_change, formatSize(file.size), formatSize(size)))
                    result.pages?.let { Text(pluralStringResource(R.plurals.page_count, it, it)) }
                    if (result.widthPx != null && result.heightPx != null) {
                        Text(stringResource(R.string.pixel_dimensions, result.widthPx, result.heightPx))
                    }
                    Text(suggestedName(file.name, size, file.kind), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (result.padded) {
                        Note(R.drawable.ic_info, stringResource(R.string.padded_note))
                    }
                    state.savedSize?.let { Text(stringResource(R.string.saved_checked, formatSize(it)), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                }
                is FitResult.TooBig -> {
                    Text(stringResource(R.string.smallest_result), Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_warning), null)
                                Text(
                                    stringResource(R.string.does_not_fit),
                                    Modifier.semantics {
                                        heading()
                                        liveRegion = LiveRegionMode.Polite
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                )
                            }
                            Text(stringResource(R.string.smallest_reached, formatSize(result.smallestBytes)))
                            Text(stringResource(R.string.your_maximum, stringResource(R.string.size_with_unit, form.max.trim(), unitLabel(form.unit))))
                            val width = form.width.toIntOrNull()
                            val height = form.height.toIntOrNull()
                            if (width != null && height != null) Text(stringResource(R.string.pixels_kept, width, height))
                        }
                    }
                }
                null -> Unit
            }
        }
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            // Only a file that fits may be saved or shared.
            if (state.result is FitResult.Fits) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onSave, Modifier.weight(1f).heightIn(min = 56.dp)) { Text(stringResource(R.string.save)) }
                    OutlinedButton(onShare, Modifier.weight(1f).heightIn(min = 56.dp)) { Text(stringResource(R.string.share)) }
                }
            }
            TextButton(onChangeLimit, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.change_limit)) }
        }
    }
}

private fun previewState(max: String) = CompressUiState(screen = Screen.Result, file = SampleData.photo)
    .let { it.copy(form = it.form.copy(max = max)) }
    .let {
        val result = if (max == "50") FitResult.TooBig(62_000) else {
            FitResult.Fits(ByteArray(187_000), padded = false, widthPx = 1200, heightPx = 1600)
        }
        it.copy(result = result)
    }

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ResultScreenFitsPreview() {
    SnugFileTheme { Surface { ResultScreen(previewState("200"), { ResultPreview(1, { SampleData.page(it) }) }, {}, {}, {}) } }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun ResultScreenTooBigPreview() {
    SnugFileTheme { Surface { ResultScreen(previewState("50"), { ResultPreview(1, { SampleData.page(it) }) }, {}, {}, {}) } }
}
