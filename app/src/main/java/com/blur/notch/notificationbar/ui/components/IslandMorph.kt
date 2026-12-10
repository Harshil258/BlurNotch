package com.blur.notch.notificationbar.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.blur.notch.notificationbar.data.style.MotionPreset

/**
 * Shape choreography tuned for authentic system Blur notch notification bar fluidity:
 * continuous momentum, slight height lag for organic bloom, and calm gentle bounce.
 */
enum class IslandMorphKind { Snap, Direct, ViaWaist, Collapse }

/** Compact/expanded variants of one activity share a domain; e.g. TimerCompact ↔ TimerExpanded. */
internal fun IslandDemoState.morphDomain(): String =
    name.removeSuffix("Compact").removeSuffix("Expanded").removeSuffix("Banner")

internal fun IslandDemoState.isLargeRinger(): Boolean =
    this == IslandDemoState.SilentModeLarge || this == IslandDemoState.NormalModeLarge || this == IslandDemoState.VibrateModeLarge

internal fun IslandDemoState.isFixedHeightPill(): Boolean = layoutPolicy.fixedHeight

internal fun IslandDemoState.isPillMeasured(): Boolean = layoutPolicy.measured

internal fun IslandDemoState.usesIslandScaffold(): Boolean = layoutPolicy.scaffold

internal fun IslandDemoState.isEmptyIsland(): Boolean =
    this == IslandDemoState.Idle || this == IslandDemoState.Minimal

/** 0 = pill (idle, compact, fixed-height alerts). 1 = expanded card. Cross-fades only happen between tiers. */
internal fun IslandDemoState.contentTier(): Int =
    if (isEmptyIsland() || isCompactPresentation() || isFixedHeightPill()) 0 else 1

fun planIslandMorph(
    from: IslandDemoState,
    to: IslandDemoState,
    fromArea: Float,
    toArea: Float,
    reduceMotion: Boolean
): IslandMorphKind = when {
    reduceMotion -> IslandMorphKind.Snap
    from == to -> IslandMorphKind.Direct
    from.isEmptyIsland() -> IslandMorphKind.Direct
    to.isEmptyIsland() -> IslandMorphKind.Collapse
    // Expanded activity settling back into its own compact form shrinks monotonically (v2 8.23–8.97s).
    from.morphDomain() == to.morphDomain() && toArea < fromArea -> IslandMorphKind.Direct
    else -> IslandMorphKind.ViaWaist
}

/**
 * One shell spring per direction, no waist. Content fades are placed on the shell spring's own progress
 * so they always line up with the growth, whatever the travel.
 */
object IslandMorphSpec {
    // T-table (ISLAND_ANIMATION_SPECIFICATIONS): T2 k195 ζ0.80, T3 k247 ζ0.90, T4 k247 ζ0.85.
    // D-86 #13 / R-04: pill -> card is <= 450 ms (110 waist + ~305 ms to 98 % at k300), collapse ~370 ms.
    const val GROW_STIFFNESS = 300f
    const val GROW_DAMPING = 0.95f
    const val GROW_HEIGHT_DAMPING = 0.85f
    const val SHRINK_STIFFNESS = 247f
    /** Width only: about 4 % dip below the target before it settles. */
    const val SHRINK_WIDTH_DAMPING = 0.9f

    /** Old content is gone when the shell is a quarter of the way. */
    const val CONTENT_OUT_AT = 0.25f
    /** New content starts at 10 % of the growth and is sharp by 75 %, so the shell never grows empty (D-80). */
    const val CONTENT_IN_FROM = 0.1f
    const val CONTENT_IN_TO = 0.75f
    /** After a shrink, the smaller content waits until the width is almost home. */
    const val SHRINK_CONTENT_HOLD_AT = 0.5f
    const val SHRINK_CONTENT_OUT_MS = 132
    const val SHRINK_CONTENT_IN_MS = 132
    const val MIN_FADE_MS = 50

    const val CONTENT_START_SCALE = 0.95f
    const val CONTENT_START_SLIDE_DP = -6f

    // Width near-critical (ζ0.95, <=1% overshoot), height leads (k400 ζ0.72).
    val grow = spring<Float>(dampingRatio = GROW_DAMPING, stiffness = GROW_STIFFNESS)
    val growHeight = spring<Float>(dampingRatio = 0.72f, stiffness = 400f) // ref 439310: ~4 % height overshoot
    /** Anticipation: width squeezes to 0.78x before a grow out of a pill (ref 168 -> 132pt in ~170 ms). */
    const val WAIST_RATIO = 0.78f
    const val WAIST_MS = 110
    /** Collapse to idle: width dives to the waist (160 ms) then reflates k320 ζ0.8. */
    const val COLLAPSE_DIVE_MS = 160
    /** Reduced motion / battery saver: sizes snap, content crossfades. */
    const val REDUCED_FADE_MS = 150
    /** Ref: outgoing content is gone in the first waist frame; incoming sharpens from blur at 65-85 % of the width grow. */
    const val WAIST_CONTENT_OUT_MS = 40
    const val WAIST_CONTENT_IN_FROM = 0.35f
    const val WAIST_CONTENT_IN_TO = 0.85f
    /** Pill -> card (ref timer 439310): card content is already there, blurred, at ~45 % and sharp by ~92 %. */
    const val CARD_CONTENT_IN_FROM = 0.3f
    const val CARD_CONTENT_IN_TO = 0.92f
    val reflate = spring<Float>(dampingRatio = 0.8f, stiffness = 320f)
    val collapse = spring<Float>(dampingRatio = SHRINK_WIDTH_DAMPING, stiffness = SHRINK_STIFFNESS)
    val collapseHeight = spring<Float>(dampingRatio = 1f, stiffness = SHRINK_STIFFNESS)
    val corner = spring<Float>(dampingRatio = GROW_DAMPING, stiffness = GROW_STIFFNESS)
    val settle = spring<Float>(dampingRatio = 1f, stiffness = 900f)
    /** Large ringer keeps its measured, livelier overshoot. */
    val largeAlertGrow = spring<Float>(dampingRatio = 0.56f, stiffness = 300f)

    /** First millisecond at which a unit spring starting at rest has covered [fraction] of its travel. */
    fun springTimeToProgressMs(stiffness: Float, damping: Float, fraction: Float): Int {
        val target = fraction.coerceIn(0f, 0.995f).toDouble()
        if (target <= 0.0) return 0
        val w = kotlin.math.sqrt(stiffness.toDouble())
        val z = damping.toDouble().coerceIn(0.05, 1.0)
        for (ms in 0 until 3000) {
            val t = ms / 1000.0
            val x = if (z >= 0.999) {
                1.0 - (1.0 + w * t) * kotlin.math.exp(-w * t)
            } else {
                val wd = w * kotlin.math.sqrt(1.0 - z * z)
                1.0 - kotlin.math.exp(-z * w * t) * (kotlin.math.cos(wd * t) + (z * w / wd) * kotlin.math.sin(wd * t))
            }
            if (x >= target) return ms
        }
        return 3000
    }

    val contentOutMs: Int get() =
        springTimeToProgressMs(GROW_STIFFNESS, GROW_DAMPING, CONTENT_OUT_AT).coerceAtLeast(MIN_FADE_MS)
    val contentInDelayMs: Int get() = springTimeToProgressMs(GROW_STIFFNESS, GROW_DAMPING, CONTENT_IN_FROM)
    val contentInMs: Int get() =
        (springTimeToProgressMs(GROW_STIFFNESS, GROW_DAMPING, CONTENT_IN_TO) - contentInDelayMs).coerceAtLeast(MIN_FADE_MS)
    val shrinkContentDelayMs: Int get() =
        springTimeToProgressMs(SHRINK_STIFFNESS, SHRINK_WIDTH_DAMPING, SHRINK_CONTENT_HOLD_AT)
}

/** Morph springs for one [MotionPreset]; SMOOTH is exactly [IslandMorphSpec]. Built once per style change. */
@androidx.compose.runtime.Immutable
class IslandMotionProfile private constructor(
    val growStiffness: Float,
    val growDamping: Float,
    val grow: SpringSpec<Float>,
    val growHeight: SpringSpec<Float>,
    val collapse: SpringSpec<Float>,
    val collapseHeight: SpringSpec<Float>,
    val corner: SpringSpec<Float>,
) {
    fun timeToMs(fraction: Float): Int = IslandMorphSpec.springTimeToProgressMs(growStiffness, growDamping, fraction)

    /** Waist + 95 % of the width grow: the D-86 #13 compact -> expanded time. */
    val growMs: Int get() = IslandMorphSpec.WAIST_MS + timeToMs(0.95f)

    private class Base(
        val k: Float, val z: Float, val hk: Float, val hz: Float,
        val ck: Float, val cz: Float, val chz: Float, val cornerZ: Float,
    )

    companion object {
        const val MIN_GROW_MS = 350
        const val MAX_GROW_MS = 450
        // One spring frame of margin on each side so integer-ms rounding never leaves the band.
        private const val MIN_SPRING_MS = MIN_GROW_MS - IslandMorphSpec.WAIST_MS + 2
        private const val MAX_SPRING_MS = MAX_GROW_MS - IslandMorphSpec.WAIST_MS - 2

        private fun base(preset: MotionPreset): Base = when (preset) {
            MotionPreset.SMOOTH -> Base(IslandMorphSpec.GROW_STIFFNESS, IslandMorphSpec.GROW_DAMPING, 400f, 0.72f,
                IslandMorphSpec.SHRINK_STIFFNESS, IslandMorphSpec.SHRINK_WIDTH_DAMPING, 1f, IslandMorphSpec.GROW_DAMPING)
            MotionPreset.SNAPPY -> Base(270f, 0.9f, 460f, 0.85f, 320f, 0.95f, 1f, 0.95f)
            MotionPreset.CALM -> Base(210f, 1f, 260f, 1f, 180f, 1f, 1f, 1f)
            MotionPreset.BOUNCY -> Base(104f, 0.6f, 170f, 0.55f, 200f, 0.65f, 0.8f, 0.9f)
            MotionPreset.LIQUID -> Base(118f, 0.7f, 190f, 0.5f, 200f, 0.75f, 0.7f, 0.9f)
        }

        val Smooth: IslandMotionProfile = of(MotionPreset.SMOOTH, 1f)

        /** [speed] scales stiffness by speed^2 (time by 1/speed), clamped so the grow stays in 350-450 ms. */
        fun of(preset: MotionPreset, speed: Float): IslandMotionProfile {
            val b = base(preset)
            val t0 = IslandMorphSpec.springTimeToProgressMs(b.k, b.z, 0.95f).coerceAtLeast(1).toFloat()
            val lo = (t0 / MAX_SPRING_MS) * (t0 / MAX_SPRING_MS)
            val hi = (t0 / MIN_SPRING_MS) * (t0 / MIN_SPRING_MS)
            val s = speed.coerceIn(0.5f, 2f)
            val f = if (preset == MotionPreset.SMOOTH && s == 1f) 1f else (s * s).coerceIn(minOf(lo, hi), maxOf(lo, hi))
            return IslandMotionProfile(
                growStiffness = b.k * f,
                growDamping = b.z,
                grow = spring(dampingRatio = b.z, stiffness = b.k * f),
                growHeight = spring(dampingRatio = b.hz, stiffness = b.hk * f),
                collapse = spring(dampingRatio = b.cz, stiffness = b.ck * f),
                collapseHeight = spring(dampingRatio = b.chz, stiffness = b.ck * f),
                corner = spring(dampingRatio = b.cornerZ, stiffness = b.k * f),
            )
        }
    }
}

@Stable
class IslandMorphController(
    initialState: IslandDemoState,
    initialWidth: Float,
    initialHeight: Float,
    initialCornerRadius: Float = initialHeight / 2f,
    initialCornerSmoothing: Float = IslandFamilyGeometry.cornerSmoothing(initialState),
    initialTopOffset: Float = 0f
) {
    val width = Animatable(initialWidth)
    val height = Animatable(initialHeight)
    val cornerRadius = Animatable(initialCornerRadius)
    val cornerSmoothing = Animatable(initialCornerSmoothing)
    val topOffset = Animatable(initialTopOffset)
    /** 1 = content fully visible; drives alpha, scale, and gentle blur in the draw phase. */
    val content = Animatable(1f)
    /** Previous content, drawn under the incoming layer until its fade finishes. The shell is never empty. */
    var underState by mutableStateOf<IslandDemoState?>(null)
        private set
    val underAlpha = Animatable(0f)
    /** Incoming content. On a pill/card change it is composed immediately and faded in over the outgoing layer. */
    var renderState by mutableStateOf(initialState)
        private set
    var current = initialState
        private set

    suspend fun morph(
        to: IslandDemoState,
        kind: IslandMorphKind,
        targetWidth: Float,
        targetHeight: Float,
        waistWidth: Float,
        pillHeight: Float,
        profile: IslandMotionProfile = IslandMotionProfile.Smooth,
        grow: androidx.compose.animation.core.AnimationSpec<Float> = profile.grow,
        targetCornerRadius: Float = targetHeight / 2f,
        targetCornerSmoothing: Float = IslandFamilyGeometry.cornerSmoothing(to),
        targetTopOffset: Float = 0f,
        // Read after the incoming layer is composed, so the shell grows straight to the measured height.
        measuredHeight: () -> Float = { targetHeight }
    ) = try {
        morphInternal(to, kind, targetWidth, targetHeight, waistWidth, profile, grow, targetCornerRadius, targetCornerSmoothing, targetTopOffset, measuredHeight)
    } catch (e: kotlinx.coroutines.CancellationException) {
        // A morph cancelled while content was hidden (waist / fade-in) must not leave a blank shell.
        kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
            if (kind == IslandMorphKind.Snap) {
                underState = null
                underAlpha.snapTo(0f)
            }
            if (underState == null && content.value < 1f) content.snapTo(1f)
        }
        throw e
    }

    private suspend fun morphInternal(
        to: IslandDemoState,
        kind: IslandMorphKind,
        targetWidth: Float,
        targetHeight: Float,
        waistWidth: Float,
        profile: IslandMotionProfile,
        grow: androidx.compose.animation.core.AnimationSpec<Float>,
        targetCornerRadius: Float,
        targetCornerSmoothing: Float,
        targetTopOffset: Float,
        measuredHeight: () -> Float
    ) {
        current = to
        if (kind == IslandMorphKind.Snap) {
            val previous = renderState
            width.snapTo(targetWidth)
            height.snapTo(targetHeight)
            cornerRadius.snapTo(targetCornerRadius)
            cornerSmoothing.snapTo(targetCornerSmoothing)
            topOffset.snapTo(targetTopOffset)
            if (previous == to) {
                underState = null
                underAlpha.snapTo(0f)
                content.snapTo(1f)
                return
            }
            underState = previous
            underAlpha.snapTo(1f)
            renderState = to
            content.snapTo(0f)
            coroutineScope {
                launch { underAlpha.animateTo(0f, tween(IslandMorphSpec.REDUCED_FADE_MS)) }
                content.animateTo(1f, tween(IslandMorphSpec.REDUCED_FADE_MS))
            }
            underState = null
            return
        }
        // A pill/card change keeps both layers. The incoming layer is composed while the shell is still the
        // old size, then the shell springs. Incoming content is never held at alpha 0: that empty black shell is the blink.
        val from = renderState
        val shrinking = kind == IslandMorphKind.Collapse ||
            targetWidth * targetHeight < width.value * height.value
        val crossTier = from != to && from.contentTier() != to.contentTier()
        val waisted = !shrinking && from != to && from.contentTier() == 0 && grow !== IslandMorphSpec.largeAlertGrow
        if (crossTier && !shrinking) {
            if (waisted) content.snapTo(0f)
            underState = from
            underAlpha.snapTo(1f)
            renderState = to
            if (!waisted) content.snapTo(1f)
            withFrameNanos { }
            withFrameNanos { }
            withFrameNanos { }
        }
        val targetHeight = if (crossTier && !shrinking) measuredHeight() else targetHeight
        if (waisted) {
            coroutineScope {
                launch { content.animateTo(0f, tween(IslandMorphSpec.WAIST_CONTENT_OUT_MS)) }
                launch { underAlpha.animateTo(0f, tween(IslandMorphSpec.WAIST_CONTENT_OUT_MS)) }
                width.animateTo(width.value * IslandMorphSpec.WAIST_RATIO, tween(IslandMorphSpec.WAIST_MS, easing = FastOutSlowInEasing))
            }
            underState = null
            renderState = to
        }
        coroutineScope {
            if (shrinking && to.isEmptyIsland()) {
                launch {
                    width.animateTo(minOf(waistWidth, targetWidth * 0.85f), tween(IslandMorphSpec.COLLAPSE_DIVE_MS, easing = FastOutSlowInEasing))
                    width.animateTo(targetWidth, IslandMorphSpec.reflate)
                }
                launch { height.animateTo(targetHeight, profile.collapseHeight) }
                launch { cornerRadius.animateTo(targetCornerRadius, profile.collapseHeight) }
                launch { cornerSmoothing.animateTo(targetCornerSmoothing, profile.collapseHeight) }
            } else if (shrinking) {
                launch { width.animateTo(targetWidth, profile.collapse) }
                launch { height.animateTo(targetHeight, profile.collapseHeight) }
                launch { cornerRadius.animateTo(targetCornerRadius, profile.collapseHeight) }
                launch { cornerSmoothing.animateTo(targetCornerSmoothing, profile.collapseHeight) }
            } else {
                val heightGrow = if (grow === profile.grow) profile.growHeight else grow
                launch { width.animateTo(targetWidth, grow) }
                launch { height.animateTo(targetHeight, heightGrow) }
                launch { cornerRadius.animateTo(targetCornerRadius, profile.corner) }
                launch { cornerSmoothing.animateTo(targetCornerSmoothing, profile.corner) }
            }
            if (waisted) {
                val inFrom = profile.timeToMs(if (crossTier) IslandMorphSpec.CARD_CONTENT_IN_FROM else IslandMorphSpec.WAIST_CONTENT_IN_FROM)
                val inTo = profile.timeToMs(if (crossTier) IslandMorphSpec.CARD_CONTENT_IN_TO else IslandMorphSpec.WAIST_CONTENT_IN_TO)
                delay(inFrom.toLong())
                content.animateTo(1f, tween((inTo - inFrom).coerceAtLeast(IslandMorphSpec.MIN_FADE_MS), easing = LinearOutSlowInEasing))
                return@coroutineScope
            }
            if (!crossTier) {
                underState = null
                underAlpha.snapTo(0f)
                if (from != to) renderState = to
                if (content.value < 1f) content.snapTo(1f)
                return@coroutineScope
            }
            if (!shrinking) {
                launch {
                    underAlpha.animateTo(0f, tween(profile.timeToMs(IslandMorphSpec.CONTENT_OUT_AT).coerceAtLeast(IslandMorphSpec.MIN_FADE_MS),
                        easing = FastOutSlowInEasing))
                    if (underState == from) underState = null
                }
                return@coroutineScope
            }
            underState = from
            underAlpha.snapTo(1f)
            renderState = to
            content.snapTo(0f)
            launch {
                underAlpha.animateTo(0f, tween(IslandMorphSpec.SHRINK_CONTENT_OUT_MS, easing = FastOutSlowInEasing))
                if (underState == from) underState = null
            }
            val inAtMs = IslandMorphSpec.shrinkContentDelayMs
            if (inAtMs > 0) delay(inAtMs.toLong())
            content.animateTo(1f, tween(IslandMorphSpec.SHRINK_CONTENT_IN_MS, easing = LinearOutSlowInEasing))
        }
    }

    /** Follows late size changes of the same state (measured content height, text width). */
    suspend fun follow(
        targetWidth: Float,
        targetHeight: Float,
        reduceMotion: Boolean,
        targetCornerRadius: Float = targetHeight / 2f,
        targetCornerSmoothing: Float = IslandFamilyGeometry.cornerSmoothing(current),
        targetTopOffset: Float = topOffset.targetValue
    ) = coroutineScope {
        if (reduceMotion) {
            width.snapTo(targetWidth)
            height.snapTo(targetHeight)
            cornerRadius.snapTo(targetCornerRadius)
            cornerSmoothing.snapTo(targetCornerSmoothing)
        } else {
            launch { width.animateTo(targetWidth, IslandMorphSpec.settle) }
            launch { height.animateTo(targetHeight, IslandMorphSpec.settle) }
            launch { cornerRadius.animateTo(targetCornerRadius, IslandMorphSpec.settle) }
            launch { cornerSmoothing.animateTo(targetCornerSmoothing, IslandMorphSpec.settle) }
        }
    }
}

/**
 * Metaball neck between the main pill and the detached bubble (v2 2.40–2.45 s). [progress] 0 = attached,
 * 1 = free: the waist pinches from the full pill height to nothing, snapping free at 85 %.
 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIslandBudNeck(progress: Float, color: androidx.compose.ui.graphics.Color) {
    if (progress >= 0.85f || size.width <= 0f) return
    val h = size.height
    val waist = h * 0.5f * (1f - progress / 0.85f)
    val mid = size.width / 2f
    val cy = h / 2f
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(0f, 0f)
        cubicTo(mid * 0.6f, 0f, mid * 0.45f, cy - waist, mid, cy - waist)
        cubicTo(mid + (size.width - mid) * 0.55f, cy - waist, mid + (size.width - mid) * 0.4f, 0f, size.width, 0f)
        lineTo(size.width, h)
        cubicTo(mid + (size.width - mid) * 0.4f, h, mid + (size.width - mid) * 0.55f, cy + waist, mid, cy + waist)
        cubicTo(mid * 0.45f, cy + waist, mid * 0.6f, h, 0f, h)
        close()
    }
    drawPath(path, color)
}
