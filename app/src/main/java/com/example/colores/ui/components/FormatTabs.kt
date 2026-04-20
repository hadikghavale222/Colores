package com.example.colores.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.colores.ColorFormat
import com.example.colores.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FormatTabs(
    selectedFormat: ColorFormat,
    displayString: String,
    onFormatChange: (ColorFormat) -> Unit,
    onSaveHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── Format Toggle Group (48dp min height = thumb-friendly) ────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .border(1.dp, BorderOutline)
        ) {
            ColorFormat.entries.forEach { format ->
                val selected = format == selectedFormat
                val bg by animateColorAsState(
                    targetValue = if (selected) CredWhite else Color.Transparent,
                    animationSpec = tween(150), label = "tabBg"
                )
                val txt by animateColorAsState(
                    targetValue = if (selected) BgBlack else TextMuted,
                    animationSpec = tween(150), label = "tabTxt"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(bg)
                        .clickable { onFormatChange(format) }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = format.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = txt
                    )
                }
            }
        }

        // ── Code value display ─────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .border(1.dp, BorderOutline)
                .background(BgBlack)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayString,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = CredGreen
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))

            // ── COPY button: 52dp tall, wider padding, easy thumb tap ──────────
            val btnBg by animateColorAsState(
                targetValue = if (copied) CredWhite else CredGreen,
                animationSpec = tween(100), label = "btn"
            )

            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .background(btnBg)
                    .border(1.dp, BorderEdgeLight)
                    .clickable {
                        clipboard.setText(AnnotatedString(displayString))
                        onSaveHistory()
                        scope.launch {
                            copied = true
                            delay(1500)
                            copied = false
                        }
                    }
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = copied,
                    transitionSpec = { fadeIn(tween(100)) togetherWith fadeOut(tween(100)) },
                    label = "copy"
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
