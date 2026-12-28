package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.aspectRatio
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PillGreen = Color(0xFF30D158)
private val TorchLavender = Color(0xFFB9B9F0)

/** system firing alarm: vendor-measured 87 shell, orange clock + "Alarm" + time, snooze and dismiss trailing. */
@Composable
fun PillAlarmExpanded(
    time: String,
    modifier: Modifier = Modifier,
    onSnooze: () -> Unit = {},
    onDismiss: () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().height(87.dp).padding(start = IslandLayout.textInset, end = IslandLayout.controlInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap),
    ) {
        PillIcon(glyph = PillGlyph.Timer, tint = IslandAccent.orange, size = IslandLayout.leadingGlyph)
        IslandLine(stringResource(R.string.w4i_i_alarm), IslandType.value.copy(color = IslandAccent.orange))
        IslandLine(time, IslandType.value.copy(color = IslandAccent.orange.copy(alpha = 0.55f)), Modifier.weight(1f))
        IslandRoundControl(PillGlyph.Moon, onSnooze, stringResource(R.string.w4i_i_snooze), fill = IslandAccent.orange.copy(alpha = 0.25f), tint = IslandAccent.orange)
        IslandRoundControl(PillGlyph.Close, onDismiss, stringResource(R.string.w4i_i_dismiss))
    }
}

/** system Face unlock card (459052): the reference app's face_unlock Lottie (ring sweeps closed, then the check), played once. */
@Composable
fun PillFaceUnlockCompact(modifier: Modifier = Modifier) {
    val faceUnlockedLabel = stringResource(R.string.w4i_i_face_unlocked)
    val reduced = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    val composition by com.airbnb.lottie.compose.rememberLottieComposition(
        com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(com.blur.notch.notificationbar.R.raw.face_unlock_lottie))
    val progress by com.airbnb.lottie.compose.animateLottieCompositionAsState(
        composition, isPlaying = !reduced, iterations = 1,
        // W3-UNLOCK: the clip plays in 960 ms whatever its authored length; reduced motion shows the end frame.
        speed = com.blur.notch.notificationbar.data.liveactivity.UnlockAnimationTiming.lottieSpeed(composition?.duration)
    )
    // Ref 459052: glyph 70.6 wide, its centre 3.3 below the card's.
    androidx.compose.foundation.layout.Box(modifier.fillMaxSize().padding(top = 6.6.dp), contentAlignment = Alignment.Center) {
        com.airbnb.lottie.compose.LottieAnimation(composition, { if (reduced) 1f else progress },
            Modifier.size(90.dp).semantics { contentDescription = faceUnlockedLabel })
    }
}

/** system Face unlock wide pill (465525 1.2-2.3 s): green Face unlock glyph leading, green circled check trailing. */
@Composable
fun PillFaceCheckPill(modifier: Modifier = Modifier) {
    val faceUnlockedLabel = stringResource(R.string.w4i_i_face_unlocked)
    com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(
        modifier.semantics { contentDescription = faceUnlockedLabel },
        startInset = com.blur.notch.notificationbar.ui.island.compact.CompactIconPair.leadingInset,
        endInset = com.blur.notch.notificationbar.ui.island.compact.CompactIconPair.concentricInset(18.5.dp),
        leading = { com.blur.notch.notificationbar.ui.island.compact.CompactGlyph(PillGlyph.FaceCheck, PillGreen) },
        trailing = {
            Box(Modifier.size(18.5.dp).clip(CircleShape).border(1.6.dp, PillGreen, CircleShape), contentAlignment = Alignment.Center) {
                PillIcon(glyph = PillGlyph.Check, tint = PillGreen, size = 10.dp)
            }
        },
    )
}

/** system flashlight compact (446894 6.6 s): lavender torch, white-tipped, in a soft lavender glow at the leading cap. */
@Composable
fun PillFlashlightCompact(modifier: Modifier = Modifier) {
    com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(modifier, startInset = com.blur.notch.notificationbar.ui.island.compact.CompactIconPair.concentricInset(28.dp), endInset = 0.dp, leading = {
        Box(Modifier.size(28.dp).background(Brush.radialGradient(listOf(TorchLavender.copy(alpha = 0.35f), Color.Transparent))), contentAlignment = Alignment.Center) {
            com.blur.notch.notificationbar.ui.island.compact.CompactGlyph(PillGlyph.Torch, Color(0xFFCFC8F7))
        }
    }, trailing = {})
}

/**
 * system flashlight card (446894): black 241x348 card, ridged lavender torch low in the card, a narrow
 * beam glow, a solid brightness arc with a sun glyph at its end, and a dotted range arc above it.
 * Entrance: torch rises in, beam glows, dots draw left→right, the arc sweeps open, the sun fades in.
 */
@Composable
fun PillFlashlightCard(modifier: Modifier = Modifier) {
    val flashlightOnLabel = stringResource(R.string.w4i_i_flashlight_on)
    val reduced = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    val p = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (reduced) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(reduced) {
        if (reduced) p.snapTo(1f) else p.animateTo(1f, androidx.compose.animation.core.tween(950, easing = androidx.compose.animation.core.LinearEasing))
    }
    // Fractions measured on ref 446894 10.5 s (card 240.5 x 348).
    Canvas(modifier.fillMaxWidth().aspectRatio(241f / 348f).semantics { contentDescription = flashlightOnLabel }) {
        fun phase(start: Float, len: Float) = ((p.value - start) / len).coerceIn(0f, 1f)
        val ease = androidx.compose.animation.core.FastOutSlowInEasing
        val w = size.width; val h = size.height; val cx = w / 2f
        val headY = h * 0.691f
        val brightR = w * 0.160f; val brightC = Offset(cx, h * 0.646f)
        // Beam glow: soft trapezoid from the head up under the brightness arc.
        val beam = ease.transform(phase(0.15f, 0.3f))
        if (beam > 0f) {
            val top = brightC.y - brightR * 0.55f
            drawPath(Path().apply {
                moveTo(cx - w * 0.06f, headY); lineTo(cx - w * 0.15f, top)
                quadraticTo(cx, top - h * 0.015f, cx + w * 0.15f, top); lineTo(cx + w * 0.06f, headY); close()
            }, Brush.verticalGradient(listOf(TorchLavender.copy(alpha = 0.05f * beam), TorchLavender.copy(alpha = 0.22f * beam)), top, headY))
            drawCircle(Brush.radialGradient(listOf(TorchLavender.copy(alpha = 0.16f * beam), Color.Transparent), Offset(cx, headY), w * 0.22f),
                w * 0.22f, Offset(cx, headY))
        }
        // Dotted range arc (chord 0.60 w, sag 0.09 h), drawn in left to right.
        val arcC = Offset(cx, h * 0.621f); val rangeR = w * 0.416f
        for (i in 0..21) {
            val a = phase(0.30f + i * 0.014f, 0.08f)
            if (a <= 0f) continue
            val ang = Math.toRadians(-136.4 + i * (92.8 / 21)).toFloat()
            drawCircle(Color.White.copy(alpha = 0.32f * a), 1.1.dp.toPx(),
                Offset(arcC.x + rangeR * kotlin.math.cos(ang), arcC.y + rangeR * kotlin.math.sin(ang)))
        }
        // Solid brightness arc (chord 59 pt), sweeping open from the centre.
        val sweep = ease.transform(phase(0.45f, 0.4f))
        if (sweep > 0f) {
            val half = 50.4f * sweep
            drawArc(Color.White.copy(alpha = 0.85f), -90f - half, half * 2f, false,
                Offset(brightC.x - brightR, brightC.y - brightR), Size(brightR * 2, brightR * 2),
                style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
        }
        // Sun glyph right of the arc's trailing end (brightness).
        val sun = phase(0.75f, 0.25f)
        if (sun > 0f) {
            val ang = Math.toRadians(-15.0).toFloat()
            val c = Offset(brightC.x + (brightR + 3.5.dp.toPx()) * kotlin.math.cos(ang), brightC.y + (brightR + 3.5.dp.toPx()) * kotlin.math.sin(ang))
            val col = Color.White.copy(alpha = 0.55f * sun); val sw = 1.dp.toPx()
            drawCircle(col, 2.6.dp.toPx(), c, style = Stroke(sw))
            for (k in 0 until 8) {
                val r = Math.toRadians(k * 45.0).toFloat()
                drawLine(col, Offset(c.x + 4.4.dp.toPx() * kotlin.math.cos(r), c.y + 4.4.dp.toPx() * kotlin.math.sin(r)),
                    Offset(c.x + 6.dp.toPx() * kotlin.math.cos(r), c.y + 6.dp.toPx() * kotlin.math.sin(r)), sw, StrokeCap.Round)
            }
        }
        // Torch: light head band + ridged body of the same width, rising in.
        val body = ease.transform(phase(0f, 0.25f))
        val lift = (1f - body) * 8.dp.toPx()
        val bw = w * 0.115f
        val headH = h * 0.0207f
        drawRoundRect(Color(0xFFE2DFFA), Offset(cx - bw / 2f, headY + lift), Size(bw, headH),
            androidx.compose.ui.geometry.CornerRadius(headH / 2f), alpha = body)
        val bTop = h * 0.720f; val bH = h * 0.150f
        val bodyBrush = Brush.verticalGradient(listOf(TorchLavender, TorchLavender.copy(alpha = 0.78f)), bTop, bTop + bH)
        drawRoundRect(bodyBrush, Offset(cx - bw / 2f, bTop + lift), Size(bw, bH),
            androidx.compose.ui.geometry.CornerRadius(bw / 2.4f), alpha = body)
        for (k in 0..2) {
            val y = bTop + lift + bH * (0.14f + k * 0.10f)
            drawLine(Color.Black.copy(alpha = 0.22f * body), Offset(cx - bw * 0.38f, y), Offset(cx + bw * 0.38f, y), 1.dp.toPx(), StrokeCap.Round)
        }
    }
}
