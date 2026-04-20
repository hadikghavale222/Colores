package com.example.colores.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Edge Lighting Overlay.
 *
 * Three layers (per OLED dark + neon skill guidelines):
 *  1. Ambient glow — thin, always-on border in the current color at low alpha
 *  2. Traveling beam — sweeps clockwise around the 4 edges, triggered on color pick
 *  3. Flash burst — instant full-border flash then fade, on each color selection
 *
 * @param color          current chosen color (drives all lighting)
 * @param triggered      increments every time a color is selected (triggers beam + flash)
 * @param modifier
 */
@Composable
fun EdgeLighting(
    color: Color,
    triggered: Int,
    modifier: Modifier = Modifier
) {
    // ── 1. Smooth color transition (600ms ease-out — premium per skill) ────────
    val glowColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "edgeColor"
    )

    // ── 2. Ambient glow alpha — pulses gently between two values ─────────────
    val ambientAlpha by rememberInfiniteTransition(label = "ambient").animateFloat(
        initialValue = 0.30f,
        targetValue  = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientAlpha"
    )

    // ── 3. Beam position: 0f → 1f = full lap clockwise around the 4 edges ────
    val beamProgress  = remember { Animatable(0f) }
    val beamAlpha     = remember { Animatable(0f) }
    val beam2Progress = remember { Animatable(0f) }  // trailing second beam
    val beam2Alpha    = remember { Animatable(0f) }

    // ── 4. Flash: instant bright pulse on color pick ──────────────────────────
    val flashAlpha  = remember { Animatable(0f) }
    val neonAlpha   = remember { Animatable(0f) }   // neon line over-bright
    val cornerBurst = remember { Animatable(0f) }   // corner accent burst

    // Retrigger beam + flash whenever `triggered` changes
    LaunchedEffect(triggered) {
        if (triggered == 0) return@LaunchedEffect

        // Flash: snap to bright, fade fast (per skill micro spec)
        flashAlpha.snapTo(0.90f)
        flashAlpha.animateTo(0f, tween(380, easing = FastOutLinearInEasing))
    }

    LaunchedEffect(triggered) {
        if (triggered == 0) return@LaunchedEffect

        // Neon line over-bright: makes the ambient line surge briefly
        neonAlpha.snapTo(1.0f)
        neonAlpha.animateTo(0f, tween(500, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(triggered) {
        if (triggered == 0) return@LaunchedEffect

        // Corner burst: corners flash bright then settle to ambient
        cornerBurst.snapTo(1.0f)
        cornerBurst.animateTo(0f, tween(600, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(triggered) {
        if (triggered == 0) return@LaunchedEffect

        // Primary beam: sweeps the full perimeter (540ms — fluid 400–600ms per skill)
        beamProgress.snapTo(0f)
        beamAlpha.snapTo(0.95f)
        beamProgress.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
        beamAlpha.animateTo(0f, tween(220, easing = LinearOutSlowInEasing))
        beamProgress.snapTo(0f)
    }

    LaunchedEffect(triggered) {
        if (triggered == 0) return@LaunchedEffect

        // Trailing beam: starts 160ms after primary, slightly dimmer (CRED racing effect)
        delay(160)
        beam2Progress.snapTo(0f)
        beam2Alpha.snapTo(0.55f)
        beam2Progress.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
        beam2Alpha.animateTo(0f, tween(220, easing = LinearOutSlowInEasing))
        beam2Progress.snapTo(0f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()

                val w = size.width
                val h = size.height
                val strokeW = 3.dp.toPx()
                val glowW   = 22.dp.toPx()

                // ── Layer A: Ambient soft glow border + neon line surge ────────
                drawAmbientGlow(
                    glowColor, ambientAlpha,
                    neonBoost = neonAlpha.value,
                    w, h, glowW
                )

                // ── Layer B: Flash burst (whole border lights up) ────────────
                if (flashAlpha.value > 0.001f) {
                    val fA = flashAlpha.value
                    drawRect(
                        color = glowColor.copy(alpha = fA * 0.22f),
                        style = Stroke(width = glowW)
                    )
                    drawRect(
                        color = glowColor.copy(alpha = fA),
                        style = Stroke(width = strokeW)
                    )
                }

                // ── Layer C1: Trailing beam (dimmer, CRED racing effect) ──────
                if (beam2Alpha.value > 0.001f) {
                    drawTravelingBeam(
                        color    = glowColor,
                        alpha    = beam2Alpha.value * 0.65f,
                        progress = beam2Progress.value,
                        w = w, h = h,
                        strokeW = strokeW * 0.8f, glowW = glowW * 0.6f
                    )
                }

                // ── Layer C2: Primary beam (bright) ─────────────────────────
                if (beamAlpha.value > 0.001f) {
                    drawTravelingBeam(
                        color    = glowColor,
                        alpha    = beamAlpha.value,
                        progress = beamProgress.value,
                        w = w, h = h,
                        strokeW = strokeW, glowW = glowW
                    )
                }

                // ── Layer D: Corner accent dots (burst on trigger) ──────────
                drawCornerAccents(glowColor, ambientAlpha, cornerBurst.value, w, h)
            }
    )
}

// ── Ambient glow: 4 gradient strips hugging each edge ─────────────────────────
 private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAmbientGlow(
    color: Color, alpha: Float, neonBoost: Float, w: Float, h: Float, glowW: Float
) {
    val c = color.copy(alpha = alpha * 0.18f)
    val t = Color.Transparent

    // Top edge
    drawRect(
        brush = Brush.verticalGradient(listOf(c, t), startY = 0f, endY = glowW),
        size  = Size(w, glowW)
    )
    // Bottom edge
    drawRect(
        brush = Brush.verticalGradient(listOf(t, c), startY = h - glowW, endY = h),
        topLeft = Offset(0f, h - glowW),
        size  = Size(w, glowW)
    )
    // Left edge
    drawRect(
        brush = Brush.horizontalGradient(listOf(c, t), startX = 0f, endX = glowW),
        size  = Size(glowW, h)
    )
    // Right edge
    drawRect(
        brush = Brush.horizontalGradient(listOf(t, c), startX = w - glowW, endX = w),
        topLeft = Offset(w - glowW, 0f),
        size  = Size(glowW, h)
    )

    // Neon hard line surges on trigger via neonBoost
    val neonLineAlpha = (alpha * 0.55f + neonBoost * 0.45f).coerceIn(0f, 1f)
    drawRect(
        color = color.copy(alpha = neonLineAlpha),
        style = Stroke(width = 1.5.dp.toPx())
    )
}

// ── Traveling beam: bright segment sweeping clockwise around the perimeter ────
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTravelingBeam(
    color: Color, alpha: Float, progress: Float,
    w: Float, h: Float, strokeW: Float, glowW: Float
) {
    // Total perimeter length
    val perimeter = 2f * (w + h)
    // Beam arc: covers 18% of perimeter
    val beamLength = perimeter * 0.18f

    val startDist = progress * perimeter
    val endDist   = startDist + beamLength

    // Convert a perimeter distance to an (x, y) going clockwise:
    // Top (0→w), Right (w→w+h), Bottom (w+h→2w+h), Left (2w+h→2(w+h))
    fun perimeterToXY(dist: Float): Offset {
        val d = ((dist % perimeter) + perimeter) % perimeter
        return when {
            d < w         -> Offset(d, 0f)
            d < w + h     -> Offset(w, d - w)
            d < 2 * w + h -> Offset(w - (d - w - h), h)
            else          -> Offset(0f, h - (d - 2 * w - h))
        }
    }

    // Draw the beam as a series of short segments with fading alpha
    val steps = 40
    for (i in 0 until steps) {
        val t0 = i.toFloat() / steps
        val t1 = (i + 1).toFloat() / steps
        val d0 = startDist + t0 * beamLength
        val d1 = startDist + t1 * beamLength

        val p0 = perimeterToXY(d0)
        val p1 = perimeterToXY(d1)

        // Tail fades, head is bright
        val segAlpha = alpha * (t0 * 0.9f + 0.1f)

        // Glow halo
        drawLine(
            color = color.copy(alpha = segAlpha * 0.30f),
            start = p0, end = p1,
            strokeWidth = glowW * 0.6f,
            cap = StrokeCap.Round
        )
        // Core bright line
        drawLine(
            color = color.copy(alpha = segAlpha),
            start = p0, end = p1,
            strokeWidth = strokeW * 1.8f,
            cap = StrokeCap.Round
        )
    }

    // Bright head dot
    val headPos = perimeterToXY(endDist)
    drawCircle(
        color  = Color.White.copy(alpha = alpha * 0.9f),
        radius = strokeW * 1.8f,
        center = headPos
    )
    drawCircle(
        color  = color.copy(alpha = alpha * 0.6f),
        radius = strokeW * 3.5f,
        center = headPos
    )
}

// ── Corner accent dots: small glowing squares at each corner ─────────────────
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCornerAccents(
    color: Color, alpha: Float, burstAlpha: Float, w: Float, h: Float
) {
    val r    = 3.dp.toPx()
    val gr   = 10.dp.toPx()
    val a    = (alpha * 0.75f + burstAlpha * 0.25f).coerceIn(0f, 1f)
    val dotR = r  * (1f + burstAlpha * 2.0f)   // grows during burst
    val gwR  = gr * (1f + burstAlpha * 1.5f)   // glow expands on burst

    val corners = listOf(
        Offset(0f, 0f), Offset(w, 0f),
        Offset(0f, h), Offset(w, h)
    )
    corners.forEach { c ->
        drawCircle(color = color.copy(alpha = (a * 0.4f + burstAlpha * 0.3f).coerceIn(0f, 1f)), radius = gwR, center = c)
        drawCircle(color = color.copy(alpha = a), radius = dotR, center = c)
        if (burstAlpha > 0.05f) {
            drawCircle(color = Color.White.copy(alpha = burstAlpha * 0.75f), radius = dotR * 0.5f, center = c)
        }
    }
}
