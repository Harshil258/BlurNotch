package com.blur.notch.notificationbar.ui.island.system

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion

/** [com.blur.notch.notificationbar.data.model.LiveActivityInfo.sourceStyle] of the D-133 face-unlock scan phase. */
const val FACE_SCAN_STYLE = "face_scan"

/**
 * D-133 scan phase, same card geometry as the unlock confirmation: four corner brackets and a soft line sweeping
 * down and up (1.2 s each way). Reduced motion: brackets only, the line rests at the centre.
 */
@Composable
fun FaceScanCard(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val sweep by rememberInfiniteTransition(label = "faceScan").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    Box(modifier.fillMaxSize().semantics { contentDescription = "Face unlock scanning" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(64.dp)) {
            val stroke = 3.dp.toPx()
            val arm = size.minDimension * 0.24f
            val w = size.width; val h = size.height
            val white = Color.White.copy(alpha = 0.9f)
            listOf(
                Triple(Offset(0f, 0f), 1f, 1f), Triple(Offset(w, 0f), -1f, 1f),
                Triple(Offset(0f, h), 1f, -1f), Triple(Offset(w, h), -1f, -1f),
            ).forEach { (corner, dx, dy) ->
                drawLine(white, corner, corner + Offset(arm * dx, 0f), stroke, StrokeCap.Round)
                drawLine(white, corner, corner + Offset(0f, arm * dy), stroke, StrokeCap.Round)
            }
            val y = h * (0.18f + 0.64f * (if (reduced) 0.5f else sweep))
            drawLine(
                Brush.horizontalGradient(listOf(Color.Transparent, IslandAccent.blue, Color.Transparent)),
                Offset(w * 0.14f, y), Offset(w * 0.86f, y), stroke, StrokeCap.Round,
            )
        }
    }
}
