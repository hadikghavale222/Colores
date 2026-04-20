package com.example.colores.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.colores.ui.theme.BorderEdgeLight

@Composable
fun ColorPreview(
    color: Color,
    hexString: String,
    contrastColor: Color,
    modifier: Modifier = Modifier
) {
    val animColor by animateColorAsState(
        targetValue = color,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "preview_bg"
    )
    val animContrast by animateColorAsState(
        targetValue = contrastColor,
        animationSpec = tween(400, easing = FastOutSlowInEasing),
        label = "preview_txt"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .background(animColor)
            .border(1.dp, BorderEdgeLight),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // HEX text cross-fades on color change
            Text(
                text = hexString.uppercase(),
                style = MaterialTheme.typography.displayLarge.copy(
                    color = animContrast,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .background(animContrast)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "CURRENT",
                    style = MaterialTheme.typography.labelMedium,
                    color = animColor
                )
            }
        }
    }
}
