package com.droid.snugfile.feature.compress.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.droid.snugfile.R
import com.droid.snugfile.core.designsystem.components.CheckChip
import com.droid.snugfile.core.designsystem.components.Note
import com.droid.snugfile.core.designsystem.components.TopBar
import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.PickedFile
import com.droid.snugfile.core.limit.SizeUnit
import com.droid.snugfile.core.limit.formatSize
import com.droid.snugfile.feature.compress.viewmodel.LimitForm
import com.droid.snugfile.ui.theme.SnugFileTheme

private val PRESETS = listOf("50" to SizeUnit.KB, "100" to SizeUnit.KB, "200" to SizeUnit.KB, "300" to SizeUnit.KB, "1" to SizeUnit.MB)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LimitScreen(
    file: PickedFile,
    form: LimitForm,
    onFormChange: (LimitForm) -> Unit,
    onCrop: () -> Unit,
    onCompress: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    val number = KeyboardOptions(keyboardType = KeyboardType.Number)
    Column(modifier.fillMaxSize().imePadding()) {
        TopBar(stringResource(R.string.set_limit), onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    val icon = if (file.kind == FileKind.Pdf) R.drawable.ic_document else R.drawable.ic_image
                    Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(file.name, style = MaterialTheme.typography.titleMedium)
                        val detail = when {
                            file.pages != null -> pluralStringResource(R.plurals.page_count, file.pages, file.pages)
                            file.widthPx != null && file.heightPx != null ->
                                stringResource(R.string.pixel_dimensions, file.widthPx, file.heightPx)
                            else -> null
                        }
                        val size = formatSize(file.size)
                        Text(if (detail == null) size else stringResource(R.string.file_details, size, detail), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (file.kind == FileKind.Pdf) {
                Note(R.drawable.ic_warning, stringResource(R.string.pdf_warning))
            }
            Text(stringResource(R.string.maximum_size), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PRESETS.forEach { (value, unit) ->
                    CheckChip(form.max == value && form.unit == unit, stringResource(R.string.size_with_unit, value, unitLabel(unit))) {
                        onFormChange(form.copy(max = value, unit = unit))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SizeUnit.entries.forEach { unit ->
                    CheckChip(form.unit == unit, unitLabel(unit)) { onFormChange(form.copy(unit = unit)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    form.min, { onFormChange(form.copy(min = it)) }, Modifier.weight(1f),
                    label = { Text(stringResource(R.string.min_size, unitLabel(form.unit))) }, keyboardOptions = decimal, singleLine = true,
                )
                OutlinedTextField(
                    form.max, { onFormChange(form.copy(max = it)) }, Modifier.weight(1f),
                    label = { Text(stringResource(R.string.max_size, unitLabel(form.unit))) }, keyboardOptions = decimal, singleLine = true,
                )
            }
            if (file.kind == FileKind.Photo) {
                OutlinedButton(onCrop, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.crop)) }
                Text(stringResource(R.string.pixel_size), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        form.width, { onFormChange(form.copy(width = it)) }, Modifier.weight(1f),
                        label = { Text(stringResource(R.string.width_px)) }, keyboardOptions = number, singleLine = true,
                    )
                    OutlinedTextField(
                        form.height, { onFormChange(form.copy(height = it)) }, Modifier.weight(1f),
                        label = { Text(stringResource(R.string.height_px)) }, keyboardOptions = number, singleLine = true,
                    )
                }
            }
        }
        Button(onCompress, Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 56.dp)) { Text(stringResource(R.string.make_it_fit)) }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun LimitScreenPhotoPreview() {
    SnugFileTheme { Surface { LimitScreen(SampleData.photo, LimitForm(), {}, {}, {}, {}) } }
}

@Preview(widthDp = 360, heightDp = 800)
@Composable
private fun LimitScreenPdfPreview() {
    SnugFileTheme { Surface { LimitScreen(SampleData.pdf, LimitForm(), {}, {}, {}, {}) } }
}
