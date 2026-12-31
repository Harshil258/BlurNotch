package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.R
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.data.notification.*
import com.blur.notch.notificationbar.ui.motion.*
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import com.blur.notch.notificationbar.ui.island.kit.islandRim
import com.blur.notch.notificationbar.ui.localization.appString
import com.blur.notch.notificationbar.service.IslandStateManager
import kotlinx.coroutines.delay

/** A projection of the canonical engine snapshot, never a second notification queue. */
data class ChildStackPresentation(
    val selectedKey: String?, val ownership: IslandInteractionOwnership,
    val children: List<ChildNotice>, val visibleLimit: Int, val overflow: Int,
    val redacted: Boolean
)

private val ExpandedParentTargets = setOf(
    IslandPresentationTarget.USER_EXPANDED, IslandPresentationTarget.PAGER, IslandPresentationTarget.TRANSIENT_PREVIEW
)

/** D-85: children also hang under a compact activity, call, music pill or Quick Controls. */
val IslandBehaviorState.hasCompactChildParent: Boolean
    get() = childHost != ChildHost.NONE && targetPresentation !in ExpandedParentTargets

fun IslandBehaviorState.childPresentation(availableHeightDp: Int, fontScale: Float, redacted: Boolean, maxVisible: Int = 2): ChildStackPresentation {
    val parented = targetPresentation in ExpandedParentTargets || childHost != ChildHost.NONE
    // Replying shows no children (badge only); a ringing call hides them, an ongoing one hosts them.
    val blocked = ownership == IslandInteractionOwnership.REPLY_ACTIVE ||
        (ownership == IslandInteractionOwnership.INTERRUPTED && childHost != ChildHost.CALL)
    val effectiveFontScale = fontScale.coerceAtLeast(1f)
    val minRequiredHeight = (96 * effectiveFontScale).toInt()
    val limit = when {
        !parented || blocked || availableHeightDp < minRequiredHeight -> 0
        else -> (availableHeightDp / minRequiredHeight).coerceIn(1, maxVisible.coerceIn(1, 3))
    }
    val pending = childNotices.filter { it.key != selectedKey && queue.notifications.any { n -> n.id == it.key } }
    val safeChildren = pending.take(limit).map { child ->
        val source = queue.notifications.first { it.id == child.key }
        val safe = com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.notification(source,
            childPrivacy.deviceLocked, childPrivacy.hideSensitiveContent, childPrivacy.captureActive)
        child.copy(title = safe.title, text = safe.text)
    }
    // When limit == 0, the secondary stack is collapsed; do not expose dangling overflow
    val overflow = if (limit == 0) 0 else (pending.size - limit).coerceAtLeast(0)
    return ChildStackPresentation(selectedKey, ownership, safeChildren, limit, overflow, redacted)
}

enum class ChildVisualPhase { QUEUED, EMERGING, SETTLING, VISIBLE, TOUCH_HELD, RELEASED, EXITING, MERGED, PROMOTING, MAIN_SELECTED }

/** R-28: the main pill reports its bounds (root coordinates) so children centre on the pill, not on pill + circle. */
val LocalMainPillBounds = staticCompositionLocalOf<(androidx.compose.ui.geometry.Rect) -> Unit> { {} }

/** One window, wrap-content. Animation registry retains only outgoing rendered identities. */
@Composable
fun LayeredMiniIslands(
    state: IslandBehaviorState, modifier: Modifier = Modifier, redacted: Boolean = false, enabled: Boolean = true,
    onEvent: (IslandEngineEvent) -> Unit, onPromote: (String, Long) -> Unit,
    onHide: (String) -> Unit = IslandStateManager::hideFromIsland,
    waiting: com.blur.notch.notificationbar.data.notification.UnreadBadge? = null,
    onOpenWaiting: () -> Unit = {},
    onPromoteToMain: (String, Long) -> Unit = IslandStateManager::promoteChildToMain,
    /** R-12: a child tapped while the device is locked asks for unlock instead of doing nothing. */
    onRequestUnlock: (String) -> Unit = {},
    /** Display width and island top inset, so the card gets the same side margin as every expanded island (D-89). */
    windowWidth: Dp = 0.dp,
    topInset: Dp = PillIslandSpec.defaultTopInset.dp,
    /** Sideways camera calibration applied to the whole overlay; the card undoes it to stay centred. */
    contentShiftPx: Int = 0,
    main: @Composable () -> Unit
) {
    val config = LocalConfiguration.current
    var promoting by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val reduced = LocalReducedMotion.current
    val currentPromote by rememberUpdatedState(onPromote)
    val currentState by rememberUpdatedState(state)
    val currentlyEnabled by rememberUpdatedState(enabled)
    LaunchedEffect(promoting) {
        val key = promoting ?: return@LaunchedEffect
        delay(if (reduced) 0 else AppMotion.DurationMedium.toLong())
        val valid = currentState.childNotices.any {
            it.key == key.first && it.arrivalToken == key.second
        } && currentState.queue.notifications.any { it.id == key.first }
        if (currentlyEnabled && valid && !currentState.childPrivacy.deviceLocked) {
            currentPromote(key.first, key.second)
        }
        promoting = null
    }
    var mainWidth by remember { mutableIntStateOf(0) }
    var mainHeight by remember { mutableIntStateOf(0) }
    var mainBox by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var pill by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val reportPill = remember { { r: androidx.compose.ui.geometry.Rect -> if (pill != r) pill = r } }
    val density = LocalDensity.current
    val pillInBox = pill?.takeIf { p -> mainBox?.let { it.width > 0f && p.width > 0f } == true }
    val mainWidthDp = with(density) { (pillInBox?.width ?: mainWidth.toFloat()).toDp() }
    val box = mainBox
    val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val badgeShiftPx = when {
        pillInBox == null || box == null -> 0
        isRtl -> (pillInBox.left - box.left).toInt()
        else -> (pillInBox.right - box.right).toInt()
    }
    val darkTheme = androidx.compose.foundation.isSystemInDarkTheme()
    val compactParentForLabel = state.hasCompactChildParent
    // A33: the keyboard's height comes out of the child budget, so children never cover a reply field.
    val imeDp = with(density) { WindowInsets.ime.getBottom(this).toDp().value.toInt() }
    val available = config.screenHeightDp - with(density) { mainHeight.toDp().value.toInt() } - 96 - imeDp
    val p = state.childPresentation(available, config.fontScale, redacted)
    val presentedLimit = if (enabled) p.visibleLimit else 0
    LaunchedEffect(presentedLimit) {
        if (state.visibleChildLimit != presentedLimit) onEvent(IslandEngineEvent.ChildVisibleLimitChanged(presentedLimit))
    }
    val children = if (enabled && presentedLimit > 0) p.children else emptyList()
    val retained = remember { mutableStateMapOf<String, ChildNotice>() }
    SideEffect {
        if (!enabled || presentedLimit == 0) retained.clear() else {
            retained.keys.toList().filter { key ->
                state.queue.notifications.none { it.id == key }
            }.forEach { retained.remove(it) }
            children.forEach { retained[it.key] = it }
            // Coalesce only old exit visuals under pressure, never pending arrivals.
            val visibleKeys = children.map { it.key }.toSet()
            val keep = visibleKeys + retained.keys.filterNot { it in visibleKeys }.takeLast(3)
            retained.keys.toList().filterNot { it in keep }.forEach { retained.remove(it) }
        }
    }
    // Under a card a child matches it; under a compact pill it emerges at pill width, then widens once detached.
    val compactParent = state.hasCompactChildParent
    val emergeWidthDp = mainWidthDp.coerceAtLeast(IslandLayout.touchTarget)
    val cardWidthDp = IslandFamilyGeometry.concentricCardWidth(
        if (windowWidth > 0.dp) windowWidth.value else config.screenWidthDp.toFloat(), topInset.value).dp
    val satelliteWidthDp = if (compactParent) cardWidthDp else emergeWidthDp

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // The chip is laid out under the pill, not drawn over it: it never covers the value and the window includes it.
        Column(horizontalAlignment = Alignment.End) {
            Box(
                Modifier
                    .onSizeChanged { mainHeight = it.height; mainWidth = it.width }
                    .onGloballyPositioned { mainBox = it.boundsInRoot() }
            ) {
                CompositionLocalProvider(LocalMainPillBounds provides reportPill) { main() }
            }
            UnreadBadgeChip(
                // The card below already shows that arrival; the chip returns when it leaves.
                badge = (waiting ?: state.unreadBadge).takeIf { children.isEmpty() },
                onClick = onOpenWaiting,
                redacted = redacted || state.childPrivacy.deviceLocked,
                rim = darkTheme,
                modifier = Modifier.padding(top = IslandLayout.textGap).absoluteOffset { IntOffset(badgeShiftPx, 0) }
            )
        }
        if (enabled && presentedLimit > 0 && available > 0) {
            val order = (children.map { it.key } + retained.keys.filterNot { k -> children.any { it.key == k } }).distinct()
            LazyColumn(
                modifier = Modifier
                    .absoluteOffset { IntOffset(-contentShiftPx, 0) }
                    .width(maxOf(emergeWidthDp, satelliteWidthDp))
                    .heightIn(max = available.coerceAtLeast(0).dp),
                userScrollEnabled = false,
                // §9: children detach from the main's lower edge by a small gap; the neck lives in it.
                contentPadding = PaddingValues(top = MiniIslandGap),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MiniIslandGap)
            ) {
                items(order, key = { it }) { key ->
                    val child = children.firstOrNull { it.key == key } ?: retained[key]?.let { exiting ->
                        state.queue.notifications.firstOrNull { it.id == key }?.let { source ->
                            val safe = com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.notification(
                                source, state.childPrivacy.deviceLocked, state.childPrivacy.hideSensitiveContent, state.childPrivacy.captureActive
                            )
                            exiting.copy(title = safe.title, text = safe.text)
                        }
                    }
                    if (child != null) key(key, child.arrivalToken) {
                        val visible = children.any { it.key == key } && promoting?.first != key
                        Box(
                            Modifier.fillParentMaxWidth().animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                                placementSpec = if (LocalReducedMotion.current) snap() else AppMotion.islandSpring()
                            ),
                            contentAlignment = Alignment.TopCenter
                        ) { MiniNotificationIsland(
                            child = child,
                            visible = visible,
                            attachedToMain = key == order.firstOrNull(),
                            redacted = p.redacted || (state.childPrivacy.deviceLocked && (state.childPrivacy.hideSensitiveContent || !visible)),
                            width = satelliteWidthDp,
                            startWidth = emergeWidthDp,
                            onSwipe = { up -> if (up) onHide(key) else onPromoteToMain(key, child.arrivalToken) },
                            onHeld = { held -> onEvent(if (held) IslandEngineEvent.TouchChild(key, child.arrivalToken) else IslandEngineEvent.ReleaseChild(key, child.arrivalToken)) },
                            onPromote = {
                                if (state.childPrivacy.deviceLocked) onRequestUnlock(key)
                                else if (promoting == null) promoting = key to child.arrivalToken
                            },
                            // R-11: under a compact parent a tap opens the app; under a card it shows the child in the island.
                            clickLabel = if (compactParentForLabel) appString("Open %s").format(child.appName) else appString("Show in island"),
                            rim = darkTheme,
                            onPhase = { phase -> onEvent(IslandEngineEvent.ChildPhaseChanged(key, phase, child.arrivalToken)) },
                            onMerged = { retained.remove(key) }
                        ) }
                    }
                }
            }

            val fontScale = config.fontScale.coerceAtLeast(1f)
            val rowDp = 72f * fontScale
            val estimatedCardsHeightDp = (children.size * rowDp + (children.size - 1).coerceAtLeast(0) * MiniIslandGap.value).dp
            val canFitOverflow = available.dp >= estimatedCardsHeightDp + (rowDp + MiniIslandGap.value).dp

            if (p.overflow > 0 && canFitOverflow) {
                val next = state.childNotices.filter { it.key != state.selectedKey }.getOrNull(p.visibleLimit)
                Spacer(Modifier.height(MiniIslandGap))
                IslandButton(
                    label = appString("+%d more").format(p.overflow),
                    onClick = { next?.let { onPromote(it.key, it.arrivalToken) } },
                    modifier = Modifier.testTag("child_overflow"),
                    fillWidth = false
                )
            }
        }
    }
}

@Composable
fun MiniNotificationIsland(
    child: ChildNotice,
    visible: Boolean,
    redacted: Boolean,
    width: Dp,
    modifier: Modifier = Modifier,
    startWidth: Dp = width,
    attachedToMain: Boolean = false,
    clickLabel: String? = null,
    rim: Boolean = false,
    onSwipe: (up: Boolean) -> Unit = {},
    onHeld: (Boolean) -> Unit,
    onPhase: (ChildLifecycle) -> Unit,
    onPromote: () -> Unit,
    onMerged: () -> Unit
) {
    val reduced = LocalReducedMotion.current
    val source = remember { MutableInteractionSource() }
    val held by source.collectIsPressedAsState()
    var phase by remember { mutableStateOf(ChildVisualPhase.QUEUED) }
    var shown by remember { mutableStateOf(false) }
    val currentHeldCallback by rememberUpdatedState(onHeld)
    var holdReported by remember { mutableStateOf(false) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { if (holdReported) currentHeldCallback(false) }
    }
    LaunchedEffect(held) {
        if (held != holdReported) {
            holdReported = held
            if (held) phase = ChildVisualPhase.TOUCH_HELD
            else if (phase == ChildVisualPhase.TOUCH_HELD) phase = ChildVisualPhase.RELEASED
            currentHeldCallback(held)
        }
    }
    LaunchedEffect(visible) {
        if (visible) {
            phase = ChildVisualPhase.EMERGING
            onPhase(ChildLifecycle.EMERGING)
            shown = true
            delay(if (reduced) 0 else AppMotion.StaggerStep)
            phase = ChildVisualPhase.SETTLING
            onPhase(ChildLifecycle.SETTLING)
            delay(if (reduced) 0 else AppMotion.DurationMedium.toLong())
            phase = ChildVisualPhase.VISIBLE
            onPhase(ChildLifecycle.VISIBLE)
        } else {
            phase = ChildVisualPhase.EXITING
            onPhase(ChildLifecycle.EXITING)
            shown = false
            delay(if (reduced) 0 else AppMotion.DurationMedium.toLong())
            phase = ChildVisualPhase.MERGED
            onPhase(ChildLifecycle.MERGED)
            onMerged()
        }
    }
    val progressState = animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = if (reduced) snap() else AppMotion.islandSpring(),
        label = "child_emerge_merge"
    )
    val progress by progressState
    val detached by remember { derivedStateOf { progressState.value > NeckDetachProgress } }
    val bodyWidth by animateDpAsState(
        targetValue = if (detached || reduced) width else startWidth,
        animationSpec = if (reduced) snap() else AppMotion.islandSpring(),
        label = "child_widen"
    )
    val swipeThresholdPx = with(LocalDensity.current) { IslandLayout.touchTarget.toPx() / 2f }
    val currentSwipe by rememberUpdatedState(onSwipe)
    val hideLabel = appString("Hide from island")
    val mainLabel = appString("Show as main")
    val shape = RoundedCornerShape(IslandLayout.touchTarget / 2)
    val copyAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        // Icon and title fade in late, after the shape has mostly formed (§9).
        animationSpec = if (reduced) snap() else tween(AppMotion.DurationFast, AppMotion.StaggerStep.toInt() + 120),
        label = "child_copy_stagger"
    )
    Row(
        modifier = modifier
            .width(bodyWidth.coerceAtLeast(IslandLayout.touchTarget))
            .pointerInput(child.key) {
                var dragY = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onDragEnd = { if (kotlin.math.abs(dragY) > swipeThresholdPx) currentSwipe(dragY < 0f) }
                ) { change, dy ->
                    change.consume()
                    dragY += dy
                }
            }
            .clickable(
                enabled = visible,
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClickLabel = clickLabel
            ) {
                phase = ChildVisualPhase.PROMOTING
                onPhase(ChildLifecycle.PROMOTING)
                onPromote()
            }
            // Neck drawn outside the child's layer so it stays anchored to the main's lower edge while it pinches.
            .drawBehind {
                if (!reduced && attachedToMain && progress < NeckDetachProgress) drawMiniIslandNeck(progress, MiniIslandGap.toPx())
            }
            .graphicsLayer {
                // §9 emerge: an attached dark bump under the main, detaches by the gap, then widens to full size.
                alpha = (progress * 1.6f).coerceAtMost(1f)
                translationY = if (reduced) 0f else -MiniIslandGap.toPx() * (1f - progress) - size.height * 0.35f * (1f - progress)
                scaleX = if (reduced) 1f else 0.32f + 0.68f * progress
                scaleY = if (reduced) 1f else 0.55f + 0.45f * progress
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(hideLabel) { currentSwipe(true); true },
                    CustomAccessibilityAction(mainLabel) { currentSwipe(false); true },
                )
            }
            .background(Color.Black, shape)
            .then(if (rim) Modifier.islandRim(shape) else Modifier)
            // Grabber: says the card can be swiped (up hides it, down makes it the island).
            .drawBehind {
                val w = 28.dp.toPx(); val h = 3.dp.toPx()
                drawRoundRect(Color.White.copy(alpha = 0.3f), Offset((size.width - w) / 2f, size.height - h * 2),
                    Size(w, h), CornerRadius(h / 2))
            }
            .heightIn(min = ChildMinHeight)
            .padding(horizontal = IslandLayout.rowGap * 1.5f, vertical = IslandLayout.rowGap * 1.25f)
            .testTag("child_${child.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap * 1.5f)
    ) {
        PackageIcon(
            packageName = child.packageName,
            modifier = Modifier.size(ChildIconSize).clip(CircleShape),
            contentDescription = null
        )
        // Sender over message: side by side, both were cut off.
        Column(
            modifier = Modifier.weight(1f).graphicsLayer { alpha = copyAlpha },
            verticalArrangement = Arrangement.Center
        ) {
            val displayTitle = when {
                child.summaryCount > 0 -> appString("%d new while you were watching").format(child.summaryCount)
                redacted -> appString("New message")
                child.messageCount > 1 -> "${child.title.ifBlank { child.appName }} · ${child.messageCount} new"
                else -> child.title.ifBlank { child.appName }
            }
            val displayText = if (redacted || child.summaryCount > 0) "" else child.text
            IslandLine(displayTitle, IslandType.subtitle.copy(color = Color.White, fontWeight = FontWeight.SemiBold))
            // The message is why the card exists: near-white and two lines, not a grey fragment.
            if (displayText.isNotBlank()) AppText(
                text = displayText,
                style = IslandType.caption.copy(color = Color.White.copy(alpha = 0.82f)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** D-85: unread arrivals the parent absorbed, as an app icon / "+N" chip on its lower-trailing edge. */
@Composable
private fun UnreadBadgeChip(badge: UnreadBadge?, onClick: () -> Unit, redacted: Boolean, modifier: Modifier = Modifier, rim: Boolean = false) {
    val reduced = LocalReducedMotion.current
    var shown by remember { mutableStateOf(badge) }
    if (badge != null) shown = badge
    AnimatedVisibility(
        visible = badge != null,
        modifier = modifier,
        enter = if (reduced) EnterTransition.None else scaleIn(AppMotion.islandSpring()) + fadeIn(),
        exit = if (reduced) ExitTransition.None else scaleOut(AppMotion.islandSpring()) + fadeOut()
    ) {
        val current = shown ?: return@AnimatedVisibility
        val label = pluralStringResource(R.plurals.w4i_c_notifications_count, current.count, current.count)
        Row(
            Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label }
                .background(Color.Black, CircleShape)
                .then(if (rim) Modifier.islandRim(CircleShape) else Modifier)
                .padding(horizontal = IslandLayout.textGap * 2, vertical = IslandLayout.textGap)
                .testTag("unread_badge"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(IslandLayout.textGap)
        ) {
            if (!redacted) PackageIcon(
                packageName = current.lastPackage,
                modifier = Modifier.size(BadgeIconSize).clip(CircleShape),
                contentDescription = null
            )
            if (redacted || current.count > 1) IslandLine("+${current.count}", IslandType.caption.copy(color = Color.White))
        }
    }
}

private val MiniIslandGap = IslandLayout.textGap * 3
private val ChildIconSize = IslandLayout.rowGap * 4.5f
private val ChildMinHeight = 60.dp
private val BadgeIconSize = IslandLayout.rowGap * 2
private const val NeckDetachProgress = 0.85f

/** Vertical metaball neck from the main's lower edge down to the emerging child; pinches to nothing by 85 %. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMiniIslandNeck(progress: Float, gapPx: Float) {
    val half = size.width * 0.22f
    val waist = half * (1f - progress / 0.85f)
    val cx = size.width / 2f
    val top = -gapPx
    val mid = top + gapPx / 2f
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx - half, top)
        lineTo(cx + half, top)
        // Control at 2x puts the curve's midpoint exactly on the waist.
        quadraticTo(cx + 2f * waist - half, mid, cx + half, 0f)
        lineTo(cx - half, 0f)
        quadraticTo(cx - 2f * waist + half, mid, cx - half, top)
        close()
    }
    drawPath(path, Color.Black)
}
