package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.NotificationInfo

/**
 * Interaction ownership modes determining whether an arriving event can
 * displace or mutate the current visual presentation.
 */
enum class IslandInteractionOwnership {
    SYSTEM_IDLE,
    TRANSIENT_PREVIEW,
    USER_EXPANDED,
    PAGER_ACTIVE,
    REPLY_ACTIVE,
    CHILD_INTERACTION,
    INTERRUPTED
}

/**
 * Pure target presentation state describing how large the island renders.
 */
enum class IslandPresentationTarget {
    HIDDEN,
    IDLE,
    COMPACT,
    TRANSIENT_PREVIEW,
    USER_EXPANDED,
    PAGER,
    REPLY,
    QUICK_CONTROLS
}

/**
 * Explicit domain action output describing what decision was made.
 */
enum class IslandDomainAction {
    OpenQuickControls,
    ExpandNotification,
    OpenPager,
    CollapseToCompact,
    KeepSelectedKey,
    SelectNextOrPrevious,
    UpsertChildNotice,
    ResurfaceMilestone,
    SuppressMinorUpdate,
    DismissIslandOnly,
    RequestSystemDismiss,
    None
}

/**
 * A secondary child satellite notification emerging below the main island.
 * Implements UX-C11, UX-C12, UX-C13, UX-C14, UX-C15.
 */
enum class ChildLifecycle { QUEUED, EMERGING, SETTLING, VISIBLE, TOUCH_HELD, RELEASED, EXITING, MERGED, PROMOTING, MAIN_SELECTED }
data class ChildPrivacyPolicy(
    val deviceLocked: Boolean = false,
    val hideSensitiveContent: Boolean = true,
    val captureActive: Boolean = false
)

data class ChildNotice(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val expiresAtMonotonic: Long,
    val isMilestone: Boolean = false,
    val isPaused: Boolean = false,
    val token: Long = 0L,
    val remainingMs: Long = 0L,
    val arrivalToken: Long = token,
    val hasSettled: Boolean = false,
    val messageCount: Int = 1,
    /** > 0: a "N new while you were watching" summary standing for that many arrivals. */
    val summaryCount: Int = 0
)

/** Surface that owns the island while a child emerges; NONE = a notification card owns it or nothing does. */
enum class ChildHost { NONE, NOTIFICATION, ACTIVITY, CALL, MUSIC, QUICK_CONTROLS }

/** Arrivals a parent absorbed without showing them (expired child, badge-only arrival). */
data class UnreadBadge(val keys: List<String>, val lastPackage: String) {
    val count: Int get() = keys.size
}

/**
 * Pure side effects emitted by the behavior engine.
 * Never performs platform calls, coroutines, or View updates directly.
 */
sealed interface IslandSideEffect {
    data class CancelAndroidNotification(val notificationId: String) : IslandSideEffect

    data class StartPreviewTimer(val token: Long, val durationMs: Long) : IslandSideEffect
    data class StartCompactIdleTimer(val token: Long, val durationMs: Long) : IslandSideEffect
    data class StartChildTimer(val childKey: String, val token: Long, val durationMs: Long) : IslandSideEffect
    data class CancelChildTimer(val childKey: String) : IslandSideEffect
    data class CancelTimer(val token: Long) : IslandSideEffect
    data class LogTrace(val record: IslandTraceRecord) : IslandSideEffect
}

/**
 * Input events consumed by the canonical behavior engine.
 */
sealed interface IslandEngineEvent {
    data class IngestNotification(
        val notification: NotificationInfo,
        val isRestored: Boolean = false,
        val isMilestone: Boolean = false,
        val autoExpand: Boolean = true,
        val host: ChildHost = ChildHost.NONE,
        val recognizedActivity: Boolean = false
    ) : IslandEngineEvent

    data class UpdateNotification(val notification: NotificationInfo) : IslandEngineEvent
    data class RemoveNotification(val notificationId: String) : IslandEngineEvent
    data class ReconcileSources(val activeKeys: Set<String>) : IslandEngineEvent
    data class ChildPhaseChanged(val key: String, val phase: ChildLifecycle, val arrivalToken: Long? = null) : IslandEngineEvent
    data class ChildVisibleLimitChanged(val limit: Int) : IslandEngineEvent
    data class PrivacyChanged(val policy: ChildPrivacyPolicy) : IslandEngineEvent
    data class FocusModeChanged(val enabled: Boolean) : IslandEngineEvent
    data object TapCompact : IslandEngineEvent
    data object TapExpandedBody : IslandEngineEvent
    data class TapChild(val childKey: String, val expectedArrivalToken: Long? = null) : IslandEngineEvent
    data class TapCloseButton(val key: String? = null) : IslandEngineEvent
    data object SwipeUp : IslandEngineEvent
    data object OutsideTap : IslandEngineEvent
    data class PreviewReadable(val token: Long) : IslandEngineEvent
    data class PreviewTimeout(val token: Long) : IslandEngineEvent
    data class CompactIdleTimeout(val token: Long) : IslandEngineEvent
    data class ChildTimeout(val childKey: String, val token: Long) : IslandEngineEvent
    data class SelectPage(val notificationId: String) : IslandEngineEvent
    data object NextPage : IslandEngineEvent
    data object PreviousPage : IslandEngineEvent
    data object IncomingCallPreempt : IslandEngineEvent
    data object CallEnded : IslandEngineEvent
    data object StartReply : IslandEngineEvent
    data object ExitReply : IslandEngineEvent
    data object DoubleTapCompact : IslandEngineEvent
    /** A user-expanded activity (music, timer, ...) owns attention: arrivals become children (PD-026, C11). */
    data class ActivityExpandedByUser(val expanded: Boolean) : IslandEngineEvent
    /** §6: long press on an auto preview takes ownership; its timer stops (PD-004). */
    data object PinPreview : IslandEngineEvent
    data class TouchChild(val childKey: String, val arrivalToken: Long? = null) : IslandEngineEvent
    data class ReleaseChild(val childKey: String, val arrivalToken: Long? = null) : IslandEngineEvent
    data class ArtworkUpdated(
        val notificationId: String,
        val imagePath: String?,
        val picturePath: String?
    ) : IslandEngineEvent
    /** Fullscreen ended: one child stands for every arrival that stayed hidden. */
    data class SummaryChild(val keys: List<String>) : IslandEngineEvent
    data object ClearUnreadBadge : IslandEngineEvent
}

/**
 * Injected user configuration settings for Island behavior.
 */
data class IslandBehaviorSettings(
    val defaultOsDismiss: Boolean = false,
    val maxVisibleChildren: Int = 2,
    val maxChildNotices: Int = 50,
    val previewDurationMs: Long = 3500L,
    val childDurationMs: Long = 5000L,
    val childReleaseGraceMs: Long = 2000L,
    val milestoneDurationMs: Long = 7000L,
    val compactIdleMs: Long = 5000L,
    val expansionGapMs: Long = 6000L,
    val appPreviewGapMs: Long = 30_000L
)

/**
 * Complete immutable snapshot of the Blur notch notification bar behavioral state.
 */
data class IslandBehaviorState(
    val queue: NotificationQueueState = NotificationQueueState(),
    val activeDomain: IslandState = IslandState.Minimal,
    val selectedKey: String? = null,
    val ownership: IslandInteractionOwnership = IslandInteractionOwnership.SYSTEM_IDLE,
    val targetPresentation: IslandPresentationTarget = IslandPresentationTarget.IDLE,
    val childNotices: List<ChildNotice> = emptyList(),
    val childLifecycles: Map<String, ChildLifecycle> = emptyMap(),
    val childPrivacy: ChildPrivacyPolicy = ChildPrivacyPolicy(),
    val visibleChildLimit: Int = 2,
    val tombstones: Map<String, IslandTombstone> = emptyMap(),
    val activeToken: Long = 0L,
    val readablePreviewToken: Long? = null,
    val pendingPreviewDurationMs: Long = 3500L,
    val nextChildToken: Long = 1L,
    val previousOwnership: IslandInteractionOwnership = IslandInteractionOwnership.SYSTEM_IDLE,
    val suspendedBeforeCall: IslandBehaviorState? = null,
    val lastClosedNotificationKey: String? = null,
    val lastClosedAtMonotonic: Long = 0L,
    /** The queue the user had when they left the pager; a key outside it means something new arrived (D-80). */
    val lastClosedQueueKeys: Set<String> = emptySet(),
    val focusMode: Boolean = false,
    val childHost: ChildHost = ChildHost.NONE,
    val unreadBadge: UnreadBadge? = null,
    /** Notification id -> messages merged into its preview/child ("Family · 4 new"). */
    val mergedCounts: Map<String, Int> = emptyMap(),
    val lastExpansionAtMonotonic: Long? = null,
    val lastPreviewByPackage: Map<String, Long> = emptyMap(),
    /** Arrivals held back while replying; they emerge as children once the reply closes. */
    val deferredChildKeys: List<String> = emptyList()
) {
    val canonicalQueueCount: Int
        get() = queue.notifications.size

    val pendingChildOverflowCount: Int
        get() = (childNotices.size - visibleChildLimit).coerceAtLeast(0)

    val pendingChildNoticesCount: Int
        get() = childNotices.size

    fun visibleChildCount(limit: Int = 2): Int =
        minOf(childNotices.size, limit)

    fun childOverflowCount(limit: Int = 2): Int =
        (childNotices.size - limit).coerceAtLeast(0)

    val totalPendingCount: Int
        get() = (queue.notifications.size - 1).coerceAtLeast(0)

    fun overflowCount(visibleChildCount: Int): Int =
        (queue.notifications.size - 1 - visibleChildCount).coerceAtLeast(0)
}

/**
 * Explicit decision bundle returned by the behavior engine.
 */
data class IslandBehaviorDecision(
    val state: IslandBehaviorState,
    val action: IslandDomainAction,
    val effects: List<IslandSideEffect> = emptyList(),
    val reason: String = ""
)

/**
 * Canonical Blur notch notification bar pure behavior decision engine.
 * Single source of truth for all interaction rules, priority arbitration,
 * queue mutation, and lifecycle transitions.
 */
class IslandBehaviorEngine(
    private val reducer: NotificationReducer = NotificationReducer()
) {

    fun reduce(
        state: IslandBehaviorState,
        event: IslandEngineEvent,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings = IslandBehaviorSettings()
    ): IslandBehaviorDecision {
        val childTarget = when (event) {
            is IslandEngineEvent.TouchChild -> event.arrivalToken?.let { event.childKey to it }
            is IslandEngineEvent.ReleaseChild -> event.arrivalToken?.let { event.childKey to it }
            is IslandEngineEvent.ChildPhaseChanged -> event.arrivalToken?.let { event.key to it }
            else -> null
        }
        if (childTarget != null) {
            val current = state.childNotices.firstOrNull { it.key == childTarget.first }
            val finishingExit = current == null && event is IslandEngineEvent.ChildPhaseChanged &&
                event.phase == ChildLifecycle.MERGED
            if (!finishingExit && current?.arrivalToken != childTarget.second) {
                return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "stale_child_callback")
            }
        }

        val initialOwnership = state.ownership
        val initialPresentation = state.targetPresentation

        val rawDecision = when (event) {
            is IslandEngineEvent.ChildVisibleLimitChanged -> IslandBehaviorDecision(state.copy(visibleChildLimit = event.limit.coerceIn(0, 3)), IslandDomainAction.None)
            is IslandEngineEvent.PrivacyChanged -> IslandBehaviorDecision(state.copy(childPrivacy = event.policy, lastClosedNotificationKey = state.lastClosedNotificationKey.takeUnless { event.policy.deviceLocked }), IslandDomainAction.None)
            is IslandEngineEvent.FocusModeChanged -> {
                val kept = if (!event.enabled) state.childNotices else state.childNotices.filter { child ->
                    state.queue.notifications.any { it.id == child.key && it.isPriority && !it.suppressAutomaticPresentation }
                }
                IslandBehaviorDecision(
                    state.copy(focusMode = event.enabled, childNotices = kept),
                    IslandDomainAction.None,
                    effects = (state.childNotices - kept.toSet()).map { IslandSideEffect.CancelChildTimer(it.key) }
                )
            }
            is IslandEngineEvent.ChildPhaseChanged -> {
                val phases = state.childLifecycles.toMutableMap()
                if (event.phase == ChildLifecycle.MERGED || event.phase == ChildLifecycle.MAIN_SELECTED) phases.remove(event.key)
                else if (event.key in phases) phases[event.key] = event.phase
                val child = state.childNotices.firstOrNull { it.key == event.key }
                if (event.phase == ChildLifecycle.VISIBLE && child != null && !child.hasSettled) {
                    // Visible readability budget starts once. Overflow still has an arrival TTL.
                    val duration = if (child.isMilestone) settings.milestoneDurationMs else settings.childDurationMs
                    val token = state.nextChildToken
                    val settled = child.copy(hasSettled = true, token = token,
                        expiresAtMonotonic = nowMonotonic + duration,
                        remainingMs = if (child.isPaused) maxOf(child.remainingMs, duration) else child.remainingMs)
                    IslandBehaviorDecision(state.copy(childLifecycles = phases,
                        childNotices = state.childNotices.map { if (it.key == child.key) settled else it },
                        nextChildToken = token + 1), IslandDomainAction.None,
                        effects = if (child.isPaused) emptyList() else listOf(IslandSideEffect.StartChildTimer(child.key, token, duration)))
                } else IslandBehaviorDecision(state.copy(childLifecycles = phases), IslandDomainAction.None)
            }
            is IslandEngineEvent.IngestNotification -> handleIngest(state, event, nowMonotonic, settings)
            is IslandEngineEvent.UpdateNotification -> handleUpdate(state, event, nowMonotonic, settings)
            is IslandEngineEvent.RemoveNotification -> handleRemove(state, event.notificationId)
            is IslandEngineEvent.ReconcileSources -> handleReconcile(state, event.activeKeys)
            is IslandEngineEvent.TapCompact -> handleTapCompact(state, nowMonotonic, settings)
            is IslandEngineEvent.TapExpandedBody -> handleTapExpandedBody(state)
            is IslandEngineEvent.TapChild -> handleTapChild(state, event.childKey, event.expectedArrivalToken, nowMonotonic, settings)
            is IslandEngineEvent.TapCloseButton -> handleCloseButton(state, event.key, nowMonotonic, settings)
            is IslandEngineEvent.SwipeUp -> handleSwipeUp(state).rememberClosedPage(state, nowMonotonic).withCompactIdle(settings)
            is IslandEngineEvent.OutsideTap -> handleOutsideTap(state).rememberClosedPage(state, nowMonotonic).withCompactIdle(settings)
            is IslandEngineEvent.PreviewReadable -> {
                if (event.token != state.activeToken || state.ownership != IslandInteractionOwnership.TRANSIENT_PREVIEW || state.readablePreviewToken == event.token)
                    IslandBehaviorDecision(state, IslandDomainAction.None, reason = "stale_or_duplicate_readable_ack")
                else IslandBehaviorDecision(state.copy(readablePreviewToken = event.token), IslandDomainAction.None,
                    effects = listOf(IslandSideEffect.StartPreviewTimer(event.token, state.pendingPreviewDurationMs)))
            }
            is IslandEngineEvent.PreviewTimeout -> handlePreviewTimeout(state, event.token, settings)
            is IslandEngineEvent.CompactIdleTimeout -> handleCompactIdleTimeout(state, event.token)
            is IslandEngineEvent.ChildTimeout -> handleChildTimeout(state, event.childKey, event.token)
            is IslandEngineEvent.SelectPage -> handleSelectPage(state, event.notificationId)
            is IslandEngineEvent.NextPage -> handleNextPage(state)
            is IslandEngineEvent.PreviousPage -> handlePreviousPage(state)
            is IslandEngineEvent.IncomingCallPreempt -> handleIncomingCall(state)
            is IslandEngineEvent.CallEnded -> handleCallEnded(state, nowMonotonic)
            is IslandEngineEvent.StartReply -> handleStartReply(state)
            is IslandEngineEvent.ExitReply -> handleExitReply(state, nowMonotonic, settings)
            is IslandEngineEvent.DoubleTapCompact -> handleDoubleTapCompact(state, nowMonotonic, settings)
            is IslandEngineEvent.PinPreview -> if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
                IslandBehaviorDecision(
                    state.copy(ownership = IslandInteractionOwnership.USER_EXPANDED,
                        targetPresentation = IslandPresentationTarget.USER_EXPANDED),
                    IslandDomainAction.None,
                    effects = listOf(IslandSideEffect.CancelTimer(state.activeToken)),
                    reason = "preview_pinned_by_long_press")
            } else IslandBehaviorDecision(state, IslandDomainAction.None, reason = "pin_ignored_not_preview")
            is IslandEngineEvent.ActivityExpandedByUser -> when {
                state.ownership == IslandInteractionOwnership.REPLY_ACTIVE ||
                    state.ownership == IslandInteractionOwnership.INTERRUPTED ->
                    IslandBehaviorDecision(state, IslandDomainAction.None, reason = "activity_expand_ignored_protected_owner")
                event.expanded -> IslandBehaviorDecision(
                    state.copy(ownership = IslandInteractionOwnership.USER_EXPANDED,
                        targetPresentation = IslandPresentationTarget.USER_EXPANDED),
                    IslandDomainAction.None, reason = "activity_user_expanded_children_enabled")
                state.ownership == IslandInteractionOwnership.USER_EXPANDED -> handleSwipeUp(state)
                else -> IslandBehaviorDecision(state, IslandDomainAction.None, reason = "activity_collapse_noop")
            }
            is IslandEngineEvent.TouchChild -> handleTouchChild(state, event.childKey, nowMonotonic)
            is IslandEngineEvent.ReleaseChild -> handleReleaseChild(state, event.childKey, nowMonotonic, settings)
            is IslandEngineEvent.ArtworkUpdated -> handleArtworkUpdated(state, event)
            is IslandEngineEvent.SummaryChild -> handleSummaryChild(state, event.keys, nowMonotonic, settings)
            is IslandEngineEvent.ClearUnreadBadge -> IslandBehaviorDecision(state.copy(unreadBadge = null), IslandDomainAction.None, reason = "unread_badge_cleared")
        }

        val phases = rawDecision.state.childLifecycles.toMutableMap()
        rawDecision.state.childNotices.forEach {
            phases.putIfAbsent(it.key, ChildLifecycle.QUEUED)
            if (it.isPaused) phases[it.key] = ChildLifecycle.TOUCH_HELD
            else if (event is IslandEngineEvent.ReleaseChild && event.childKey == it.key) phases[it.key] = ChildLifecycle.RELEASED
        }
        state.childNotices.filterNot { old -> rawDecision.state.childNotices.any { it.key == old.key } }.forEach {
            phases[it.key] = if (event is IslandEngineEvent.TapChild && event.childKey == it.key) ChildLifecycle.MAIN_SELECTED else ChildLifecycle.EXITING
        }
        // At most 50 pending + three outgoing render identities. Terminal entries age out deterministically.
        val boundedPhases = phases.entries.toList().takeLast(53).associate { it.key to it.value }
        val retainedKeys = rawDecision.state.queue.notifications.map { it.id }.toSet()
        // D-80: every way out of the pager (timer, swipe, outside tap, close, long press) remembers the page.
        val leftPager = state.targetPresentation == IslandPresentationTarget.PAGER && state.selectedKey != null &&
            !state.childPrivacy.deviceLocked && rawDecision.state.targetPresentation !in setOf(
                IslandPresentationTarget.PAGER, IslandPresentationTarget.REPLY
            )
        val finalChildren = rawDecision.state.childNotices.filter { it.key in retainedKeys && it.key != rawDecision.state.selectedKey }
        val pagerMemory = if (leftPager) rawDecision.copy(state = rawDecision.state.copy(
            lastClosedNotificationKey = state.selectedKey,
            lastClosedAtMonotonic = nowMonotonic,
            lastClosedQueueKeys = state.queue.notifications.mapTo(mutableSetOf()) { it.id }
        )) else rawDecision
        val decision = pagerMemory.copy(state = pagerMemory.state.copy(
            ownership = if (rawDecision.state.ownership == IslandInteractionOwnership.CHILD_INTERACTION && rawDecision.state.childNotices.none { it.isPaused }) rawDecision.state.previousOwnership else rawDecision.state.ownership,
            lastClosedNotificationKey = pagerMemory.state.lastClosedNotificationKey
                ?.takeIf { key -> rawDecision.state.queue.notifications.any { it.id == key } },
            childLifecycles = if (rawDecision.state.childHost == ChildHost.NONE && (rawDecision.state.ownership == IslandInteractionOwnership.INTERRUPTED ||
                rawDecision.state.targetPresentation in setOf(IslandPresentationTarget.COMPACT, IslandPresentationTarget.IDLE, IslandPresentationTarget.HIDDEN, IslandPresentationTarget.QUICK_CONTROLS))) emptyMap() else boundedPhases,
            childNotices = finalChildren,
            childHost = if (finalChildren.isEmpty()) ChildHost.NONE else rawDecision.state.childHost,
            unreadBadge = rawDecision.state.unreadBadge?.let { badge ->
                badge.keys.filter { it in retainedKeys }.takeIf { it.isNotEmpty() }?.let { badge.copy(keys = it) }
            },
            mergedCounts = rawDecision.state.mergedCounts.filterKeys { it in retainedKeys },
            deferredChildKeys = rawDecision.state.deferredChildKeys.filter { it in retainedKeys }
        ))
        // Generate debug trace record
        val traceRecord = IslandEventTrace.record(
            nowMonotonic = nowMonotonic,
            eventType = event.javaClass.simpleName,
            rawKey = state.selectedKey,
            queueCount = decision.state.queue.notifications.size,
            ownershipBefore = initialOwnership.name,
            ownershipAfter = decision.state.ownership.name,
            presentationBefore = initialPresentation.name,
            presentationAfter = decision.state.targetPresentation.name,
            action = decision.action.name,
            reason = decision.reason
        )

        return decision.copy(effects = decision.effects + IslandSideEffect.LogTrace(traceRecord))
    }

    private fun handleIngest(
        state: IslandBehaviorState,
        event: IslandEngineEvent.IngestNotification,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        val incoming = event.notification

        // Same-source updates are authoritative copy updates, never fresh arrivals.
        if (!event.isRestored && state.queue.notifications.any { it.id == incoming.id }) {
            return handleUpdate(state, IslandEngineEvent.UpdateNotification(incoming), nowMonotonic, settings, event.host, event.autoExpand)
        }
        // 1. Classification check
        val classification = NotificationEventPolicy.evaluate(
            incoming,
            restored = event.isRestored,
            recognizedActivity = event.recognizedActivity
        )
        if (classification.kind == NotificationEventKind.IGNORED) {
            return IslandBehaviorDecision(
                state = state,
                action = IslandDomainAction.SuppressMinorUpdate,
                reason = "ignored_by_event_policy:${classification.reason}"
            )
        }

        // 2. Check tombstone / suppression (UX-C08, UX-C09)
        val existingTombstone = state.tombstones[incoming.id]
        var isMilestoneResurfacing = event.isMilestone
        val updatedTombstones = state.tombstones.toMutableMap()

        if (existingTombstone != null) {
            when (val eval = IslandSuppressionTombstoneRegistry.evaluateUpdate(incoming, existingTombstone)) {
                is MilestoneEvaluation.SuppressedMinorUpdate -> {
                    return IslandBehaviorDecision(
                        state = state,
                        action = IslandDomainAction.SuppressMinorUpdate,
                        reason = "tombstone_suppressed_minor_update"
                    )
                }
                is MilestoneEvaluation.ResurfaceMilestone -> {
                    isMilestoneResurfacing = true
                    updatedTombstones[incoming.id] = IslandSuppressionTombstoneRegistry.updateTombstoneAfterResurface(
                        existingTombstone, incoming, nowMonotonic
                    )
                }
                is MilestoneEvaluation.NotSuppressed -> {
                    updatedTombstones.remove(incoming.id)
                }
            }
        }

        if (event.isRestored) {
            val queue = reducer.reduce(state.queue, NotificationEvent.Posted(incoming, isSilentUpdate = true))
            val idle = state.ownership == IslandInteractionOwnership.SYSTEM_IDLE
            return IslandBehaviorDecision(
                state.copy(
                    queue = queue,
                    selectedKey = if (idle) queue.activeNotificationId else state.selectedKey,
                    targetPresentation = if (idle) IslandPresentationTarget.COMPACT else state.targetPresentation,
                    tombstones = updatedTombstones
                ),
                IslandDomainAction.KeepSelectedKey,
                reason = "snapshot_entry_reconciled_quietly"
            )
        }

        val quietArrival = incoming.suppressAutomaticPresentation || (state.focusMode && !incoming.isPriority) ||
            incoming.isLowValue()
        val critical = NotificationInterruptionPolicy.isCriticalInterruption(incoming)
        val hosted = event.host != ChildHost.NONE
        // During a call only people and critical alerts may emerge; everything else waits in the badge.
        val heldByCall = event.host == ChildHost.CALL && !critical && !incoming.isPersonMessage()
        if (state.childPrivacy.deviceLocked && incoming.hideOnLock) {
            return queueQuietly(state, incoming, updatedTombstones, badge = false, reason = "secret_on_lock_queued")
        }
        mergeBurst(state, incoming, updatedTombstones)?.let { return it }
        when (state.ownership) {
            IslandInteractionOwnership.REPLY_ACTIVE -> return queueQuietly(
                state, incoming, updatedTombstones, badge = true, deferChild = !quietArrival, reason = "reply_active_badge_only"
            )
            IslandInteractionOwnership.INTERRUPTED -> return if (event.host == ChildHost.CALL && !quietArrival && !heldByCall) {
                spawnChild(state, incoming, event.host, updatedTombstones, isMilestoneResurfacing, nowMonotonic, settings, "call_person_message_spawn_child")
            } else {
                queueQuietly(state, incoming, updatedTombstones, badge = true, reason = "arrival_deferred_during_call", action = IslandDomainAction.None)
            }
            // UX-C04 / PD-004 / A06: whatever the user reads (or the preview on screen) keeps the surface; arrivals emerge below.
            IslandInteractionOwnership.USER_EXPANDED,
            IslandInteractionOwnership.PAGER_ACTIVE,
            IslandInteractionOwnership.CHILD_INTERACTION,
            IslandInteractionOwnership.TRANSIENT_PREVIEW -> return if (quietArrival) {
                queueQuietly(state, incoming, updatedTombstones, badge = hosted, reason = "quiet_arrival_queued")
            } else {
                spawnChild(
                    state, incoming, event.host, updatedTombstones, isMilestoneResurfacing, nowMonotonic, settings,
                    if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) "transient_preview_active_spawn_child"
                    else "user_expanded_active_pin_selection_spawn_child"
                )
            }
            else -> Unit
        }
        // D-85: a compact activity, call, music pill or Quick Controls stays; the arrival emerges below it.
        if (hosted) {
            return if (quietArrival || heldByCall) queueQuietly(state, incoming, updatedTombstones, badge = true, reason = "hosted_arrival_badge_only")
            else spawnChild(state, incoming, event.host, updatedTombstones, isMilestoneResurfacing, nowMonotonic, settings, "hosted_parent_spawn_child")
        }

        // 5. Default intake from IDLE or COMPACT
        val updatedQueue = reducer.reduce(
            state.queue,
            NotificationEvent.Posted(incoming, isSilentUpdate = false)
        )
        val rateLimited = !isMilestoneResurfacing && !critical && (
            state.lastExpansionAtMonotonic?.let { nowMonotonic - it < settings.expansionGapMs } == true ||
                state.lastPreviewByPackage[incoming.packageName]?.let { nowMonotonic - it < settings.appPreviewGapMs } == true
            )

        // Stage 0A: Respect notification preview eligibility
        if (!event.autoExpand || quietArrival || rateLimited) {
            val shownInCompact = event.autoExpand && !quietArrival
            val decision = IslandBehaviorDecision(
                state = state.copy(
                    queue = updatedQueue,
                    selectedKey = incoming.id,
                    ownership = IslandInteractionOwnership.SYSTEM_IDLE,
                    targetPresentation = IslandPresentationTarget.COMPACT,
                    tombstones = updatedTombstones,
                    activeToken = if (shownInCompact) state.activeToken + 1 else state.activeToken
                ),
                action = IslandDomainAction.CollapseToCompact,
                effects = emptyList(),
                reason = if (shownInCompact) "preview_rate_limited_stay_compact" else "ingest_auto_expand_disabled_stay_compact"
            )
            // A rate-limited arrival gets its own 5 s compact; the previous idle-out must not cut it short.
            return if (shownInCompact) decision.withCompactIdle(settings) else decision
        }

        val nextToken = state.activeToken + 1
        val duration = if (isMilestoneResurfacing) settings.milestoneDurationMs else NotificationDisplayDurationPolicy.previewMs(
            settings.previewDurationMs, maxOf(incoming.text.length, incoming.expandedText.length)
        )
        val action = if (isMilestoneResurfacing) IslandDomainAction.ResurfaceMilestone else IslandDomainAction.ExpandNotification

        return IslandBehaviorDecision(
            state = state.copy(
                queue = updatedQueue,
                selectedKey = incoming.id,
                ownership = IslandInteractionOwnership.TRANSIENT_PREVIEW,
                targetPresentation = IslandPresentationTarget.TRANSIENT_PREVIEW,
                activeToken = nextToken,
                readablePreviewToken = null,
                pendingPreviewDurationMs = duration,
                tombstones = updatedTombstones,
                lastExpansionAtMonotonic = nowMonotonic,
                lastPreviewByPackage = state.lastPreviewByPackage.filterValues { nowMonotonic - it < settings.appPreviewGapMs } +
                    (incoming.packageName to nowMonotonic)
            ),
            action = action,
            effects = emptyList(),
            reason = if (isMilestoneResurfacing) "milestone_resurfaced_transient" else "new_notification_auto_preview"
        )
    }

    private fun queueQuietly(
        state: IslandBehaviorState,
        incoming: NotificationInfo,
        tombstones: Map<String, IslandTombstone>,
        badge: Boolean,
        reason: String,
        deferChild: Boolean = false,
        action: IslandDomainAction = IslandDomainAction.KeepSelectedKey
    ): IslandBehaviorDecision = IslandBehaviorDecision(
        state.copy(
            queue = reducer.reduce(state.queue, NotificationEvent.Posted(incoming, isSilentUpdate = true)),
            tombstones = tombstones,
            unreadBadge = if (badge) state.unreadBadge.with(listOf(incoming.id), incoming.packageName) else state.unreadBadge,
            deferredChildKeys = if (deferChild) state.deferredChildKeys - incoming.id + incoming.id else state.deferredChildKeys
        ),
        action,
        reason = reason
    )

    private fun spawnChild(
        state: IslandBehaviorState,
        incoming: NotificationInfo,
        host: ChildHost,
        tombstones: Map<String, IslandTombstone>,
        isMilestone: Boolean,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings,
        reason: String,
        queue: NotificationQueueState = reducer.reduce(state.queue, NotificationEvent.Posted(incoming, isSilentUpdate = true)),
        summaryCount: Int = 0
    ): IslandBehaviorDecision {
        val childToken = state.nextChildToken
        val newChild = ChildNotice(
            key = incoming.id,
            packageName = incoming.packageName,
            appName = incoming.appName,
            title = incoming.title,
            text = incoming.text,
            timestamp = incoming.timestamp,
            expiresAtMonotonic = nowMonotonic + settings.childDurationMs,
            isMilestone = isMilestone,
            token = childToken,
            messageCount = state.mergedCounts[incoming.id] ?: 1,
            summaryCount = summaryCount
        )
        val candidates = listOf(newChild) + state.childNotices.filterNot { it.key == incoming.id }
        val kept = candidates.filter { child -> queue.notifications.any { it.id == child.key } }
            .take(settings.maxChildNotices.coerceIn(0, 50))
        val evicted = candidates.filterNot { it in kept }
        return IslandBehaviorDecision(
            state = state.copy(
                queue = queue,
                childNotices = kept,
                tombstones = tombstones,
                nextChildToken = childToken + 1,
                childHost = if (host != ChildHost.NONE) host else state.childHost,
                unreadBadge = state.unreadBadge?.let { b -> b.copy(keys = b.keys - incoming.id).takeIf { it.keys.isNotEmpty() } }
            ),
            action = IslandDomainAction.UpsertChildNotice,
            effects = listOf(IslandSideEffect.StartChildTimer(incoming.id, childToken, settings.childDurationMs)) +
                evicted.map { IslandSideEffect.CancelChildTimer(it.key) },
            reason = reason
        )
    }

    /** Same conversation while its preview or child is up: update in place with a count, never re-expand. */
    private fun mergeBurst(
        state: IslandBehaviorState,
        incoming: NotificationInfo,
        tombstones: Map<String, IslandTombstone>
    ): IslandBehaviorDecision? {
        val key = incoming.mergeKey()
        if (key == incoming.id) return null
        val sibling = state.queue.notifications.firstOrNull { it.id != incoming.id && it.mergeKey() == key } ?: return null
        val previewing = state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW && state.selectedKey == sibling.id
        if (!previewing && state.childNotices.none { it.key == sibling.id }) return null
        val count = (state.mergedCounts[sibling.id] ?: 1) + 1
        val queue = reducer.reduce(state.queue, NotificationEvent.Posted(incoming, isSilentUpdate = true))
        return if (previewing) IslandBehaviorDecision(
            state.copy(
                queue = reducer.reduce(queue, NotificationEvent.Selected(incoming.id)),
                selectedKey = incoming.id,
                tombstones = tombstones,
                mergedCounts = state.mergedCounts - sibling.id + (incoming.id to count)
            ),
            IslandDomainAction.KeepSelectedKey,
            reason = "burst_merged_into_preview"
        ) else IslandBehaviorDecision(
            state.copy(
                queue = queue,
                tombstones = tombstones,
                mergedCounts = state.mergedCounts + (sibling.id to count),
                childNotices = state.childNotices.map {
                    if (it.key == sibling.id) it.copy(title = incoming.title, text = incoming.text, timestamp = incoming.timestamp, messageCount = count) else it
                }
            ),
            IslandDomainAction.UpsertChildNotice,
            reason = "burst_merged_into_child"
        )
    }

    private fun handleUpdate(
        state: IslandBehaviorState,
        event: IslandEngineEvent.UpdateNotification,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings,
        host: ChildHost = ChildHost.NONE,
        autoExpand: Boolean = true
    ): IslandBehaviorDecision {
        val incoming = event.notification
        val existingIndex = state.queue.notifications.indexOfFirst { it.id == incoming.id }

        if (existingIndex == -1) {
            // Not in queue: treat as fresh ingest
            return handleIngest(state, IslandEngineEvent.IngestNotification(incoming, host = host), nowMonotonic, settings)
        }

        // A27: a genuinely new chat message on the same key re-arrives (preview / child), unless the user is reading it.
        val previous = state.queue.notifications[existingIndex]
        val onScreenNow = state.selectedKey == incoming.id && state.ownership in setOf(
            IslandInteractionOwnership.TRANSIENT_PREVIEW, IslandInteractionOwnership.USER_EXPANDED,
            IslandInteractionOwnership.PAGER_ACTIVE, IslandInteractionOwnership.REPLY_ACTIVE
        )
        val newMessage = isNewChatMessage(previous, incoming)
        val hasChild = state.childNotices.any { it.key == incoming.id }
        if (newMessage && !onScreenNow && !hasChild) {
            val withoutItem = state.copy(
                queue = reducer.reduce(state.queue, NotificationEvent.Removed(incoming.id)),
                childNotices = state.childNotices.filterNot { it.key == incoming.id }
            )
            return handleIngest(withoutItem, IslandEngineEvent.IngestNotification(incoming, autoExpand = autoExpand, host = host), nowMonotonic, settings)
        }
        val mergedCount = if (newMessage) (state.mergedCounts[incoming.id] ?: 1) + 1 else null

        // In-place update (A11): preserve selectedKey and active page
        val updatedQueue = reducer.reduce(
            state.queue,
            NotificationEvent.Posted(incoming, isSilentUpdate = true)
        )

        // Also update child notice in-place if present
        val updatedChildren = state.childNotices.map { child ->
            if (child.key == incoming.id) {
                child.copy(title = incoming.title, text = incoming.text, timestamp = incoming.timestamp,
                    messageCount = mergedCount ?: child.messageCount)
            } else child
        }

        return IslandBehaviorDecision(
            state = state.copy(
                queue = updatedQueue,
                childNotices = updatedChildren,
                mergedCounts = mergedCount?.let { state.mergedCounts + (incoming.id to it) } ?: state.mergedCounts
            ),
            action = IslandDomainAction.SuppressMinorUpdate,
            reason = "same_key_in_place_update"
        )
    }

    private fun handleRemove(
        state: IslandBehaviorState,
        notificationId: String
    ): IslandBehaviorDecision {
        // Clear tombstone when source removes notification (A28)
        val updatedTombstones = state.tombstones.filterKeys { it != notificationId }

        // Remove from child notices if present (A39: no ghost child)
        val updatedChildren = state.childNotices.filterNot { it.key == notificationId }
        val cancelChildEffect = if (state.childNotices.any { it.key == notificationId }) {
            listOf(IslandSideEffect.CancelChildTimer(notificationId))
        } else emptyList()

        // Update queue
        val updatedQueue = reducer.reduce(state.queue, NotificationEvent.Removed(notificationId))

        // Check selectedKey resolution (UX-C05 / A13 / A14 / A15)
        val wasSelected = state.selectedKey == notificationId
        val cancelTimerEffect = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW && wasSelected) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()
        val removeEffects = cancelChildEffect + cancelTimerEffect
        val remainingOwnership = ownershipAfterChildRemoval(state, updatedChildren)

        if (cancelTimerEffect.isNotEmpty()) {
            return endRemovedPreview(state, updatedQueue, updatedTombstones, removeEffects)
        }

        if (!wasSelected) {
            // Non-selected item removed: selectedKey stays valid, count decrements (A15)
            return IslandBehaviorDecision(
                state = state.copy(
                    queue = updatedQueue,
                    childNotices = updatedChildren,
                    ownership = remainingOwnership,
                    tombstones = updatedTombstones
                ),
                action = IslandDomainAction.KeepSelectedKey,
                effects = cancelChildEffect,
                reason = "non_selected_removed"
            )
        }

        // Selected item was removed
        if (updatedQueue.notifications.isEmpty()) {
            // Final item removed and no active activities -> return directly to Idle (UX-C07 / A16 / A20)
            return IslandBehaviorDecision(
                state = state.copy(
                    queue = updatedQueue,
                    selectedKey = null,
                    ownership = IslandInteractionOwnership.SYSTEM_IDLE,
                    targetPresentation = IslandPresentationTarget.IDLE,
                    childNotices = emptyList(),
                    tombstones = updatedTombstones
                ),
                action = IslandDomainAction.CollapseToCompact,
                effects = removeEffects,
                reason = "final_item_removed_return_idle"
            )
        }

        // Surviving neighbor selected: next-else-previous (UX-C05 / A13 / A14)
        val nextKey = updatedQueue.activeNotificationId
        val nextPresentation = state.targetPresentation

        return IslandBehaviorDecision(
            state = state.copy(
                queue = updatedQueue,
                selectedKey = nextKey,
                targetPresentation = nextPresentation,
                ownership = remainingOwnership,
                childNotices = updatedChildren,
                tombstones = updatedTombstones
            ),
            action = IslandDomainAction.SelectNextOrPrevious,
            effects = removeEffects,
            reason = "selected_item_removed_select_neighbor"
        )
    }

    private fun ownershipAfterChildRemoval(
        state: IslandBehaviorState,
        children: List<ChildNotice>
    ): IslandInteractionOwnership =
        if (state.ownership == IslandInteractionOwnership.CHILD_INTERACTION && children.none { it.isPaused }) {
            state.previousOwnership
        } else {
            state.ownership
        }

    private fun endRemovedPreview(
        state: IslandBehaviorState,
        queue: NotificationQueueState,
        tombstones: Map<String, IslandTombstone>,
        effects: List<IslandSideEffect>
    ): IslandBehaviorDecision = IslandBehaviorDecision(
        state = state.copy(
            queue = queue,
            selectedKey = queue.activeNotificationId,
            ownership = IslandInteractionOwnership.SYSTEM_IDLE,
            targetPresentation = if (queue.notifications.isEmpty()) {
                IslandPresentationTarget.IDLE
            } else {
                IslandPresentationTarget.COMPACT
            },
            childNotices = emptyList(),
            tombstones = tombstones
        ),
        action = IslandDomainAction.CollapseToCompact,
        effects = effects,
        reason = "preview_source_removed"
    )

    private fun handleReconcile(
        state: IslandBehaviorState,
        activeKeys: Set<String>
    ): IslandBehaviorDecision {
        var currentQueue = state.queue
        val keysToRemove = state.queue.notifications.map { it.id }.filterNot { it in activeKeys }

        keysToRemove.forEach { key ->
            currentQueue = reducer.reduce(currentQueue, NotificationEvent.Removed(key))
        }

        val updatedChildren = state.childNotices.filter { it.key in activeKeys }
        val cancelChildEffects = state.childNotices.filterNot { it.key in activeKeys }
            .map { IslandSideEffect.CancelChildTimer(it.key) }
        val updatedTombstones = state.tombstones.filterKeys { it in activeKeys }

        val wasSelected = state.selectedKey != null && state.selectedKey !in activeKeys
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW && wasSelected) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        if (cancelTimerEffects.isNotEmpty()) {
            return endRemovedPreview(state, currentQueue, updatedTombstones, cancelChildEffects + cancelTimerEffects)
        }

        val newSelected = if (state.selectedKey in activeKeys) {
            state.selectedKey
        } else {
            currentQueue.activeNotificationId
        }

        val targetPresentation = if (currentQueue.notifications.isEmpty()) {
            IslandPresentationTarget.IDLE
        } else {
            state.targetPresentation
        }

        return IslandBehaviorDecision(
            state = state.copy(
                queue = currentQueue,
                selectedKey = newSelected,
                ownership = ownershipAfterChildRemoval(state, updatedChildren),
                targetPresentation = targetPresentation,
                childNotices = updatedChildren,
                tombstones = updatedTombstones
            ),
            action = IslandDomainAction.KeepSelectedKey,
            effects = cancelChildEffects + cancelTimerEffects,
            reason = "reconcile_active_sources"
        )
    }

    private fun handleTapCompact(
        state: IslandBehaviorState,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        val count = state.queue.notifications.size
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        return clearedBadge(when {
            // UX-C01 / A01: 0 notifications + idle -> Open Quick Controls
            count == 0 -> {
                IslandBehaviorDecision(
                    state = state.copy(
                        ownership = IslandInteractionOwnership.USER_EXPANDED,
                        targetPresentation = IslandPresentationTarget.QUICK_CONTROLS
                    ),
                    action = IslandDomainAction.OpenQuickControls,
                    effects = cancelTimerEffects,
                    reason = "idle_tap_opens_quick_controls"
                )
            }
            // UX-C02 / A02: Exactly 1 notification -> Expand single card
            count == 1 -> {
                val targetKey = state.queue.notifications.first().id
                IslandBehaviorDecision(
                    state = state.copy(
                        selectedKey = targetKey,
                        queue = state.queue.copy(activeNotificationId = targetKey),
                        ownership = IslandInteractionOwnership.USER_EXPANDED,
                        targetPresentation = IslandPresentationTarget.USER_EXPANDED
                    ),
                    action = IslandDomainAction.ExpandNotification,
                    effects = cancelTimerEffects,
                    reason = "single_notification_expand"
                )
            }
            // UX-C03 / A03: >= 2 notifications -> Open horizontal pager, newest first
            else -> {
                val newestNotification = state.queue.notifications.maxWithOrNull(
                    compareBy<NotificationInfo> { it.timestamp }.thenBy { it.id }
                ) ?: state.queue.notifications.first()
                // D-80: reopen where the user stopped reading, unless something new arrived since.
                val recentKey = state.lastClosedNotificationKey?.takeIf { key ->
                    !state.childPrivacy.deviceLocked &&
                        state.queue.notifications.any { it.id == key } &&
                        state.queue.notifications.all { it.id in state.lastClosedQueueKeys }
                }
                val targetKey = recentKey ?: newestNotification.id
                IslandBehaviorDecision(
                    state = state.copy(
                        selectedKey = targetKey,
                        queue = state.queue.copy(activeNotificationId = targetKey),
                        ownership = IslandInteractionOwnership.PAGER_ACTIVE,
                        targetPresentation = IslandPresentationTarget.PAGER
                    ),
                    action = IslandDomainAction.OpenPager,
                    effects = cancelTimerEffects,
                    reason = "multi_notification_open_pager"
                )
            }
        })
    }

    private fun clearedBadge(decision: IslandBehaviorDecision): IslandBehaviorDecision =
        decision.copy(state = decision.state.copy(unreadBadge = null))

    private fun handleTapExpandedBody(state: IslandBehaviorState): IslandBehaviorDecision {
        if (state.ownership != IslandInteractionOwnership.TRANSIENT_PREVIEW || state.selectedKey == null) {
            return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "expanded_background_tap")
        }
        val paged = state.queue.notifications.size > 1
        return IslandBehaviorDecision(
            state = state.copy(
                ownership = if (paged) IslandInteractionOwnership.PAGER_ACTIVE else IslandInteractionOwnership.USER_EXPANDED,
                targetPresentation = if (paged) IslandPresentationTarget.PAGER else IslandPresentationTarget.USER_EXPANDED
            ),
            action = IslandDomainAction.KeepSelectedKey,
            effects = listOf(IslandSideEffect.CancelTimer(state.activeToken)),
            reason = "preview_claimed_on_body_tap"
        )
    }

    private fun handleTapChild(
        state: IslandBehaviorState,
        childKey: String,
        expectedArrivalToken: Long?,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        if (expectedArrivalToken != null && state.childNotices.none { it.key == childKey && it.arrivalToken == expectedArrivalToken }) return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "stale_child_identity")
        if (state.childNotices.none { it.key == childKey } || state.queue.notifications.none { it.id == childKey }) {
            return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "stale_child_promotion_ignored")
        }
        // UX-C12 / A34: the child takes the card in place; the old main card drops to a child (D-85).
        val oldMain = state.selectedKey?.takeIf { it != childKey && state.childHost == ChildHost.NONE &&
            state.targetPresentation in setOf(IslandPresentationTarget.USER_EXPANDED, IslandPresentationTarget.PAGER, IslandPresentationTarget.TRANSIENT_PREVIEW)
        }?.let { key -> state.queue.notifications.firstOrNull { it.id == key } }
        val promoted = state.copy(
            selectedKey = childKey,
            queue = reducer.reduce(state.queue, NotificationEvent.Selected(childKey)),
            childNotices = state.childNotices.filterNot { it.key == childKey },
            ownership = IslandInteractionOwnership.USER_EXPANDED,
            targetPresentation = IslandPresentationTarget.USER_EXPANDED,
            unreadBadge = state.unreadBadge?.let { b -> b.copy(keys = b.keys - childKey).takeIf { it.keys.isNotEmpty() } }
        )
        val swapped = oldMain?.let {
            spawnChild(promoted, it, ChildHost.NONE, promoted.tombstones, false, nowMonotonic, settings, "", queue = promoted.queue)
        }
        return IslandBehaviorDecision(
            state = swapped?.state ?: promoted,
            action = IslandDomainAction.ExpandNotification,
            effects = listOf(IslandSideEffect.CancelChildTimer(childKey)) + swapped?.effects.orEmpty(),
            reason = "child_promoted_to_main"
        )
    }

    private fun handleCloseButton(
        state: IslandBehaviorState,
        explicitKey: String?,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        val keyToDismiss = explicitKey ?: state.selectedKey ?: state.queue.activeNotificationId
            ?: return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "no_item_to_dismiss")

        val targetItem = state.queue.notifications.firstOrNull { it.id == keyToDismiss }
            ?: return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "dismiss_target_missing")
        val remainingChildren = state.childNotices.filterNot { it.key == keyToDismiss }

        // Evaluate whether system dismissal is enabled and permitted (A17 vs A18 vs A19)
        val canSystemDismiss = settings.defaultOsDismiss && targetItem.isClearable

        val cancelChildEffects = if (state.childNotices.any { it.key == keyToDismiss }) {
            listOf(IslandSideEffect.CancelChildTimer(keyToDismiss))
        } else emptyList()

        val effects = (if (canSystemDismiss) {
            listOf(IslandSideEffect.CancelAndroidNotification(keyToDismiss))
        } else {
            emptyList()
        }) + cancelChildEffects

        val action = if (canSystemDismiss) {
            IslandDomainAction.RequestSystemDismiss
        } else {
            IslandDomainAction.DismissIslandOnly
        }

        // Create tombstone for Island-only dismissal (UX-C08, UX-C09, A21)
        val updatedTombstones = state.tombstones.toMutableMap()
        updatedTombstones[keyToDismiss] = IslandSuppressionTombstoneRegistry.createTombstone(targetItem, nowMonotonic)

        // Remove from queue
        val updatedQueue = reducer.reduce(state.queue, NotificationEvent.Removed(keyToDismiss))

        if (updatedQueue.notifications.isEmpty()) {
            // Final item removed -> return to Idle compact directly (UX-C07 / A20)
            return IslandBehaviorDecision(
                state = state.copy(
                    queue = updatedQueue,
                    selectedKey = null,
                    ownership = IslandInteractionOwnership.SYSTEM_IDLE,
                    targetPresentation = IslandPresentationTarget.IDLE,
                    childNotices = emptyList(),
                    tombstones = updatedTombstones
                ),
                action = action,
                effects = effects,
                reason = "dismiss_final_item_return_idle"
            )
        }

        // Surviving item selected
        val nextKey = updatedQueue.activeNotificationId
        val nextPresentation = state.targetPresentation

        return IslandBehaviorDecision(
            state = state.copy(
                queue = updatedQueue,
                selectedKey = nextKey,
                targetPresentation = nextPresentation,
                ownership = ownershipAfterChildRemoval(state, remainingChildren),
                childNotices = remainingChildren,
                tombstones = updatedTombstones
            ),
            action = action,
            effects = effects,
            reason = if (canSystemDismiss) "dismissed_with_os_cancel" else "dismissed_island_only"
        )
    }

    private fun IslandBehaviorDecision.rememberClosedPage(
        previous: IslandBehaviorState,
        nowMonotonic: Long
    ): IslandBehaviorDecision {
        if (previous.targetPresentation != IslandPresentationTarget.PAGER || previous.childPrivacy.deviceLocked) return this
        return copy(state = state.copy(
            lastClosedNotificationKey = previous.selectedKey,
            lastClosedAtMonotonic = nowMonotonic,
            lastClosedQueueKeys = previous.queue.notifications.mapTo(mutableSetOf()) { it.id }
        ))
    }

    private fun handleSwipeUp(state: IslandBehaviorState): IslandBehaviorDecision {
        // U01 / PD-010: Swipe up collapses card to compact, queue and OS shade UNCHANGED
        val cancelChildEffects = state.childNotices.map { IslandSideEffect.CancelChildTimer(it.key) }
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        return IslandBehaviorDecision(
            state = state.copy(
                ownership = IslandInteractionOwnership.SYSTEM_IDLE,
                targetPresentation = if (state.queue.notifications.isEmpty()) IslandPresentationTarget.IDLE else IslandPresentationTarget.COMPACT,
                childNotices = emptyList(), // Children merge visually on collapse (A07)
                unreadBadge = hostedBadge(state)
            ),
            action = IslandDomainAction.CollapseToCompact,
            effects = cancelChildEffects + cancelTimerEffects,
            reason = "swipe_up_collapse_preserve_queue"
        )
    }

    private fun handleOutsideTap(state: IslandBehaviorState): IslandBehaviorDecision {
        // Outside tap collapses card, preserves queue
        val cancelChildEffects = state.childNotices.map { IslandSideEffect.CancelChildTimer(it.key) }
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        return IslandBehaviorDecision(
            state = state.copy(
                ownership = IslandInteractionOwnership.SYSTEM_IDLE,
                targetPresentation = if (state.queue.notifications.isEmpty()) IslandPresentationTarget.IDLE else IslandPresentationTarget.COMPACT,
                childNotices = emptyList(),
                unreadBadge = hostedBadge(state)
            ),
            action = IslandDomainAction.CollapseToCompact,
            effects = cancelChildEffects + cancelTimerEffects,
            reason = "outside_tap_collapse_preserve_queue"
        )
    }

    /** Children under a non-notification parent retract into it as an unread badge instead of vanishing. */
    private fun hostedBadge(state: IslandBehaviorState, children: List<ChildNotice> = state.childNotices): UnreadBadge? =
        if (state.childHost == ChildHost.NONE || children.isEmpty()) state.unreadBadge
        else state.unreadBadge.with(children.map { it.key }, children.last().packageName)

    // Owner 2026-11-18: a settled compact pill idles out after 5 s; queue kept, ongoing items exempt.
    private fun IslandBehaviorDecision.withCompactIdle(settings: IslandBehaviorSettings): IslandBehaviorDecision {
        val active = state.queue.activeNotification ?: return this
        if (state.targetPresentation != IslandPresentationTarget.COMPACT || active.isOngoing) return this
        return copy(effects = effects + IslandSideEffect.StartCompactIdleTimer(state.activeToken, settings.compactIdleMs))
    }

    private fun handleCompactIdleTimeout(state: IslandBehaviorState, token: Long): IslandBehaviorDecision {
        if (token != state.activeToken || state.ownership != IslandInteractionOwnership.SYSTEM_IDLE ||
            state.targetPresentation !in setOf(IslandPresentationTarget.COMPACT, IslandPresentationTarget.IDLE)
        ) return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "stale_compact_idle_ignored")
        return IslandBehaviorDecision(
            state = state.copy(targetPresentation = IslandPresentationTarget.IDLE),
            action = IslandDomainAction.None,
            reason = "compact_idle_out_queue_kept"
        )
    }

    private fun handlePreviewTimeout(
        state: IslandBehaviorState,
        token: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        // Validate correlation token: ignore stale timer from prior event
        if (token != state.activeToken || state.ownership != IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "stale_preview_token_ignored")
        }

        val cancelChildEffects = state.childNotices.map { IslandSideEffect.CancelChildTimer(it.key) }

        // A05 / A07: Preview timeout completes: collapse to compact, merge children visually, keep queue!
        return IslandBehaviorDecision(
            state = state.copy(
                ownership = IslandInteractionOwnership.SYSTEM_IDLE,
                targetPresentation = IslandPresentationTarget.COMPACT,
                childNotices = emptyList() // A07: children visually merge into main
            ),
            action = IslandDomainAction.CollapseToCompact,
            effects = cancelChildEffects,
            reason = "preview_timeout_collapse_merge_children"
        ).withCompactIdle(settings)
    }

    private fun handleChildTimeout(
        state: IslandBehaviorState,
        childKey: String,
        token: Long
    ): IslandBehaviorDecision {
        // A35 / UX-C15: Child expires untouched: visually merges into main, queue unchanged
        val child = state.childNotices.firstOrNull { it.key == childKey }
            ?: return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "child_already_removed")
        if (child.isPaused) {
            return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "child_timeout_ignored_paused")
        }
        if (child.token != token) {
            return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "stale_child_token_ignored")
        }
        val updatedChildren = state.childNotices.filterNot { it.key == childKey }

        return IslandBehaviorDecision(
            state = state.copy(childNotices = updatedChildren, unreadBadge = hostedBadge(state, listOf(child))),
            action = IslandDomainAction.None,
            reason = "child_expired_visual_merge"
        )
    }

    private fun handleTouchChild(
        state: IslandBehaviorState,
        childKey: String,
        nowMonotonic: Long
    ): IslandBehaviorDecision {
        val child = state.childNotices.firstOrNull { it.key == childKey }
            ?: return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "child_not_found")
        if (child.isPaused) return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "child_already_held")
        val owned = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) IslandInteractionOwnership.USER_EXPANDED else state.ownership
        val prev = if (state.ownership != IslandInteractionOwnership.CHILD_INTERACTION) owned else state.previousOwnership
        val updatedChildren = state.childNotices.map {
            if (it.key == childKey) it.copy(isPaused = true, remainingMs = (it.expiresAtMonotonic - nowMonotonic).coerceAtLeast(1L)) else it
        }
        return IslandBehaviorDecision(
            state = state.copy(
                childNotices = updatedChildren,
                ownership = IslandInteractionOwnership.CHILD_INTERACTION,
                previousOwnership = prev,
                targetPresentation = if (state.targetPresentation == IslandPresentationTarget.TRANSIENT_PREVIEW) IslandPresentationTarget.USER_EXPANDED else state.targetPresentation
            ),
            action = IslandDomainAction.None,
            effects = listOf(IslandSideEffect.CancelChildTimer(childKey)) + if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) listOf(IslandSideEffect.CancelTimer(state.activeToken)) else emptyList(),
            reason = "child_touch_pause_timer"
        )
    }

    private fun handleReleaseChild(
        state: IslandBehaviorState,
        childKey: String,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        val child = state.childNotices.firstOrNull { it.key == childKey }
            ?: return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "child_not_found")
        if (!child.isPaused) return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "child_not_held")
        val nextToken = state.nextChildToken
        val updatedChildren = state.childNotices.map {
            if (it.key == childKey) it.copy(
                isPaused = false,
                token = nextToken,
                expiresAtMonotonic = nowMonotonic + child.remainingMs.coerceAtLeast(1L) + settings.childReleaseGraceMs
            ) else it
        }
        val targetOwnership = if (updatedChildren.any { it.isPaused }) { IslandInteractionOwnership.CHILD_INTERACTION } else if (state.previousOwnership != IslandInteractionOwnership.CHILD_INTERACTION) {
            state.previousOwnership
        } else if (state.queue.notifications.size > 1) {
            IslandInteractionOwnership.PAGER_ACTIVE
        } else {
            IslandInteractionOwnership.SYSTEM_IDLE
        }
        return IslandBehaviorDecision(
            state = state.copy(
                childNotices = updatedChildren,
                ownership = targetOwnership,
                nextChildToken = nextToken + 1
            ),
            action = IslandDomainAction.None,
            effects = listOf(IslandSideEffect.StartChildTimer(childKey, nextToken, child.remainingMs.coerceAtLeast(1L) + settings.childReleaseGraceMs)),
            reason = "child_release_reset_timer"
        )
    }

    private fun handleSelectPage(
        state: IslandBehaviorState,
        notificationId: String
    ): IslandBehaviorDecision {
        if (state.queue.notifications.none { it.id == notificationId }) {
            return IslandBehaviorDecision(state = state, action = IslandDomainAction.None, reason = "invalid_page_key")
        }
        val updatedQueue = reducer.reduce(state.queue, NotificationEvent.Selected(notificationId))
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        return IslandBehaviorDecision(
            state = state.copy(
                queue = updatedQueue,
                childNotices = state.childNotices.filterNot { it.key == notificationId },
                selectedKey = notificationId,
                ownership = IslandInteractionOwnership.PAGER_ACTIVE,
                targetPresentation = IslandPresentationTarget.PAGER
            ),
            action = IslandDomainAction.KeepSelectedKey,
            effects = cancelTimerEffects,
            reason = "page_selected"
        )
    }

    private fun handleNextPage(state: IslandBehaviorState): IslandBehaviorDecision {
        val updatedQueue = reducer.reduce(state.queue, NotificationEvent.Next)
        val newKey = updatedQueue.activeNotificationId
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        return IslandBehaviorDecision(
            state = state.copy(
                queue = updatedQueue,
                selectedKey = newKey,
                ownership = IslandInteractionOwnership.PAGER_ACTIVE,
                targetPresentation = IslandPresentationTarget.PAGER
            ),
            action = IslandDomainAction.KeepSelectedKey,
            effects = cancelTimerEffects,
            reason = "next_page"
        )
    }

    private fun handlePreviousPage(state: IslandBehaviorState): IslandBehaviorDecision {
        val updatedQueue = reducer.reduce(state.queue, NotificationEvent.Previous)
        val newKey = updatedQueue.activeNotificationId
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        return IslandBehaviorDecision(
            state = state.copy(
                queue = updatedQueue,
                selectedKey = newKey,
                ownership = IslandInteractionOwnership.PAGER_ACTIVE,
                targetPresentation = IslandPresentationTarget.PAGER
            ),
            action = IslandDomainAction.KeepSelectedKey,
            effects = cancelTimerEffects,
            reason = "previous_page"
        )
    }

    private fun handleIncomingCall(state: IslandBehaviorState): IslandBehaviorDecision {
        if (state.ownership == IslandInteractionOwnership.INTERRUPTED) return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "call_already_owns_surface")
        // C01: Incoming call preempts ordinary preview, preserves suspended state
        val cancelChildEffects = state.childNotices.map { IslandSideEffect.CancelChildTimer(it.key) }
        val cancelTimerEffects = if (state.ownership == IslandInteractionOwnership.TRANSIENT_PREVIEW) {
            listOf(IslandSideEffect.CancelTimer(state.activeToken))
        } else emptyList()

        return IslandBehaviorDecision(
            state = state.copy(
                suspendedBeforeCall = state,
                ownership = IslandInteractionOwnership.INTERRUPTED,
                targetPresentation = IslandPresentationTarget.USER_EXPANDED,
                childNotices = emptyList(),
                unreadBadge = hostedBadge(state)
            ),
            action = IslandDomainAction.ExpandNotification,
            effects = cancelChildEffects + cancelTimerEffects,
            reason = "incoming_call_preemption"
        )
    }

    private fun handleCallEnded(state: IslandBehaviorState, nowMonotonic: Long): IslandBehaviorDecision {
        val restore = state.suspendedBeforeCall

        val sourceExists = restore?.selectedKey?.let { key -> state.queue.notifications.any { it.id == key } } == true
        val canRestoreReader = restore != null && sourceExists && !state.childPrivacy.deviceLocked &&
            restore.ownership in setOf(IslandInteractionOwnership.USER_EXPANDED, IslandInteractionOwnership.PAGER_ACTIVE, IslandInteractionOwnership.REPLY_ACTIVE)
        val restoredChildren = if (canRestoreReader) restore!!.childNotices.filter { child ->
            state.queue.notifications.any { it.id == child.key } && (child.isPaused || child.expiresAtMonotonic > nowMonotonic)
        } else emptyList()
        val children = (state.childNotices + restoredChildren).distinctBy { it.key }
        return if (restore != null && state.queue.notifications.isNotEmpty()) {
            IslandBehaviorDecision(
                state = restore.copy(
                    suspendedBeforeCall = null,
                    queue = state.queue,
                    childPrivacy = state.childPrivacy,
                    selectedKey = restore.selectedKey?.takeIf { key -> state.queue.notifications.any { it.id == key } } ?: state.queue.activeNotificationId,
                    childNotices = children,
                    childLifecycles = (restore.childLifecycles + state.childLifecycles).filterKeys { key -> children.any { it.key == key } },
                    childHost = if (state.childNotices.isNotEmpty()) ChildHost.NOTIFICATION else restore.childHost,
                    tombstones = state.tombstones,
                    nextChildToken = maxOf(state.nextChildToken, restore.nextChildToken),
                    unreadBadge = state.unreadBadge,
                    mergedCounts = state.mergedCounts,
                    lastExpansionAtMonotonic = state.lastExpansionAtMonotonic,
                    lastPreviewByPackage = state.lastPreviewByPackage,
                    deferredChildKeys = state.deferredChildKeys,
                    ownership = if (canRestoreReader) restore.ownership else IslandInteractionOwnership.SYSTEM_IDLE,
                    targetPresentation = if (canRestoreReader) restore.targetPresentation else IslandPresentationTarget.COMPACT
                ),
                action = if (canRestoreReader) IslandDomainAction.KeepSelectedKey else IslandDomainAction.CollapseToCompact,
                effects = restoredChildren.filter { it.hasSettled && !it.isPaused }.map {
                    IslandSideEffect.StartChildTimer(it.key, it.token, (it.expiresAtMonotonic - nowMonotonic).coerceAtLeast(1L))
                },
                reason = "call_ended_restore_suspended_state"
            )
        } else {
            IslandBehaviorDecision(
                state = state.copy(
                    suspendedBeforeCall = null,
                    ownership = IslandInteractionOwnership.SYSTEM_IDLE,
                    targetPresentation = if (state.queue.notifications.isEmpty()) IslandPresentationTarget.IDLE else IslandPresentationTarget.COMPACT
                ),
                action = IslandDomainAction.CollapseToCompact,
                reason = "call_ended_return_compact"
            )
        }
    }

    private fun handleStartReply(state: IslandBehaviorState): IslandBehaviorDecision {
        return IslandBehaviorDecision(
            state = state.copy(
                ownership = IslandInteractionOwnership.REPLY_ACTIVE,
                targetPresentation = IslandPresentationTarget.REPLY
            ),
            action = IslandDomainAction.None,
            reason = "reply_mode_started"
        )
    }

    private fun handleExitReply(state: IslandBehaviorState, nowMonotonic: Long, settings: IslandBehaviorSettings): IslandBehaviorDecision {
        val exited = state.copy(
            ownership = IslandInteractionOwnership.USER_EXPANDED,
            targetPresentation = IslandPresentationTarget.USER_EXPANDED,
            deferredChildKeys = emptyList()
        )
        return state.deferredChildKeys.mapNotNull { key -> state.queue.notifications.firstOrNull { it.id == key } }
            .fold(IslandBehaviorDecision(exited, IslandDomainAction.None, reason = "reply_mode_exited")) { acc, held ->
                val spawned = spawnChild(acc.state, held, ChildHost.NONE, acc.state.tombstones, false, nowMonotonic, settings, acc.reason, queue = acc.state.queue)
                spawned.copy(action = acc.action, effects = acc.effects + spawned.effects)
            }
    }

    private fun handleSummaryChild(
        state: IslandBehaviorState,
        keys: List<String>,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        val live = keys.filter { key -> state.queue.notifications.any { it.id == key } }
        val anchor = live.lastOrNull { it != state.selectedKey }?.let { key -> state.queue.notifications.first { it.id == key } }
            ?: return IslandBehaviorDecision(state, IslandDomainAction.None, reason = "summary_child_nothing_to_show")
        return spawnChild(state, anchor, ChildHost.NOTIFICATION, state.tombstones, false, nowMonotonic, settings,
            "fullscreen_summary_child", queue = state.queue, summaryCount = live.size)
    }

    private fun handleDoubleTapCompact(
        state: IslandBehaviorState,
        nowMonotonic: Long,
        settings: IslandBehaviorSettings
    ): IslandBehaviorDecision {
        // U04: Double-tap on compact pill is safely mapped to a single expand intent
        return handleTapCompact(state, nowMonotonic, settings)
    }

    private fun handleArtworkUpdated(
        state: IslandBehaviorState,
        event: IslandEngineEvent.ArtworkUpdated
    ): IslandBehaviorDecision {
        val updatedQueue = reducer.reduce(
            state.queue,
            NotificationEvent.ArtworkUpdated(event.notificationId, event.imagePath, event.picturePath)
        )
        return IslandBehaviorDecision(
            state = state.copy(queue = updatedQueue),
            action = IslandDomainAction.None,
            reason = "artwork_updated_in_place"
        )
    }
}

internal fun isNewChatMessage(old: NotificationInfo, new: NotificationInfo): Boolean {
    if (new.onlyAlertOnce) return false
    val oldLast = old.messages.lastOrNull()
    val newLast = new.messages.lastOrNull()
    return if (newLast != null) {
        oldLast == null || newLast.timestamp > oldLast.timestamp ||
            (newLast.timestamp == oldLast.timestamp && newLast.text != oldLast.text)
    } else new.text.isNotBlank() && new.text != old.text
}

/** One conversation's posts merge into one preview/child; without a conversation the id stands alone. */
internal fun NotificationInfo.mergeKey(): String = conversationKey
    ?: conversationTitle?.takeIf { isConversation && it.isNotBlank() }?.let { "$packageName|$it" }
    ?: id

internal fun NotificationInfo.isPersonMessage(): Boolean =
    isConversation || category.equals("msg", ignoreCase = true) || messages.isNotEmpty()

/** Silent / low-importance posts and plain foreground-service notices never preview; they only count. */
internal object QuietAlertSettings { @Volatile var expandSilent = false }

internal fun NotificationInfo.isLowValue(): Boolean = (importance < 3 && !QuietAlertSettings.expandSilent) || isForegroundService

private fun UnreadBadge?.with(keys: List<String>, lastPackage: String): UnreadBadge =
    UnreadBadge((this?.keys.orEmpty() - keys.toSet()) + keys, lastPackage)
