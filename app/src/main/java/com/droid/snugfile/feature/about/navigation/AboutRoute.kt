package com.droid.snugfile.feature.about.navigation

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.droid.snugfile.feature.about.ui.AboutScreen
import com.droid.snugfile.feature.about.viewmodel.AboutViewModel

private const val SOURCE_URL = "https://github.com/rizzSheikh/SnugFile"

@Composable
fun AboutRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: AboutViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    AboutScreen(
        state = state.copy(version = version),
        onSource = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, SOURCE_URL.toUri()))
            } catch (_: ActivityNotFoundException) {
                // No browser: the address is printed on the screen.
            }
        },
        onBack = onBack,
        modifier = modifier,
    )
}
