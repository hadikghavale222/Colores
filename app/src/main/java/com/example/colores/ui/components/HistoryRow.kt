package com.example.colores.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.colores.ui.theme.*

@Composable
fun HistoryRow(
    history: List<Color>,
    onColorSelected: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECENT",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
            if (history.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .background(CredGreen)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${history.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BgBlack
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, BorderOutline)
                    .background(BgBlack),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "NO HISTORY YET",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(history) { index, color ->
                    var pressed by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.82f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "histScale_$index"
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .scale(scale)
                            .border(1.dp, BorderEdgeLight)
                            .background(color)
                            .pointerInput(Unit) {
                                while (true) {
                                    awaitPointerEventScope {
                                        awaitFirstDown(requireUnconsumed = false)
                                        pressed = true
                                        val up = waitForUpOrCancellation()
                                        pressed = false
                                        if (up != null) onColorSelected(color)
                                    }
                                }
                            }
                    )
                }
            }
        }
    }
}
