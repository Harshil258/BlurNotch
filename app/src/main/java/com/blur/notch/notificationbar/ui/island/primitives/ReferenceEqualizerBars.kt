package com.blur.notch.notificationbar.ui.island.primitives

import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import androidx.compose.animation.core.LinearEasing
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
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion

@Composable
fun ReferenceEqualizerBars(
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    color: Color = IslandReferenceTokens.EqualizerPink,
    barWidth: Dp = 2.5.dp,
    barMaxHeight: Dp = 14.dp,
    spacing: Dp = 2.dp
) {
    if (!isPlaying || LocalReducedMotion.current) {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barMaxHeight * 0.4f)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barMaxHeight * 0.6f)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barMaxHeight * 0.3f)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "equalizer")
    val h1 by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(470, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(barMaxHeight * h1)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(barMaxHeight * h2)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
        Box(
            modifier = Modifier
                .width(barWidth)
                .height(barMaxHeight * h3)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}
