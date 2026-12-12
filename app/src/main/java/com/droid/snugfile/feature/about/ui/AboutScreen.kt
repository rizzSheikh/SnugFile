package com.droid.snugfile.feature.about.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.droid.snugfile.R
import com.droid.snugfile.core.designsystem.components.TopBar
import com.droid.snugfile.feature.about.viewmodel.AboutUiState
import com.droid.snugfile.ui.theme.SnugFileTheme

@Composable
fun AboutScreen(state: AboutUiState, onSource: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.about), onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.version, state.version), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.about_privacy))
            Text(stringResource(R.string.licences), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.app_licence))
            Text(stringResource(R.string.licences_list))
            TextButton(onSource, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.source_link)) }
        }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun AboutScreenPreview() {
    SnugFileTheme { Surface { AboutScreen(AboutUiState("1.0"), {}, {}) } }
}
