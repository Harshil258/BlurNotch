package com.blur.notch.notificationbar.ui.components

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.snapshotFlow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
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
import kotlinx.coroutines.launch
import com.blur.notch.notificationbar.data.style.MotionPreset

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

/**
 * One shell spring per direction, no waist. Content fades are placed on the shell spring's own progress
 * so they always line up with the growth, whatever the travel.
 */
object IslandMorphSpec {
    // T-table (ISLAND_ANIMATION_SPECIFICATIONS): T2 k195 ζ0.80, T3 k247 ζ0.90, T4 k247 ζ0.85.
    // D-150: no squeeze before a grow or a swap; pill -> card ~305 ms to 98 % at k300, collapse ~370 ms.
    const val GROW_STIFFNESS = 300f
    const val GROW_DAMPING = 0.95f
    const val GROW_HEIGHT_DAMPING = 0.85f
    const val SHRINK_STIFFNESS = 247f
    /** Width only: about 4 % dip below the target before it settles. */
    const val SHRINK_WIDTH_DAMPING = 0.9f

    /** Old content is gone when the shell is 40 % of the way; the new content is already coming in by then. */
    const val CONTENT_OUT_AT = 0.4f
    /** New content starts at 10 % of the growth and is sharp by 75 %, so the shell never grows empty (D-80). */
    const val CONTENT_IN_FROM = 0.1f
    const val CONTENT_IN_TO = 0.75f
    /** On a shrink the smaller content starts at a quarter of the way, while the old one is still fading. */
    const val SHRINK_CONTENT_HOLD_AT = 0.25f
    const val SHRINK_CONTENT_OUT_MS = 132
    const val SHRINK_CONTENT_IN_MS = 132
    const val MIN_FADE_MS = 50

    const val CONTENT_START_SCALE = 0.95f
    const val CONTENT_START_SLIDE_DP = -6f

    // Near-critical on both axes: the shell travels once and stops, it does not bounce past the card.
    val grow = spring<Float>(dampingRatio = GROW_DAMPING, stiffness = GROW_STIFFNESS)
    val growHeight = spring<Float>(dampingRatio = GROW_HEIGHT_DAMPING, stiffness = 400f)
    /** One pill replacing another: a small width change, no overshoot. */
    val swap = spring<Float>(dampingRatio = 1f, stiffness = 300f)
    const val SWAP_CONTENT_OUT_MS = 90
    const val SWAP_CONTENT_DELAY_MS = 40
    const val SWAP_CONTENT_IN_MS = 160
    const val OPEN_CONTENT_DELAY_MS = 150
    const val OPEN_CONTENT_IN_MS = 130
    /** Reduced motion / battery saver: sizes snap, content crossfades. */
    const val REDUCED_FADE_MS = 150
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

    private class Base(
        val k: Float, val z: Float, val hk: Float, val hz: Float,
        val ck: Float, val cz: Float, val chz: Float, val cornerZ: Float,
    )

    companion object {
        /** Time to 95 % of the width grow, whatever preset and speed the person picked. */
        private const val MIN_SPRING_MS = 242
        private const val MAX_SPRING_MS = 338

        private fun base(preset: MotionPreset): Base = when (preset) {
            MotionPreset.SMOOTH -> Base(IslandMorphSpec.GROW_STIFFNESS, IslandMorphSpec.GROW_DAMPING, 400f, IslandMorphSpec.GROW_HEIGHT_DAMPING,
                IslandMorphSpec.SHRINK_STIFFNESS, IslandMorphSpec.SHRINK_WIDTH_DAMPING, 1f, IslandMorphSpec.GROW_DAMPING)
            MotionPreset.SNAPPY -> Base(270f, 0.9f, 460f, 0.85f, 320f, 0.95f, 1f, 0.95f)
            MotionPreset.CALM -> Base(210f, 1f, 260f, 1f, 180f, 1f, 1f, 1f)
            MotionPreset.BOUNCY -> Base(104f, 0.6f, 170f, 0.55f, 200f, 0.65f, 0.8f, 0.9f)
            MotionPreset.LIQUID -> Base(118f, 0.7f, 190f, 0.5f, 200f, 0.75f, 0.7f, 0.9f)
        }

        val Smooth: IslandMotionProfile = of(MotionPreset.SMOOTH, 1f)

        /** [speed] scales stiffness by speed^2 (time by 1/speed), clamped so the grow stays in 242-338 ms. */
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

/** Where the shell should be. [measured] is false while the size is still a guess for content not laid out yet. */
data class IslandShape(
    val state: IslandDemoState,
    val width: Float,
    val height: Float,
    val corner: Float,
    val smoothing: Float,
    val measured: Boolean = true
)

private const val SHELL_START_LIMIT_MS = 1200L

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

    /** The state the shell is moving to (or standing at); the content waits for it. */
    private var shapeState by mutableStateOf(initialState)
    private var latestShape: IslandShape? = null
    private var specs = ShapeSpecs(IslandMorphSpec.settle, IslandMorphSpec.settle, IslandMorphSpec.settle)

    private class ShapeSpecs(val width: AnimationSpec<Float>, val height: AnimationSpec<Float>, val corner: AnimationSpec<Float>)

    /**
     * Moves the shell to [shape]. Call it in its own coroutine for every new target and never cancel the previous
     * call first: the running spring is then re-aimed with its speed, so a late measurement or a quick second
     * change bends one movement instead of starting another.
     */
    suspend fun shapeTo(shape: IslandShape, profile: IslandMotionProfile, reduceMotion: Boolean) {
        latestShape = shape
        // Building a new card can block one long frame. A spring started before it would find its time already used up
        // and pop to the end, so the shell moves only once the card stands (and has reported its real size).
        if (shape.state != shapeState) {
            repeat(if (shape.measured) 2 else 3) { withFrameNanos { } }
            if (latestShape !== shape) return
        }
        specs = when {
            shape.state != shapeState -> specsFor(shape, profile)
            width.isRunning || height.isRunning -> specs
            else -> ShapeSpecs(IslandMorphSpec.settle, IslandMorphSpec.settle, IslandMorphSpec.settle)
        }
        shapeState = shape.state
        if (reduceMotion) {
            width.snapTo(shape.width)
            height.snapTo(shape.height)
            cornerRadius.snapTo(shape.corner)
            cornerSmoothing.snapTo(shape.smoothing)
            return
        }
        val now = specs
        coroutineScope {
            launch { width.animateTo(shape.width, now.width) }
            launch { height.animateTo(shape.height, now.height) }
            launch { cornerRadius.animateTo(shape.corner, now.corner) }
            launch { cornerSmoothing.animateTo(shape.smoothing, now.corner) }
        }
    }

    private fun specsFor(shape: IslandShape, profile: IslandMotionProfile): ShapeSpecs = when {
        shape.state.isLargeRinger() -> ShapeSpecs(IslandMorphSpec.largeAlertGrow, IslandMorphSpec.largeAlertGrow, profile.corner)
        shape.state.contentTier() == 0 && shapeState.contentTier() == 0 ->
            ShapeSpecs(IslandMorphSpec.swap, IslandMorphSpec.swap, IslandMorphSpec.swap)
        shape.width * shape.height > width.value * height.value -> ShapeSpecs(profile.grow, profile.growHeight, profile.corner)
        else -> ShapeSpecs(profile.collapse, profile.collapseHeight, profile.collapseHeight)
    }

    /**
     * Cross-fades to the content of [to]; both layers overlap, so the shell is never empty. A new call takes over
     * from whatever is visible at that moment.
     */
    suspend fun showContent(to: IslandDemoState, profile: IslandMotionProfile, reduceMotion: Boolean) {
        val from = renderState
        if (from != to) {
            // Going back to content that is still leaving: it goes on from the alpha it has now.
            val visible = if (underState == to) underAlpha.value else 0f
            underAlpha.snapTo(content.value)
            underState = from
            renderState = to
            content.snapTo(visible)
            // The content starts with the shell, never before it: on a slow first opening a small card showed inside the
            // still closed pill. The limit only covers a shell that has nothing to do.
            withTimeoutOrNull(SHELL_START_LIMIT_MS) { snapshotFlow { shapeState }.first { it == to } }
        }
        val swap = from.contentTier() == 0 && to.contentTier() == 0
        val shrinking = from.contentTier() > to.contentTier()
        val outMs: Int
        val inDelayMs: Int
        val inMs: Int
        when {
            reduceMotion -> { outMs = IslandMorphSpec.REDUCED_FADE_MS; inDelayMs = 0; inMs = IslandMorphSpec.REDUCED_FADE_MS }
            // Out of the empty island nothing is covered up: let the pill open first, or the text shows cut off at its edge.
            swap && from.isEmptyIsland() -> { outMs = IslandMorphSpec.SWAP_CONTENT_OUT_MS; inDelayMs = IslandMorphSpec.OPEN_CONTENT_DELAY_MS; inMs = IslandMorphSpec.OPEN_CONTENT_IN_MS }
            swap -> { outMs = IslandMorphSpec.SWAP_CONTENT_OUT_MS; inDelayMs = IslandMorphSpec.SWAP_CONTENT_DELAY_MS; inMs = IslandMorphSpec.SWAP_CONTENT_IN_MS }
            shrinking -> { outMs = IslandMorphSpec.SHRINK_CONTENT_OUT_MS; inDelayMs = IslandMorphSpec.shrinkContentDelayMs; inMs = IslandMorphSpec.SHRINK_CONTENT_IN_MS }
            else -> {
                outMs = profile.timeToMs(IslandMorphSpec.CONTENT_OUT_AT).coerceAtLeast(IslandMorphSpec.MIN_FADE_MS)
                inDelayMs = profile.timeToMs(IslandMorphSpec.CONTENT_IN_FROM)
                inMs = (profile.timeToMs(IslandMorphSpec.CONTENT_IN_TO) - inDelayMs).coerceAtLeast(IslandMorphSpec.MIN_FADE_MS)
            }
        }
        coroutineScope {
            launch {
                underAlpha.animateTo(0f, tween(outMs, easing = FastOutSlowInEasing))
                underState = null
            }
            // The wait is part of the tween, so both fades start on the same frame.
            content.animateTo(1f, tween(inMs, delayMillis = if (from != to) inDelayMs else 0, easing = LinearOutSlowInEasing))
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
