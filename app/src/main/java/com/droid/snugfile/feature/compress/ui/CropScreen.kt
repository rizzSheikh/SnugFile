package com.droid.snugfile.feature.compress.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.droid.snugfile.R
import com.droid.snugfile.core.designsystem.components.TopBar
import com.droid.snugfile.core.image.CropRect
import com.droid.snugfile.core.image.PixelSize
import com.droid.snugfile.ui.theme.SnugFileTheme

private const val FREE = 0
private const val SQUARE = 1
private const val TARGET = 2
private const val STEP = 0.02f

/** [source] is the pixel size of the original photo; [image] may be a smaller preview of it. */
@Composable
fun CropScreen(
    image: ImageBitmap,
    source: PixelSize,
    initial: CropRect?,
    target: PixelSize?,
    onUse: (CropRect?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var crop by remember { mutableStateOf(initial ?: CropRect.Full) }
    var shape by remember { mutableIntStateOf(FREE) }
    fun choose(newShape: Int) {
        shape = newShape
        val aspect = when {
            newShape == SQUARE -> 1f
            newShape == TARGET && target != null -> target.width.toFloat() / target.height
            else -> return
        }
        crop = CropRect.centered(aspect, image.width, image.height)
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        // Large fonts and landscape: the controls scroll instead of squeezing the photo away.
        val controlsMax = maxHeight * 0.4f
        Column(Modifier.fillMaxSize()) {
            TopBar(stringResource(R.string.crop), onBack)
            Box(Modifier.weight(1f).fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.aspectRatio(image.width.toFloat() / image.height)) {
                    Image(image, stringResource(R.string.photo_to_crop), Modifier.fillMaxSize())
                    val frame = MaterialTheme.colorScheme.primary
                    val shade = MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)
                    Canvas(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            var corner: Pair<Boolean, Boolean>? = null
                            detectDragGestures(onDragStart = { start ->
                                val x = start.x / size.width
                                val y = start.y / size.height
                                val grab = 32.dp.toPx()
                                val right = x > (crop.left + crop.right) / 2
                                val bottom = y > (crop.top + crop.bottom) / 2
                                val cornerX = (if (right) crop.right else crop.left) * size.width
                                val cornerY = (if (bottom) crop.bottom else crop.top) * size.height
                                corner = if ((start - Offset(cornerX, cornerY)).getDistance() < grab) right to bottom else null
                            }) { change, drag ->
                                change.consume()
                                val dx = drag.x / size.width
                                val dy = drag.y / size.height
                                val held = corner
                                crop = if (held == null) crop.moved(dx, dy)
                                else crop.draggedCorner(held.first, held.second, dx, dy, keepShape = shape != FREE)
                            }
                        },
                    ) {
                        val l = crop.left * size.width
                        val t = crop.top * size.height
                        val r = crop.right * size.width
                        val b = crop.bottom * size.height
                        drawRect(shade, Offset.Zero, Size(size.width, t))
                        drawRect(shade, Offset(0f, b), Size(size.width, size.height - b))
                        drawRect(shade, Offset(0f, t), Size(l, b - t))
                        drawRect(shade, Offset(r, t), Size(size.width - r, b - t))
                        drawRect(frame, Offset(l, t), Size(r - l, b - t), style = Stroke(3.dp.toPx()))
                        listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b)).forEach { drawCircle(frame, 10.dp.toPx(), it) }
                    }
                }
            }
            Column(
                Modifier.heightIn(max = controlsMax).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (target != null && (crop.width * source.width < target.width - 0.5f || crop.height * source.height < target.height - 0.5f)) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.medium) {
                        Text(stringResource(R.string.crop_small, target.width, target.height), Modifier.fillMaxWidth().padding(12.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(shape == FREE, { choose(FREE) }, { Text(stringResource(R.string.crop_free)) })
                    FilterChip(shape == SQUARE, { choose(SQUARE) }, { Text(stringResource(R.string.crop_square)) })
                    if (target != null) {
                        FilterChip(shape == TARGET, { choose(TARGET) }, { Text(stringResource(R.string.pixel_dimensions, target.width, target.height)) })
                    }
                }
                val buttons = listOf<Triple<String, Int, () -> Unit>>(
                    Triple("←", R.string.move_crop_left) { crop = crop.moved(-STEP, 0f) },
                    Triple("↑", R.string.move_crop_up) { crop = crop.moved(0f, -STEP) },
                    Triple("↓", R.string.move_crop_down) { crop = crop.moved(0f, STEP) },
                    Triple("→", R.string.move_crop_right) { crop = crop.moved(STEP, 0f) },
                    Triple("−", R.string.crop_smaller) { crop = crop.resized(0.95f) },
                    Triple("+", R.string.crop_larger) { crop = crop.resized(1.05f) },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    buttons.forEach { (symbol, label, action) ->
                        val spoken = stringResource(label)
                        OutlinedButton(
                            action,
                            Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = spoken },
                            contentPadding = PaddingValues(0.dp),
                        ) { Text(symbol, style = MaterialTheme.typography.titleLarge) }
                    }
                }
                Button({ onUse(crop) }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(stringResource(R.string.use_crop)) }
                TextButton({ onUse(null) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.keep_whole)) }
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 800)
@Preview(widthDp = 360, heightDp = 800, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun CropScreenPreview() {
    SnugFileTheme {
        Surface {
            CropScreen(SampleData.page(0), PixelSize(3000, 4000), CropRect(0.1f, 0.1f, 0.9f, 0.7f), null, {}, {})
        }
    }
}
