package com.droid.snugfile.feature.compress.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.droid.snugfile.R
import com.droid.snugfile.core.limit.LimitParse
import com.droid.snugfile.feature.compress.viewmodel.AppError
import com.droid.snugfile.ui.theme.SnugFileTheme

@Composable
fun ErrorDialog(error: AppError, limitError: LimitParse?, onDismiss: () -> Unit) {
    val (title, message) = when (error) {
        AppError.Locked -> R.string.error_locked_title to R.string.error_locked
        AppError.Unreadable -> R.string.error_unreadable_title to R.string.error_unreadable
        AppError.TooLarge -> R.string.error_too_large_title to R.string.error_too_large
        AppError.TooManyPages -> R.string.error_too_many_pages_title to R.string.error_too_many_pages
        AppError.NotEmpty -> R.string.error_not_empty_title to R.string.error_not_empty
        AppError.NoSpace -> R.string.error_no_space_title to R.string.error_no_space
        AppError.Memory -> R.string.error_memory_title to R.string.error_memory
        AppError.FileLost -> R.string.error_file_lost_title to R.string.error_file_lost
        AppError.BadPixels -> R.string.error_bad_pixels_title to R.string.error_bad_pixels
        AppError.SaveFailed -> R.string.error_save_title to R.string.error_save
        AppError.BadLimit -> R.string.error_bad_limit_title to when (limitError) {
            LimitParse.NotPositive -> R.string.error_limit_not_positive
            LimitParse.MinAboveMax -> R.string.error_limit_min_above_max
            else -> R.string.error_limit_missing_max
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.ok)) } },
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(message)) },
    )
}

private class Errors : PreviewParameterProvider<AppError> {
    override val values = AppError.entries.asSequence()
}

@Preview
@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ErrorDialogPreview(@PreviewParameter(Errors::class) error: AppError) {
    SnugFileTheme { ErrorDialog(error, LimitParse.MissingMax) {} }
}
