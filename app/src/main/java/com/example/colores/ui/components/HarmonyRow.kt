package com.example.colores.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.colores.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun HarmonyRow(
    title: String,
    colors: List<Color>,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            colors.forEach { color ->
                AnimatedColorSwatch(
                    color = color,
                    onTap = { onColorSelected(color) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Reusable animated swatch:
 * - Scales up on press (spring)
 * - Draws an expanding ring on tap (200ms)
 */
@Composable
fun AnimatedColorSwatch(
    color: Color,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pressed by remember { mutableStateOf(false) }

    // spring scale — feels physical
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swatchScale"
    )

    // Ring ripple: 0→1 on tap then reset
    val ringRadius = remember { Animatable(0f) }
    val ringAlpha = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun triggerRipple() {
        scope.launch {
            ringRadius.snapTo(0f)
            ringAlpha.snapTo(0.9f)
            ringRadius.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
            ringAlpha.animateTo(0f, tween(150))
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .scale(scale)
                .drawWithContent {
                    drawContent()
                    // Expanding ring on selection
                    if (ringAlpha.value > 0.01f) {
                        val maxR = size.minDimension / 2f
                        drawCircle(
                            color = color.copy(alpha = ringAlpha.value * 0.6f),
                            radius = ringRadius.value * maxR * 1.4f,
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = ringAlpha.value * 0.3f),
                            radius = ringRadius.value * maxR * 1.7f,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                    }
                }
                .border(1.dp, BorderEdgeLight)
                .background(color)
                .pointerInput(Unit) {
                    while (true) {
                        awaitPointerEventScope {
                            awaitFirstDown(requireUnconsumed = false)
                            pressed = true
                            val up = waitForUpOrCancellation()
                            pressed = false
                            if (up != null) {
                                triggerRipple()
                                onTap()
                            }
                        }
                    }
                }
        )
        Spacer(modifier = Modifier.height(8.dp))
        val r = (color.red * 255).toInt()
        val g = (color.green * 255).toInt()
        val b = (color.blue * 255).toInt()
        Text(
            text = "#%02X%02X%02X".format(r, g, b),
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
    }
}
