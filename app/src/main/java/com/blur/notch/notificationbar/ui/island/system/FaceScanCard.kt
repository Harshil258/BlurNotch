package com.blur.notch.notificationbar.ui.island.system

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion

/** [com.blur.notch.notificationbar.data.model.LiveActivityInfo.sourceStyle] of the D-133 face-unlock scan phase. */
const val FACE_SCAN_STYLE = "face_scan"

/** P2-2 scan looks (Pro, with the scan itself): stored in `unlock_scan_style`, sent on [LiveActivityInfo.subtitle]. */
object FaceScanStyles {
    const val SWEEP = "sweep"
    const val RING = "ring"
    const val DOTS = "dots"
    val ALL = listOf(SWEEP, RING, DOTS)
    fun orDefault(style: String?): String = style?.takeIf { it in ALL } ?: SWEEP
}

/**
 * D-133 scan phase, same card geometry as the unlock confirmation. P2-2 styles:
 * - sweep: four corner brackets and a soft line sweeping down and up (1.2 s each way);
 * - ring: a faint face circle with a bright arc orbiting it (1.2 s a turn);
 * - dots: a 3x3 dot grid whose brightness ripples outward from the centre.
 * Reduced motion: each style rests on its static frame. [glyphSize] lets settings draw a smaller illustration.
 */
@Composable
fun FaceScanCard(modifier: Modifier = Modifier, style: String? = null, glyphSize: Dp = 64.dp) {
    val reduced = LocalReducedMotion.current
    val look = FaceScanStyles.orDefault(style)
    val faceScanLabel = stringResource(R.string.w4i_i_face_scanning)
    val sweep by rememberInfiniteTransition(label = "faceScan").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), if (look == FaceScanStyles.SWEEP) RepeatMode.Reverse else RepeatMode.Restart),
        label = "sweep",
    )
    Box(modifier.fillMaxSize().semantics { contentDescription = faceScanLabel }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(glyphSize)) {
            val stroke = 3.dp.toPx() * (glyphSize / 64.dp)
            val w = size.width; val h = size.height
            val white = Color.White.copy(alpha = 0.9f)
            val t = if (reduced) 0.5f else sweep
            when (look) {
                FaceScanStyles.RING -> {
                    val r = size.minDimension * 0.4f
                    drawCircle(Color.White.copy(alpha = 0.25f), r, center, style = Stroke(stroke))
                    drawArc(
                        IslandAccent.blue, startAngle = 360f * t - 90f, sweepAngle = 100f, useCenter = false,
                        topLeft = Offset(center.x - r, center.y - r), size = Size(r * 2, r * 2), style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
                FaceScanStyles.DOTS -> {
                    val gap = size.minDimension * 0.3f
                    for (row in -1..1) for (col in -1..1) {
                        val ring = maxOf(kotlin.math.abs(row), kotlin.math.abs(col)) / 1f // 0 centre, 1 edge
                        val phase = (t - ring * 0.5f + 1f) % 1f
                        val glow = if (reduced) 0.6f else 0.3f + 0.7f * (1f - kotlin.math.abs(phase * 2f - 1f))
                        drawCircle(
                            if (ring == 0f) IslandAccent.blue.copy(alpha = glow) else Color.White.copy(alpha = glow),
                            stroke * 1.1f, Offset(center.x + col * gap, center.y + row * gap),
                        )
                    }
                }
                else -> {
                    val arm = size.minDimension * 0.24f
                    listOf(
                        Triple(Offset(0f, 0f), 1f, 1f), Triple(Offset(w, 0f), -1f, 1f),
                        Triple(Offset(0f, h), 1f, -1f), Triple(Offset(w, h), -1f, -1f),
                    ).forEach { (corner, dx, dy) ->
                        drawLine(white, corner, corner + Offset(arm * dx, 0f), stroke, StrokeCap.Round)
                        drawLine(white, corner, corner + Offset(0f, arm * dy), stroke, StrokeCap.Round)
                    }
                    val y = h * (0.18f + 0.64f * t)
                    drawLine(
                        Brush.horizontalGradient(listOf(Color.Transparent, IslandAccent.blue, Color.Transparent)),
                        Offset(w * 0.14f, y), Offset(w * 0.86f, y), stroke, StrokeCap.Round,
                    )
                }
            }
        }
    }
}
