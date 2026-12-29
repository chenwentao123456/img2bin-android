package cc.eu.iamcwt.img2bin.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@Composable
fun CheckerboardBox(
    modifier: Modifier = Modifier,
    cellSizeDp: Float = 10f,
    content: @Composable () -> Unit,
) {
    val colorA = MaterialTheme.colorScheme.surfaceContainerLowest
    val colorB = MaterialTheme.colorScheme.surfaceContainerHigh
    val density = LocalDensity.current
    val cellPx = with(density) { cellSizeDp.dp.toPx() }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cols = (size.width / cellPx).toInt() + 1
            val rows = (size.height / cellPx).toInt() + 1
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val isEven = (r + c) % 2 == 0
                    drawRect(
                        color = if (isEven) colorA else colorB,
                        topLeft = Offset(c * cellPx, r * cellPx),
                        size = Size(cellPx, cellPx),
                    )
                }
            }
        }
        content()
    }
}

@Composable
fun CheckerboardPreview(
    bitmap: Bitmap,
    fitToView: Boolean,
    canDragCrop: Boolean,
    cropOffsetX: Float,
    cropOffsetY: Float,
    onDragCropOffset: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(20.dp)
    val borderColor = MaterialTheme.colorScheme.outlineVariant

    val dragModifier = if (canDragCrop) {
        Modifier.pointerInput(bitmap.width, bitmap.height, containerSize, cropOffsetX, cropOffsetY) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                val w = containerSize.width.coerceAtLeast(1).toFloat()
                val h = containerSize.height.coerceAtLeast(1).toFloat()
                val nextX = (cropOffsetX - (dragAmount.x / w) * 2.4f).coerceIn(-1f, 1f)
                val nextY = (cropOffsetY - (dragAmount.y / h) * 2.4f).coerceIn(-1f, 1f)
                onDragCropOffset(nextX, nextY)
            }
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, borderColor, shape)
            .heightIn(min = 220.dp, max = 340.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (fitToView) {
            CheckerboardBox(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { containerSize = it }
                    .then(dragModifier),
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "转换预览",
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.Medium,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            val density = LocalDensity.current
            val widthDp = with(density) { bitmap.width.toDp() }
            val heightDp = with(density) { bitmap.height.toDp() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(rememberScrollState())
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                CheckerboardBox(
                    modifier = Modifier
                        .size(width = widthDp, height = heightDp)
                        .onSizeChanged { containerSize = it }
                        .then(dragModifier),
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "1:1 像素预览",
                        contentScale = ContentScale.None,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Suppress("unused")
private val TransparentPlaceholder = Color.Transparent
