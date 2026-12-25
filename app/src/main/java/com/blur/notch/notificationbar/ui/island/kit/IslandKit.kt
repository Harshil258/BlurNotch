package com.blur.notch.notificationbar.ui.island.kit

import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun clampedDensity(maxFontScale: Float): androidx.compose.ui.unit.Density {
    val d = androidx.compose.ui.platform.LocalDensity.current
    return androidx.compose.runtime.remember(d, maxFontScale) {
        if (d.fontScale <= maxFontScale) d
        else androidx.compose.ui.unit.Density(d.density, maxFontScale)
    }
}

@Composable
fun compactClampedDensity(): androidx.compose.ui.unit.Density = clampedDensity(IslandLayout.compactMaxFontScale)

/** Compact text clamps at 1.15x; expanded cards honour font scale up to 1.3x and grow in height (#14). */
@Composable
fun CompactFontScaleClamp(enabled: Boolean, content: @Composable () -> Unit) {
    val density = clampedDensity(if (enabled) IslandLayout.compactMaxFontScale else IslandLayout.expandedMaxFontScale)
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides density, content = content)
}

/** #5 Android 16 status-chip fit for one compact wing; pure so every recipe shares one rule. */
object CompactTextFitPolicy {
    enum class Fit { Full, Ellipsize, IconOnly }
    const val ALWAYS_FULL_BELOW = 7

    fun decide(length: Int, fittingChars: Int): Fit = when {
        length < ALWAYS_FULL_BELOW || fittingChars >= length -> Fit.Full
        fittingChars * 2 < length -> Fit.IconOnly
        else -> Fit.Ellipsize
    }
}

/** Compact wing text: full under 7 chars, ellipsized within [maxWidth], or [icon] alone when under half fits. */
@Composable
fun IslandWingText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier,
    maxWidth: Dp = IslandLayout.compactWingMaxWidth,
    icon: (@Composable () -> Unit)? = null,
) {
    if (text.isBlank()) {
        icon?.invoke()
        return
    }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxPx = with(density) { maxWidth.roundToPx() }
    val fit = androidx.compose.runtime.remember(text, style, maxPx, density) {
        val layout = measurer.measure(
            text, style, maxLines = 1, softWrap = false,
            constraints = androidx.compose.ui.unit.Constraints(maxWidth = maxPx), density = density
        )
        val fitting = if (!layout.hasVisualOverflow) text.length
            else layout.getOffsetForPosition(Offset(maxPx.toFloat(), layout.size.height / 2f))
        CompactTextFitPolicy.decide(text.length, fitting)
    }
    when (fit) {
        CompactTextFitPolicy.Fit.Full -> Text(text, style = style, maxLines = 1, softWrap = false, modifier = modifier)
        CompactTextFitPolicy.Fit.Ellipsize -> Text(text, style = style, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, modifier = modifier.widthIn(max = maxWidth))
        CompactTextFitPolicy.Fit.IconOnly -> icon?.invoke()
    }
}

private val appLabelCache = java.util.concurrent.ConcurrentHashMap<String, String>()

@Composable
fun rememberAppLabel(packageName: String?): String? {
    val context = androidx.compose.ui.platform.LocalContext.current
    return androidx.compose.runtime.remember(packageName) {
        packageName?.let { pkg ->
            val key = "$pkg|${java.util.Locale.getDefault()}"
            appLabelCache[key]
                ?: runCatching { context.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() } }.getOrNull()
                    ?.also { appLabelCache[key] = it }
                ?: pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}

@Composable
fun rememberFileBitmap(path: String?): androidx.compose.runtime.State<androidx.compose.ui.graphics.ImageBitmap?> =
    androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, path) {
        value = path?.let {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { android.graphics.BitmapFactory.decodeFile(it)?.asImageBitmap() }.getOrNull()
            }
        }
    }

/** Live Update finished: a green check pops in for 2 s, then [content] (the "Done" value) returns. */
@Composable
fun IslandDoneMorph(done: Boolean, modifier: Modifier = Modifier, size: Dp = IslandLayout.compactTrailingGlyph, content: @Composable () -> Unit) {
    var showCheck by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(done) {
        showCheck = done
        if (done) {
            kotlinx.coroutines.delay(IslandLayout.DONE_CHECK_MS)
            showCheck = false
        }
    }
    val reduced = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    androidx.compose.animation.AnimatedContent(
        targetState = showCheck,
        modifier = modifier,
        transitionSpec = {
            if (reduced) androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150)) togetherWith
                androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150))
            else (androidx.compose.animation.scaleIn(androidx.compose.animation.core.spring(0.6f, 400f), initialScale = 0.4f) +
                androidx.compose.animation.fadeIn()) togetherWith
                (androidx.compose.animation.scaleOut(targetScale = 0.4f) + androidx.compose.animation.fadeOut())
        },
        contentAlignment = Alignment.Center,
        label = "done_morph"
    ) { check ->
        if (check) Box(Modifier.size(size).clip(CircleShape).background(IslandAccent.green), contentAlignment = Alignment.Center) {
            PillIcon(PillGlyph.Check, Color.White, size = size * 0.6f)
        } else content()
    }
}

/**
 * R-20: island content colour on a user background. The chosen text colour is kept only when it reaches
 * WCAG 4.5:1; otherwise white or near-black, whichever contrasts more.
 */
fun islandContentColor(background: Color, requested: Color): Color {
    fun contrast(a: Color, b: Color): Float {
        val la = a.luminance() + 0.05f
        val lb = b.luminance() + 0.05f
        return maxOf(la, lb) / minOf(la, lb)
    }
    if (contrast(requested, background) >= 4.5f) return requested
    val dark = Color.Black
    return if (contrast(Color.White, background) >= contrast(dark, background)) Color.White else dark
}

/** #17 / R-41: the one rim - 1 dp at 25 % of the accent, else white 10 %. Callers apply it to expanded cards and children in dark theme only. */
fun Modifier.islandRim(shape: androidx.compose.ui.graphics.Shape, accent: Color? = null): Modifier =
    (accent?.copy(alpha = 0.25f) ?: Color.White.copy(alpha = 0.1f)).let { color ->
        if (shape is RoundedCornerShape) border(IslandLayout.rimWidth, color, shape)
        else islandPathStroke(IslandLayout.rimWidth, color, shape)
    }

/** Inner stroke of a path shape. foundation's border() rasterises a shell-sized bitmap on the CPU for every new size. */
internal fun Modifier.islandPathStroke(width: Dp, color: Color, shape: androidx.compose.ui.graphics.Shape): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = androidx.compose.ui.graphics.Path().apply { addOutline(outline) }
    val stroke = Stroke(kotlin.math.ceil(width.toPx()).coerceAtLeast(1f) * 2f)
    onDrawWithContent {
        drawContent()
        clipPath(path) { drawPath(path, color, style = stroke) }
    }
}

/** The only accent colours allowed inside the island (D-28). */
object IslandAccent {
    val red = Color(0xFFFF3B30)
    val orange = Color(0xFFFF9F0A)
    val yellow = Color(0xFFFFD60A)
    val green = Color(0xFF30D158)
    val teal = Color(0xFF64D2FF)
    val blue = Color(0xFF0A84FF)
    val indigo = Color(0xFF5E5CE6)
    val purple = Color(0xFFBF5AF2)
    /** The one brand gradient: Pro tile + premium CTA only, so it stays scarce. */
    val premium = Brush.linearGradient(listOf(indigo, purple))
}

enum class IslandButtonStyle { Primary, Tinted, Neutral, Destructive, Premium }

/** The one action button: 34 high inside a 48 touch box, radius 17, 13 SemiBold (D-28/D-41). */
@Composable
fun IslandButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IslandButtonStyle = IslandButtonStyle.Neutral,
    glyph: PillGlyph? = null,
    accent: Color = IslandAccent.blue,
    fillWidth: Boolean = true,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(IslandLayout.actionHeight / 2)
    val content = when (style) {
        IslandButtonStyle.Primary -> Color.Black
        IslandButtonStyle.Tinted -> accent
        IslandButtonStyle.Destructive -> IslandAccent.red
        else -> Color.White
    }
    val fill: Modifier = when (style) {
        IslandButtonStyle.Primary -> Modifier.background(Color.White, shape)
        IslandButtonStyle.Tinted -> Modifier.background(accent.copy(alpha = 0.2f), shape)
        IslandButtonStyle.Neutral -> Modifier.background(Color.White.copy(alpha = 0.12f), shape)
        IslandButtonStyle.Destructive -> Modifier.background(IslandAccent.red.copy(alpha = 0.2f), shape)
        // Brand gradient with a soft white inner highlight (lifts it off the black island).
        IslandButtonStyle.Premium -> Modifier.background(IslandAccent.premium, shape)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)), shape)
    }
    Box(
        modifier
            .heightIn(min = IslandLayout.touchTarget)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center
    ) {
        Row(
            // Min height, not fixed: a 1.3x label grows the pill instead of clipping (R-14).
            (if (fillWidth) Modifier.fillMaxWidth() else Modifier.defaultMinSize(minWidth = IslandLayout.actionMinWidth))
                .heightIn(min = IslandLayout.actionHeight).then(fill).padding(horizontal = IslandLayout.actionHorizontalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            if (glyph != null) PillIcon(glyph = glyph, tint = content, size = 15.dp)
            Text(label, style = IslandType.action.copy(color = content), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** "Not now" / "Maybe later": no fill, subtitle style, 48 touch. */
@Composable
fun IslandTextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.heightIn(min = IslandLayout.touchTarget).clip(RoundedCornerShape(IslandLayout.actionHeight / 2))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = IslandLayout.rowGap * 2),
        contentAlignment = Alignment.Center
    ) { Text(label, style = IslandType.subtitle, maxLines = 1) }
}

/** 18-high capsule label: PRO, LIVE, NEW, 12H LEFT. */
@Composable
fun IslandBadge(text: String, color: Color, modifier: Modifier = Modifier, filled: Brush? = null) {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        // R-13: grows with "99+" and font scale instead of clipping; a single digit stays an 18 dp circle.
        modifier.heightIn(min = IslandLayout.badgeHeight).widthIn(min = IslandLayout.badgeHeight)
            .then(if (filled != null) Modifier.background(filled, shape) else Modifier.background(color.copy(alpha = 0.2f), shape))
            .padding(horizontal = IslandLayout.badgeHorizontalPadding),
        contentAlignment = Alignment.Center
    ) { Text(text, style = IslandType.badge.copy(color = if (filled != null) Color.White else color), maxLines = 1) }
}

/** Leading identity: 40 circle, accent wash, glyph 22 (or the brand gradient with a glow). */
@Composable
fun IslandGlyphTile(glyph: PillGlyph, accent: Color, modifier: Modifier = Modifier, brand: Boolean = false) {
    val shape = CircleShape
    Box(
        modifier.size(IslandLayout.avatar)
            .then(if (brand) Modifier.drawBehind {
                drawCircle(Brush.radialGradient(listOf(IslandAccent.purple.copy(alpha = 0.45f), Color.Transparent), radius = size.minDimension), radius = size.minDimension)
            } else Modifier)
            .clip(shape)
            .background(if (brand) IslandAccent.premium else Brush.linearGradient(listOf(accent.copy(alpha = 0.18f), accent.copy(alpha = 0.18f)))),
        contentAlignment = Alignment.Center
    ) { PillIcon(glyph = glyph, tint = if (brand) Color.White else accent, size = 22.dp) }
}

/**
 * 6-high bar, white 15% track. Android 16 ProgressStyle: [segments] become coloured track sections
 * (dim ahead of the progress, full behind it), [points] dots on the track, [tracker] an icon riding the progress.
 */
@Composable
fun IslandProgressBar(
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier,
    segments: List<com.blur.notch.notificationbar.data.model.LiveProgressSegment> = emptyList(),
    points: List<com.blur.notch.notificationbar.data.model.LiveProgressPoint> = emptyList(),
    tracker: androidx.compose.ui.graphics.ImageBitmap? = null,
) {
    val animated = rememberIslandProgress(progress)
    val height = when {
        tracker != null -> IslandLayout.progressTracker
        points.isNotEmpty() -> IslandLayout.progressPoint
        else -> IslandLayout.progressBar
    }
    Canvas(modifier.fillMaxWidth().height(height)) {
        val p = animated.value.coerceIn(0f, 1f)
        val barH = IslandLayout.progressBar.toPx()
        val top = (size.height - barH) / 2
        val r = CornerRadius(barH / 2, barH / 2)
        val filled = size.width * p
        val max = segments.sumOf { it.length }.takeIf { it > 0 }
        if (max == null) {
            drawRoundRect(Color.White.copy(alpha = 0.15f), Offset(0f, top), Size(size.width, barH), r)
            if (filled > 0f) drawRoundRect(accent, Offset(0f, top), Size(filled, barH), r)
        } else {
            val gap = IslandLayout.progressSegmentGap.toPx()
            var start = 0
            segments.forEach { s ->
                val color = if (s.color != 0) Color(s.color) else accent
                val x0 = size.width * start / max + if (start > 0) gap / 2 else 0f
                start += s.length
                val x1 = size.width * start / max - if (start < max) gap / 2 else 0f
                if (x1 > x0) {
                    drawRoundRect(color.copy(alpha = 0.3f), Offset(x0, top), Size(x1 - x0, barH), r)
                    val fx = filled.coerceIn(x0, x1)
                    if (fx > x0) drawRoundRect(color, Offset(x0, top), Size(fx - x0, barH), r)
                }
            }
        }
        val pointMax = max ?: 100
        val dot = IslandLayout.progressPoint.toPx() / 2
        points.forEach { pt ->
            val x = (size.width * pt.position / pointMax).coerceIn(dot, size.width - dot)
            drawCircle(if (pt.color != 0) Color(pt.color) else Color.White, dot, Offset(x, size.height / 2))
        }
        if (tracker != null) {
            val side = size.height.toInt()
            val x = (filled - side / 2f).coerceIn(0f, size.width - side).toInt()
            drawImage(tracker, dstOffset = androidx.compose.ui.unit.IntOffset(x, 0), dstSize = androidx.compose.ui.unit.IntSize(side, side))
        }
    }
}

/** Ring: 22 compact / 36 expanded, stroke 3, same track as the bar. */
@Composable
fun IslandProgressRing(progress: Float, accent: Color, modifier: Modifier = Modifier, size: Dp = 36.dp) {
    val animated = rememberIslandProgress(progress)
    Canvas(modifier.size(size)) {
        val progress = animated.value
        val stroke = 3.dp.toPx()
        val inset = stroke / 2
        val arc = Size(this.size.width - stroke, this.size.height - stroke)
        drawArc(Color.White.copy(alpha = 0.15f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
        drawArc(accent, -90f, 360f * progress.coerceIn(0f, 1f), false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

/** Value-first perk chip: check + caption, one line. */
@Composable
fun IslandPerk(text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(IslandAccent.green.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            PillIcon(glyph = PillGlyph.Check, tint = IslandAccent.green, size = 9.dp)
        }
        Text(text, style = IslandType.caption.copy(color = Color.White.copy(alpha = 0.8f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One-row system alert pill (ringer, charging, Bluetooth): glyph 22 concentric with the cap, 15 SemiBold label, trailing value. */
@Composable
fun IslandAlertPill(
    label: String,
    modifier: Modifier = Modifier,
    labelColor: Color = Color.White,
    leading: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    endsWithText: Boolean = trailing == null,
) {
    // D-89: glyph + label is the leading wing and the value the trailing one (the label alone when there is no value).
    val labelText = @Composable { Text(label, style = IslandType.compactValue.copy(color = labelColor), maxLines = 1, overflow = TextOverflow.Ellipsis) }
    // D-92: the glyph and the 22 ring sit concentric with the caps; a text end sits 12 in (ref 486215: 12.3).
    val roundInset = com.blur.notch.notificationbar.ui.island.compact.CompactIconPair.concentricInset(22.dp)
    com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(
        modifier.heightIn(min = 36.dp), startInset = roundInset, endInset = if (endsWithText) 12.dp else roundInset,
        leading = {
            Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) { leading() }
            if (trailing != null) {
                Spacer(Modifier.width(IslandLayout.rowGap))
                labelText()
            }
        },
        trailing = {
            if (trailing == null) labelText()
            else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { trailing() }
        },
    )
}

/** Battery value: "NN%" in the accent + 22 ring. */
@Composable
fun IslandBatteryValue(percent: Int, accent: Color) {
    Text("${percent.coerceIn(0, 100)}%", style = IslandType.status.copy(color = accent), maxLines = 1)
    IslandProgressRing(percent / 100f, accent, size = 22.dp)
}

/** T13: progress springs to its target (k109.7, ζ1) but snaps on a jump over 20 % so it never sweeps backwards across the bar. */
@Composable
fun rememberIslandProgress(target: Float): androidx.compose.runtime.State<Float> {
    val clamped = target.coerceIn(0f, 1f)
    val anim = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(clamped) }
    val reduced = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    androidx.compose.runtime.LaunchedEffect(clamped, reduced) {
        if (reduced || kotlin.math.abs(clamped - anim.value) > 0.2f) anim.snapTo(clamped)
        else anim.animateTo(clamped, androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 109.7f))
    }
    return anim.asState()
}

/** T12: tabular digits that roll vertically (k322.3, ζ1); other characters swap in place. */
@Composable
fun IslandRollingText(text: String, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier) {
    val reduced = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    val tabular = style.copy(fontFeatureSettings = "tnum")
    val roll = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 1f, stiffness = 322.3f)
    // R-03: digits never mirror in RTL ("12:34", not "43:21"), and TalkBack reads one value, not characters.
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
    Row(modifier.clearAndSetSemantics { contentDescription = text }, verticalAlignment = Alignment.CenterVertically) {
        text.forEachIndexed { index, ch ->
            // Keyed from the right so a growing number keeps its ones/tens slots.
            androidx.compose.runtime.key(text.length - index) {
                androidx.compose.animation.AnimatedContent(
                    targetState = ch,
                    modifier = Modifier.clipToBounds(),
                    transitionSpec = {
                        if (reduced || !initialState.isDigit() || !targetState.isDigit()) {
                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        } else {
                            androidx.compose.animation.slideInVertically(roll) { -it } togetherWith
                                androidx.compose.animation.slideOutVertically(roll) { it }
                        }
                    },
                    label = "digit_roll"
                ) { c -> Text(c.toString(), style = tabular, maxLines = 1) }
            }
        }
    }
    }
}
