package com.blur.notch.notificationbar.ui.kit

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.motion.rememberBreathing
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.Tone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Illustrated dialog hero: glow, breathing ring, twinkling sparkles, pop-in art and an optional confetti burst. */
@Composable
fun AppHeroArt(
    @DrawableRes art: Int,
    modifier: Modifier = Modifier,
    glow: Color = AppTheme.colors.pro,
    celebrating: Boolean = false,
    burstOnEnter: Boolean = false
) {
    AppHero(modifier = modifier, glow = glow, celebrating = celebrating, burstOnEnter = burstOnEnter) {
        Image(
            painter = painterResource(art),
            contentDescription = null,
            modifier = Modifier.size(AppTheme.size.heroArt)
        )
    }
}

@Composable
fun AppHero(
    modifier: Modifier = Modifier,
    glow: Color = AppTheme.colors.pro,
    celebrating: Boolean = false,
    burstOnEnter: Boolean = false,
    popIn: Boolean = true,
    content: @Composable () -> Unit
) {
    val reduced = LocalReducedMotion.current
    var entered by remember { mutableStateOf(reduced || !popIn) }
    LaunchedEffect(Unit) { entered = true }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
        label = "hero_enter"
    )
    val pop by animateFloatAsState(
        targetValue = if (celebrating && !reduced) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = 380f),
        label = "hero_pop"
    )
    val halo by rememberBreathing(min = 0.92f, max = 1.06f, durationMillis = 2400)
    val clock = if (reduced) 0.25f else {
        val t = rememberInfiniteTransition(label = "hero_sparkles")
        t.animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "hero_clock").value
    }

    val burst = remember { Animatable(0f) }
    LaunchedEffect(celebrating, burstOnEnter) {
        if (reduced || !(celebrating || burstOnEnter)) return@LaunchedEffect
        burst.snapTo(0f)
        burst.animateTo(1f, tween(1600, easing = LinearEasing))
    }
    val confettiColors = listOf(glow, AppTheme.colors.accent, AppTheme.colors.success, Color.White)

    Box(modifier = modifier.size(AppTheme.size.hero), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(glow.copy(alpha = 0.42f * enter), glow.copy(alpha = 0.1f * enter), Color.Transparent),
                    center = center,
                    radius = r * halo
                ),
                radius = r * halo
            )
            drawCircle(glow.copy(alpha = 0.3f * enter), radius = r * 0.74f * halo, style = Stroke(width = 1.5f * density))
            Sparkles.forEach { s ->
                val twinkle = ((sin((clock * s.speed + s.phase) * 2 * PI) + 1) / 2).toFloat()
                val a = twinkle * enter
                if (a > 0.02f) {
                    val angle = (s.angle + clock * 360f * s.drift) * PI.toFloat() / 180f
                    val pos = center + Offset(cos(angle) * r * s.radius, sin(angle) * r * s.radius)
                    drawSparkle(pos, s.size * density * (0.5f + 0.5f * twinkle), Color.White.copy(alpha = a))
                }
            }
            if (burst.value in 0.001f..0.999f) drawConfetti(burst.value, confettiColors)
        }
        Box(
            modifier = Modifier.graphicsLayer {
                val s = (0.6f + 0.4f * enter) * pop
                scaleX = s
                scaleY = s
                alpha = enter.coerceIn(0f, 1f)
                rotationZ = (1f - enter) * -14f
            },
            contentAlignment = Alignment.Center
        ) { content() }
    }
}

/** Status pill, title and supporting line that sit under an [AppHero]. */
@Composable
fun ColumnScope.AppHeroText(
    title: String,
    subtitle: String,
    pill: String? = null,
    pillTone: Tone = Tone.Pro,
    pillDot: Boolean = false
) {
    if (pill != null) {
        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        AppStatusPill(text = pill, tone = pillTone, showDot = pillDot)
    }
    Spacer(modifier = Modifier.height(AppTheme.spacing.md))
    AppText(
        text = title,
        style = AppTheme.typography.h1,
        color = AppTheme.colors.textPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() }
    )
    Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
    AppText(
        text = subtitle,
        style = AppTheme.typography.bodySmall,
        color = AppTheme.colors.textSecondary,
        textAlign = TextAlign.Center
    )
}

private class Sparkle(val angle: Float, val radius: Float, val size: Float, val phase: Float, val speed: Float, val drift: Float)

private val Sparkles = List(14) { i ->
    Sparkle(
        angle = i * 137.5f,
        radius = 0.55f + (i % 4) * 0.12f,
        size = 3f + (i % 3) * 1.6f,
        phase = (i * 0.37f) % 1f,
        speed = 1f + (i % 3),
        drift = if (i % 2 == 0) 0.06f else -0.04f
    )
}

private fun DrawScope.drawSparkle(c: Offset, s: Float, color: Color) {
    val w = s * 0.28f
    val path = Path().apply {
        moveTo(c.x, c.y - s)
        lineTo(c.x + w, c.y - w)
        lineTo(c.x + s, c.y)
        lineTo(c.x + w, c.y + w)
        lineTo(c.x, c.y + s)
        lineTo(c.x - w, c.y + w)
        lineTo(c.x - s, c.y)
        lineTo(c.x - w, c.y - w)
        close()
    }
    drawPath(path, color)
}

private class Piece(val vx: Float, val vy: Float, val spin: Float, val w: Float, val h: Float, val colorIndex: Int)

private val Pieces = List(36) { i ->
    val angle = (-90f + ((i * 47) % 150) - 75f) * PI.toFloat() / 180f
    val speed = 0.9f + (i % 5) * 0.18f
    Piece(
        vx = cos(angle) * speed,
        vy = sin(angle) * speed,
        spin = (if (i % 2 == 0) 1 else -1) * (240f + (i % 4) * 120f),
        w = 5f + (i % 3) * 1.5f,
        h = 2.5f + (i % 2) * 1.5f,
        colorIndex = i % 4
    )
}

// Normalised ballistic burst from the hero centre; fades over the last third.
private fun DrawScope.drawConfetti(t: Float, colors: List<Color>) {
    val reach = size.minDimension * 0.9f
    val gravity = reach * 1.6f
    val alpha = if (t < 0.66f) 1f else (1f - (t - 0.66f) / 0.34f)
    Pieces.forEach { p ->
        val x = center.x + p.vx * reach * t
        val y = center.y + p.vy * reach * t + gravity * t * t
        rotate(degrees = p.spin * t, pivot = Offset(x, y)) {
            drawRect(
                color = colors[p.colorIndex].copy(alpha = alpha.coerceIn(0f, 1f)),
                topLeft = Offset(x - p.w * density / 2, y - p.h * density / 2),
                size = Size(p.w * density, p.h * density)
            )
        }
    }
}
