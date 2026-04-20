package com.example.colores.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

@Composable
fun HueBar(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var barWidth by remember { mutableStateOf(0f) }
    val hueColors = remember {
        listOf(
            Color(0xFFFF0000), Color(0xFFFFFF00), Color(0xFF00FF00),
            Color(0xFF00FFFF), Color(0xFF0000FF), Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp) // Thicker for bold touch impact
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onHueChange((offset.x / barWidth * 360f).coerceIn(0f, 360f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onHueChange((change.position.x / barWidth * 360f).coerceIn(0f, 360f))
                }
            }
    ) {
        barWidth = size.width

        // Geometric bar bounds
        drawRect(
            brush = Brush.horizontalGradient(colors = hueColors),
            size = size
        )
        // Hard outline
        drawRect(
            color = Color(0xFF282828),
            size = size,
            style = Stroke(width = 2.dp.toPx())
        )

        // Strict geometric thumb
        val thumbX = (hue / 360f) * size.width
        val thumbW = 12.dp.toPx()
        val thumbLeft = (thumbX - thumbW/2f).coerceIn(0f, size.width - thumbW)
        
        // Thumb Extrusion (3D effect inside the thumb)
        drawRect(
            color = Color.White,
            topLeft = Offset(thumbLeft, -4.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(thumbW, size.height + 8.dp.toPx())
        )
        drawRect(
            color = Color.Black,
            topLeft = Offset(thumbLeft, -4.dp.toPx()),
            size = Size(thumbW, size.height + 8.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        // Inner indicator
        drawRect(
            color = hsvToColor(hue, 1f, 1f),
            topLeft = Offset(thumbLeft + 2.dp.toPx(), -2.dp.toPx()),
            size = Size(thumbW - 4.dp.toPx(), size.height + 4.dp.toPx())
        )
    }
}

// Uses shared hsvToColor from HsvCanvas.kt (same package)
