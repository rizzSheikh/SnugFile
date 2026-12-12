package com.droid.snugfile.feature.compress.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.droid.snugfile.R
import com.droid.snugfile.ui.theme.SnugFileTheme

/** Pinch to zoom; swipe between pages. Only the visible page is composed. */
@Composable
fun ResultPreview(pageCount: Int, page: suspend (Int) -> ImageBitmap?, modifier: Modifier = Modifier) {
    HorizontalPager(rememberPagerState { pageCount }, modifier.fillMaxSize().clipToBounds()) { index ->
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        var size by remember { mutableStateOf(Offset.Zero) }
        val transform = rememberTransformableState { zoom, pan, _ ->
            scale = (scale * zoom).coerceIn(1f, 5f)
            val x = size.x * (scale - 1) / 2
            val y = size.y * (scale - 1) / 2
            offset = Offset((offset.x + pan.x).coerceIn(-x, x), (offset.y + pan.y).coerceIn(-y, y))
        }
        val bitmap by produceState<ImageBitmap?>(null, index) { value = page(index) }
        Image(
            bitmap ?: return@HorizontalPager,
            stringResource(R.string.page_preview, index + 1, pageCount),
            Modifier.fillMaxSize()
                .onSizeChanged { size = Offset(it.width.toFloat(), it.height.toFloat()) }
                // Panning only when zoomed, so an unzoomed swipe still turns the page.
                .transformable(transform, canPan = { scale > 1f })
                .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
        )
    }
}

@Preview(widthDp = 360, heightDp = 360)
@Composable
private fun ResultPreviewPreview() {
    SnugFileTheme { Surface { ResultPreview(5, { SampleData.page(it) }) } }
}
