package com.blur.notch.notificationbar.ui.components

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.semantics.LiveRegionMode
import com.blur.notch.notificationbar.ui.localization.appString
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.notification.NotificationChronometerPolicy
import com.blur.notch.notificationbar.data.notification.NotificationLayoutPolicy
import com.blur.notch.notificationbar.ui.theme.IslandColors
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.kit.IslandTextButton
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState

/** Quiet window separating a true pager rest from the drag-to-fling handoff gap. */
private const val PagerSettleGraceMs = 120L

/** Injection seam keeps debug/editor fixtures out of the production in-memory draft store. */
val LocalIslandReplyDraftStore = androidx.compose.runtime.staticCompositionLocalOf {
    com.blur.notch.notificationbar.data.notification.ReplyDraftMemory.store
}

/** Send that leaves the editor open past this window failed (the owner closes it on success). */
private const val ReplySendConfirmMs = 800L

/**
 * Inline reply: 44-high capsule field + Cancel / Send, optional quick-reply chips. Drafts persist per
 * notification key + action id and never cross source identity.
 */
@Composable
fun InlineReplyBox(
    replyAction: NotificationActionInfo,
    onSendReply: (String) -> Unit,
    onCancelReply: () -> Unit,
    notificationKey: String? = null,
    modifier: Modifier = Modifier,
    recipient: String? = null,
    choices: List<String> = emptyList()
) {
    val draftStore = LocalIslandReplyDraftStore.current
    var replyText by remember(notificationKey, replyAction.id) {
        mutableStateOf(notificationKey?.let { draftStore.read(it, replyAction.id) }.orEmpty())
    }
    var sendAttempt by remember(notificationKey, replyAction.id) { mutableIntStateOf(0) }
    var sendFailed by remember(notificationKey, replyAction.id) { mutableStateOf(false) }
    LaunchedEffect(sendAttempt) {
        if (sendAttempt == 0) return@LaunchedEffect
        delay(ReplySendConfirmMs)
        sendFailed = true
    }
    val send: (String) -> Unit = { text ->
        sendFailed = false
        sendAttempt++
        onSendReply(text)
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    val placeholder = "${appString("Reply to")} ${recipient?.takeIf { it.isNotBlank() } ?: appString("message")}"
    val shape = RoundedCornerShape(IslandLayout.touchTarget / 2)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(IslandLayout.blockGap)) {
        ReplyChoiceChips(choices, onChoice = send)
        BasicTextField(
            value = replyText,
            onValueChange = {
                replyText = it
                sendFailed = false
                notificationKey?.let { key -> draftStore.write(key, replyAction.id, it) }
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            textStyle = IslandType.body.copy(color = Color.White),
            cursorBrush = SolidColor(IslandAccent.blue),
            maxLines = 2,
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = IslandLayout.touchTarget).clip(shape)
                        .background(Color.White.copy(alpha = 0.12f)).padding(horizontal = IslandLayout.controlInset),
                    contentAlignment = Alignment.CenterStart
                ) {
                    // The action label is the button text ("Reply"), never the addressee.
                    if (replyText.isEmpty()) IslandLine(placeholder, IslandType.body)
                    inner()
                }
            }
        )
        if (sendFailed) {
            IslandLine(
                appString("Couldn't send"),
                IslandType.caption.copy(color = IslandAccent.red),
                Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
            )
        }
        val canSend = replyText.isNotBlank()
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(IslandLayout.actionGap), verticalAlignment = Alignment.CenterVertically) {
            IslandTextButton(appString("Cancel"), onCancelReply)
            IslandButton(
                label = appString("Send"),
                onClick = { send(replyText.trim()) },
                modifier = Modifier.weight(1f),
                style = IslandButtonStyle.Primary,
                enabled = canSend
            )
        }
    }
}

/**
 * Compatibility bridge for legacy callers and instrumented fixtures.
 * Builds a typed source from the historical parameter list and delegates to the
 * universal [AdaptiveNotificationCard]; no second rendering path exists.
 */
@Composable
fun NotificationIslandExpanded(
    notificationKey: String? = null,
    appName: String = "WhatsApp",
    appPackageName: String? = null,
    imagePath: String? = null,
    sender: String = "",
    message: String = "",
    expandedText: String? = null,
    inboxLines: List<String> = emptyList(),
    isCardExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    onReply: () -> Unit = {},
    onDismiss: (() -> Unit)? = null,
    actionLabel: String = "Reply",
    onAction: () -> Unit = onReply,
    actions: List<NotificationActionInfo> = emptyList(),
    onActionSelected: (NotificationActionInfo) -> Unit = {},
    pagerLabel: String? = null,
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    progress: Float? = null,
    isProgressIndeterminate: Boolean = false,
    showChronometer: Boolean = false,
    chronometerBaseElapsedRealtime: Long = 0L,
    chronometerCountDown: Boolean = false,
    isReplying: Boolean = false,
    replyAction: NotificationActionInfo? = null,
    onSendReply: (String) -> Unit = {},
    onCancelReply: () -> Unit = {},
    onHeightChange: ((androidx.compose.ui.unit.Dp) -> Unit)? = null,
    picturePath: String? = null,
    modifier: Modifier = Modifier
) {
    val effectiveActions = if (actions.isNotEmpty()) actions else if (actionLabel.isNotBlank()) {
        listOf(NotificationActionInfo(id = "legacy-action", label = actionLabel))
    } else emptyList()

    val source = NotificationInfo(
        id = notificationKey ?: "expanded-preview",
        packageName = appPackageName.orEmpty(),
        appName = appName,
        title = sender,
        text = message,
        expandedText = expandedText ?: message,
        inboxLines = inboxLines,
        imagePath = imagePath,
        picturePath = picturePath,
        actions = effectiveActions,
        progress = progress?.let { (it.coerceIn(0f, 1f) * 100).toInt() } ?: 0,
        progressMax = if (progress != null) 100 else 0,
        isProgressIndeterminate = isProgressIndeterminate,
        showChronometer = showChronometer,
        chronometerBaseElapsedRealtime = chronometerBaseElapsedRealtime,
        chronometerCountDown = chronometerCountDown
    )

    AdaptiveNotificationCard(
        notification = source,
        modifier = modifier,
        pagerLabel = pagerLabel,
        isReplying = isReplying,
        replyAction = replyAction,
        onSendReply = onSendReply,
        onCancelReply = onCancelReply,
        onActionSelected = { action ->
            if (actions.isEmpty() && action.id == "legacy-action") onAction() else onActionSelected(action)
        },
        onDismiss = onDismiss,
        onHeightChange = onHeightChange,
        isUserExpanded = isCardExpanded
    )
}

@Composable
fun NotificationChronometerText(
    baseElapsedRealtime: Long,
    countDown: Boolean,
    fontSize: androidx.compose.ui.unit.TextUnit = 11.sp,
    color: Color = Color(0xFFFF9F0A)
) {
    var value by remember(baseElapsedRealtime, countDown) {
        mutableStateOf(NotificationChronometerPolicy.format(0L))
    }

    LaunchedEffect(baseElapsedRealtime, countDown) {
        while (isActive) {
            value = NotificationChronometerPolicy.format(
                NotificationChronometerPolicy.elapsedSeconds(
                    baseElapsedRealtimeMillis = baseElapsedRealtime,
                    nowElapsedRealtimeMillis = android.os.SystemClock.elapsedRealtime(),
                    countDown = countDown
                )
            )
            delay(1_000L)
        }
    }

    com.blur.notch.notificationbar.ui.island.kit.IslandRollingText(
        text = value,
        style = AppTheme.typography.caption.copy(fontSize = fontSize, color = color, fontWeight = FontWeight.SemiBold)
    )
}

/** Legacy chip API kept for fixtures; renders the one kit button. */
@Composable
fun IslandActionChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: PillGlyph? = null,
    isPrimary: Boolean = false,
    isDestructive: Boolean = false,
) = IslandButton(
    label = text,
    onClick = onClick,
    modifier = modifier,
    style = when {
        isPrimary -> IslandButtonStyle.Primary
        isDestructive -> IslandButtonStyle.Destructive
        else -> IslandButtonStyle.Neutral
    },
    glyph = glyph,
    fillWidth = false
)

/** Legacy presentation taxonomy, retained for classification diagnostics. */
typealias NotificationTemplateType = com.blur.notch.notificationbar.data.notification.NotificationPresentationType

fun resolveNotificationTemplate(notification: NotificationInfo): NotificationTemplateType {
    return com.blur.notch.notificationbar.data.notification.NotificationPresentationPolicy.classify(notification)
}

/** First-frame estimate only; measured content heights are authoritative. */
internal fun estimateNotificationPageHeight(item: NotificationInfo, isReplying: Boolean = false): androidx.compose.ui.unit.Dp =
    NotificationLayoutPolicy.estimatePageHeight(item, isReplying)

/** Sizes from the last time a card was open, so it opens at its real height instead of growing, shrinking and growing. */
private object PagerMeasurements {
    val pages = android.util.LruCache<String, androidx.compose.ui.unit.Dp>(64)
    var lastPage: androidx.compose.ui.unit.Dp? = null
    var indicator: androidx.compose.ui.unit.Dp = 0.dp
}

/**
 * Horizontal notification pager — the approved v7.1 interaction contract:
 * stable per-source keys, settled-page selection commit, non-collapsing drag
 * height, per-source measured heights, and the accessible count/dot rail.
 * Every page renders through the single universal [AdaptiveNotificationCard].
 */
@Composable
fun NotificationIslandExpandedPager(
    notifications: List<NotificationInfo>,
    activeIndex: Int = 0,
    isCardExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    replyingNotificationId: String? = null,
    replyAction: NotificationActionInfo? = null,
    onSendReply: (String) -> Unit = {},
    onCancelReply: () -> Unit = {},
    onPageChanged: (Int) -> Unit = {},
    onActionSelected: (NotificationInfo, NotificationActionInfo) -> Unit = { _, _ -> },
    onDismiss: (NotificationInfo) -> Unit = {},
    onUserInteraction: () -> Unit = {},
    onHeightChange: ((androidx.compose.ui.unit.Dp) -> Unit)? = null,
    clearedNotificationIds: Set<String> = emptySet(),
    onBackgroundActionDone: (NotificationInfo) -> Unit = {},
    onClearAll: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (notifications.isEmpty()) return

    val pagerState = rememberPagerState(
        initialPage = activeIndex.coerceIn(0, notifications.lastIndex),
        pageCount = { notifications.size }
    )
    var userPaging by remember { mutableStateOf(false) }
    val latestNotifications by rememberUpdatedState(notifications)
    val latestOnPageChanged by rememberUpdatedState(onPageChanged)
    val latestActiveIndex by rememberUpdatedState(activeIndex)
    val notificationIds = notifications.map { it.id }
    val selectedId = notifications.getOrNull(activeIndex)?.id

    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                userPaging = true
                onUserInteraction()
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }
            .collect { scrolling ->
                if (scrolling || !userPaging) return@collect
                // Drag-end can report "not scrolling" for a moment before the fling
                // starts; committing there would select an intermediate page and
                // swallow the final settle. Only commit after a quiet rest window.
                delay(PagerSettleGraceMs)
                if (pagerState.isScrollInProgress || !userPaging) return@collect
                userPaging = false
                val settledKey = latestNotifications.getOrNull(pagerState.settledPage)?.id
                if (settledKey != null) {
                    val settledIndex = com.blur.notch.notificationbar.data.notification.NotificationPagerSelectionPolicy
                        .settledIndex(latestNotifications.map { it.id }, settledKey)
                    if (settledIndex != null && settledIndex != latestActiveIndex) {
                        latestOnPageChanged(settledIndex)
                    }
                }
            }
    }

    LaunchedEffect(selectedId, notificationIds) {
        if (!pagerState.isScrollInProgress) {
            val targetPage = notifications.indexOfFirst { it.id == selectedId }
            if (targetPage in notifications.indices && pagerState.currentPage != targetPage) {
                pagerState.scrollToPage(targetPage)
            }
        }
    }

    // UX-C04: items that arrived while this pager was open stay "New" until the reader pages onto them.
    var seenIds by remember { mutableStateOf(notificationIds.toSet()) }
    val settledId = notifications.getOrNull(pagerState.settledPage)?.id
    LaunchedEffect(settledId) { if (settledId != null && settledId !in seenIds) seenIds = seenIds + settledId }

    val pageHeights = remember {
        mutableStateMapOf<String, androidx.compose.ui.unit.Dp>().apply {
            notificationIds.forEach { id -> PagerMeasurements.pages.get(id)?.let { put(id, it) } }
        }
    }
    // An unmeasured page borrows the last real height; the 86 estimate clipped the text and dipped the shell.
    var lastMeasured by remember { mutableStateOf(PagerMeasurements.lastPage) }
    LaunchedEffect(notificationIds) {
        pageHeights.keys.toList().filterNot { it in notificationIds }.forEach { pageHeights.remove(it) }
    }

    val currentPage = pagerState.currentPage.coerceIn(notifications.indices)
    val currentItem = notifications.getOrNull(currentPage)
    val currentMeasured = currentItem?.let {
        (pageHeights[it.id] ?: lastMeasured ?: estimateNotificationPageHeight(it, replyingNotificationId == it.id)).coerceAtLeast(86.dp)
    } ?: 86.dp

    val activeHeight = if (pagerState.isScrollInProgress && notifications.size > 1) {
        val offset = pagerState.currentPageOffsetFraction
        val targetPage = (if (offset > 0) currentPage + 1 else if (offset < 0) currentPage - 1 else currentPage)
            .coerceIn(notifications.indices)
        val targetItem = notifications[targetPage]
        val targetMeasured = (pageHeights[targetItem.id] ?: estimateNotificationPageHeight(targetItem, replyingNotificationId == targetItem.id)).coerceAtLeast(86.dp)
        maxOf(currentMeasured, androidx.compose.ui.unit.lerp(currentMeasured, targetMeasured, kotlin.math.abs(offset)))
    } else {
        val settledIdx = pagerState.settledPage.coerceIn(notifications.indices)
        val settledItem = notifications.getOrNull(settledIdx)
        settledItem?.let {
            (pageHeights[it.id] ?: lastMeasured ?: estimateNotificationPageHeight(it, replyingNotificationId == it.id)).coerceAtLeast(86.dp)
        } ?: currentMeasured
    }

    val viewportHeight = activeHeight.coerceIn(86.dp, (LocalConfiguration.current.screenHeightDp.dp - 64.dp).coerceAtLeast(86.dp))

    val editing = replyingNotificationId != null
    val showIndicator = notifications.size > 1 && !editing
    var indicatorHeight by remember { mutableStateOf(PagerMeasurements.indicator) }
    val density = LocalDensity.current
    val totalHeight = viewportHeight + if (showIndicator) indicatorHeight else 0.dp
    LaunchedEffect(totalHeight) { onHeightChange?.invoke(totalHeight) }
    val scope = rememberCoroutineScope()
    var neighbours by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(600L); neighbours = 1 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("notification_vertical_pager")
            .testTag("notification_horizontal_pager")
            .semantics { stateDescription = "Notification ${currentPage + 1} of ${notifications.size}" }
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = notifications.size > 1 && !editing,
            modifier = Modifier.fillMaxWidth().height(viewportHeight),
            key = { page -> notifications.getOrNull(page)?.id ?: page.toString() },
            // The neighbours are built after the card has opened; three cards at once made the first frame long.
            beyondViewportPageCount = neighbours
        ) { page ->
            val item = notifications.getOrNull(page) ?: return@HorizontalPager
            val isReplying = replyingNotificationId == item.id
            val pageScroll = rememberScrollState()
            // Content shorter than the 86 floor is centred (D-25), never top-pinned.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        // Scroll only when the page overflows, so a vertical swipe reaches the island's collapse gesture.
                        .verticalScroll(pageScroll, enabled = pageScroll.maxValue > 0)
                ) {
                    AdaptiveNotificationCard(
                        notification = item,
                        pagerLabel = if (notifications.size > 1) "${page + 1} of ${notifications.size}" else null,
                        isNew = item.id !in seenIds,
                        isReplying = isReplying,
                        replyAction = if (isReplying) replyAction else null,
                        onSendReply = onSendReply,
                        onCancelReply = onCancelReply,
                        onActionSelected = { action -> onActionSelected(item, action) },
                        onDismiss = { onDismiss(item) },
                        isSelected = page == currentPage && !pagerState.isScrollInProgress,
                        isUserExpanded = isCardExpanded,
                        isCleared = item.id in clearedNotificationIds,
                        onBackgroundActionDone = { onBackgroundActionDone(item) },
                        onHeightChange = { h ->
                            val clamped = h.coerceAtLeast(86.dp)
                            PagerMeasurements.pages.put(item.id, clamped)
                            if (page == pagerState.settledPage) {
                                lastMeasured = clamped
                                PagerMeasurements.lastPage = clamped
                            }
                            val existing = pageHeights[item.id]
                            if (existing == null || kotlin.math.abs(existing.value - clamped.value) > 0.5f) {
                                pageHeights[item.id] = clamped
                            }
                        }
                    )
                }
            }
        }

        if (showIndicator) {
            val active = if (pagerState.isScrollInProgress) pagerState.settledPage.coerceIn(notifications.indices) else currentPage
            NotificationPageIndicator(
                // D-163: offered only when something clearable is there; ongoing items stay.
                onClearAll = onClearAll.takeIf { notifications.any { it.isClearable } },
                count = notifications.size,
                active = active,
                modifier = Modifier
                    .onSizeChanged { indicatorHeight = with(density) { it.height.toDp() }; PagerMeasurements.indicator = indicatorHeight }
                    .semantics {
                        contentDescription = "${notifications.size} notifications"
                        stateDescription = "${currentPage + 1} of ${notifications.size}"
                        customActions = listOfNotNull(
                            if (currentPage > 0) CustomAccessibilityAction("Previous notification") {
                                onUserInteraction()
                                userPaging = true
                                scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
                                true
                            } else null,
                            if (currentPage < notifications.lastIndex) CustomAccessibilityAction("Next notification") {
                                onUserInteraction()
                                userPaging = true
                                scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                                true
                            } else null
                        )
                    }
            )
        }
    }
}

/** Centred page dots, 5-dot sliding window. */
@Composable
private fun NotificationPageIndicator(count: Int, active: Int, onClearAll: (() -> Unit)?, modifier: Modifier = Modifier) {
    val tokens = AppTheme.island
    Box(
        modifier
            .fillMaxWidth()
            .padding(bottom = IslandLayout.verticalInset),
        contentAlignment = Alignment.Center
    ) {
    Row(
        Modifier
            .testTag("notification_vertical_indicator"),
        horizontalArrangement = Arrangement.spacedBy(tokens.notificationDotGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Position copy lives in the subtitle ("5 of 12"); dots only slide.
        val start = (active - 2).coerceIn(0, (count - 5).coerceAtLeast(0))
        for (i in start until minOf(start + 5, count)) {
            Box(
                Modifier
                    .size(tokens.notificationDotSize)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (i == active) 1f else .35f))
                    .testTag("notification_dot_$i")
            )
        }
    }
    if (onClearAll != null) com.blur.notch.notificationbar.ui.island.kit.IslandTextButton(
        label = stringResource(com.blur.notch.notificationbar.R.string.w4s_clear_all),
        onClick = onClearAll,
        modifier = Modifier.align(Alignment.CenterEnd).padding(end = IslandLayout.controlInset).testTag("notification_clear_all")
    )
    }
}

/** The outlined speech bubble and live count are distinct source-backed layers in Figma27:1007. */
@Composable
internal fun NotificationCountSymbol(count: Int, modifier: Modifier = Modifier) {
    val visualScale = LocalDensity.current.fontScale.coerceIn(1f, 2f)
    Box(modifier.size((if (count > 9) 28.dp else AppTheme.island.notificationCountSize) * visualScale), contentAlignment = Alignment.Center) {
        PillIcon(PillGlyph.Chat, size = (if (count > 9) 24.dp else 16.dp) * visualScale, tint = Color.White)
        // R-33: 11 sp Medium, the compact text floor.
        Text(text = if (count > 99) "99+" else count.coerceAtLeast(0).toString(),
            style = IslandType.compactFraction.copy(color = Color.White), maxLines = 1)
    }
}