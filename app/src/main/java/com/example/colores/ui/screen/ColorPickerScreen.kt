package com.example.colores.ui.screen

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colores.ColorPickerViewModel
import com.example.colores.ui.components.*
import com.example.colores.ui.theme.*
import kotlinx.coroutines.launch



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerScreen(
    viewModel: ColorPickerViewModel,
    modifier: Modifier = Modifier
) {


    // Increments on every color pick — drives EdgeLighting beam + flash
    var edgeTrigger by remember { mutableIntStateOf(0) }

    fun onColorSelected(color: Color) {
        viewModel.setFromColor(color)
        edgeTrigger++
    }

    // ── TopBar dot pulse ──────────────────────────────────────────────────────
    val dotColor by animateColorAsState(
        targetValue = viewModel.currentColor,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "dot"
    )
    val dotScale = remember { Animatable(1f) }
    LaunchedEffect(viewModel.currentColor) {
        dotScale.animateTo(1.8f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessHigh))
        dotScale.animateTo(1f,   spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Colores",
                                style = MaterialTheme.typography.titleLarge,
                                color = CredWhite)
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .scale(dotScale.value)
                                    .size(10.dp)
                                    .background(dotColor)
                                    .border(1.dp, BorderEdgeLight)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = BgBlack,
                        scrolledContainerColor = BgBlack
                    )
                )
            },
            containerColor = BgBlack
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 64.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // ── 1. Color Preview ─────────────────────────────────────────
                AnimatedNeoPopCard(pressable = false) {
                    ColorPreview(
                        color = viewModel.currentColor,
                        hexString = viewModel.hexString,
                        contrastColor = viewModel.contrastColor(viewModel.currentColor)
                    )
                }

                // ── 2. Format/Copy — FIRST so COPY is always visible ─────────
                AnimatedNeoPopCard {
                    FormatTabs(
                        selectedFormat = viewModel.selectedFormat,
                        displayString = viewModel.displayString,
                        onFormatChange = { viewModel.selectedFormat = it },
                        onSaveHistory = {
                            viewModel.saveToHistory()
                            edgeTrigger++
                        },
                        modifier = Modifier.background(SurfaceDark).padding(12.dp)
                    )
                }

                // ── 3. HSV Canvas ────────────────────────────────────────────
                AnimatedNeoPopCard {
                    Column(modifier = Modifier.background(SurfaceDark).padding(16.dp)) {
                        CredSectionLabel("COLOR PICKER", "drag to select")
                        Spacer(Modifier.height(10.dp))
                        HsvCanvas(
                            hue = viewModel.hue,
                            saturation = viewModel.saturation,
                            value = viewModel.value,
                            onSatValChange = { s, v ->
                                viewModel.saturation = s
                                viewModel.value = v
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // ── 4. Sliders ───────────────────────────────────────────────
                AnimatedNeoPopCard {
                    Column(
                        modifier = Modifier.background(SurfaceDark).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CredSliderLabel("HUE", "${viewModel.hue.toInt()}°")
                        HueBar(hue = viewModel.hue, onHueChange = { viewModel.hue = it })
                        Spacer(Modifier.height(2.dp))
                        CredSliderLabel("OPACITY", "${(viewModel.alpha * 100).toInt()}%")
                        AlphaBar(
                            alpha = viewModel.alpha,
                            currentColor = viewModel.hsvToColor(viewModel.hue, viewModel.saturation, viewModel.value),
                            onAlphaChange = { viewModel.alpha = it }
                        )
                    }
                }

                // ── 5. Harmonies ─────────────────────────────────────────────
                AnimatedSectionLabel("HARMONIES", "color theory rules")
                AnimatedNeoPopCard {
                    HarmonyRow(
                        title = "COMPLEMENTARY",
                        colors = listOf(viewModel.currentColor, viewModel.complementary),
                        onColorSelected = { onColorSelected(it) },
                        modifier = Modifier.background(SurfaceDark)
                    )
                }
                AnimatedNeoPopCard {
                    HarmonyRow(
                        title = "TRIADIC",
                        colors = listOf(viewModel.currentColor, viewModel.triadicA, viewModel.triadicB),
                        onColorSelected = { onColorSelected(it) },
                        modifier = Modifier.background(SurfaceDark)
                    )
                }
                AnimatedNeoPopCard {
                    HarmonyRow(
                        title = "ANALOGOUS",
                        colors = listOf(viewModel.analogousB, viewModel.currentColor, viewModel.analogousA),
                        onColorSelected = { onColorSelected(it) },
                        modifier = Modifier.background(SurfaceDark)
                    )
                }

                // ── 6. Shades ────────────────────────────────────────────────
                AnimatedSectionLabel("SHADES", "tints & shades")
                AnimatedNeoPopCard {
                    ShadesRow(
                        shades = viewModel.shades,
                        onColorSelected = { onColorSelected(it) },
                        modifier = Modifier.background(SurfaceDark)
                    )
                }

                // ── 7. History ───────────────────────────────────────────────
                AnimatedSectionLabel("HISTORY", "recently copied")
                AnimatedNeoPopCard {
                    HistoryRow(
                        history = viewModel.history,
                        onColorSelected = { onColorSelected(it) },
                        modifier = Modifier.background(SurfaceDark)
                    )
                }

                // ── 8. Pick from Image ────────────────────────────────────────
                AnimatedSectionLabel("EYEDROPPER", "tap any pixel to steal its colour")
                AnimatedNeoPopCard(pressable = false) {
                    ImageColorPicker(
                        onColorPicked = { onColorSelected(it) },
                        modifier = Modifier
                            .background(SurfaceDark)
                            .padding(16.dp)
                    )
                }

                // ── Dev watermark — only visible at very bottom ───────────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 8.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Text(
                        text = "@SH",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            letterSpacing = 6.sp,
                            color = CredWhite
                        )
                    )
                }
            }
        }

        // ── Edge Lighting — topmost overlay, taps pass through ────────────────
        EdgeLighting(
            color     = viewModel.currentColor,
            triggered = edgeTrigger
        )
    }
}

// ── Animated NeoPopCard ───────────────────────────────────────────────────────
@Composable
fun AnimatedNeoPopCard(
    modifier: Modifier = Modifier,
    pressable: Boolean = true,
    edgeColor: Color = BorderEdgeDark,
    edgeSize: Dp = 5.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val edgePx = with(LocalDensity.current) { edgeSize.toPx() }
    var pressed by remember { mutableStateOf(false) }
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) edgeSize else 0.dp,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessHigh),
        label = "press"
    )
    val animatedEdgeAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.3f else 1f,
        animationSpec = tween(80), label = "edgeAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                val w = size.width
                val h = size.height
                val e = edgePx * (1f - (pressOffset.value / edgeSize.value).coerceIn(0f, 1f))
                if (e > 0.5f) {
                    drawPath(Path().apply {
                        moveTo(w, 0f); lineTo(w + e, e)
                        lineTo(w + e, h + e); lineTo(w, h); close()
                    }, color = edgeColor.copy(alpha = animatedEdgeAlpha))
                    drawPath(Path().apply {
                        moveTo(0f, h); lineTo(e, h + e)
                        lineTo(w + e, h + e); lineTo(w, h); close()
                    }, color = edgeColor.copy(alpha = animatedEdgeAlpha))
                }
            }
            .padding(bottom = edgeSize, end = edgeSize)
            .offset(x = pressOffset, y = pressOffset)
            .border(1.dp, BorderOutline)
            .then(
                if (pressable) Modifier.pointerInput(Unit) {
                    while (true) {
                        awaitPointerEventScope {
                            awaitFirstDown(requireUnconsumed = false)
                            pressed = true
                            waitForUpOrCancellation()
                            pressed = false
                        }
                    }
                } else Modifier
            )
    ) {
        Column(content = content)
    }
}

// ── Section label with slide-in ───────────────────────────────────────────────
@Composable
fun AnimatedSectionLabel(title: String, subtitle: String) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(400)) + slideInVertically(
            initialOffsetY = { 20 },
            animationSpec = tween(400, easing = FastOutSlowInEasing)
        )
    ) {
        Column(modifier = Modifier.padding(top = 8.dp, bottom = 0.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
    }
}

@Composable
fun CredSectionLabel(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 0.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
fun CredSliderLabel(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                (slideInVertically { -it } + fadeIn(tween(200))) togetherWith
                        (slideOutVertically { it } + fadeOut(tween(100)))
            },
            label = "sliderVal"
        ) { v ->
            Text(v, style = MaterialTheme.typography.labelMedium, color = CredGreen)
        }
    }
}

// ── Backward compat alias ─────────────────────────────────────────────────────
@Composable
fun NeoPopCard(
    modifier: Modifier = Modifier,
    edgeColor: Color = BorderEdgeDark,
    edgeSize: Dp = 5.dp,
    content: @Composable ColumnScope.() -> Unit
) = AnimatedNeoPopCard(modifier, true, edgeColor, edgeSize, content)
