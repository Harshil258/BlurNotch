package com.blur.notch.notificationbar.ui.island.primitives

import androidx.compose.foundation.layout.size
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ReferenceWaveformView(
    modifier: Modifier = Modifier,
    barCount: Int = 5,
    activeColor: Color = IslandReferenceTokens.CallAcceptGreen,
    barWidth: Dp = 2.5.dp,
    maxHeight: Dp = 15.dp,
    spacing: Dp = 2.dp,
    isAnimated: Boolean = true
) {
    if (!isAnimated || com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(barCount) { index ->
                val ratio = when (index % 3) {
                    0 -> 0.4f
                    1 -> 0.9f
                    else -> 0.6f
                }
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height(maxHeight * ratio)
                        .clip(RoundedCornerShape(50))
                        .background(activeColor)
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "waveform")
    val anim1 = transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w1"
    )
    val anim2 = transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(460, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w2"
    )
    val anim3 = transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w3"
    )

    // Read while drawing: these run on every frame of a call and must not recompose the pill.
    androidx.compose.foundation.Canvas(modifier.size(width = barWidth * barCount + spacing * (barCount - 1), height = maxHeight)) {
        val width = barWidth.toPx()
        repeat(barCount) { index ->
            val barHeight = size.height * when (index % 3) { 0 -> anim1.value; 1 -> anim2.value; else -> anim3.value }
            drawRoundRect(
                color = activeColor,
                topLeft = androidx.compose.ui.geometry.Offset(index * (width + spacing.toPx()), (size.height - barHeight) / 2f),
                size = androidx.compose.ui.geometry.Size(width, barHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(width / 2f)
            )
        }
    }
}
