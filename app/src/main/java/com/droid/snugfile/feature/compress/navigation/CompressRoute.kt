package com.droid.snugfile.feature.compress.navigation

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.droid.snugfile.core.files.FileKind
import com.droid.snugfile.core.files.suggestedName
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.core.image.parsePixelSize
import com.droid.snugfile.core.limit.FitResult
import com.droid.snugfile.feature.compress.ui.CropScreen
import com.droid.snugfile.feature.compress.ui.ErrorDialog
import com.droid.snugfile.feature.compress.ui.HomeScreen
import com.droid.snugfile.feature.compress.ui.LimitScreen
import com.droid.snugfile.feature.compress.ui.ResultPreview
import com.droid.snugfile.feature.compress.ui.ResultScreen
import com.droid.snugfile.feature.compress.ui.WorkingScreen
import com.droid.snugfile.feature.compress.viewmodel.CompressViewModel
import com.droid.snugfile.feature.compress.viewmodel.Screen
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CompressRoute(onAbout: () -> Unit, modifier: Modifier = Modifier, viewModel: CompressViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    BackHandler(enabled = state.screen != Screen.Home, onBack = viewModel::back)

    val pickPhoto = rememberLauncherForActivityResult(PickVisualMedia()) { it?.let { uri -> viewModel.open(uri.toString()) } }
    val pickPdf = rememberLauncherForActivityResult(OpenDocument()) { it?.let { uri -> viewModel.open(uri.toString()) } }

    val savePhoto = rememberLauncherForActivityResult(CreateDocument("image/jpeg")) { it?.let { uri -> viewModel.save(uri.toString()) } }
    val savePdf = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { it?.let { uri -> viewModel.save(uri.toString()) } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val file = state.file
    when {
        state.screen == Screen.Limit && file != null -> LimitScreen(
            file = file,
            form = state.form,
            onFormChange = viewModel::setForm,
            onCrop = viewModel::showCrop,
            onCompress = viewModel::compress,
            onBack = viewModel::back,
            modifier = modifier,
        )
        state.screen == Screen.Working -> WorkingScreen(state.progress, onCancel = viewModel::back, modifier = modifier)
        state.screen == Screen.Result && file != null -> ResultScreen(
            state = state,
            preview = {
                ResultPreview(file.pages ?: 1, viewModel::resultPage, smallest = state.result is FitResult.TooBig)
            },
            onSave = {
                (state.result as? FitResult.Fits)?.let {
                    val name = suggestedName(file.name, it.bytes.size.toLong(), file.kind)
                    if (file.kind == FileKind.Pdf) savePdf.launch(name) else savePhoto.launch(name)
                }
            },
            onShare = {
                scope.launch { viewModel.shareIntent()?.let { context.startActivity(Intent.createChooser(it, null)) } }
            },
            onChangeLimit = viewModel::back,
            modifier = modifier,
        )
        state.screen == Screen.Crop && file?.widthPx != null && file.heightPx != null -> {
            val image by produceState<ImageBitmap?>(null, file) { value = viewModel.cropImage() }
            image?.let {
                CropScreen(
                    image = it,
                    source = PixelSize(file.widthPx, file.heightPx),
                    initial = state.crop,
                    target = parsePixelSize(state.form.width, state.form.height).getOrNull(),
                    onUse = viewModel::setCrop,
                    onBack = viewModel::back,
                    modifier = modifier,
                )
            }
        }
        else -> HomeScreen(
            onPickPhoto = { pickPhoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            onPickPdf = { pickPdf.launch(arrayOf("application/pdf")) },
            onAbout = onAbout,
            modifier = modifier,
        )
    }

    state.error?.let { ErrorDialog(it, state.limitError, viewModel::dismissError) }
}
