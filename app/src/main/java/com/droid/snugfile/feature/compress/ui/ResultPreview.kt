package com.droid.snugfile.feature.compress.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.droid.snugfile.R
import com.droid.snugfile.ui.theme.SnugFileTheme

/** Pinch to zoom; swipe between pages. Only the visible page is composed. [smallest] marks a file that does not fit. */
@Composable
fun ResultPreview(pageCount: Int, page: suspend (Int) -> ImageBitmap?, modifier: Modifier = Modifier, smallest: Boolean = false) {
    val pager = rememberPagerState { pageCount }
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Pages(pager, pageCount, page, Modifier.weight(1f).fillMaxWidth())
            val position = if (pageCount > 1) stringResource(R.string.page_of, pager.currentPage + 1, pageCount) else null
            val caption = when {
                smallest -> listOfNotNull(stringResource(R.string.smallest_result), position).joinToString(" · ")
                else -> position ?: stringResource(R.string.pinch_to_zoom)
            }
            Text(caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Pages(pager: PagerState, pageCount: Int, page: suspend (Int) -> ImageBitmap?, modifier: Modifier) {
    HorizontalPager(pager, modifier.clipToBounds()) { index ->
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
