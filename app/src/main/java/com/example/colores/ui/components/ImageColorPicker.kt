package com.example.colores.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colores.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * ImageColorPicker
 *
 * NeoPOP CRED-style image colour dropper:
 *  1. "Pick from Image" button — opens system photo picker (no permission needed on API 33+)
 *  2. Selected image fills the card; user drags finger to eyedrop colour
 *  3. A magnifier crosshair follows the touch, showing the live pixel colour
 *  4. On finger-up the colour is committed to the ViewModel via [onColorPicked]
 */
@Composable
fun ImageColorPicker(
    onColorPicked: (androidx.compose.ui.graphics.Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    // ── State ───────────────────────────────────────────────────────────────
    var bitmap      by remember { mutableStateOf<Bitmap?>(null) }
    var imageUri    by remember { mutableStateOf<Uri?>(null) }
    var viewSize    by remember { mutableStateOf(IntSize.Zero) }
    var touchOffset by remember { mutableStateOf<Offset?>(null) }
    var hoveredColor by remember { mutableStateOf(androidx.compose.ui.graphics.Color.Transparent) }

    // Ring pulse on commit
    val commitRing  = remember { Animatable(0f) }
    val commitAlpha = remember { Animatable(0f) }

    // Copy-to-clipboard state
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    // ── Photo picker launcher ───────────────────────────────────────────────
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            imageUri = it
            val stream = context.contentResolver.openInputStream(it)
            val opts = BitmapFactory.Options().apply { inMutable = true }
            bitmap = BitmapFactory.decodeStream(stream, null, opts)
            stream?.close()
        }
    }

    // ── Helper: map view-px touch → bitmap pixel and sample colour ──────────
    fun sampleColor(bmp: Bitmap, touch: Offset, size: IntSize): androidx.compose.ui.graphics.Color {
        // Image is drawn with ContentScale.Fit inside the view
        val bmpAspect  = bmp.width.toFloat() / bmp.height
        val viewAspect = size.width.toFloat() / size.height

        val (drawW, drawH, offX, offY) = if (bmpAspect > viewAspect) {
            // Letterboxed top/bottom
            val w = size.width.toFloat()
            val h = w / bmpAspect
            val oy = (size.height - h) / 2f
            listOf(w, h, 0f, oy)
        } else {
            // Pillarboxed left/right
            val h = size.height.toFloat()
            val w = h * bmpAspect
            val ox = (size.width - w) / 2f
            listOf(w, h, ox, 0f)
        }

        val bx = ((touch.x - offX) / drawW * bmp.width).roundToInt().coerceIn(0, bmp.width - 1)
        val by = ((touch.y - offY) / drawH * bmp.height).roundToInt().coerceIn(0, bmp.height - 1)
        val px = bmp.getPixel(bx, by)
        return androidx.compose.ui.graphics.Color(px)
    }

    Column(modifier = modifier.fillMaxWidth()) {

        // ── Card title bar ──────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "EYEDROPPER",
                    style = MaterialTheme.typography.labelMedium,
                    color = CredGreen
                )
                Text(
                    if (bitmap == null) "pick from gallery" else "tap to sample colour",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // ── Pick / Change button ────────────────────────────────────────
            Box(
                modifier = Modifier
                    .background(if (bitmap == null) CredGreen else SurfaceDark)
                    .border(1.dp, if (bitmap == null) CredGreen else BorderEdgeLight)
                    .clickable { launcher.launch("image/*") }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (bitmap == null) "PICK IMAGE" else "CHANGE",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (bitmap == null) BgBlack else TextPrimary
                )
            }
        }

        // ── Image canvas (only shown once image is selected) ─────────────────
        AnimatedVisibility(
            visible = bitmap != null,
            enter = fadeIn(tween(300)) + expandVertically(tween(350)),
            exit = fadeOut(tween(200)) + shrinkVertically(tween(250))
        ) {
            val bmp = bitmap ?: return@AnimatedVisibility

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .border(1.dp, BorderEdgeLight)
                    .onSizeChanged { viewSize = it }
                    .drawWithContent {
                        drawContent()

                        // ── Magnifier crosshair overlay ──────────────────────
                        val touch = touchOffset ?: return@drawWithContent
                        val ringR = 28.dp.toPx()
                        val crossLen = 10.dp.toPx()
                        val strokeW = 2.dp.toPx()

                        // Colour-filled circle
                        drawCircle(
                            color = hoveredColor,
                            radius = ringR,
                            center = touch
                        )
                        // White border
                        drawCircle(
                            color = androidx.compose.ui.graphics.Color.White,
                            radius = ringR,
                            center = touch,
                            style = Stroke(strokeW * 2)
                        )
                        // Neon colour border
                        drawCircle(
                            color = hoveredColor.copy(alpha = 0.8f),
                            radius = ringR + strokeW * 2,
                            center = touch,
                            style = Stroke(strokeW)
                        )
                        // Crosshair lines
                        val cr = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f)
                        drawLine(cr, touch - Offset(ringR + crossLen, 0f), touch - Offset(ringR, 0f), strokeW * 1.5f)
                        drawLine(cr, touch + Offset(ringR, 0f), touch + Offset(ringR + crossLen, 0f), strokeW * 1.5f)
                        drawLine(cr, touch - Offset(0f, ringR + crossLen), touch - Offset(0f, ringR), strokeW * 1.5f)
                        drawLine(cr, touch + Offset(0f, ringR), touch + Offset(0f, ringR + crossLen), strokeW * 1.5f)

                        // Commit ring burst
                        if (commitAlpha.value > 0.01f) {
                            drawCircle(
                                color = hoveredColor.copy(alpha = commitAlpha.value * 0.5f),
                                radius = ringR * (1f + commitRing.value * 2f),
                                center = touch,
                                style = Stroke(strokeW * 2)
                            )
                        }
                    }
                    .pointerInput(bmp) {
                        awaitPointerEventScope {
                            while (true) {
                                // Wait for a new down event
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var lastTouch = down.position
                                touchOffset = lastTouch
                                hoveredColor = sampleColor(bmp, lastTouch, viewSize)

                                // Track moves
                                do {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: break
                                    lastTouch = change.position
                                    touchOffset = lastTouch
                                    hoveredColor = sampleColor(bmp, lastTouch, viewSize)
                                    change.consume()
                                } while (event.changes.any { it.pressed })

                                // Finger up → commit
                                onColorPicked(hoveredColor)
                                scope.launch {
                                    commitRing.snapTo(0f)
                                    commitAlpha.snapTo(1f)
                                    commitRing.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
                                    commitAlpha.animateTo(0f, tween(200))
                                }
                                touchOffset = lastTouch // keep crosshair visible at last position
                            }
                        }
                    }
            ) {
                // The actual image
                androidx.compose.foundation.Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Selected image for colour picking",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // ── "No image yet" placeholder ────────────────────────────────────────
        AnimatedVisibility(
            visible = bitmap == null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .border(1.dp, BorderOutline)
                    .background(SurfaceDark)
                    .clickable { launcher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "⬛",
                        fontSize = 28.sp,
                        color = TextMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Tap to pick an image",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        // ── Live swatched colour preview ─────────────────────────────────────
        AnimatedVisibility(
            visible = bitmap != null && touchOffset != null,
            enter = fadeIn(tween(150)) + expandVertically(tween(200)),
            exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .border(1.dp, BorderOutline)
                    .background(SurfaceDark)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Colour dot
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(hoveredColor)
                        .border(1.5.dp, BorderEdgeLight, CircleShape)
                )
                // Hex string
                val r = (hoveredColor.red   * 255).roundToInt()
                val g = (hoveredColor.green * 255).roundToInt()
                val b = (hoveredColor.blue  * 255).roundToInt()
                val hexStr = "#%02X%02X%02X".format(r, g, b)
                Text(
                    text = hexStr,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = CredGreen
                    )
                )
                Spacer(Modifier.weight(1f))

                // COPY button
                val btnBg by animateColorAsState(
                    targetValue = if (copied) CredWhite else CredGreen,
                    animationSpec = tween(100), label = "imgCopyBtn"
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .background(btnBg)
                        .border(1.dp, BorderEdgeLight)
                        .clickable {
                            clipboard.setText(AnnotatedString(hexStr))
                            scope.launch {
                                copied = true
                                delay(1500)
                                copied = false
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = copied,
                        transitionSpec = { fadeIn(tween(100)) togetherWith fadeOut(tween(100)) },
                        label = "imgCopy"
                    ) { isCopied ->
                        Text(
                            text = if (isCopied) "✓ COPIED" else "COPY",
                            style = MaterialTheme.typography.labelMedium,
                            color = BgBlack
                        )
                    }
                }
            }
        }
    }
}
