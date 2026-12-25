package com.blur.notch.notificationbar.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import com.blur.notch.notificationbar.ui.island.kit.islandPathStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.style.IslandBorder
import com.blur.notch.notificationbar.data.style.IslandFill
import com.blur.notch.notificationbar.data.style.IslandMaterial
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.data.style.IslandTextWeight
import com.blur.notch.notificationbar.data.style.ResolvedIslandStyle
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout

val LocalIslandStyle = staticCompositionLocalOf { IslandStyleSheet.Default }

@Composable
@ReadOnlyComposable
fun rememberIslandStyle(state: IslandDemoState): ResolvedIslandStyle = LocalIslandStyle.current[state.styleFamily]

private val UnitSize = Size(1f, 1f)

fun ResolvedIslandStyle.fillColors(): List<Color> = when (val f = fill) {
    is IslandFill.Solid -> listOf(Color(f.argb))
    is IslandFill.Gradient -> f.argbs.map(::Color)
}

/** First colour of the fill: solid colour, or the gradient start. */
val ResolvedIslandStyle.fillColor: Color get() = when (val f = fill) {
    is IslandFill.Solid -> Color(f.argb)
    is IslandFill.Gradient -> Color(f.argbs.first())
}

/** Unit-square brush (0..1 on both axes); draw it scaled to the shell so a morph never rebuilds it. */
fun ResolvedIslandStyle.fillBrush(): Brush = when (val f = fill) {
    is IslandFill.Solid -> androidx.compose.ui.graphics.SolidColor(Color(f.argb))
    is IslandFill.Gradient -> {
        val rad = Math.toRadians(f.angle.toDouble())
        val dx = (kotlin.math.cos(rad) / 2).toFloat()
        val dy = (kotlin.math.sin(rad) / 2).toFloat()
        Brush.linearGradient(f.argbs.map(::Color), Offset(0.5f - dx, 0.5f - dy), Offset(0.5f + dx, 0.5f + dy))
    }
}

/** Light fill -> black content, otherwise white: whichever has the higher WCAG contrast on the mean luminance. */
fun ResolvedIslandStyle.contentColor(): Color {
    val colors = fillColors()
    val l = colors.sumOf { it.luminance().toDouble() }.toFloat() / colors.size
    return if (1.05f / (l + 0.05f) >= (l + 0.05f) / 0.05f) Color.White else Color.Black
}

/** Compose objects derived from one resolved style. Build with [rememberIslandStyleVisuals], never per frame. */
@Immutable
class IslandStyleVisuals(val style: ResolvedIslandStyle) {
    val fillColor: Color = style.fillColor
    val gradient: Brush? = (style.fill as? IslandFill.Gradient)?.let { style.fillBrush() }
    val contentColor: Color = style.contentColor()
    val fillAlpha: Float = style.opacity * when (style.material) {
        IslandMaterial.SOLID -> 1f
        IslandMaterial.TINTED -> 0.9f
        IslandMaterial.FROSTED -> 0.84f
    }
    val highlight: Brush? = when (style.material) {
        IslandMaterial.SOLID -> null
        IslandMaterial.TINTED -> Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.10f), 0.5f to Color.Transparent, startY = 0f, endY = 1f)
        IslandMaterial.FROSTED -> Brush.verticalGradient(
            0f to Color.White.copy(alpha = 0.16f), 0.45f to Color.White.copy(alpha = 0.05f), 1f to Color.Transparent,
            startY = 0f, endY = 1f)
    }
    val hairline: Boolean = style.material == IslandMaterial.FROSTED
    val motion: IslandMotionProfile = IslandMotionProfile.of(style.motion, style.motionSpeed)
}

@Composable
fun rememberIslandStyleVisuals(style: ResolvedIslandStyle): IslandStyleVisuals = remember(style) { IslandStyleVisuals(style) }

/** Fill + fake material. [solidColor] is read in draw only, so a colour crossfade never recomposes. */
fun Modifier.islandFill(visuals: IslandStyleVisuals, solidColor: () -> Color, shape: Shape): Modifier {
    val fill = drawBehind {
        val gradient = visuals.gradient
        if (gradient != null) scale(size.width, size.height, pivot = Offset.Zero) {
            drawRect(gradient, size = UnitSize, alpha = visuals.fillAlpha)
        } else drawRect(solidColor(), alpha = visuals.fillAlpha)
        visuals.highlight?.let { scale(size.width, size.height, pivot = Offset.Zero) { drawRect(it, size = UnitSize) } }
    }
    return if (visuals.hairline) fill.islandPathStroke(IslandLayout.hairline, Color.White.copy(alpha = 0.16f), shape) else fill
}

/** User border: static stroke, or a rotating sweep glow whose angle is read in draw only. */
fun Modifier.islandStyleBorder(spec: IslandBorder?, shape: Shape, angle: (() -> Float)?): Modifier {
    if (spec == null) return this
    val color = Color(spec.argb)
    if (angle == null) return this.islandPathStroke(spec.widthDp.dp, color, shape)
    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val strokePx = spec.widthDp.dp.toPx()
        val stroke = Stroke(strokePx)
        val sweep = Brush.sweepGradient(
            listOf(color, color.copy(alpha = 0.15f), color, color.copy(alpha = 0.15f), color), size.center)
        val radius = kotlin.math.hypot(size.width, size.height) / 2f + strokePx
        val bounds = Rect(-strokePx, -strokePx, size.width + strokePx, size.height + strokePx)
        val layerPaint = Paint()
        onDrawWithContent {
            drawContent()
            drawContext.canvas.saveLayer(bounds, layerPaint)
            drawOutline(outline, Color.White, style = stroke)
            rotate(angle(), center) { drawCircle(sweep, radius, center, blendMode = BlendMode.SrcIn) }
            drawContext.canvas.restore()
        }
    }
}

/** Glow angle; frames run only while [active]. Returns null for a static border. */
@Composable
fun rememberIslandBorderAngle(spec: IslandBorder?, active: Boolean): (() -> Float)? {
    if (spec == null || !spec.animated) return null
    val angle = remember { Animatable(0f) }
    LaunchedEffect(active, spec.speed) {
        if (!active) return@LaunchedEffect
        val period = (3_000f / spec.speed.coerceIn(0.5f, 2f)).toInt()
        while (true) {
            angle.snapTo(angle.value % 360f)
            angle.animateTo(angle.value + 360f, tween(period, easing = LinearEasing))
        }
    }
    return remember(angle) { { angle.value } }
}

/**
 * Style text scale through font scale, then the D-86 #14 cap (compact 1.15x, expanded 1.3x). Compact never
 * shrinks, so its 11 sp floor holds.
 */
@Composable
fun IslandStyledTextScale(compact: Boolean, textScale: Float, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    val factor = if (compact) textScale.coerceAtLeast(1f) else textScale
    val scaled = remember(d, factor) { if (factor == 1f) d else Density(d.density, d.fontScale * factor) }
    CompositionLocalProvider(LocalDensity provides scaled) {
        com.blur.notch.notificationbar.ui.island.kit.CompactFontScaleClamp(compact, content)
    }
}

/** Heavier only: Medium keeps each token's own weight, SemiBold adds 100, Bold adds 200 (capped at Bold). */
fun IslandTextWeight.applyTo(weight: FontWeight?): FontWeight? {
    val step = when (this) {
        IslandTextWeight.MEDIUM -> return weight
        IslandTextWeight.SEMIBOLD -> 100
        IslandTextWeight.BOLD -> 200
    }
    return FontWeight(((weight ?: FontWeight.Normal).weight + step).coerceAtMost(FontWeight.Bold.weight))
}
