package com.example.colores.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Square HSV color picker canvas.
 * NeoPOP style: no rounded clip, sharp corners, geometric 3D thumb.
 */
@Composable
fun HsvCanvas(
    hue: Float,
    saturation: Float,
    value: Float,
    onSatValChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(Size.Zero) }

    fun posToSatVal(offset: Offset): Pair<Float, Float> {
        val s = (offset.x / canvasSize.width).coerceIn(0f, 1f)
        val v = (1f - offset.y / canvasSize.height).coerceIn(0f, 1f)
        return s to v
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val (s, v) = posToSatVal(offset)
                    onSatValChange(s, v)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val (s, v) = posToSatVal(change.position)
                    onSatValChange(s, v)
                }
            }
    ) {
        canvasSize = size

        // Base hue fill
        drawRect(color = hsvToColor(hue, 1f, 1f), size = size)

        // White → Transparent (saturation axis)
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.White, Color.Transparent)),
            size = size
        )

        // Transparent → Black (value axis)
        drawRect(
            brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)),
            size = size
        )

        // Hard edge border
        drawRect(
            color = Color(0xFF282828),
            size = size,
            style = Stroke(width = 2.dp.toPx())
        )

        // NeoPOP 3D thumb
        val thumbX = saturation * size.width
        val thumbY = (1f - value) * size.height
        val thumbW = 16.dp.toPx()

        val tLeft = (thumbX - thumbW / 2).coerceIn(0f, size.width - thumbW)
        val tTop = (thumbY - thumbW / 2).coerceIn(0f, size.height - thumbW)

        // Shadow (offset block)
        drawRect(
            color = Color(0xFF141414),
            topLeft = Offset(tLeft + 3.dp.toPx(), tTop + 3.dp.toPx()),
            size = Size(thumbW, thumbW)
        )
        // Fill with current color
        drawRect(
            color = hsvToColor(hue, saturation, value),
            topLeft = Offset(tLeft, tTop),
            size = Size(thumbW, thumbW)
        )
        // White border ring
        drawRect(
            color = Color.White,
            topLeft = Offset(tLeft, tTop),
            size = Size(thumbW, thumbW),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

// Shared internal HSV → Compose Color (reused by HueBar too via package)
internal fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val hh = (h % 360f + 360f) % 360f
    val i = (hh / 60f).toInt()
    val ff = hh / 60f - i
    val p = v * (1f - s)
    val q = v * (1f - s * ff)
    val t = v * (1f - s * (1f - ff))
    val (r, g, b) = when (i) {
        0 -> Triple(v, t, p); 1 -> Triple(q, v, p); 2 -> Triple(p, v, t)
        3 -> Triple(p, q, v); 4 -> Triple(t, p, v); else -> Triple(v, p, q)
    }
    return Color(r, g, b)
}
