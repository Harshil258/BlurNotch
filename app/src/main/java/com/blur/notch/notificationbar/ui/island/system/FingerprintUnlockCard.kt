package com.blur.notch.notificationbar.ui.island.system

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** [com.blur.notch.notificationbar.data.model.LiveActivityInfo.sourceStyle] of a FACE_UNLOCK activity on a fingerprint-only device. */
const val FINGERPRINT_UNLOCK_STYLE = "fingerprint"

// Touch ID ridges: radius fraction, start angle, sweep. Gaps at the bottom read as a fingertip, not a target.
private val Ridges = listOf(
    Triple(0.10f, 200f, 260f), Triple(0.19f, 160f, 300f), Triple(0.28f, 195f, 250f),
    Triple(0.37f, 150f, 290f), Triple(0.46f, 185f, 210f),
)

/**
 * Fingerprint variant of the unlock card (Face unlock card geometry, no vendor frame). 960 ms (W3-UNLOCK), one shot:
 * ridges trace outward (0-500), tint green and settle (450-700), then collapse into a drawn check (650-1000).
 */
@Composable
fun FingerprintUnlockCard(modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    val p = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) { if (!reduced) p.animateTo(1f, tween(com.blur.notch.notificationbar.data.liveactivity.UnlockAnimationTiming.SUCCESS_MS, easing = LinearEasing)) }
    val description = stringResource(R.string.island_unlocked_fingerprint)
    Box(modifier.fillMaxSize().semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(72.dp)) {
            fun phase(start: Float, len: Float) = FastOutSlowInEasing.transform(((p.value - start) / len).coerceIn(0f, 1f))
            val stroke = 3.dp.toPx()
            val tint = phase(0.45f, 0.25f)
            val out = phase(0.65f, 0.2f)
            val color = lerp(Color.White.copy(alpha = 0.55f), IslandAccent.green, tint)
            val c = Offset(size.width / 2, size.height / 2)
            if (out < 1f) scale(1f - 0.06f * tint - 0.3f * out, c) {
                Ridges.forEachIndexed { i, (r, start, sweep) ->
                    val trace = phase(i * 0.05f, 0.3f)
                    if (trace <= 0f) return@forEachIndexed
                    val radius = size.minDimension * r
                    drawArc(color.copy(alpha = color.alpha * (1f - out)), start, sweep * trace, false,
                        Offset(c.x - radius, c.y - radius), Size(radius * 2, radius * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            val check = phase(0.7f, 0.3f)
            if (check > 0f) {
                val w = size.width
                val full = Path().apply { moveTo(w * 0.26f, w * 0.52f); lineTo(w * 0.43f, w * 0.68f); lineTo(w * 0.75f, w * 0.34f) }
                val measure = PathMeasure().apply { setPath(full, false) }
                val drawn = Path().also { measure.getSegment(0f, measure.length * check, it, true) }
                drawPath(drawn, IslandAccent.green, style = Stroke(stroke * 1.5f, cap = StrokeCap.Round))
            }
        }
    }
}
