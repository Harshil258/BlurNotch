package com.blur.notch.notificationbar.ui.navigation

import androidx.compose.ui.input.pointer.PointerEventPass
import com.blur.notch.notificationbar.ui.kit.AppBackground
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.foundation.background
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/** True for a page kept composed under the page on top: gate its BackHandlers with it. */
val LocalIsKeptWarmBehindChild = compositionLocalOf { false }

object NavMotion {
    const val PUSH_MS = 320
    const val POP_MS = 250
    const val PARALLAX_FRACTION = 0.25f
    const val UNDER_DIM = 0.2f
    const val BACK_CARD_SCALE = 0.9f
    const val BACK_CARD_MS = 36
    val BackCardRadius = 32.dp
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    fun backgroundParallax(fullWidth: Int): Int = -(fullWidth * PARALLAX_FRACTION).toInt()
    fun backCardScale(fraction: Float): Float = lerp(1f, BACK_CARD_SCALE, fraction)
}

/** The top page over the page below it (kept composed); push, pop and the predictive back gesture are drawn here. */
class StackSceneStrategy<T : Any> : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val top = entries.lastOrNull() ?: return null
        return StackScene(
            // Nav3 pops until the stack matches this, so it is the stack after one pop even though the parent is drawn.
            previousEntries = entries.dropLast(1),
            parent = entries.getOrNull(entries.size - 2),
            top = top,
        )
    }
}

data class StackScene<T : Any>(
    override val previousEntries: List<NavEntry<T>>,
    val parent: NavEntry<T>?,
    val top: NavEntry<T>,
) : Scene<T> {
    // One shared key keeps NavDisplay's own transition out of the way; the composition moves with it.
    override val key: Any = "scene:stack"
    override val entries: List<NavEntry<T>> = listOfNotNull(parent, top)
    override val content: @Composable () -> Unit = { StackContent(parent, top) }
}

private const val RELEASE_SETTLE_FRAMES = 6
private const val FRAME_STEP_MAX_NS = 20_000_000L
private const val BACK_DRAG_SHIFT = 0.1f
private const val BACK_RELEASE_MS = 300
// Pixel Settings reaches the full 90 % card about a third into the drag.
private const val BACK_FULL_CARD_PROGRESS = 0.35f

private enum class Role { Under, Top, Exit }

// Frame-stepped: the heavy first frames of a page change would otherwise eat most of the tween.
private suspend fun Animatable<Float, *>.stepTo(from: Float, to: Float, ms: Int, easing: Easing) {
    snapTo(from)
    val total = ms * 1_000_000L
    var elapsed = 0L
    var last = withFrameNanos { it }
    var frame = 0
    while (elapsed < total) {
        val now = withFrameNanos { it }
        elapsed += if (frame++ < 2) (now - last).coerceAtMost(FRAME_STEP_MAX_NS) else now - last
        last = now
        snapTo(from + (to - from) * easing.transform((elapsed.toFloat() / total).coerceAtMost(1f)))
    }
}

/** [consume]: the page is leaving, so a quick second tap must not press its buttons either. */
private fun Modifier.absorbPointerInput(consume: Boolean): Modifier = pointerInput(consume) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(if (consume) PointerEventPass.Initial else PointerEventPass.Main)
            if (consume) event.changes.forEach { it.consume() }
        }
    }
}

@Composable
private fun <T : Any> StackContent(sceneParent: NavEntry<T>?, sceneTop: NavEntry<T>) {
    val reduceMotion = LocalReducedMotion.current
    val gestureState = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher?.transitionState
        ?.collectAsState()
    val inProgress = gestureState?.value is NavigationEventTransitionState.InProgress

    var shownTop by remember { mutableStateOf(sceneTop) }
    var shownParentKey by remember { mutableStateOf(sceneParent?.contentKey) }
    // While a swipe is held Nav3 already hands over the scene it would pop to; keep drawing the page being
    // swiped on top of it until the release commits (scene stays popped) or cancels (the page comes back).
    var held by remember { mutableStateOf<NavEntry<T>?>(null) }
    if (held == null && inProgress && sceneTop.contentKey != shownTop.contentKey &&
        sceneTop.contentKey == shownParentKey
    ) held = shownTop
    held?.let { if (sceneTop.contentKey == it.contentKey) held = null }
    val heldTop = held
    val parent = if (heldTop != null) sceneTop else sceneParent
    val top = heldTop ?: sceneTop

    val gesture = (gestureState?.value as? NavigationEventTransitionState.InProgress)
        ?.takeIf { parent != null && !reduceMotion }
    val dragging = gesture != null
    var backProgress by remember { mutableFloatStateOf(0f) }
    // After a pop the card pose resets at once, or the page now on top would shrink for a moment.
    var settle by remember { mutableStateOf(false) }
    if (gesture != null) { backProgress = gesture.latestEvent.progress; settle = false }

    // A push (old top is now the parent) slides the new page in; a pop (new top was the parent) glides the
    // old page out; anything else is a replace and just shows.
    var exiting by remember { mutableStateOf<NavEntry<T>?>(null) }
    var pushSeq by remember { mutableIntStateOf(0) }
    var popSeq by remember { mutableIntStateOf(0) }
    var popFrom by remember { mutableFloatStateOf(0f) }
    val followAnimated by animateFloatAsState(
        targetValue = backProgress,
        animationSpec = if (dragging || settle) snap() else tween(NavMotion.POP_MS),
        label = "backFollow",
    )
    val follow = if (settle) 0f else followAnimated
    if (top.contentKey != shownTop.contentKey) {
        when {
            reduceMotion -> { exiting = null; backProgress = 0f }
            parent?.contentKey == shownTop.contentKey -> { exiting = null; backProgress = 0f; pushSeq++ }
            top.contentKey == shownParentKey -> { exiting = shownTop; popFrom = follow * BACK_DRAG_SHIFT; popSeq++ }
            else -> { exiting = null; backProgress = 0f }
        }
    }
    if (heldTop == null) {
        shownTop = top
        shownParentKey = parent?.contentKey
    }

    // Release and pop arrive a frame apart: only a gesture that ends with no pop was cancelled.
    val currentPopSeq by rememberUpdatedState(popSeq)
    LaunchedEffect(dragging) {
        if (dragging || backProgress == 0f) return@LaunchedEffect
        val seq = currentPopSeq
        var frames = 0
        while (held != null && frames < RELEASE_SETTLE_FRAMES) { withFrameNanos { }; frames++ }
        if (held != null) held = null
        withFrameNanos { }
        withFrameNanos { }
        if (currentPopSeq == seq) backProgress = 0f
    }
    val cardAnimated by animateFloatAsState(
        targetValue = FastOutSlowInEasing.transform((backProgress / BACK_FULL_CARD_PROGRESS).coerceIn(0f, 1f)),
        animationSpec = if (dragging || settle) snap() else tween(NavMotion.BACK_CARD_MS),
        label = "backCard",
    )
    val card = if (settle) 0f else cardAnimated

    val slide = remember { Animatable(0f) }
    var slideArmed by remember { mutableIntStateOf(0) }
    LaunchedEffect(pushSeq) {
        if (pushSeq == 0) return@LaunchedEffect
        slide.snapTo(1f)
        slideArmed = pushSeq
        slide.stepTo(1f, 0f, NavMotion.PUSH_MS, NavMotion.EmphasizedDecelerate)
    }
    val out = remember { Animatable(0f) }
    var outArmed by remember { mutableIntStateOf(0) }
    LaunchedEffect(popSeq) {
        if (popSeq == 0) return@LaunchedEffect
        val from = popFrom
        outArmed = popSeq
        // A released card glides out decelerating; a button back starts from rest.
        if (from > 0f) out.stepTo(from, 1f, BACK_RELEASE_MS, FastOutSlowInEasing)
        else out.stepTo(0f, 1f, NavMotion.POP_MS, NavMotion.EmphasizedAccelerate)
        withFrameNanos { }
        settle = true
        exiting = null
        backProgress = 0f
    }
    // Until an effect has armed its animation, draw the start pose, or the page blinks for a frame.
    val slideValue = if (pushSeq != slideArmed) 1f else slide.value
    val outValue = if (popSeq != outArmed) popFrom else out.value
    val exit = exiting

    // Ground under the parallaxed page, so its vacated strip is never the dark window.
    BoxWithConstraints(Modifier.fillMaxSize().background(AppTheme.colors.background)) {
        val parallax = NavMotion.backgroundParallax(constraints.maxWidth).toFloat()
        val topOffset = if (exit != null) 0f else slideValue + follow * BACK_DRAG_SHIFT
        val underOffset = if (exit != null) maxOf(outValue, follow * BACK_DRAG_SHIFT) else topOffset
        val underShift = parallax * (1f - underOffset)

        val layers = buildList {
            if (exit == null && parent != null) add(parent to Role.Under)
            add(top to (if (exit != null) Role.Under else Role.Top))
            if (exit != null) add(exit to Role.Exit)
        }
        for ((entry, role) in layers) {
            key(entry.contentKey) {
                val covered = role == Role.Under
                val active = role == Role.Top || (exit != null && role == Role.Under)
                CompositionLocalProvider(LocalIsKeptWarmBehindChild provides !active) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = when {
                                    // Fully covered and still: skip drawing the page below.
                                    covered && exit == null && underOffset == 0f && slideValue == 0f -> 0f
                                    role == Role.Exit && outValue > 0f && popFrom > 0f -> ((1f - outValue) / 0.5f).coerceIn(0f, 1f)
                                    else -> 1f
                                }
                            }
                            // Moved at draw time only, so layout-sampled effects stay where the page lays out.
                            .drawWithContent {
                                if (covered) {
                                    translate(left = underShift) { this@drawWithContent.drawContent() }
                                    val dim = if (parallax == 0f) 0f else underShift / parallax
                                    drawRect(Color.Black, alpha = NavMotion.UNDER_DIM * dim.coerceIn(0f, 1f))
                                    return@drawWithContent
                                }
                                val dx = size.width * (if (role == Role.Exit) maxOf(outValue, follow * BACK_DRAG_SHIFT) else topOffset)
                                val s = NavMotion.backCardScale(card)
                                translate(left = dx) {
                                    scale(s, pivot = Offset(size.width / 2f, size.height / 2f)) {
                                        if (card > 0f) {
                                            val r = (NavMotion.BackCardRadius * card).toPx()
                                            val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, r, r)) }
                                            clipPath(clip) { this@drawWithContent.drawContent() }
                                        } else {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                                }
                            }
                            .then(if (role != Role.Under && (parent != null || exit != null)) Modifier.absorbPointerInput(consume = role == Role.Exit) else Modifier)
                            // Own RenderNode: moving the card only re-draws the cached page, not its whole tree.
                            .graphicsLayer(),
                    ) { AppBackground { entry.Content() } }
                }
            }
        }
    }
}
