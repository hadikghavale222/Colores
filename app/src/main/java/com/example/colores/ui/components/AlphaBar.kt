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
fun AlphaBar(
    alpha: Float,
    currentColor: Color,
    onAlphaChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var barWidth by remember { mutableStateOf(0f) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onAlphaChange((offset.x / barWidth).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    onAlphaChange((change.position.x / barWidth).coerceIn(0f, 1f))
                }
            }
    ) {
        barWidth = size.width

        // Checkerboard
        val squareSize = size.height / 2f
        val cols = (size.width / squareSize).toInt() + 1
        for (col in 0..cols) {
            for (row in 0 until 2) {
                val isLight = (col + row) % 2 == 0
                drawRect(
                    color = if (isLight) Color(0xFF404040) else Color(0xFF282828),
                    topLeft = Offset(col * squareSize, row * squareSize),
                    size = Size(squareSize, squareSize)
                )
            }
        }

        // Alpha gradient
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, currentColor.copy(alpha = 1f))
            ),
            size = size
        )

        // Hard outline
        drawRect(
            color = Color(0xFF282828),
            size = size,
            style = Stroke(width = 2.dp.toPx())
        )

        // Strict geometric thumb
        val thumbX = alpha * size.width
        val thumbW = 12.dp.toPx()
        val thumbLeft = (thumbX - thumbW/2f).coerceIn(0f, size.width - thumbW)

        // Thumb Extrusion
        drawRect(
            color = Color.White,
            topLeft = Offset(thumbLeft, -4.dp.toPx()),
            size = Size(thumbW, size.height + 8.dp.toPx())
        )
        drawRect(
            color = Color.Black,
            topLeft = Offset(thumbLeft, -4.dp.toPx()),
            size = Size(thumbW, size.height + 8.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        // Inner indicator
        drawRect(
            color = currentColor.copy(alpha = alpha),
            topLeft = Offset(thumbLeft + 2.dp.toPx(), -2.dp.toPx()),
            size = Size(thumbW - 4.dp.toPx(), size.height + 4.dp.toPx())
        )
    }
}
