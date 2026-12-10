package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.theme.IslandColors

/**
 * Animated sweep-gradient progress ring for timer / chronometer activities.
 */
@Composable
fun TimerProgressRing(
    progress: Float = 0f,
    size: Dp = 21.dp,
    strokeWidth: Dp = 3.dp,
    modifier: Modifier = Modifier
) {
    val animated = com.blur.notch.notificationbar.ui.island.kit.rememberIslandProgress(progress)
    Canvas(modifier = modifier.size(size)) {
        val progress = animated.value
        val strokePx = strokeWidth.toPx()
        // Dark track
        drawCircle(
            color = IslandColors.Gray6,
            radius = (this.size.minDimension - strokePx) / 2f,
            style = Stroke(width = strokePx)
        )
        // Sweep gradient cyan to blue
        val brush = Brush.sweepGradient(
            listOf(
                IslandColors.TimerCyan,
                IslandColors.TimerBlue,
                IslandColors.TimerCyan
            )
        )
        drawArc(
            brush = brush,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}