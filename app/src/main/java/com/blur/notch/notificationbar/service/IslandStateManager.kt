package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.IslandPresentationOwnershipPolicy
import com.blur.notch.notificationbar.data.battery.BatterySurfacePolicy
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.defaultTransientDurationMillis
import com.blur.notch.notificationbar.data.model.isTransientAlert
import com.blur.notch.notificationbar.data.model.lingerMillis
import com.blur.notch.notificationbar.data.liveactivity.ActivityLiveValue
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityLifecyclePolicy
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityPrioritizer
import com.blur.notch.notificationbar.data.liveactivity.RestingActivityContract
import com.blur.notch.notificationbar.data.liveactivity.RestingActivityResolver
import com.blur.notch.notificationbar.data.liveactivity.LiveActivitySurfacePolicy
import com.blur.notch.notificationbar.data.liveactivity.LiveActivitySourceActionPolicy
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.model.RingerModeType
import com.blur.notch.notificationbar.data.notification.NotificationEvent
import com.blur.notch.notificationbar.data.notification.NotificationInterruptionPolicy
import com.blur.notch.notificationbar.data.notification.NotificationPresentationDecision
import com.blur.notch.notificationbar.data.notification.NotificationQueueState
import com.blur.notch.notificationbar.data.notification.NotificationReducer
import com.blur.notch.notificationbar.data.notification.isLowValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.blur.notch.notificationbar.data.model.presentationPhase
import com.blur.notch.notificationbar.data.model.IslandPresentationMode
import com.blur.notch.notificationbar.data.model.presentationMode

/**
 * Thread-safe State Manager & Priority Reducer for Blur notch notification bar.
 */
object IslandStateManager {

    private val stateLock = Any()
    private val mainDispatcher: kotlinx.coroutines.CoroutineDispatcher = try {
        val dispatcher = Dispatchers.Main
        dispatcher.isDispatchNeeded(kotlin.coroutines.EmptyCoroutineContext)
        dispatcher
    } catch (_: Throwable) {
        Dispatchers.Default
    }
    private val _scopeRef = java.util.concurrent.atomic.AtomicReference<CoroutineScope>(CoroutineScope(mainDispatcher + Job()))
    private var scope: CoroutineScope
        get() = _scopeRef.get()
        set(value) { _scopeRef.set(value) }
    private var dismissTimerJob: Job? = null
    private var dismissTimerGeneration = 0L
    private var pausedMusicJob: Job? = null
    private var pausedMusicGeneration = 0L
    private var callDurationJob: Job? = null
    private val liveActivityExpiryJobs = mutableMapOf<String, Job>()
    private val liveActivityGenerations = mutableMapOf<String, Long>()
    private var nextLiveActivityGeneration = 0L

    private val _previewTimerJobRef = java.util.concurrent.atomic.AtomicReference<Job?>(null)
    private var previewTimerJob: Job?
        get() = _previewTimerJobRef.get()
        set(value) { _previewTimerJobRef.set(value) }
    private val childTimerJobs = mutableMapOf<String, Job>()

    private fun cancelDismissTimer() {
        dismissTimerGeneration++
        dismissTimerJob?.cancel()
        dismissTimerJob = null
    }

    private fun scheduleTransientDismiss(delayMs: Long) {
        cancelDismissTimer()
        val startingPresentation = _currentState.value
        val timerToken = ++dismissTimerGeneration
        dismissTimerJob = scope.launch {
            delay(delayMs)
            synchronized(stateLock) {
                if (dismissTimerGeneration != timerToken || _currentState.value !== startingPresentation) return@synchronized
                resumeBaseState()
            }
        }
    }

    private fun cancelPreviewTimer() {
        previewTimerJob?.cancel()
        previewTimerJob = null
    }

    private fun cancelPausedMusicTimer() {
        pausedMusicGeneration++
        pausedMusicJob?.cancel()
        pausedMusicJob = null
    }

    private val _publishedState = MutableStateFlow<IslandState>(IslandState.Minimal)
    val currentState: StateFlow<IslandState> = _publishedState.asStateFlow()

    /** The logical surface. Every write goes through [onSurfaceChanged]; [currentState] is what is shown. */
    private class SurfaceHolder {
        var value: IslandState = IslandState.Minimal
            set(next) {
                field = next
                IslandStateManager.onSurfaceChanged(next)
            }
    }
    private val _currentState = SurfaceHolder()

    private val _callDurationSeconds = MutableStateFlow(0L)
    /** Per-second call clock; lives outside [currentState] so only the duration text recomposes. */
    val callDurationSeconds: StateFlow<Long> = _callDurationSeconds.asStateFlow()

    private val _clearedNotificationIds = MutableStateFlow<Set<String>>(emptySet())
    /** Sources removed while the user reads their expanded card; kept on screen as "Cleared" until collapse. */
    val clearedNotificationIds: StateFlow<Set<String>> = _clearedNotificationIds.asStateFlow()

    private val _companionLiveValue = MutableStateFlow<ActivityLiveValue?>(null)
    /** Live value of the detached-circle activity (timer left, download %, recording time); ticks outside [currentState]. */
    val companionLiveValue: StateFlow<ActivityLiveValue?> = _companionLiveValue.asStateFlow()
    private var companionTickJob: Job? = null

    // #6/#7: swiped or bulk-hidden activities (latest snapshot), kept off the island until a real change.
    private val hiddenLiveActivities = mutableMapOf<String, LiveActivityInfo>()
    private val bulkHiddenIds = mutableSetOf<String>()
    private var userPrimaryId: String? = null
    private val pagerSummaryJobs = mutableMapOf<String, Job>()

    private var fullscreenActive = false
    private val fullscreenArrivals = linkedSetOf<String>()
    private var userIdleJob: Job? = null
    private var userOwnedVisible = false
    private var interruptedWhileReplying = false

    private fun onSurfaceChanged(next: IslandState) {
        publishSurface(next)
        syncUserIdleClose(next)
        syncCompanionLiveValue(next)
        if (_clearedNotificationIds.value.isNotEmpty() && !(next is IslandState.Notification && next.isExpanded)) {
            scope.launch { flushClearedNotifications() }
        }
        if (behaviorState.unreadBadge != null &&
            (next is IslandState.Notification || next is IslandState.NotificationWithMusic)
        ) {
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ClearUnreadBadge)
        }
    }

    private fun publishSurface(logical: IslandState) {
        val foreground = foregroundApp
        val surface = com.blur.notch.notificationbar.data.model.ForegroundSourcePolicy.visible(
            logical, foreground, hideForegroundSource, deviceLocked, callUiPackages
        ) { foregroundAlternative(foreground!!) }
        foregroundSubstituted = surface !== logical
        val shown = if (fullscreenActive && !breaksFullscreen(surface)) IslandState.Hidden
        else com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.lockedSurface(
            lockScreenMode, deviceLocked, surface.withLiveQueue(), lastCompactSurface.withLiveQueue(), breaksFullscreen(surface)
        )
        if (shown.presentationMode == IslandPresentationMode.COMPACT) lastCompactSurface = shown
        _publishedState.value = shown
    }

    @Volatile private var deviceLocked = false

    // D-109: the app in front (from the accessibility service) and whether its own activities step aside.
    @Volatile private var foregroundApp: String? = null
    @Volatile private var hideForegroundSource = true
    @Volatile private var callUiPackages: Set<String> = emptySet()
    private var foregroundSubstituted = false

    fun isCallUi(packageName: String): Boolean = packageName in callUiPackages

    /** The dialler named a caller that PHONE_STATE left unknown. */
    fun namePhoneCall(contact: ContactInfo) {
        synchronized(stateLock) {
            val call = activeOngoingCall
                ?.takeIf { it.sourceNotificationId == null && it.contact.name == "Unknown Caller" } ?: return
            activeOngoingCall = call.copy(contact = contact)
            val visible = _currentState.value as? IslandState.OngoingCall ?: return
            if (visible.contact == call.contact) _currentState.value = visible.copy(contact = contact)
        }
    }

    fun setForegroundApp(packageName: String?, callUi: Set<String>) {
        synchronized(stateLock) {
            if (packageName == foregroundApp && callUi == callUiPackages) return
            foregroundApp = packageName
            callUiPackages = callUi
            publishSurface(_currentState.value)
        }
    }

    fun setHideForegroundSource(enabled: Boolean) {
        synchronized(stateLock) {
            if (hideForegroundSource == enabled) return
            hideForegroundSource = enabled
            publishSurface(_currentState.value)
        }
    }

    /** What the island shows while the app in front owns the logical surface: the next activity, other music, or nothing. */
    private fun foregroundAlternative(foreground: String): IslandState {
        val music = activeMusicTrack?.takeUnless { it.packageName == foreground }
        val sources = activeLiveActivities.values.filter { it.sourcePackage != foreground }
        RestingActivityResolver.resolve(sources, System.currentTimeMillis(), null, iconOnlyTimer, music).surface?.let { return it }
        return music?.let { IslandState.Music(it, isPlaying = isMusicPlaying) } ?: IslandState.Minimal
    }

    /**
     * A tap acts on what is shown: adopt the stand-in before expanding, so the hidden app's card never opens instead.
     * False when the stand-in is idle: there is nothing to expand, and adopting it would drop the hidden surface for good.
     */
    private fun adoptForegroundSubstitute(): Boolean {
        if (!foregroundSubstituted) return true
        val shown = _publishedState.value
        if (shown is IslandState.Hidden || shown is IslandState.Minimal) return false
        foregroundSubstituted = false
        // Review fix 1: keep the hidden logical surface (VoIP call ids, a quiet ride) so closing the stand-in returns to it.
        standInHeld = _currentState.value
        _currentState.value = shown
        return true
    }

    /** The logical surface a tapped stand-in replaced; restored by the next collapse while its source is still live. */
    private var standInHeld: IslandState? = null

    private fun takeHeldSurface(): IslandState? {
        val held = standInHeld ?: return null
        standInHeld = null
        if (pendingIncomingCall != null) return null
        return when (held) {
            // activeOngoingCall tracks the call even while a stand-in is shown, so its notification still ends it.
            is IslandState.OngoingCall -> activeOngoingCall?.takeIf { it.contact == held.contact }
                ?.copy(isExpanded = false, durationSeconds = _callDurationSeconds.value)
            is IslandState.LiveActivity -> activeLiveActivities[held.activity.id]?.let(::restingLiveActivity)
            is IslandState.Music -> activeMusicTrack?.let { IslandState.Music(it, isPlaying = isMusicPlaying) }
            else -> null
        }
    }
    private var lockScreenMode = com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.LOCK_COMPACT
    private var lastCompactSurface: IslandState = IslandState.Minimal

    /** R-02: S forwards the `lockScreenIsland` preference ("OFF" | "COMPACT" | "FULL"). */
    fun setLockScreenIsland(mode: String) {
        synchronized(stateLock) {
            if (lockScreenMode == mode) return
            lockScreenMode = mode
            publishSurface(_currentState.value)
        }
    }

    // D-95: whatever is shown, its notification list (and so the compact count) is the live queue.
    private fun IslandState.withLiveQueue(): IslandState {
        val queue = notificationQueue
        return when (this) {
            is IslandState.Notification -> when {
                notifications == queue.notifications -> this
                queue.notifications.isEmpty() -> IslandState.Minimal
                else -> copy(notifications = queue.notifications, activeIndex = queue.activeIndex)
            }
            is IslandState.NotificationWithMusic -> when {
                notifications == queue.notifications -> this
                queue.notifications.isEmpty() -> IslandState.Music(track, isPlaying = isPlaying)
                else -> copy(notifications = queue.notifications, activeIndex = queue.activeIndex)
            }
            else -> this
        }
    }

    private fun lockedCompactOnly(): Boolean = com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.compactOnly(lockScreenMode, deviceLocked)

    private fun breaksFullscreen(surface: IslandState): Boolean = surface is IslandState.IncomingCall ||
        (surface as? IslandState.LiveActivity)?.activity?.kind == LiveActivityKind.ALARM

    private fun syncUserIdleClose(next: IslandState) {
        val owned = IslandPresentationOwnershipPolicy.closesWhenLeft(next)
        if (owned && !userOwnedVisible) armUserIdleClose()
        if (!owned) {
            userIdleJob?.cancel()
            userIdleJob = null
        }
        userOwnedVisible = owned
    }

    /** Delay of the idle-close timer now running (JVM tests have no main looper, so they read this instead of waiting). */
    @androidx.annotation.VisibleForTesting
    internal var userIdleArmedDelayMs = 0L
        private set

    private fun armUserIdleClose() {
        userIdleJob?.cancel()
        val wait = idleCloseAfterMs
        userIdleArmedDelayMs = wait
        userIdleJob = scope.launch {
            delay(wait)
            synchronized(stateLock) {
                val current = _currentState.value
                if (!IslandPresentationOwnershipPolicy.closesWhenLeft(current)) return@synchronized
                val held = behaviorState.ownership == com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.REPLY_ACTIVE ||
                    behaviorState.childNotices.any { it.isPaused } || pendingIncomingCall != null ||
                    (current as? IslandState.LiveActivity)?.activity?.kind == LiveActivityKind.ALARM
                if (held) armUserIdleClose() else collapseExpanded(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.OutsideTap)
            }
        }
    }

    @Volatile private var idleCloseAfterMs = USER_IDLE_CLOSE_MS

    /** D-108: the service forwards the "Close after" preference (4-30 s, default 8 s). */
    fun setUserIdleCloseMs(ms: Long) {
        // The service sends only changes (distinctUntilChanged), so no equality guard here.
        synchronized(stateLock) {
            idleCloseAfterMs = ms.coerceIn(4_000L, 30_000L)
            // Review fix 9: a card already open follows the new "Close after" value.
            if (userOwnedVisible) armUserIdleClose()
        }
    }

    /** Any touch on the island or a child: restarts the auto-close (D-108, default 8 s) of a user-owned surface. */
    fun noteUserTouch() {
        synchronized(stateLock) {
            if (IslandPresentationOwnershipPolicy.closesWhenLeft(_currentState.value)) armUserIdleClose()
        }
    }

    /** Fullscreen video/game: the island hides; only an incoming call or a ringing alarm/timer shows. */
    fun setForegroundFullscreen(active: Boolean) {
        synchronized(stateLock) {
            if (fullscreenActive == active) return
            fullscreenActive = active
            if (active) fullscreenArrivals.clear()
            publishSurface(_currentState.value)
            if (active) return
            val arrivals = fullscreenArrivals.toList()
            fullscreenArrivals.clear()
            if (arrivals.isNotEmpty()) dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.SummaryChild(arrivals))
        }
    }

    /** Swipe-away: leaves the island only; the source stays in the shade and its ticks stay hidden (#6). */
    fun hideFromIsland(notificationId: String) {
        synchronized(stateLock) {
            _clearedNotificationIds.value -= notificationId
            val hid = hideLiveActivity(notificationId)
            onUserDismissNotification(notificationId)
            if (hid) renderAfterHide()
        }
    }

    /** #7 swipe past the end: every live activity leaves the island until a new key, priority rise or milestone. */
    fun hideActivitiesUntilNextEvent() {
        synchronized(stateLock) {
            activeLiveActivities.values.filter { it.kind.isTransientAlert }.map { it.id }.forEach { id ->
                activeLiveActivities.remove(id)
                liveActivityGenerations.remove(id)
                liveActivityExpiryJobs.remove(id)?.cancel()
            }
            activeLiveActivities.keys.toList().forEach { id ->
                if (!hideLiveActivity(id)) return@forEach
                bulkHiddenIds += id
                if (notificationQueue.notifications.any { it.id == id }) onUserDismissNotification(id)
            }
            renderAfterHide()
        }
    }

    /** #7: rotate which concurrent activity owns the pill; reverts when a higher-priority activity starts. */
    fun cycleLiveActivity(forward: Boolean) {
        synchronized(stateLock) {
            val current = _currentState.value as? IslandState.LiveActivity ?: return
            if (current.activity.isExpanded) return
            val order = LiveActivityPrioritizer.ordered(activeLiveActivities.values.filter {
                !it.kind.isTransientAlert && it.kind != LiveActivityKind.HOTSPOT
            })
            if (order.size < 2) return
            val index = order.indexOfFirst { it.id == current.activity.id }.coerceAtLeast(0)
            val next = order[(index + if (forward) 1 else -1).mod(order.size)]
            userPrimaryId = next.id.takeUnless { it == order.first().id }
            liveActivityExpansionOrigin = null
            _currentState.value = restingLiveActivity(next)
        }
    }

    private fun hideLiveActivity(id: String): Boolean {
        val activity = activeLiveActivities.remove(id) ?: return false
        hiddenLiveActivities[id] = activity
        if (userPrimaryId == id) userPrimaryId = null
        return true
    }

    private fun renderAfterHide() {
        val visible = _currentState.value as? IslandState.LiveActivity ?: return
        val primaryLive = visible.activity.id in activeLiveActivities
        if (primaryLive && visible.companion?.let { it.id in activeLiveActivities } != false) return
        if (primaryLive && !visible.activity.isExpanded) {
            activeLiveActivities[visible.activity.id]?.let { _currentState.value = restingLiveActivity(it) }
            return
        }
        if (visible.activity.expandedByUser) {
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(false))
        }
        resumeBaseState(keepUserSurface = false)
    }

    // #6/#7: a hidden activity is admitted again only on a priority rise or milestone; any new key ends a bulk hide.
    private fun admitAfterHide(activity: LiveActivityInfo): Boolean {
        val hidden = hiddenLiveActivities[activity.id]
        if (hidden != null) {
            if (!LiveActivityLifecyclePolicy.returnsAfterHide(hidden, activity, android.os.SystemClock.elapsedRealtime())) {
                hiddenLiveActivities[activity.id] = activity
                return false
            }
            hiddenLiveActivities.remove(activity.id)
            bulkHiddenIds.remove(activity.id)
            com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.clear(activity.id)
            restoreBulkHidden()
        } else if (activity.id !in activeLiveActivities && !activity.kind.isTransientAlert) {
            restoreBulkHidden()
        }
        val pinnedRank = userPrimaryId?.let(activeLiveActivities::get)?.let { LiveActivityPrioritizer.rank(it.kind) }
        if (pinnedRank == null || (activity.id !in activeLiveActivities && LiveActivityPrioritizer.rank(activity.kind) > pinnedRank)) {
            userPrimaryId = null
        }
        return true
    }

    private fun restoreBulkHidden() {
        if (bulkHiddenIds.isEmpty()) return
        bulkHiddenIds.forEach { id ->
            hiddenLiveActivities.remove(id)?.let { activeLiveActivities[id] = it }
            com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.clear(id)
        }
        bulkHiddenIds.clear()
    }

    private fun schedulePagerSummaryExpiry(id: String) {
        pagerSummaryJobs.remove(id)?.cancel()
        pagerSummaryJobs[id] = scope.launch {
            delay(LiveActivityLifecyclePolicy.PAGER_SUMMARY_MS)
            synchronized(stateLock) {
                pagerSummaryJobs.remove(id)
                if (id !in activeLiveActivities && notificationQueue.notifications.any { it.id == id }) onUserDismissNotification(id)
            }
        }
    }

    /** #15: an ended activity shows its done/failed state for 2 s, then leaves; its source stays in the pager 15 min. */
    fun finishLiveActivity(activityId: String, source: NotificationInfo): Boolean {
        synchronized(stateLock) {
            val last = activeLiveActivities[activityId] ?: hiddenLiveActivities[activityId] ?: return false
            if (last.lingerMillis() != null) return true
            val ended = LiveActivityLifecyclePolicy.finished(last, source) ?: return false
            postLiveActivity(ended)
            schedulePagerSummaryExpiry(activityId)
            return true
        }
    }

    private fun syncCompanionLiveValue(surface: IslandState) {
        val companion = (surface as? IslandState.LiveActivity)?.takeUnless { it.activity.isExpanded }?.companion
        if (companion == null || !LiveActivityLifecyclePolicy.needsClock(companion)) {
            companionTickJob?.cancel()
            companionTickJob = null
        }
        _companionLiveValue.value = companion?.let { LiveActivityLifecyclePolicy.liveValue(it, android.os.SystemClock.elapsedRealtime()) }
        if (companion == null || companionTickJob?.isActive == true || !LiveActivityLifecyclePolicy.needsClock(companion)) return
        companionTickJob = scope.launch {
            while (true) {
                delay(1000L)
                synchronized(stateLock) {
                    val live = (_currentState.value as? IslandState.LiveActivity)?.takeUnless { it.activity.isExpanded }?.companion
                        ?: return@launch
                    _companionLiveValue.value = LiveActivityLifecyclePolicy.liveValue(live, android.os.SystemClock.elapsedRealtime())
                }
            }
        }
    }

    private fun flushClearedNotifications() {
        synchronized(stateLock) {
            val current = _currentState.value
            if (current is IslandState.Notification && current.isExpanded) return
            val ids = _clearedNotificationIds.value
            _clearedNotificationIds.value = emptySet()
            ids.forEach(::onSourceNotificationRemoved)
        }
    }

    private fun readingNotificationId(): String? {
        // D-95: a card hidden by the lock-screen compact or fullscreen is not being read.
        if (lockedCompactOnly() || fullscreenActive) return null
        val reading = _currentState.value as? IslandState.Notification ?: return null
        if (!reading.isExpanded || !reading.expandedByUser) return null
        // A removal caused by the user's own action is not "Cleared"; the card's checkmark finishes and retracts.
        return notificationQueue.activeNotification?.id?.takeUnless { NotificationActionRegistry.actedRecently(it) }
    }
    private val notificationVisibility = com.blur.notch.notificationbar.data.notification.NotificationVisibilityState()
    private val _unseenNotificationCount = MutableStateFlow(0)
    val unseenNotificationCount: StateFlow<Int> = _unseenNotificationCount.asStateFlow()

    private val notificationReducer = NotificationReducer()
    val behaviorEngine = com.blur.notch.notificationbar.data.notification.IslandBehaviorEngine(notificationReducer)
    private val _behaviorPresentation = MutableStateFlow(com.blur.notch.notificationbar.data.notification.IslandBehaviorState())
    val behaviorPresentation: StateFlow<com.blur.notch.notificationbar.data.notification.IslandBehaviorState> = _behaviorPresentation.asStateFlow()
    var behaviorState: com.blur.notch.notificationbar.data.notification.IslandBehaviorState
        get() = _behaviorPresentation.value
        private set(value) { _behaviorPresentation.value = value }

    private var notificationReturnSurface: IslandState? = null

    private fun rememberNotificationReturnSurface() {
        val current = _currentState.value
        if (current is IslandState.Music || current is IslandState.LiveActivity) {
            notificationReturnSurface = current
        }
    }

    private fun restoreNotificationReturnSurface(): Boolean {
        val previous = notificationReturnSurface ?: return false
        notificationReturnSurface = null
        if ((previous is IslandState.LiveActivity && !previous.activity.isExpanded) ||
            (previous is IslandState.Music && !previous.isExpanded)
        ) {
            resumeBaseState(keepUserSurface = false)
            return true
        }
        val restored = when (previous) {
            is IslandState.Music -> activeMusicTrack?.let {
                previous.copy(track = it, isPlaying = isMusicPlaying)
            }
            is IslandState.LiveActivity -> activeLiveActivities[previous.activity.id]?.let {
                val activity = it.copy(
                    isExpanded = previous.activity.isExpanded,
                    expandedByUser = previous.activity.expandedByUser
                )
                activeLiveActivities[activity.id] = activity
                IslandState.LiveActivity(activity, companion = if (activity.isExpanded) null else companionFor(activity))
            }
            else -> null
        } ?: return false
        _currentState.value = restored
        if (IslandPresentationOwnershipPolicy.isUserOwned(restored)) {
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(true))
        }
        return true
    }

    /** Child tap: under a notification card it swaps in place; under an activity, call, music or controls it opens its app. */
    fun promoteChild(key: String, arrivalToken: Long) {
        synchronized(stateLock) {
            val child = behaviorState.childNotices.firstOrNull { it.key == key && it.arrivalToken == arrivalToken } ?: return
            if (behaviorState.childHost != com.blur.notch.notificationbar.data.notification.ChildHost.NONE && child.summaryCount == 0 &&
                NotificationActionRegistry.send(key, "open")
            ) {
                dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.TapCloseButton(key))
                return
            }
            promoteChildToMain(key, arrivalToken)
        }
    }

    /** Child swipe-down: it becomes the main card. */
    fun promoteChildToMain(key: String, arrivalToken: Long) {
        synchronized(stateLock) {
            val previous = _currentState.value
            val decision = dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.TapChild(key, arrivalToken))
            if (decision.reason == "child_promoted_to_main") {
                when (previous) {
                    is IslandState.Music -> notificationReturnSurface = previous.copy(isExpanded = false)
                    is IslandState.LiveActivity -> {
                        endLiveActivityExpansion(previous.activity.id)
                        notificationReturnSurface = restingLiveActivity(previous.activity)
                    }
                    else -> Unit
                }
                showUserNotificationPager()
            }
        }
    }

    @androidx.annotation.VisibleForTesting
    fun setScopeForTesting(testScope: CoroutineScope) {
        scope = testScope
    }

    fun dispatchBehaviorEvent(
        event: com.blur.notch.notificationbar.data.notification.IslandEngineEvent,
        nowMonotonic: Long = System.nanoTime() / 1_000_000L
    ): com.blur.notch.notificationbar.data.notification.IslandBehaviorDecision {
        synchronized(stateLock) {
            val settings = com.blur.notch.notificationbar.data.notification.IslandBehaviorSettings(
                previewDurationMs = notificationDisplayMs.coerceAtLeast(1000L),
                compactIdleMs = compactIdleMs
            )
            val drafts = com.blur.notch.notificationbar.data.notification.ReplyDraftMemory.store
            when (event) {
                is com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PrivacyChanged -> drafts.privacyRestricted(event.policy.deviceLocked)
                is com.blur.notch.notificationbar.data.notification.IslandEngineEvent.RemoveNotification -> drafts.clear(event.notificationId)
                is com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ReconcileSources -> drafts.retainSources(event.activeKeys)
                else -> Unit
            }
            val decision = behaviorEngine.reduce(behaviorState, event, nowMonotonic, settings)
            behaviorState = decision.state
            notificationQueue = decision.state.queue
            // Bound timer registry to pending identities; completed and selected children cannot leak jobs.
            val pending = decision.state.childNotices.map { it.key }.toSet()
            childTimerJobs.keys.filterNot { it in pending }.forEach { childTimerJobs.remove(it)?.cancel() }
            executeEngineEffects(decision.effects)
            return decision
        }
    }

    private fun executeEngineEffects(effects: List<com.blur.notch.notificationbar.data.notification.IslandSideEffect>) {
        for (effect in effects) {
            when (effect) {
                is com.blur.notch.notificationbar.data.notification.IslandSideEffect.StartPreviewTimer -> {
                    schedulePreviewTimeout(effect.token, effect.durationMs)
                }
                is com.blur.notch.notificationbar.data.notification.IslandSideEffect.StartChildTimer -> {
                    startChildTimer(effect)
                }
                is com.blur.notch.notificationbar.data.notification.IslandSideEffect.StartCompactIdleTimer -> {
                    scheduleCompactIdle(effect.token, effect.durationMs)
                }
                else -> executeOtherEffect(effect)
            }
        }
    }

    private var previewPausedToken: Long? = null

    /** PD-003: a finger on an auto preview holds it open. */
    fun pausePreview() {
        synchronized(stateLock) {
            if (behaviorState.ownership != com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.TRANSIENT_PREVIEW) return
            if (behaviorState.readablePreviewToken == null) return
            cancelPreviewTimer()
            previewPausedToken = behaviorState.activeToken
        }
    }

    /** PD-003: release grants a 3 s grace before the preview settles to compact. */
    fun resumePreview() {
        synchronized(stateLock) {
            val token = previewPausedToken ?: return
            previewPausedToken = null
            if (token != behaviorState.activeToken) return
            schedulePreviewTimeout(token, PREVIEW_RELEASE_GRACE_MS)
        }
    }

    private fun schedulePreviewTimeout(token: Long, durationMs: Long) {
                    cancelPreviewTimer()
                    previewTimerJob = scope.launch {
                        delay(durationMs)
                        synchronized(stateLock) {
                            val decision = dispatchBehaviorEvent(
                                com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PreviewTimeout(token)
                            )
                            if (decision.action == com.blur.notch.notificationbar.data.notification.IslandDomainAction.CollapseToCompact) {
                                val current = _currentState.value
                                if (current is IslandState.Notification && current.isExpanded && !current.expandedByUser) {
                                    notificationAutoExpand = false
                                    if (!restoreNotificationReturnSurface()) resumeBaseState()
                                }
                                if (!hasQueuedCriticalNotification()) {
                                    restoreCriticalInterruptedPresentation()
                                } else if (alarmPreviewId == null) {
                                    forgetCriticalInterruption()
                                }
                            }
                        }
                    }
    }

    private var compactIdleJob: Job? = null
    private var notificationsIdled = false
    private val pendingRemovalJobs = mutableMapOf<String, Job>()

    fun activeExpandedNotificationId(): String? = synchronized(stateLock) {
        (_currentState.value as? IslandState.Notification)?.takeIf { it.isExpanded }
            ?.let { behaviorState.selectedKey ?: notificationQueue.activeNotification?.id }
    }

    fun handleExpandedNotificationBackgroundTap(pointerDownId: String?): Boolean = synchronized(stateLock) {
        val id = activeExpandedNotificationId() ?: return false
        if (id == pointerDownId) {
            val decision = dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.TapExpandedBody)
            if (decision.action == com.blur.notch.notificationbar.data.notification.IslandDomainAction.KeepSelectedKey) claimNotificationInteraction()
        }
        true
    }

    fun hasIdledNotifications(): Boolean = synchronized(stateLock) {
        notificationsIdled && notificationQueue.notifications.isNotEmpty()
    }

    /** D-32: a pill that returns from under another surface, a call or the lock screen idles out like a fresh one. */
    private fun armCompactIdle() {
        val current = _currentState.value as? IslandState.Notification ?: return
        if (current.isExpanded || deviceLocked || compactIdleJob?.isActive == true ||
            notificationQueue.activeNotification?.isOngoing != false
        ) return
        scheduleCompactIdle(behaviorState.activeToken, compactIdleMs)
    }

    private fun scheduleCompactIdle(token: Long, durationMs: Long) {
        compactIdleJob?.cancel()
        compactIdleJob = scope.launch {
            delay(durationMs)
            synchronized(stateLock) {
                val decision = dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.CompactIdleTimeout(token))
                val current = _currentState.value
                if (decision.reason == "compact_idle_out_queue_kept" && current is IslandState.Notification && !current.isExpanded) {
                    notificationsIdled = true
                    resumeBaseState()
                }
            }
        }
    }

    /**
     * P20: a source removal waits 350 ms so a same-key re-post does not flicker the island.
     * D-79: when the posting app retracts a fresh alert itself, it stays readable until
     * [MIN_READABLE_MS] after arrival; the user clearing it removes it at once.
     */
    fun removeNotificationDebounced(notificationId: String, sourceRetracted: Boolean = false, keepActivity: Boolean = false) {
        synchronized(stateLock) {
            pendingRemovalJobs.remove(notificationId)?.cancel()
            val wait = NotificationRetractionPolicy.removalDelayMs(
                arrivedAtMs = arrivedAt[notificationId], nowMs = System.nanoTime() / 1_000_000L,
                sourceRetracted = sourceRetracted && notificationId !in activeLiveActivities, debounceMs = REMOVAL_DEBOUNCE_MS, minReadableMs = MIN_READABLE_MS
            )
            pendingRemovalJobs[notificationId] = scope.launch {
                delay(wait)
                synchronized(stateLock) {
                    pendingRemovalJobs.remove(notificationId)
                    arrivedAt.remove(notificationId)
                    if (sourceRetracted) NotificationActionRegistry.remove(notificationId)
                    onSourceNotificationRemoved(notificationId)
                    if (!keepActivity) clearLiveActivity(notificationId)
                }
            }
        }
    }

    /** The same key was posted again: the source is alive, keep its island and its action buttons. */
    fun cancelPendingRemoval(notificationId: String) {
        synchronized(stateLock) { pendingRemovalJobs.remove(notificationId)?.cancel() }
    }

    private val arrivedAt = mutableMapOf<String, Long>()

    private fun startChildTimer(effect: com.blur.notch.notificationbar.data.notification.IslandSideEffect.StartChildTimer) {
                    if (behaviorState.childNotices.none { it.key == effect.childKey }) return
                    childTimerJobs[effect.childKey]?.cancel()
                    val childKey = effect.childKey
                    val token = effect.token
                    childTimerJobs[childKey] = scope.launch {
                        delay(effect.durationMs)
                        synchronized(stateLock) {
                            dispatchBehaviorEvent(
                                com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ChildTimeout(childKey, token)
                            )
                        }
                    }
    }

    private fun executeOtherEffect(effect: com.blur.notch.notificationbar.data.notification.IslandSideEffect) {
            when (effect) {
                is com.blur.notch.notificationbar.data.notification.IslandSideEffect.CancelChildTimer -> {
                    childTimerJobs[effect.childKey]?.cancel()
                    childTimerJobs.remove(effect.childKey)
                }
                is com.blur.notch.notificationbar.data.notification.IslandSideEffect.CancelTimer -> {
                    previewTimerJob?.cancel()
                    previewTimerJob = null
                }
                is com.blur.notch.notificationbar.data.notification.IslandSideEffect.CancelAndroidNotification -> {
                    IslandNotificationListener.instance?.cancelNotification(effect.notificationId)
                    NotificationActionRegistry.remove(effect.notificationId)
                }
                is com.blur.notch.notificationbar.data.notification.IslandSideEffect.LogTrace -> {
                    NotificationDiagnostics.lifecycle("engine_trace", effect.record.redactedKey, effect.record.action)
                }
                else -> Unit
            }
    }

    // Cached sub-states to resume when transient overlays expire
    private var activeMusicTrack: MusicTrack? = null
    private var isMusicPlaying: Boolean = false
    private var activeOngoingCall: IslandState.OngoingCall? = null
    private var callTimerEnabled = true
    private var pendingIncomingCall: IslandState.IncomingCall? = null
    private var callStartedAtMillis: Long = 0L
    private var pendingCallSummary: com.blur.notch.notificationbar.data.model.CallRecord? = null
    private var interruptedByIncomingCall: IslandState? = null
    private var interruptedAtMs = 0L
    private var interruptedOngoingCall: IslandState.OngoingCall? = null
    private var interruptedByCriticalNotification: IslandState? = null
    private var alarmPreviewId: String? = null
    private var alarmPreviewJob: Job? = null

    private fun cancelAlarmPreview() {
        alarmPreviewJob?.cancel()
        alarmPreviewJob = null
        alarmPreviewId = null
    }

    private fun finishAlarmPreview() {
        cancelAlarmPreview()
        notificationAutoExpand = false
        if (!restoreCriticalInterruptedPresentation()) resumeBaseState()
    }

    private fun presentAlarmPreview(activity: LiveActivityInfo, previous: IslandState) {
        if (alarmPreviewId != null) return
        if (IslandPresentationOwnershipPolicy.isUserOwned(previous)) interruptedByCriticalNotification = previous
        alarmPreviewId = activity.id
        _currentState.value = IslandState.LiveActivity(activity.copy(isExpanded = true, expandedByUser = false))
        // D-85: no timer; it stays open until Stop / Snooze, a swipe up, or its source ends.
    }
    private val activeLiveActivities = linkedMapOf<String, LiveActivityInfo>()
    private var liveActivityExpansionOrigin: RestingActivityContract? = null
    private var iconOnlyTimer = false

    fun setIconOnlyTimer(enabled: Boolean) {
        synchronized(stateLock) {
            if (iconOnlyTimer == enabled) return
            iconOnlyTimer = enabled
            val current = _currentState.value as? IslandState.LiveActivity ?: return
            if (!current.activity.isExpanded) _currentState.value = restingLiveActivity(current.activity)
        }
    }
    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()
    private val _observedMediaVolume = MutableStateFlow<Float?>(null)
    val observedMediaVolume: StateFlow<Float?> = _observedMediaVolume.asStateFlow()
    private val _observedRingerVolume = MutableStateFlow<Float?>(null)
    val observedRingerVolume: StateFlow<Float?> = _observedRingerVolume.asStateFlow()
    private val _isPaywallActive = MutableStateFlow(false)
    val isPaywallActive: StateFlow<Boolean> = _isPaywallActive.asStateFlow()

    private var paywallHolds = 0

    // Counted: a sheet closing over the Premium screen must not unhide the island while the screen is still up.
    fun setPaywallActive(active: Boolean) {
        paywallHolds = (paywallHolds + if (active) 1 else -1).coerceAtLeast(0)
        _isPaywallActive.value = paywallHolds > 0
    }

    private val _calibrationActive = MutableStateFlow(false)
    /** D-90: the camera alignment screen is on screen; the idle pill turns translucent with an outline. */
    val calibrationActive: StateFlow<Boolean> = _calibrationActive.asStateFlow()
    private var calibrationHolds = 0

    fun setCalibrationActive(active: Boolean) {
        calibrationHolds = (calibrationHolds + if (active) 1 else -1).coerceAtLeast(0)
        _calibrationActive.value = calibrationHolds > 0
    }

    @androidx.annotation.VisibleForTesting
    fun resetForTesting() {
        synchronized(stateLock) {
            activityGlanceJob?.cancel()
            pendingLargeRinger = null
            cancelDismissTimer()
            cancelPreviewTimer()
            cancelPausedMusicTimer()
            callDurationJob?.cancel()
            callDurationJob = null
            liveActivityExpiryJobs.values.forEach { it.cancel() }
            liveActivityExpiryJobs.clear()
            liveActivityGenerations.clear()
            childTimerJobs.values.forEach { it.cancel() }
            childTimerJobs.clear()

            activeMusicTrack = null
            isMusicPlaying = false
            activeOngoingCall = null
            callTimerEnabled = true
            pendingIncomingCall = null
            callStartedAtMillis = 0L
            pendingCallSummary = null
            callSummaryMs = CALL_SUMMARY_DISPLAY_MILLIS
            interruptedByIncomingCall = null
            interruptedOngoingCall = null
            interruptedByCriticalNotification = null

            activeLiveActivities.clear()
            hiddenLiveActivities.clear()
            bulkHiddenIds.clear()
            userPrimaryId = null
            pagerSummaryJobs.values.forEach { it.cancel() }
            pagerSummaryJobs.clear()
            companionTickJob?.cancel()
            companionTickJob = null
            _companionLiveValue.value = null
            liveActivityExpansionOrigin = null
            cancelAlarmPreview()
            _timerRunning.value = false
            _observedMediaVolume.value = null
            _observedRingerVolume.value = null
            paywallHolds = 0
            _isPaywallActive.value = false
            calibrationHolds = 0
            _calibrationActive.value = false

            notificationQueue = NotificationQueueState()
            behaviorState = com.blur.notch.notificationbar.data.notification.IslandBehaviorState()
            com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.clearAll()
            notificationVisibility.clear()
            _unseenNotificationCount.value = 0
            notificationAutoExpand = false
            notificationDisplayMs = com.blur.notch.notificationbar.data.notification.NotificationDisplayDurationPolicy.D85_PREVIEW_MS
            compactIdleMs = DEFAULT_COMPACT_IDLE_MS
            compactIdleJob?.cancel()
            notificationsIdled = false
            pendingRemovalJobs.values.forEach { it.cancel() }
            pendingRemovalJobs.clear()
            arrivedAt.clear()
            notificationReplayGuard.clear()
            specializedNotificationIds.clear()
            userIdleJob?.cancel()
            userIdleJob = null
            userOwnedVisible = false
            fullscreenActive = false
            fullscreenArrivals.clear()
            deviceLocked = false
            foregroundApp = null
            foregroundSubstituted = false
            standInHeld = null
            lockScreenMode = com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.LOCK_COMPACT
            lastCompactSurface = IslandState.Minimal
            interruptedWhileReplying = false
            _callDurationSeconds.value = 0L
            _clearedNotificationIds.value = emptySet()

            // Cancel, not just replace: a delayed job left running would change state under the next test.
            scope.coroutineContext[Job]?.cancel()
            scope = CoroutineScope(mainDispatcher + Job())
            _currentState.value = IslandState.Minimal
            userIdleArmedDelayMs = 0L
            callSummaryArmedDelayMs = 0L
        }
    }

    fun updateNotificationArtwork(
        notificationId: String,
        imagePath: String?,
        picturePath: String?
    ) {
        synchronized(stateLock) {
            dispatchBehaviorEvent(
                com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ArtworkUpdated(
                    notificationId,
                    imagePath,
                    picturePath
                )
            )
            val current = _currentState.value
            when (current) {
                is IslandState.Notification -> {
                    _currentState.value = current.copy(
                        notifications = notificationQueue.notifications
                    )
                }
                is IslandState.NotificationWithMusic -> {
                    _currentState.value = current.copy(
                        notifications = notificationQueue.notifications
                    )
                }
                else -> Unit
            }
        }
    }

    private var notificationQueue: NotificationQueueState
        get() = behaviorState.queue
        set(value) {
            behaviorState = behaviorState.copy(queue = value)
        }
    private val _notificationAutoExpand = java.util.concurrent.atomic.AtomicBoolean(false)
    private var notificationAutoExpand: Boolean
        get() = _notificationAutoExpand.get()
        set(value) { _notificationAutoExpand.set(value) }

    private val _notificationDisplayMs = java.util.concurrent.atomic.AtomicLong(
        com.blur.notch.notificationbar.data.notification.NotificationDisplayDurationPolicy.D85_PREVIEW_MS
    )
    private var notificationDisplayMs: Long
        get() = _notificationDisplayMs.get()
        set(value) { _notificationDisplayMs.set(value) }
    @Volatile private var compactIdleMs = DEFAULT_COMPACT_IDLE_MS

    /** R-21: the D-32 compact window after a preview; D-85 default 5 s. */
    fun setCompactDelayMs(ms: Long) {
        compactIdleMs = ms.coerceIn(1_000L, 60_000L)
    }
    private val notificationReplayGuard = com.blur.notch.notificationbar.data.notification.NotificationReplayGuard()
    private val specializedNotificationIds = mutableSetOf<String>()
    fun notificationSourceIds(): Set<String> {
        return synchronized(stateLock) {
            notificationQueue.notifications.mapTo(mutableSetOf()) { it.id }
        }
    }

    fun postIncomingCall(contact: ContactInfo) {
        synchronized(stateLock) {
            // The dialler's own card already shows the name and its buttons.
            if (contact.name == "Unknown Caller" && pendingIncomingCall?.sourceNotificationId != null) return
            rememberPresentationBeforeIncomingCall()
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.IncomingCallPreempt)
            cancelDismissTimer()
            callDurationJob?.cancel()
            callDurationJob = null
            pendingCallSummary = null
            if (interruptedOngoingCall == null) activeOngoingCall = null
            pendingIncomingCall = IslandState.IncomingCall(contact)
            _currentState.value = pendingIncomingCall!!
        }
    }

    fun postNotificationIncomingCall(
        contact: ContactInfo,
        notificationId: String,
        acceptActionId: String,
        declineActionId: String?
    ) {
        synchronized(stateLock) {
            rememberPresentationBeforeIncomingCall()
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.IncomingCallPreempt)
            cancelDismissTimer()
            callDurationJob?.cancel()
            callDurationJob = null
            pendingCallSummary = null
            if (interruptedOngoingCall == null) activeOngoingCall = null
            pendingIncomingCall = IslandState.IncomingCall(
                contact = contact,
                sourceNotificationId = notificationId,
                acceptActionId = acceptActionId,
                declineActionId = declineActionId
            )
            _currentState.value = pendingIncomingCall!!
        }
    }

    /** Clears a notification-backed call while its source app handles the action. */
    fun resolveNotificationIncomingCall(
        notificationId: String? = null,
        restoreInterrupted: Boolean = true
    ) {
        synchronized(stateLock) {
            val current = pendingIncomingCall ?: return
            if (notificationId != null && current.sourceNotificationId != notificationId) return
            pendingIncomingCall = null
            cancelDismissTimer()
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.CallEnded)
            if (!restoreInterrupted ||
                (!restoreInterruptedOngoingCall() && !restoreInterruptedPresentation())
            ) {
                if (!restoreInterrupted) {
                    discardInterruptedPresentation()
                    interruptedOngoingCall = null
                    activeOngoingCall = null
                }
                resumeBaseState()
            }
        }
    }

    fun postNotificationOngoingCall(
        contact: ContactInfo,
        notificationId: String,
        endActionId: String,
        isDialing: Boolean,
        muteActionId: String? = null,
        showDuration: Boolean = true
    ) {
        synchronized(stateLock) {
            val active = activeOngoingCall
            if (active?.sourceNotificationId == notificationId) {
                val updated = active.copy(contact = contact, endActionId = endActionId, muteActionId = muteActionId)
                activeOngoingCall = updated
                interruptedOngoingCall = interruptedOngoingCall?.copy(contact = contact, endActionId = endActionId, muteActionId = muteActionId)
                val visible = _currentState.value as? IslandState.OngoingCall
                if (visible?.sourceNotificationId == notificationId) {
                    _currentState.value = visible.copy(contact = contact, endActionId = endActionId, muteActionId = muteActionId)
                }
                updateCallDialing(isDialing)
                return
            }
            discardInterruptedPresentation()
            interruptedOngoingCall = null
            callTimerEnabled = showDuration
            pendingIncomingCall = null
            callStartedAtMillis = if (isDialing) 0L else System.currentTimeMillis()
            cancelDismissTimer()
            callDurationJob?.cancel()
            activeOngoingCall = IslandState.OngoingCall(
                contact = contact,
                durationSeconds = 0L,
                showDuration = showDuration,
                isExpanded = false,
                isDialing = isDialing,
                sourceNotificationId = notificationId,
                endActionId = endActionId,
                muteActionId = muteActionId
            )
            _callDurationSeconds.value = elapsedCallSeconds()
            _currentState.value = activeOngoingCall!!
            if (!isDialing) startCallDurationTicker()
        }
    }

    fun resolveNotificationOngoingCall(notificationId: String? = null) {
        synchronized(stateLock) {
            val source = activeOngoingCall?.sourceNotificationId ?: return
            if (notificationId != null && source != notificationId) return
            clearOngoingSource()
        }
    }

    private fun clearOngoingSource() {
        interruptedOngoingCall = null
        if (pendingIncomingCall == null) {
            endCall()
        } else {
            activeOngoingCall = null
            callDurationJob?.cancel()
            callDurationJob = null
        }
    }

    fun callNotificationIds(): Set<String> = synchronized(stateLock) {
        setOfNotNull(activeOngoingCall?.sourceNotificationId, pendingIncomingCall?.sourceNotificationId)
    }

    fun reconcileCallSources(keys: Set<String>) {
        synchronized(stateLock) {
            activeOngoingCall?.sourceNotificationId?.takeUnless(keys::contains)?.let {
                resolveNotificationOngoingCall(it)
            }
            pendingIncomingCall?.sourceNotificationId?.takeUnless(keys::contains)?.let {
                resolveNotificationIncomingCall(it)
            }
        }
    }

    fun hasPhoneCall(): Boolean = synchronized(stateLock) {
        activeOngoingCall?.let { it.sourceNotificationId == null } == true ||
            pendingIncomingCall?.let { it.sourceNotificationId == null } == true
    }

    fun clearPhoneCalls() {
        synchronized(stateLock) {
            if (activeOngoingCall?.let { it.sourceNotificationId == null } == true) clearOngoingSource()
            if (pendingIncomingCall?.let { it.sourceNotificationId == null } == true) declineIncomingCall()
        }
    }

    fun postOngoingCall(
        contact: ContactInfo,
        durationSeconds: Long,
        showDuration: Boolean = true,
        isDialing: Boolean = false
    ) {
        synchronized(stateLock) {
            discardInterruptedPresentation()
            interruptedOngoingCall = null
            callTimerEnabled = showDuration
            pendingIncomingCall = null
            callStartedAtMillis = if (isDialing) {
                0L
            } else {
                System.currentTimeMillis() - (durationSeconds.coerceAtLeast(0L) * 1000L)
            }
            cancelDismissTimer()
            callDurationJob?.cancel()
            activeOngoingCall = IslandState.OngoingCall(
                contact = contact,
                durationSeconds = durationSeconds,
                showDuration = showDuration,
                isExpanded = false,
                isDialing = isDialing
            )
            _callDurationSeconds.value = elapsedCallSeconds()
            _currentState.value = activeOngoingCall!!
            if (!isDialing) {
                startCallDurationTicker()
            }
        }
    }

    /** Reconciles call-style notification copy with the telephony state. */
    fun updateCallDialing(isDialing: Boolean) {
        synchronized(stateLock) {
            // The tracked call, not the visible one: it can connect while something else is on top.
            val active = activeOngoingCall ?: return
            if (active.isDialing == isDialing) return
            activeOngoingCall = active.copy(isDialing = isDialing, durationSeconds = 0L, isExpanded = false)
            interruptedOngoingCall = interruptedOngoingCall?.copy(isDialing = isDialing, durationSeconds = 0L)

            callDurationJob?.cancel()
            callStartedAtMillis = if (isDialing) 0L else System.currentTimeMillis()
            _callDurationSeconds.value = 0L
            (_currentState.value as? IslandState.OngoingCall)?.let {
                _currentState.value = it.copy(isDialing = isDialing, durationSeconds = 0L)
            }
            if (!isDialing) startCallDurationTicker()
        }
    }

    private fun elapsedCallSeconds(): Long =
        if (callStartedAtMillis == 0L) 0L else ((System.currentTimeMillis() - callStartedAtMillis) / 1000L).coerceAtLeast(0L)

    private fun startCallDurationTicker() {
        _callDurationSeconds.value = elapsedCallSeconds()
        callDurationJob?.cancel()
        callDurationJob = scope.launch {
            while (true) {
                delay(1000L)
                synchronized(stateLock) {
                    // The clock runs with the call, not with the surface; a child or alert on top must not stop it.
                    if (activeOngoingCall == null) return@launch
                    if ((_currentState.value as? IslandState.OngoingCall)?.isDialing == true) return@synchronized
                    _callDurationSeconds.value = elapsedCallSeconds()
                }
            }
        }
    }

    fun acceptIncomingCall() {
        synchronized(stateLock) {
            pendingIncomingCall?.let {
                postOngoingCall(it.contact, durationSeconds = 0L, showDuration = callTimerEnabled)
            }
        }
    }

    /** A second phone call stopped ringing; the call it interrupted comes back. No-op once it was accepted here. */
    fun endWaitingCall() {
        synchronized(stateLock) {
            if (pendingIncomingCall?.let { it.sourceNotificationId == null } == true) declineIncomingCall()
        }
    }

    fun declineIncomingCall() {
        synchronized(stateLock) {
            pendingIncomingCall = null
            callDurationJob?.cancel()
            callDurationJob = null
            cancelDismissTimer()
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.CallEnded)
            if (restoreInterruptedOngoingCall()) return
            activeOngoingCall = null
            if (!restoreInterruptedPresentation()) {
                resumeBaseState()
            }
        }
    }

    fun endCall() {
        synchronized(stateLock) {
            val wasCallActive = activeOngoingCall != null ||
                pendingIncomingCall != null ||
                _currentState.value is IslandState.IncomingCall ||
                _currentState.value is IslandState.OngoingCall
            activeOngoingCall = null
            pendingIncomingCall = null
            callStartedAtMillis = 0L
            _callDurationSeconds.value = 0L
            callDurationJob?.cancel()
            callDurationJob = null
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.CallEnded)
            if (restoreInterruptedOngoingCall()) return
            if (restoreInterruptedPresentation()) return
            interruptedByIncomingCall = null
            interruptedOngoingCall = null
            if (!wasCallActive && IslandPresentationOwnershipPolicy.isUserOwned(_currentState.value)) return
            cancelDismissTimer()
            resumeBaseState()
        }
    }

    fun postCallSummary(record: com.blur.notch.notificationbar.data.model.CallRecord) {
        synchronized(stateLock) {
            pendingCallSummary = record
            if (IslandPresentationOwnershipPolicy.blocksTransient(_currentState.value)) return
            cancelDismissTimer()
            _currentState.value = IslandState.CallSummary(record)
            scheduleCallSummaryExpiry()
        }
    }

    fun clearCallSummary() {
        synchronized(stateLock) {
            pendingCallSummary = null
            cancelDismissTimer()
            resumeBaseState()
        }
    }

    fun postNotification(notification: NotificationInfo, autoExpand: Boolean, displaySeconds: Int, restored: Boolean = false, displayMs: Long? = null) {
        synchronized(stateLock) {
            val decision = com.blur.notch.notificationbar.data.notification.NotificationEventPolicy.evaluate(
                notification, recognizedActivity = notification.id in specializedNotificationIds,
                recognizedPausedTransfer = activeLiveActivities[notification.id]?.let {
                    it.kind == LiveActivityKind.DOWNLOAD && !it.isRunning
                } == true
            )
            pendingRemovalJobs.remove(notification.id)?.cancel()
            _clearedNotificationIds.value -= notification.id
            if (decision.kind == com.blur.notch.notificationbar.data.notification.NotificationEventKind.IGNORED) {
                removeNotification(notification.id)
                return
            }
            val existing = notificationQueue.notifications.firstOrNull { it.id == notification.id }
            if (notificationReplayGuard.isDuplicate(notification)) {
                // Same copy, new buttons: the registry already dropped the old ids, so the card must follow.
                if (existing != null && existing.actions != notification.actions) {
                    notificationQueue = notificationQueue.copy(notifications = notificationQueue.notifications.map {
                        if (it.id == notification.id) it.copy(actions = notification.actions) else it
                    })
                    updateNotificationArtwork(notification.id, null, null) // republishes the visible card; null keeps the artwork
                }
                NotificationDiagnostics.lifecycle("duplicate", notification.id, "no_meaningful_change")
                return
            }
            val isSuppressed = existing == null && com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.isSuppressed(notification.id)
            val shouldResurface = if (isSuppressed) {
                com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.shouldResurface(notification)
            } else false

            if (isSuppressed && !shouldResurface) {
                NotificationDiagnostics.lifecycle("tombstone_suppressed", notification.id, "minor_update_on_dismissed_item")
                return
            }
            // P12 / PD-017: a group summary never double-counts a child already queued.
            val sameGroup = { other: NotificationInfo -> other.id != notification.id &&
                other.packageName == notification.packageName && other.groupKey == notification.groupKey }
            if (notification.isGroupSummary && !notification.category.equals("call", true) &&
                notificationQueue.notifications.any { !it.isGroupSummary && sameGroup(it) }
            ) {
                NotificationDiagnostics.lifecycle("summary_dropped", notification.id, "child_queued")
                return
            }
            if (!notification.isGroupSummary) {
                notificationQueue.notifications.filter { it.isGroupSummary && sameGroup(it) }
                    .forEach { onSourceNotificationRemoved(it.id) }
            }
            if (isSuppressed && shouldResurface) {
                com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.clear(notification.id)
            }
            if (existing == null && !restored && !notification.isLowValue()) restoreBulkHidden()

            val boostedDisplaySeconds = com.blur.notch.notificationbar.data.notification.NotificationPriorityPolicy
                .recommendedDisplaySeconds(notification, displaySeconds)
            notificationDisplayMs = displayMs?.let { ms ->
                if (boostedDisplaySeconds > displaySeconds) maxOf(ms, boostedDisplaySeconds * 1000L) else ms
            } ?: com.blur.notch.notificationbar.data.notification.NotificationDisplayDurationPolicy
                .expandedPreviewMs(boostedDisplaySeconds.coerceIn(1, 60))

            // An unrelated missed-call alert cannot end a different call.
            val isMissedCall = com.blur.notch.notificationbar.data.notification.CallNotificationPolicy.isMissedCall(notification)
            if (!restored && isMissedCall && pendingIncomingCall?.sourceNotificationId == notification.id) {
                declineIncomingCall()
            }

            val currentPresentation = _currentState.value
            val presentationDecision = NotificationInterruptionPolicy.decide(
                current = currentPresentation,
                incoming = notification.takeUnless { restored || it.suppressAutomaticPresentation }
            ).let { decided ->
                // PD-028 / E09: even a critical alert never takes the surface from an open reply editor.
                if (decided == NotificationPresentationDecision.PRESENT &&
                    behaviorState.ownership == com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.REPLY_ACTIVE
                ) NotificationPresentationDecision.UPDATE_EXPANDED_NOTIFICATION else decided
            }
            // Only a newly presented transient may start a timed peek. Updates to a
            // user-owned surface and notifications deferred by calls stay compact later.
            val isNewChatMessage = existing != null &&
                com.blur.notch.notificationbar.data.notification.isNewChatMessage(existing, notification)
            if (isNewChatMessage) notificationsIdled = false
            val freshArrival = !restored && (existing == null || isNewChatMessage)
            if (fullscreenActive && freshArrival && !notification.isLowValue()) fullscreenArrivals += notification.id
            val shouldAutoExpand = !fullscreenActive && !lockedCompactOnly() && autoExpand && !restored && !notification.suppressAutomaticPresentation &&
                (!behaviorState.focusMode || notification.isPriority) && (existing == null || isNewChatMessage) &&
                decision.kind == com.blur.notch.notificationbar.data.notification.NotificationEventKind.TRANSIENT &&
                presentationDecision == NotificationPresentationDecision.PRESENT
            if (freshArrival) arrivedAt[notification.id] = System.nanoTime() / 1_000_000L
            val host = if (restored || fullscreenActive || lockedCompactOnly() || notification.id in specializedNotificationIds ||
                decision.kind != com.blur.notch.notificationbar.data.notification.NotificationEventKind.TRANSIENT
            ) com.blur.notch.notificationbar.data.notification.ChildHost.NONE else NotificationInterruptionPolicy.childHost(currentPresentation)

            val ingest = dispatchBehaviorEvent(
                if (existing != null && !isNewChatMessage && !restored) {
                    com.blur.notch.notificationbar.data.notification.IslandEngineEvent.UpdateNotification(notification)
                } else {
                    com.blur.notch.notificationbar.data.notification.IslandEngineEvent.IngestNotification(
                        notification,
                        isMilestone = shouldResurface,
                        isRestored = restored,
                        autoExpand = shouldAutoExpand,
                        host = host,
                        recognizedActivity = notification.id in specializedNotificationIds
                    )
                }
            )
            // The engine owns rate limits and merges: only its expansion verdict may open a preview.
            notificationAutoExpand = shouldAutoExpand && ingest.action in setOf(
                com.blur.notch.notificationbar.data.notification.IslandDomainAction.ExpandNotification, com.blur.notch.notificationbar.data.notification.IslandDomainAction.ResurfaceMilestone
            )

            // D-32: only an arrival presents; an in-place update refreshes what is shown and nothing else.
            val minorUpdate = presentationDecision == NotificationPresentationDecision.PRESENT && !restored &&
                existing != null && !isNewChatMessage &&
                (NotificationInterruptionPolicy.isCriticalInterruption(existing) ||
                    !NotificationInterruptionPolicy.isCriticalInterruption(notification))
            if (!minorUpdate && !restored && presentationDecision == NotificationPresentationDecision.PRESENT &&
                NotificationInterruptionPolicy.isCriticalInterruption(notification) &&
                IslandPresentationOwnershipPolicy.isUserOwned(currentPresentation) &&
                interruptedByCriticalNotification == null
            ) {
                interruptedByCriticalNotification = currentPresentation
            }
            synchronizeNotificationVisibility()
            activeLiveActivities[notification.id]?.let { activity ->
                activeLiveActivities[notification.id] = activity.copy(
                    sourceNotificationId = notification.id,
                    sourceActionId = LiveActivitySourceActionPolicy.primaryActionId(notification),
                    sourceActions = notification.actions,
                    sourceHasContentIntent = notification.hasContentIntent
                )
                val visible = _currentState.value as? IslandState.LiveActivity
                if (visible?.activity?.id == notification.id && visible.activity.kind == activity.kind) {
                    _currentState.value = visible.copy(
                        activity = activeLiveActivities.getValue(notification.id).copy(
                            isExpanded = visible.activity.isExpanded,
                            expandedByUser = visible.activity.expandedByUser
                        )
                    )
                }
            }
            val alarm = activeLiveActivities[notification.id]?.takeIf { it.kind == LiveActivityKind.ALARM }
            if (alarmPreviewId != null) return
            if (alarm != null && !restored && !notification.suppressAutomaticPresentation &&
                presentationDecision == NotificationPresentationDecision.PRESENT &&
                (existing == null || existing.category != notification.category ||
                    (currentPresentation as? IslandState.LiveActivity)?.activity?.let {
                        it.id == alarm.id && it.kind != LiveActivityKind.ALARM
                    } == true) &&
                (currentPresentation as? IslandState.LiveActivity)?.activity?.let {
                    it.id == alarm.id && it.kind == LiveActivityKind.ALARM && it.expandedByUser
                } != true
            ) {
                presentAlarmPreview(alarm, currentPresentation)
            } else {
                applyNotificationPresentation(
                    if (minorUpdate) NotificationPresentationDecision.UPDATE_NOTIFICATION_QUEUE else presentationDecision
                )
            }
            NotificationDiagnostics.lifecycle("queued", notification.id,
                "kind=${decision.kind} size=${notificationQueue.notifications.size} presentation=${_currentState.value.presentationPhase()}")
        }
    }

    /** Keeps the source notification queued while its richer activity owns the island. */
    fun postNotificationBackedLiveActivity(activity: LiveActivityInfo) {
        synchronized(stateLock) {
            specializedNotificationIds += activity.id
            postLiveActivity(activity.copy(sourceNotificationId = activity.id))
        }
    }

    /**
     * Source app removed notification (from IslandNotificationListener).
     * Clears suppression tombstone (UX-C08, A28) so reposts are treated as new.
     * Does NOT create a user-dismissal tombstone!
     */
    fun onSourceNotificationRemoved(notificationId: String) {
        synchronized(stateLock) {
            if (readingNotificationId() == notificationId) {
                _clearedNotificationIds.value += notificationId
                return
            }
            _clearedNotificationIds.value -= notificationId
            com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.clear(notificationId)
            notificationReplayGuard.forget(notificationId)
            val removedWasVisibleCritical = notificationQueue.activeNotification?.let { active ->
                active.id == notificationId && NotificationInterruptionPolicy.isCriticalInterruption(active)
            } == true
            val removal = dispatchBehaviorEvent(
                com.blur.notch.notificationbar.data.notification.IslandEngineEvent.RemoveNotification(notificationId)
            )
            val presentationDecision = NotificationInterruptionPolicy.decideAfterRemoval(_currentState.value)
            synchronizeNotificationVisibility()
            if (removedWasVisibleCritical && !hasQueuedCriticalNotification() &&
                restoreCriticalInterruptedPresentation()
            ) return
            if (removal.reason == "preview_source_removed" && _currentState.value is IslandState.Notification) {
                notificationAutoExpand = false
                if (!restoreNotificationReturnSurface()) resumeBaseState()
                return
            }
            applyNotificationPresentation(presentationDecision)
        }
    }

    /**
     * User clicked × on the expanded Island card (UX-C06 / PD-019).
     * Default: removes from Island queue only and creates suppression tombstone.
     * Returns true ONLY if explicit OS cancellation was requested and item is clearable.
     */
    fun onUserDismissNotification(notificationId: String, requestOsDismiss: Boolean = false): Boolean {
        synchronized(stateLock) {
            val dismissed = notificationQueue.notifications.firstOrNull { it.id == notificationId }
            if (dismissed != null) {
                com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.recordDismissal(dismissed)
            }
            notificationReplayGuard.forget(notificationId)
            val removedWasVisibleCritical = notificationQueue.activeNotification?.let { active ->
                active.id == notificationId && NotificationInterruptionPolicy.isCriticalInterruption(active)
            } == true
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.TapCloseButton(notificationId))
            val presentationDecision = NotificationInterruptionPolicy.decideAfterRemoval(_currentState.value)
            synchronizeNotificationVisibility()
            if (removedWasVisibleCritical && !hasQueuedCriticalNotification() &&
                restoreCriticalInterruptedPresentation()
            ) return (requestOsDismiss && dismissed?.isClearable == true)
            applyNotificationPresentation(presentationDecision)
            return (requestOsDismiss && dismissed?.isClearable == true)
        }
    }

    fun removeNotification(notificationId: String) {
        onSourceNotificationRemoved(notificationId)
    }

    fun reconcileNotificationSources(sourceIds: Set<String>) {
        synchronized(stateLock) {
            reconcileCallSources(sourceIds)
            // D-95: only the card being read may outlive its source; older "Cleared" ids are stale.
            _clearedNotificationIds.value = setOfNotNull(readingNotificationId()?.takeIf { it !in sourceIds })
            val activeNotificationIds = sourceIds + _clearedNotificationIds.value
            val visibleCriticalId = notificationQueue.activeNotification
                ?.takeIf(NotificationInterruptionPolicy::isCriticalInterruption)
                ?.id
            val presentationDecision = NotificationInterruptionPolicy.decideAfterRemoval(_currentState.value)
            com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry.retainSources(activeNotificationIds)
            val removedIds = notificationQueue.notifications.map { it.id }.filterNot(activeNotificationIds::contains)
            removedIds.forEach { id ->
                notificationReplayGuard.forget(id)
                specializedNotificationIds.remove(id)
            }
            val reconciliation = dispatchBehaviorEvent(
                com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ReconcileSources(activeNotificationIds)
            )
            synchronizeNotificationVisibility()
            if (visibleCriticalId != null && visibleCriticalId !in activeNotificationIds &&
                !hasQueuedCriticalNotification() && restoreCriticalInterruptedPresentation()
            ) return
            if (reconciliation.reason == "preview_source_removed" && _currentState.value is IslandState.Notification) {
                notificationAutoExpand = false
                if (!restoreNotificationReturnSurface()) resumeBaseState()
                return
            }
            applyNotificationPresentation(presentationDecision)
        }
    }

    fun clearNotificationSources() {
        synchronized(stateLock) {
            reconcileCallSources(emptySet())
            notificationReplayGuard.clear()
            val hadVisibleCritical = notificationQueue.activeNotification
                ?.let(NotificationInterruptionPolicy::isCriticalInterruption) == true
            val presentationDecision = NotificationInterruptionPolicy.decideAfterRemoval(_currentState.value)
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ReconcileSources(emptySet()))
            synchronizeNotificationVisibility()
            specializedNotificationIds.clear()
            if (hadVisibleCritical && restoreCriticalInterruptedPresentation()) return
            interruptedByCriticalNotification = null
            applyNotificationPresentation(presentationDecision)
        }
    }

    fun waitingBadge(): com.blur.notch.notificationbar.data.notification.UnreadBadge? = synchronized(stateLock) {
        com.blur.notch.notificationbar.data.notification.NotificationPagerSelectionPolicy
            .waitingBadge(notificationQueue.notifications, specializedNotificationIds, notificationVisibility::isSeen)
    }

    /** Pager "Clear all": like the system shade, ongoing items stay. Returns the ids removed from the island. */
    fun clearFromIsland(ids: List<String>): List<String> = synchronized(stateLock) {
        val cleared = notificationQueue.notifications.filter { it.id in ids && it.isClearable }.map { it.id }
        cleared.forEach { onUserDismissNotification(it) }
        cleared
    }

    fun selectNotification(notificationId: String) {
        synchronized(stateLock) {
            val expanded = _currentState.value as? IslandState.Notification ?: return
            if (notificationQueue.notifications.none { it.id == notificationId }) return
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.SelectPage(notificationId))
            if (expanded.isExpanded) {
                notificationQueue.activeNotification?.id?.let(::markNotificationSeen)
            }
            _currentState.value = expanded.copy(
                notifications = notificationQueue.notifications,
                activeIndex = notificationQueue.activeIndex,
                expandedByUser = true
            )
            cancelDismissTimer()
            cancelPreviewTimer()
        }
    }

    fun selectNextNotification() {
        synchronized(stateLock) {
            val current = _currentState.value
            if (current !is IslandState.Notification && current !is IslandState.NotificationWithMusic) return
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.NextPage)
            renderNotificationSurface()
        }
    }

    fun selectPreviousNotification() {
        synchronized(stateLock) {
            val current = _currentState.value
            if (current !is IslandState.Notification && current !is IslandState.NotificationWithMusic) return
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PreviousPage)
            renderNotificationSurface()
        }
    }

    fun dismissActiveNotification(requestOsDismiss: Boolean = false): String? {
        synchronized(stateLock) {
            val active = notificationQueue.activeNotification ?: return null
            val activeId = active.id
            val osDismiss = onUserDismissNotification(activeId, requestOsDismiss)
            if (osDismiss) {
                NotificationActionRegistry.remove(activeId)
            }
            return activeId
        }
    }

    fun postMusicPlayback(track: MusicTrack, isPlaying: Boolean) {
        synchronized(stateLock) {
            activeMusicTrack = track
            isMusicPlaying = isPlaying

            if (isPlaying) {
                cancelPausedMusicTimer()
            } else {
                schedulePausedMusicCollapse()
            }

            if (IslandPresentationOwnershipPolicy.isUserOwned(_currentState.value) &&
                _currentState.value !is IslandState.Music
            ) return

            // Music is a cached base layer. Its callbacks only mutate a media-owned
            // presentation or an existing notification/media split.
            if (_currentState.value is IslandState.Minimal) {
                _currentState.value = IslandState.Music(
                    track = track,
                    isPlaying = isPlaying,
                    isExpanded = false
                )
            } else if (_currentState.value is IslandState.Music) {
                val current = _currentState.value as IslandState.Music
                _currentState.value = current.copy(track = track, isPlaying = isPlaying)
            } else if (_currentState.value is IslandState.Notification ||
                _currentState.value is IslandState.NotificationWithMusic
            ) {
                renderNotificationSurface()
            } else {
                refreshMediaCompanion()
            }
        }
    }

    private fun refreshMediaCompanion() {
        val current = _currentState.value as? IslandState.LiveActivity ?: return
        if (!current.activity.isExpanded) _currentState.value = restingLiveActivity(current.activity)
    }

    private fun schedulePausedMusicCollapse() {
        if (pausedMusicJob?.isActive == true) return
        val currentToken = ++pausedMusicGeneration
        pausedMusicJob = scope.launch {
            delay(3500L)
            synchronized(stateLock) {
                if (pausedMusicGeneration != currentToken) return@synchronized
                val current = _currentState.value
                val isExpanded = (current as? IslandState.Music)?.isExpanded == true
                if (!isExpanded && !isMusicPlaying) {
                    activeMusicTrack = null
                    isMusicPlaying = false
                    if (current is IslandState.Music || current is IslandState.NotificationWithMusic) {
                        resumeBaseState()
                    } else {
                        refreshMediaCompanion()
                    }
                }
            }
        }
    }

    fun stopMusic(packageName: String? = null) {
        synchronized(stateLock) {
            if (packageName != null && activeMusicTrack?.packageName != packageName) return
            cancelPausedMusicTimer()
            activeMusicTrack = null
            isMusicPlaying = false
            if (_currentState.value !is IslandState.Music &&
                _currentState.value !is IslandState.NotificationWithMusic
            ) {
                refreshMediaCompanion()
                return
            }
            resumeBaseState()
        }
    }

    @Volatile var weatherAllowed: Boolean = true

    /** P1-11: user "Stays for" for transient alerts; null = each kind's calibrated time. */
    @Volatile var alertStaysForMs: Long? = null

    fun postLiveActivity(activity: LiveActivityInfo) {
        if (activity.kind == LiveActivityKind.WEATHER && !weatherAllowed) return
        synchronized(stateLock) {
            if (!admitAfterHide(activity)) return
            val existingActivity = activeLiveActivities[activity.id]
            val resolvedExpiry = activity.expiresAtMillis
                ?: activity.lingerMillis()?.let { System.currentTimeMillis() + it }
                ?: if (activity.kind.isTransientAlert) {
                System.currentTimeMillis() + com.blur.notch.notificationbar.data.style.AlertStaysFor
                    .durationFor(activity.kind, alertStaysForMs)
            } else (existingActivity?.startedAtMillis ?: activity.startedAtMillis) + LIVE_ACTIVITY_MAX_MS // P16: 8 h auto-end

            val normalizedActivity = (if (activity.id == "preview-timer") {
                val isSameTimer = existingActivity?.kind == LiveActivityKind.TIMER
                if (!isSameTimer) _timerRunning.value = activity.isRunning
                activity.copy(isRunning = _timerRunning.value)
            } else {
                activity
            }).let { normalized ->
                if (normalized.kind == LiveActivityKind.DOWNLOAD && normalized.progress == null && !normalized.isRunning) {
                    normalized.copy(progress = existingActivity?.progress)
                } else normalized
            }.let { normalized ->
                if (existingActivity != null && existingActivity.kind == normalized.kind && existingActivity.isExpanded && existingActivity.expandedByUser) {
                    normalized.copy(isExpanded = true, expandedByUser = true)
                } else normalized
            }.copy(startedAtMillis = existingActivity?.startedAtMillis ?: activity.startedAtMillis, expiresAtMillis = resolvedExpiry)

            activeLiveActivities[normalizedActivity.id] = normalizedActivity
            val gen = ++nextLiveActivityGeneration
            liveActivityGenerations[normalizedActivity.id] = gen
            liveActivityExpiryJobs.remove(normalizedActivity.id)?.cancel()
            if (normalizedActivity.expiresAtMillis != null) {
                val delayMillis = (normalizedActivity.expiresAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                liveActivityExpiryJobs[normalizedActivity.id] = scope.launch {
                    delay(delayMillis)
                    synchronized(stateLock) {
                        if (liveActivityGenerations[normalizedActivity.id] != gen) return@synchronized
                        clearLiveActivity(normalizedActivity.id)
                        // #15: an ended source that stays posted keeps the island clear until a real change.
                        if (normalizedActivity.lingerMillis() != null && normalizedActivity.sourceNotificationId != null) {
                            hiddenLiveActivities[normalizedActivity.id] = normalizedActivity
                        }
                    }
                }
            }
            val visibleActivity = (_currentState.value as? IslandState.LiveActivity)?.activity
            // A tick of an activity that was already running never cuts an alert preview short; the preview returns to it.
            if (existingActivity?.kind == normalizedActivity.kind && autoPreviewVisible()) return
            if (alarmPreviewId != null ||
                (normalizedActivity.kind == LiveActivityKind.ALARM && normalizedActivity.sourceNotificationId != null &&
                    visibleActivity?.id == normalizedActivity.id && visibleActivity.kind != normalizedActivity.kind)
            ) return
            val anotherExpandedActivityOwnsSurface = visibleActivity?.isExpanded == true &&
                visibleActivity.expandedByUser &&
                visibleActivity.id != normalizedActivity.id
            if (!IslandPresentationOwnershipPolicy.isUserOwned(_currentState.value) ||
                visibleActivity?.id == normalizedActivity.id
            ) {
                if (!anotherExpandedActivityOwnsSurface) renderLiveActivitySurface()
            }
        }
    }

    fun toggleTimer() {
        synchronized(stateLock) {
            val current = activeLiveActivities["preview-timer"] ?: return
            _timerRunning.value = !_timerRunning.value
            val updated = current.copy(isRunning = _timerRunning.value)
            activeLiveActivities[updated.id] = updated
            renderLiveActivitySurface()
        }
    }

    fun setTimerRunning(running: Boolean) {
        synchronized(stateLock) {
            _timerRunning.value = running
            val current = activeLiveActivities["preview-timer"]
            if (current != null) {
                val updated = current.copy(isRunning = running)
                activeLiveActivities[updated.id] = updated
                renderLiveActivitySurface()
            }
        }
    }

    fun toggleLiveActivityRunning(activityId: String) {
        synchronized(stateLock) {
            val current = activeLiveActivities[activityId] ?: return
            val updated = current.copy(isRunning = !current.isRunning)
            activeLiveActivities[activityId] = updated
            val visible = _currentState.value as? IslandState.LiveActivity
            if (visible?.activity?.id == activityId) {
                _currentState.value = visible.copy(activity = updated)
            }
        }
    }

    fun cancelTimer() {
        synchronized(stateLock) {
            val current = activeLiveActivities["preview-timer"]
            if (current != null) {
                _timerRunning.value = false
                clearLiveActivity(current.id)
            }
        }
    }

    private val _activeNudge = MutableStateFlow<com.blur.notch.notificationbar.data.engagement.IslandNudge?>(null)
    val activeNudge: StateFlow<com.blur.notch.notificationbar.data.engagement.IslandNudge?> = _activeNudge.asStateFlow()

    @Volatile
    private var overlayNudgeBlocked: Boolean = false

    @Volatile
    private var onNudgeDismissed: ((com.blur.notch.notificationbar.data.engagement.IslandNudge) -> Unit)? = null

    fun setOverlayNudgeBlocked(blocked: Boolean) {
        overlayNudgeBlocked = blocked
    }

    fun setOnNudgeDismissed(listener: ((com.blur.notch.notificationbar.data.engagement.IslandNudge) -> Unit)?) {
        onNudgeDismissed = listener
    }

    private val _homeReached = MutableStateFlow(false)
    val homeReachedFlow: StateFlow<Boolean> = _homeReached.asStateFlow()
    val homeReached: Boolean get() = _homeReached.value

    fun markHomeReached() {
        _homeReached.value = true
    }

    internal fun resetHomeReachedForTest() {
        _homeReached.value = false
    }

    fun postWelcome() {
        synchronized(stateLock) {
            val idle = _currentState.value
            if (idle !is IslandState.Hidden && idle !is IslandState.Minimal) return
            _activeNudge.value = null
            _currentState.value = IslandState.Welcome
            val timerToken = ++dismissTimerGeneration
            dismissTimerJob = scope.launch {
                delay(12_000L)
                synchronized(stateLock) {
                    if (dismissTimerGeneration != timerToken) return@synchronized
                    resumeBaseState()
                }
            }
        }
    }

    fun postNudge(nudge: com.blur.notch.notificationbar.data.engagement.IslandNudge): Boolean {
        synchronized(stateLock) {
            if (fullscreenActive || overlayNudgeBlocked || deviceLocked) return false
            val idle = _currentState.value
            if (idle !is IslandState.Hidden && idle !is IslandState.Minimal) return false
            _activeNudge.value = nudge
            _currentState.value = IslandState.Welcome
            val timerToken = ++dismissTimerGeneration
            dismissTimerJob = scope.launch {
                delay(10_000L)
                synchronized(stateLock) {
                    if (dismissTimerGeneration != timerToken) return@synchronized
                    _activeNudge.value = null
                    resumeBaseState()
                }
            }
            return true
        }
    }

    fun clearWelcome(): com.blur.notch.notificationbar.data.engagement.IslandNudge? {
        synchronized(stateLock) {
            val dismissed = _activeNudge.value
            if (_currentState.value !is IslandState.Welcome) return null
            _activeNudge.value = null
            cancelDismissTimer()
            resumeBaseState()
            return dismissed
        }
    }

    fun clearPremiumExpiry() {
        synchronized(stateLock) {
            if (_currentState.value !is IslandState.PremiumExpiry) return
            cancelDismissTimer()
            resumeBaseState()
        }
    }

    fun postPremiumExpiry(hoursRemaining: Int) {
        synchronized(stateLock) {
            if (IslandPresentationOwnershipPolicy.blocksTransient(_currentState.value)) return
            cancelDismissTimer()
            _currentState.value = IslandState.PremiumExpiry(hoursRemaining.coerceAtLeast(0))
            val timerToken = ++dismissTimerGeneration
            dismissTimerJob = scope.launch {
                delay(4500L)
                synchronized(stateLock) {
                    if (dismissTimerGeneration != timerToken) return@synchronized
                    resumeBaseState()
                }
            }
        }
    }

    fun postFocusMode(enabled: Boolean) {
        synchronized(stateLock) {
            if (behaviorState.focusMode != enabled) {
                dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.FocusModeChanged(enabled))
            }
            // DND only changes the engine's rules: an activity here is drawn as idle yet hides music and blocks every HUD.
        }
    }

    fun clearLiveActivity(activityId: String? = null) {
        synchronized(stateLock) {
            val presentationBeforeRemoval = _currentState.value
            val targetId = activityId
                ?: (_currentState.value as? IslandState.LiveActivity)?.activity?.id
                ?: primaryLiveActivity()?.id
            if (targetId == null) {
                if (activityId == "preview-timer") _timerRunning.value = false
                return
            }
            hiddenLiveActivities.remove(targetId)
            bulkHiddenIds.remove(targetId)
            if (userPrimaryId == targetId) userPrimaryId = null
            val removed = activeLiveActivities.remove(targetId)
            specializedNotificationIds.remove(targetId)
            liveActivityGenerations.remove(targetId)
            liveActivityExpiryJobs.remove(targetId)?.cancel()
            if (targetId == "preview-timer") {
                _timerRunning.value = false
            }
            if (removed == null && activityId != null) return
            if (alarmPreviewId == targetId && (presentationBeforeRemoval as? IslandState.LiveActivity)?.activity?.id == targetId) {
                finishAlarmPreview()
                return
            }
            val removedActivityWasVisible =
                (presentationBeforeRemoval as? IslandState.LiveActivity)?.activity?.id == targetId
            // A HUD or an open preview ends on its own timer; an alert expiring behind it must not cut it short.
            val endsByItself = presentationBeforeRemoval is IslandState.Charging ||
                presentationBeforeRemoval is IslandState.BluetoothDevice ||
                presentationBeforeRemoval is IslandState.RingerMode ||
                presentationBeforeRemoval is IslandState.RingerVolume ||
                presentationBeforeRemoval is IslandState.MediaVolume ||
                (presentationBeforeRemoval is IslandState.Notification && presentationBeforeRemoval.isExpanded)
            if (!removedActivityWasVisible &&
                (endsByItself || IslandPresentationOwnershipPolicy.isUserOwned(presentationBeforeRemoval))
            ) return
            if (removedActivityWasVisible && removed?.expandedByUser == true) {
                dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(false))
            }
            resumeBaseState()
        }
    }

    fun postCharging(batteryPercent: Int, isFastCharging: Boolean = true, pluggedIn: Boolean = false) {
        synchronized(stateLock) {
            if (IslandPresentationOwnershipPolicy.blocksTransient(_currentState.value)) {
                return
            }
            cancelDismissTimer()
            _currentState.value = IslandState.Charging(batteryPercent, isFastCharging, pluggedIn)
            scheduleTransientDismiss(1700L)
        }
    }

    fun clearTransientSystemState() {
        synchronized(stateLock) {
            if (_currentState.value is IslandState.Charging ||
                _currentState.value is IslandState.RingerMode ||
                _currentState.value is IslandState.RingerVolume ||
                _currentState.value is IslandState.MediaVolume
            ) {
                cancelDismissTimer()
                resumeBaseState(keepUserSurface = false)
            }
        }
    }

    /**
     * Clears only the battery-owned transient surface. Battery preference
     * changes and recovery broadcasts must not dismiss an unrelated ringer or
     * volume HUD that happened to be visible at the same time.
     */
    fun clearChargingState() {
        synchronized(stateLock) {
            if (BatterySurfacePolicy.ownsSurface(_currentState.value)) {
                cancelDismissTimer()
                resumeBaseState()
            }
        }
    }

    /** [tracksSlider] = false for call / alarm volume (P2-10): show the HUD, keep the media / ringer sliders' value. */
    fun postVolumeLevel(level: Float, isRinger: Boolean = false, tracksSlider: Boolean = true) {
        synchronized(stateLock) {
            val normalizedLevel = level.coerceIn(0f, 1f)
            if (tracksSlider && isRinger) _observedRingerVolume.value = normalizedLevel
            else if (tracksSlider) _observedMediaVolume.value = normalizedLevel
            if (IslandPresentationOwnershipPolicy.blocksTransient(_currentState.value)) {
                return
            }
            cancelDismissTimer()
            _currentState.value = if (isRinger) {
                IslandState.RingerVolume(normalizedLevel)
            } else {
                IslandState.MediaVolume(normalizedLevel)
            }
            scheduleTransientDismiss(2000L)
        }
    }

    private var pendingLargeRinger: RingerModeType? = null

    /** Our own toggle: open the large alert dimmed now; [postRingerMode] confirms it or the timeout drops it. */
    fun postRingerPending(target: RingerModeType) {
        synchronized(stateLock) {
            if (IslandPresentationOwnershipPolicy.blocksTransient(_currentState.value)) return
            cancelDismissTimer()
            pendingLargeRinger = target
            _currentState.value = IslandState.RingerMode(mode = target, large = true, confirmed = false)
            val startingPresentation = _currentState.value
            val timerToken = ++dismissTimerGeneration
            dismissTimerJob = scope.launch {
                delay(1200L)
                synchronized(stateLock) {
                    if (dismissTimerGeneration != timerToken) return@synchronized
                    pendingLargeRinger = null
                    if (_currentState.value !== startingPresentation) return@synchronized
                    resumeBaseState()
                }
            }
        }
    }

    fun postRingerMode(mode: RingerModeType) {
        synchronized(stateLock) {
            val confirmsLarge = pendingLargeRinger == mode
            pendingLargeRinger = null
            val open = _currentState.value as? IslandState.RingerMode
            if (open?.isExpanded == true) {
                _currentState.value = open.copy(mode = mode)
                return
            }
            if (!confirmsLarge && IslandPresentationOwnershipPolicy.blocksTransient(_currentState.value)) return
            cancelDismissTimer()
            _currentState.value = IslandState.RingerMode(mode = mode, isExpanded = false, large = confirmsLarge)
            scheduleTransientDismiss(if (confirmsLarge) 1600L else RINGER_HOLD_MS)
        }
    }

    fun postBluetoothDevice(
        deviceName: String,
        batteryPercent: Int? = null,
        isConnecting: Boolean = false
    ) {
        synchronized(stateLock) {
            if (IslandPresentationOwnershipPolicy.blocksTransient(_currentState.value)) return
            cancelDismissTimer()
            _currentState.value = IslandState.BluetoothDevice(
                deviceName = deviceName,
                isConnected = !isConnecting,
                batteryPercent = batteryPercent,
                isConnecting = isConnecting
            )
            scheduleTransientDismiss(3000L)
        }
    }

    fun clearBluetoothDevice() {
        synchronized(stateLock) {
            if (_currentState.value is IslandState.BluetoothDevice) {
                cancelDismissTimer()
                resumeBaseState()
            }
        }
    }

    /**
     * Non-destructive collapse from expanded presentation to corresponding compact presentation.
     * Implements PD-010 and U01:
     * - Preserves canonical notification queue and notification count.
     * - Preserves active ongoing activities (music, call, live activity).
     * - If already compact or idle: safe no-op (PD-009).
     * - NEVER cancels an Android notification.
     */
    fun collapseExpanded(
        event: com.blur.notch.notificationbar.data.notification.IslandEngineEvent = com.blur.notch.notificationbar.data.notification.IslandEngineEvent.SwipeUp
    ) {
        synchronized(stateLock) {
            val current = _currentState.value
            // The pending record would bring the same card straight back.
            if (current is IslandState.CallSummary) {
                clearCallSummary()
                return
            }
            // Compact HUDs run out on their own timer; a collapse must not cut them short.
            if (current is IslandState.Charging || current is IslandState.BluetoothDevice ||
                (current is IslandState.RingerMode && !current.isExpanded)
            ) return
            cancelDismissTimer()
            if (alarmPreviewId != null && (current as? IslandState.LiveActivity)?.activity?.id == alarmPreviewId) {
                finishAlarmPreview()
                return
            }
            dispatchBehaviorEvent(event)
            when (current) {
                is IslandState.Notification -> {
                    if (current.isExpanded) {
                        notificationAutoExpand = false
                        forgetCriticalInterruption()
                        if (restoreNotificationReturnSurface()) return
                        // A card shown over running work closes straight back into it.
                        if (activeLiveActivities.values.any { !it.kind.isTransientAlert }) {
                            resumeBaseState(keepUserSurface = false)
                            return
                        }
                        if (activeMusicTrack != null) {
                            _currentState.value = IslandState.NotificationWithMusic(
                                notifications = notificationQueue.notifications,
                                track = activeMusicTrack!!,
                                isPlaying = isMusicPlaying,
                                activeIndex = notificationQueue.activeIndex
                            )
                        } else {
                            _currentState.value = current.copy(
                                notifications = notificationQueue.notifications,
                                isExpanded = false,
                                expandedByUser = false,
                                activeIndex = notificationQueue.activeIndex
                            )
                        }
                    }
                }
                is IslandState.NotificationWithMusic -> {
                    if (current.presentationMode == IslandPresentationMode.EXPANDED) {
                        _currentState.value = current.copy(
                            notifications = notificationQueue.notifications,
                            activeIndex = notificationQueue.activeIndex
                        )
                    }
                }
                is IslandState.Music -> if (current.isExpanded) {
                    resumeBaseState(keepUserSurface = false)
                }
                is IslandState.OngoingCall -> if (current.isExpanded) {
                    _currentState.value = current.copy(isExpanded = false)
                }
                is IslandState.LiveActivity -> if (current.activity.isExpanded) {
                    endLiveActivityExpansion(current.activity.id)
                    resumeBaseState(keepUserSurface = false)
                }
                is IslandState.ActionControl -> {
                    resumeBaseState(keepUserSurface = false)
                }
                is IslandState.RingerMode -> if (current.isExpanded) {
                    _currentState.value = current.copy(isExpanded = false)
                    scheduleTransientDismiss(RINGER_HOLD_MS)
                } else {
                    resumeBaseState(keepUserSurface = false)
                }
                is IslandState.Charging,
                is IslandState.BluetoothDevice,
                is IslandState.RingerVolume,
                is IslandState.MediaVolume,
                is IslandState.CallSummary,
                is IslandState.PremiumExpiry -> {
                    resumeBaseState(keepUserSurface = false)
                }
                is IslandState.Welcome -> {
                    val dismissed = _activeNudge.value
                    _activeNudge.value = null
                    cancelDismissTimer()
                    resumeBaseState(keepUserSurface = false)
                    dismissed?.let { scope.launch { onNudgeDismissed?.invoke(it) } }
                }
                is IslandState.IncomingCall,
                is IslandState.Minimal,
                is IslandState.Hidden -> Unit
            }
        }
    }

    fun collapseToMinimal() {
        collapseExpanded()
    }

    /** Collapses interactive surfaces before lock-screen rendering without ending their sources. */
    fun onDeviceLocked() {
        synchronized(stateLock) {
            deviceLocked = true
            // D-109: the lock screen shows everything, including what the app in front had hidden.
            if (foregroundSubstituted) publishSurface(_currentState.value)
            (notificationReturnSurface as? IslandState.LiveActivity)?.let { endLiveActivityExpansion(it.activity.id) }
            (interruptedByIncomingCall as? IslandState.LiveActivity)?.let { endLiveActivityExpansion(it.activity.id) }
            (interruptedByCriticalNotification as? IslandState.LiveActivity)?.let { endLiveActivityExpansion(it.activity.id) }
            notificationReturnSurface = null
            interruptedByIncomingCall = null
            interruptedByCriticalNotification = null
            cancelAlarmPreview()
            compactIdleJob?.cancel()
            cancelPreviewTimer()
            previewPausedToken = null
            activityGlanceJob?.cancel()
            userIdleJob?.cancel()
            // The preview timer is gone, so end the preview here; otherwise every later message opens as a small child.
            if (behaviorState.ownership == com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.TRANSIENT_PREVIEW) {
                dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PreviewTimeout(behaviorState.activeToken))
            }
            if (behaviorState.ownership == com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.PAGER_ACTIVE) {
                dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.SwipeUp)
            }
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(false))
            cancelDismissTimer()
            if (_currentState.value is IslandState.CallSummary) pendingCallSummary = null
            val current = _currentState.value
            when (current) {
                is IslandState.ActionControl -> {
                    resumeBaseState(keepUserSurface = false)
                }
                is IslandState.Notification -> if (current.isExpanded) {
                    if (activeMusicTrack != null) {
                        _currentState.value = IslandState.NotificationWithMusic(
                            notifications = notificationQueue.notifications,
                            track = activeMusicTrack!!,
                            isPlaying = isMusicPlaying,
                            activeIndex = notificationQueue.activeIndex
                        )
                    } else {
                        _currentState.value = current.copy(
                            notifications = notificationQueue.notifications,
                            isExpanded = false,
                            activeIndex = notificationQueue.activeIndex
                        )
                    }
                }
                is IslandState.Music -> if (current.isExpanded) {
                    resumeBaseState(keepUserSurface = false)
                }
                is IslandState.OngoingCall -> if (current.isExpanded) {
                    _currentState.value = current.copy(isExpanded = false)
                }
                is IslandState.LiveActivity -> if (current.activity.isExpanded) {
                    if (current.activity.kind.isTransientAlert) {
                        clearLiveActivity(current.activity.id)
                    } else {
                        endLiveActivityExpansion(current.activity.id)
                        resumeBaseState(keepUserSurface = false)
                    }
                }
                // Their only timer was cancelled above: end them now, or they stay on the lock screen.
                is IslandState.RingerMode, is IslandState.RingerVolume, is IslandState.MediaVolume,
                is IslandState.Charging, is IslandState.BluetoothDevice, is IslandState.CallSummary,
                is IslandState.Welcome, is IslandState.PremiumExpiry -> resumeBaseState(keepUserSurface = false)
                else -> Unit
            }
            publishSurface(_currentState.value)
        }
    }

    fun onDeviceUnlocked() {
        synchronized(stateLock) {
            if (!deviceLocked) return
            deviceLocked = false
            publishSurface(_currentState.value)
            armCompactIdle()
        }
    }

    fun handleSwipeDismiss(): String? {
        synchronized(stateLock) {
            val current = _currentState.value
            if (current.presentationMode == IslandPresentationMode.EXPANDED) {
                collapseExpanded()
            }
            // PD-009: Compact swipe up is a non-destructive no-op; never cancels OS notifications
            return null
        }
    }

    fun openActionControl() {
        synchronized(stateLock) {
            if (_currentState.value is IslandState.IncomingCall || _currentState.value is IslandState.OngoingCall) return
            cancelDismissTimer()
            // Auto-expand belongs to the notification's initial arrival. Once Quick Controls
            // takes over, dismissing it should restore the queued notification in compact form.
            notificationAutoExpand = false
            _currentState.value = IslandState.ActionControl(
                isExpanded = true,
                notificationCount = notificationQueue.notifications.size
            )
        }
    }

    fun hasQueuedNotifications(): Boolean = synchronized(stateLock) {
        notificationQueue.notifications.isNotEmpty()
    }

    private fun showUserNotificationPager() {
        if (_currentState.value is IslandState.IncomingCall || _currentState.value is IslandState.OngoingCall) return
        if (notificationQueue.notifications.isEmpty()) return
        notificationAutoExpand = false
        notificationsIdled = false
        notificationQueue.activeNotification?.id?.let(::markNotificationSeen)
        _currentState.value = IslandState.Notification(
            notifications = notificationQueue.notifications,
            isExpanded = true,
            expandedByUser = true,
            activeIndex = notificationQueue.activeIndex
        )
    }

    fun openNotifications(selectNext: Boolean = false) {
        synchronized(stateLock) {
            if (_currentState.value is IslandState.IncomingCall || _currentState.value is IslandState.OngoingCall) return
            if (notificationQueue.notifications.isNotEmpty()) {
                rememberNotificationReturnSurface()
                cancelDismissTimer()
                notificationsIdled = false
                if (selectNext && notificationQueue.notifications.size > 1) {
                    dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.NextPage)
                } else {
                    dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.TapCompact)
                }
                showUserNotificationPager()
            } else {
                resumeBaseState()
            }
        }
    }

    fun openMusic() {
        synchronized(stateLock) {
            val track = activeMusicTrack ?: return
            cancelDismissTimer()
            _currentState.value = IslandState.Music(
                track = track,
                isExpanded = true,
                isPlaying = isMusicPlaying
            )
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(true))
        }
    }

    private var activityGlanceJob: kotlinx.coroutines.Job? = null

    private fun scheduleAutomaticActivityCollapse(activity: LiveActivityInfo, delayMs: Long) {
        activityGlanceJob?.cancel()
        if (!IslandPresentationOwnershipPolicy.canAutoCollapse(activity)) return
        val activityId = activity.id
        activityGlanceJob = scope.launch {
            delay(delayMs)
            synchronized(stateLock) {
                // Fold the stored copy even when another surface is up, or a later post reopens the card for good.
                activeLiveActivities[activityId]?.takeIf { IslandPresentationOwnershipPolicy.canAutoCollapse(it) }?.let {
                    activeLiveActivities[activityId] = it.copy(isExpanded = false)
                }
                val current = _currentState.value as? IslandState.LiveActivity ?: return@synchronized
                if (current.activity.id != activityId || !IslandPresentationOwnershipPolicy.canAutoCollapse(current.activity)) return@synchronized
                val collapsed = current.activity.copy(isExpanded = false)
                activeLiveActivities[collapsed.id] = collapsed
                _currentState.value = current.copy(activity = collapsed, companion = companionFor(collapsed))
            }
        }
    }

    /** Torch on: the tall card for ~2.0 s, then the compact torch pill while it stays on (v3). Torch off: gone. */
    fun postFlashlight(on: Boolean) {
        if (!on) {
            clearLiveActivity(FLASHLIGHT_ACTIVITY_ID)
            return
        }
        val card = com.blur.notch.notificationbar.data.model.LiveActivityInfo(
            id = FLASHLIGHT_ACTIVITY_ID, kind = LiveActivityKind.FLASHLIGHT, title = com.blur.notch.notificationbar.ui.localization.AppLocaleContext.string(com.blur.notch.notificationbar.R.string.w4i_s_flashlight) ?: "Flashlight",
            isExpanded = true, expandedByUser = false
        )
        postLiveActivity(card)
        synchronized(stateLock) {
            // D-33: torch from Quick Controls hands the surface straight to the card (ActionControl is user-owned).
            if (_currentState.value is IslandState.ActionControl) {
                activeLiveActivities[FLASHLIGHT_ACTIVITY_ID]?.let { _currentState.value = IslandState.LiveActivity(it) }
            }
            scheduleAutomaticActivityCollapse(card, FLASHLIGHT_CARD_MS)
        }
    }

    /** Long press on an auto preview: it becomes the user's card and stays open (§6, PD-004). */
    fun pinPreview() {
        synchronized(stateLock) {
            val current = _currentState.value as? IslandState.Notification ?: return
            if (!current.isExpanded || current.expandedByUser) return
            cancelPreviewTimer()
            notificationAutoExpand = false
            _currentState.value = current.copy(expandedByUser = true)
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PinPreview)
        }
    }

    /** Any control inside an expanded activity restarts its glance timer. */

    fun toggleExpansion() {
        synchronized(stateLock) {
            if (!adoptForegroundSubstitute()) return
            val current = _currentState.value
            _currentState.value = when (current) {
                is IslandState.Music -> {
                    if (current.isExpanded) collapseExpanded() else openMusic()
                    _currentState.value
                }
                is IslandState.OngoingCall -> current.copy(isExpanded = !current.isExpanded)
                is IslandState.RingerMode -> {
                    // Held open by the user: no auto-dismiss until it collapses.
                    cancelDismissTimer()
                    current.copy(isExpanded = !current.isExpanded)
                }
                is IslandState.Notification -> {
                    if (current.isExpanded) collapseExpanded() else openNotifications()
                    _currentState.value
                }
                is IslandState.NotificationWithMusic -> {
                    openNotifications()
                    _currentState.value
                }
                is IslandState.LiveActivity -> {
                    if (current.activity.kind.isTransientAlert && current.activity.isExpanded) {
                        clearLiveActivity(current.activity.id)
                        _currentState.value
                    } else if (current.activity.isExpanded) {
                        collapseExpanded()
                        _currentState.value
                    } else {
                        liveActivityExpansionOrigin = RestingActivityContract.from(current)
                        current.copy(
                            activity = current.activity.copy(isExpanded = true, expandedByUser = true),
                            companion = null
                        ).also { updated ->
                            activeLiveActivities[updated.activity.id] = updated.activity
                            activityGlanceJob?.cancel()
                            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(true))
                        }
                    }
                }
                is IslandState.Minimal -> {
                    cancelDismissTimer()
                    if (notificationQueue.notifications.isNotEmpty()) {
                        openNotifications()
                        _currentState.value
                    } else {
                        current
                    }
                }
                is IslandState.ActionControl -> {
                    resumeBaseState(keepUserSurface = false)
                    _currentState.value
                }
                else -> current
            }
            if (current is IslandState.RingerMode && current.isExpanded) scheduleTransientDismiss(RINGER_HOLD_MS)
        }
    }

    fun claimNotificationInteraction() {
        synchronized(stateLock) {
            val current = _currentState.value as? IslandState.Notification ?: return
            if (!current.isExpanded) return
            notificationQueue.activeNotification?.id?.let(::markNotificationSeen)
            _currentState.value = current.copy(expandedByUser = true)
            cancelDismissTimer()
        }
    }

    fun collapseExpandedState() {
        collapseExpanded(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.OutsideTap)
    }

    private fun userSurfaceStillLive(surface: IslandState): Boolean =
        IslandPresentationOwnershipPolicy.isUserOwned(surface) && when (surface) {
            is IslandState.Notification -> notificationQueue.notifications.isNotEmpty()
            is IslandState.Music -> activeMusicTrack != null
            is IslandState.LiveActivity -> surface.activity.id in activeLiveActivities
            else -> true
        }

    /** Background sources never replace what the user opened; only user collapses pass [keepUserSurface] = false. */
    private fun resumeBaseState(keepUserSurface: Boolean = true) {
        val current = _currentState.value
        if (keepUserSurface && pendingIncomingCall == null && userSurfaceStillLive(current)) {
            if (current is IslandState.Notification) {
                _currentState.value = current.copy(
                    notifications = notificationQueue.notifications,
                    activeIndex = notificationQueue.activeIndex
                )
            }
            return
        }
        cancelDismissTimer()
        takeHeldSurface()?.let { held ->
            liveActivityExpansionOrigin = null
            _currentState.value = held
            return
        }
        val origin = liveActivityExpansionOrigin
        liveActivityExpansionOrigin = null
        val resolution = RestingActivityResolver.resolve(activeLiveActivities.values, System.currentTimeMillis(), origin, iconOnlyTimer, activeMusicTrack, userPrimaryId)
        val restingActivity = resolution.surface
        if (origin != null) {
            android.util.Log.d(NotificationDiagnostics.TAG, "event=activity_return reason=${resolution.reason}")
        }
        val nextState = when {
            pendingIncomingCall != null -> pendingIncomingCall!!
            activeOngoingCall != null -> activeOngoingCall!!.copy(durationSeconds = elapsedCallSeconds())
            restingActivity != null -> restingActivity
            pendingCallSummary != null -> IslandState.CallSummary(pendingCallSummary!!)
            notificationQueue.notifications.isNotEmpty() && !notificationsIdled -> notificationState()
            activeMusicTrack != null -> IslandState.Music(activeMusicTrack!!, isPlaying = isMusicPlaying)
            else -> IslandState.Minimal
        }
        _currentState.value = nextState
        if (nextState is IslandState.CallSummary) scheduleCallSummaryExpiry()
        if (!isMusicPlaying && (nextState is IslandState.Music || nextState is IslandState.NotificationWithMusic)) schedulePausedMusicCollapse()
        armCompactIdle()
    }


    private fun rememberPresentationBeforeIncomingCall() {
        if (alarmPreviewId != null) finishAlarmPreview()
        val current = _currentState.value
        // The same call posted again (broadcast, then notification) must not overwrite what it interrupted.
        if (current is IslandState.IncomingCall) return
        // The call may be live under a stand-in the user opened.
        val ongoing = current as? IslandState.OngoingCall ?: activeOngoingCall
        if (ongoing != null) {
            interruptedOngoingCall = ongoing.copy(durationSeconds = _callDurationSeconds.value)
            return
        }
        interruptedWhileReplying = behaviorState.ownership == com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.REPLY_ACTIVE
        if (current is IslandState.Notification || current is IslandState.NotificationWithMusic || IslandPresentationOwnershipPolicy.isUserOwned(current)) {
            interruptedByIncomingCall = current
            interruptedAtMs = android.os.SystemClock.elapsedRealtime()
        }
    }

    private fun restoreInterruptedOngoingCall(): Boolean {
        val interrupted = interruptedOngoingCall ?: return false
        interruptedOngoingCall = null
        interruptedByIncomingCall = null
        activeOngoingCall = interrupted.copy(isExpanded = false)
        callTimerEnabled = interrupted.showDuration
        callStartedAtMillis = when {
            interrupted.isDialing -> 0L
            // The first call went on while the second one rang, and so did its clock.
            callStartedAtMillis != 0L -> callStartedAtMillis
            else -> System.currentTimeMillis() - interrupted.durationSeconds.coerceAtLeast(0L) * 1000L
        }
        _currentState.value = interrupted
        if (!interrupted.isDialing) startCallDurationTicker()
        return true
    }

    private fun discardInterruptedPresentation() {
        val interrupted = interruptedByIncomingCall
        interruptedByIncomingCall = null
        if (interrupted is IslandState.LiveActivity) {
            endLiveActivityExpansion(interrupted.activity.id)
        }
        (notificationReturnSurface as? IslandState.LiveActivity)?.let { endLiveActivityExpansion(it.activity.id) }
        notificationReturnSurface = null
    }

    private fun restoreInterruptedPresentation(): Boolean {
        val interrupted = interruptedByIncomingCall ?: return false
        // A reply the call cut off always comes back, however long the call took.
        val canRestore = (interruptedWhileReplying ||
            android.os.SystemClock.elapsedRealtime() - interruptedAtMs < CALL_RESTORE_WINDOW_MS) &&
            !behaviorState.childPrivacy.deviceLocked
        interruptedWhileReplying = false
        if (!canRestore || !IslandPresentationOwnershipPolicy.isUserOwned(interrupted)) {
            discardInterruptedPresentation()
            return false
        }
        interruptedByIncomingCall = null
        val restored = when (interrupted) {
            is IslandState.ActionControl -> interrupted.copy(
                notificationCount = notificationQueue.notifications.size
            )
            is IslandState.Notification -> if (notificationQueue.notifications.isNotEmpty()) {
                interrupted.copy(
                    notifications = notificationQueue.notifications,
                    activeIndex = notificationQueue.activeIndex
                )
            } else null
            is IslandState.Music -> activeMusicTrack?.let { track ->
                interrupted.copy(track = track, isPlaying = isMusicPlaying)
            }
            is IslandState.LiveActivity -> activeLiveActivities[interrupted.activity.id]
                ?.takeIf { it.kind == interrupted.activity.kind && it.expiresAtMillis?.let { expiry -> expiry > System.currentTimeMillis() } != false }
                ?.let { activity ->
                    val expanded = activity.copy(isExpanded = true, expandedByUser = true)
                    activeLiveActivities[expanded.id] = expanded
                    IslandState.LiveActivity(expanded)
                }
            is IslandState.RingerMode -> interrupted
            else -> null
        } ?: return false
        _currentState.value = restored
        if (restored is IslandState.LiveActivity || restored is IslandState.Music) {
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(true))
        }
        return true
    }

    private fun restoreCriticalInterruptedPresentation(): Boolean {
        val interrupted = interruptedByCriticalNotification ?: return false
        interruptedByCriticalNotification = null
        val restored = when (interrupted) {
            is IslandState.ActionControl -> interrupted.copy(
                notificationCount = notificationQueue.notifications.size
            )
            is IslandState.Notification -> if (notificationQueue.notifications.isNotEmpty()) {
                val selected = interrupted.notifications.getOrNull(interrupted.activeIndex)?.id
                if (selected != null && notificationQueue.notifications.any { it.id == selected }) {
                    dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.SelectPage(selected))
                }
                interrupted.copy(
                    notifications = notificationQueue.notifications,
                    activeIndex = notificationQueue.activeIndex
                )
            } else null
            is IslandState.Music -> activeMusicTrack?.let { track ->
                interrupted.copy(track = track, isPlaying = isMusicPlaying)
            }
            is IslandState.LiveActivity -> activeLiveActivities[interrupted.activity.id]
                ?.takeIf { it.kind == interrupted.activity.kind && it.expiresAtMillis?.let { expiry -> expiry > System.currentTimeMillis() } != false }
                ?.let { activity ->
                    val expanded = activity.copy(isExpanded = true, expandedByUser = true)
                    activeLiveActivities[expanded.id] = expanded
                    IslandState.LiveActivity(expanded)
                }
            is IslandState.RingerMode -> interrupted
            else -> null
        } ?: return false
        cancelDismissTimer()
        _currentState.value = restored
        if (restored is IslandState.LiveActivity || restored is IslandState.Music) {
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(true))
        }
        return true
    }

    private fun IslandState.visibleNotificationIsCritical(): Boolean {
        val visible = when (this) {
            is IslandState.Notification -> notifications.getOrNull(activeIndex)
            is IslandState.NotificationWithMusic -> notifications.getOrNull(activeIndex)
            else -> null
        }
        return visible?.let(NotificationInterruptionPolicy::isCriticalInterruption) == true
    }

    private fun hasQueuedCriticalNotification(): Boolean =
        notificationQueue.notifications.any(NotificationInterruptionPolicy::isCriticalInterruption)

    @Volatile private var callSummaryMs = CALL_SUMMARY_DISPLAY_MILLIS

    /** Pro choice of 4-30 s; the service sends 6 s for everyone else. Applies from the next summary. */
    fun setCallSummaryMs(ms: Long) {
        callSummaryMs = ms.coerceIn(4_000L, 30_000L)
    }

    @androidx.annotation.VisibleForTesting
    internal var callSummaryArmedDelayMs = 0L
        private set

    private fun scheduleCallSummaryExpiry() {
        cancelDismissTimer()
        val wait = callSummaryMs
        callSummaryArmedDelayMs = wait
        val timerToken = ++dismissTimerGeneration
        dismissTimerJob = scope.launch {
            delay(wait)
            synchronized(stateLock) {
                if (dismissTimerGeneration != timerToken) return@synchronized
                clearCallSummary()
            }
        }
    }

    private fun primaryLiveActivity(): LiveActivityInfo? =
        userPrimaryId?.let(activeLiveActivities::get) ?: LiveActivityPrioritizer.primary(activeLiveActivities.values)

    private fun autoPreviewVisible(): Boolean =
        (_currentState.value as? IslandState.Notification)?.let { it.isExpanded && !it.expandedByUser } == true

    /** The critical alert is over: what it covered must not reopen by itself later. */
    private fun forgetCriticalInterruption() {
        (interruptedByCriticalNotification as? IslandState.LiveActivity)?.let { endLiveActivityExpansion(it.activity.id) }
        interruptedByCriticalNotification = null
    }

    private fun endLiveActivityExpansion(id: String) {
        activityGlanceJob?.cancel()
        activeLiveActivities[id]?.let {
            activeLiveActivities[id] = it.copy(isExpanded = false, expandedByUser = false)
        }
    }

    private fun restingLiveActivity(primary: LiveActivityInfo): IslandState.LiveActivity =
        RestingActivityResolver.compact(primary, activeLiveActivities.values, System.currentTimeMillis(), iconOnlyTimer, activeMusicTrack)

    /** S4: the next most relevant ongoing activity rides in the detached bubble; transient alerts never do. */
    private fun companionFor(primary: LiveActivityInfo): LiveActivityInfo? =
        LiveActivityPrioritizer.primary(activeLiveActivities.values.filter {
            it.id != primary.id && !it.kind.isTransientAlert &&
                it.kind != LiveActivityKind.HOTSPOT
        })

    fun openCompanion() {
        synchronized(stateLock) {
            val current = _currentState.value as? IslandState.LiveActivity ?: return
            if (current.mediaCompanion != null) {
                if (activeMusicTrack?.packageName != current.mediaCompanion.packageName) return
                liveActivityExpansionOrigin = RestingActivityContract.from(current)
                openMusic()
                return
            }
            val companion = current.companion ?: return
            val activity = activeLiveActivities[companion.id] ?: return
            liveActivityExpansionOrigin = RestingActivityContract.from(current)
            val expanded = activity.copy(isExpanded = true, expandedByUser = true)
            activeLiveActivities[expanded.id] = expanded
            activityGlanceJob?.cancel()
            _currentState.value = IslandState.LiveActivity(expanded)
            dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ActivityExpandedByUser(true))
        }
    }

    private fun renderLiveActivitySurface() {
        val current = _currentState.value
        if (IslandPresentationOwnershipPolicy.isUserOwned(current) &&
            current !is IslandState.LiveActivity
        ) return
        if (_currentState.value is IslandState.IncomingCall ||
            _currentState.value is IslandState.OngoingCall
        ) return
        val ownedActivity = (current as? IslandState.LiveActivity)
            ?.takeIf(IslandPresentationOwnershipPolicy::isUserOwned)
            ?.let { activeLiveActivities[it.activity.id] }
        val activity = ownedActivity ?: primaryLiveActivity()
        if (activity != null) {
            _currentState.value = if (activity.isExpanded) IslandState.LiveActivity(activity) else restingLiveActivity(activity)
        } else {
            resumeBaseState()
        }
    }

    private fun renderNotificationSurface(preserveOwnership: Boolean = true) {
        // Calls always win visually, but posted notifications remain queued and
        // are rendered as soon as the call ends.
        if (_currentState.value is IslandState.IncomingCall || _currentState.value is IslandState.OngoingCall) {
            return
        }
        if (notificationQueue.notifications.isEmpty()) {
            resumeBaseState()
            return
        }
        val current = _currentState.value
        if (preserveOwnership && current is IslandState.Notification && current.isExpanded) {
            _currentState.value = current.copy(
                notifications = notificationQueue.notifications,
                activeIndex = notificationQueue.activeIndex,
            )
            return
        }
        if (preserveOwnership && (LiveActivitySurfacePolicy.usesSpecializedSurface(
                notificationQueue.activeNotification?.id,
                specializedNotificationIds
            ) || LiveActivitySurfacePolicy.outranksQueuedNotifications(activeLiveActivities.values))
        ) {
            notificationAutoExpand = false
            renderLiveActivitySurface()
            return
        }
        notificationsIdled = false
        _currentState.value = notificationState()
    }

    /** Applies a queue change without allowing background work to steal a user-owned surface. */
    private fun applyNotificationPresentation(decision: NotificationPresentationDecision) {
        when (decision) {
            NotificationPresentationDecision.KEEP_QUICK_CONTROLS -> {
                val controls = _currentState.value as? IslandState.ActionControl ?: return
                _currentState.value = controls.copy(
                    notificationCount = notificationQueue.notifications.size
                )
            }
            NotificationPresentationDecision.UPDATE_EXPANDED_NOTIFICATION -> {
                val expanded = _currentState.value as? IslandState.Notification
                if (expanded == null || notificationQueue.notifications.isEmpty()) {
                    resumeBaseState()
                } else {
                    _currentState.value = expanded.copy(
                        notifications = notificationQueue.notifications,
                        activeIndex = notificationQueue.activeIndex
                    )
                }
            }
            NotificationPresentationDecision.UPDATE_NOTIFICATION_QUEUE -> {
                val visible = _currentState.value
                if (notificationQueue.notifications.isEmpty() &&
                    (visible is IslandState.Notification || visible is IslandState.NotificationWithMusic)) {
                    resumeBaseState()
                } else {
                    when (val current = _currentState.value) {
                        is IslandState.Notification -> {
                            _currentState.value = current.copy(
                                notifications = notificationQueue.notifications,
                                activeIndex = notificationQueue.activeIndex
                            )
                        }
                        is IslandState.NotificationWithMusic -> {
                            _currentState.value = current.copy(
                                notifications = notificationQueue.notifications,
                                activeIndex = notificationQueue.activeIndex
                            )
                        }
                        else -> Unit
                    }
                }
            }
            NotificationPresentationDecision.DEFER -> Unit
            NotificationPresentationDecision.PRESENT -> {
                cancelDismissTimer()
                renderNotificationSurface(preserveOwnership = interruptedByCriticalNotification == null)
            }
        }
    }

    private fun notificationState(): IslandState {
        val autoExpand = notificationAutoExpand
        notificationAutoExpand = false
        val active = notificationQueue.activeNotification ?: return IslandState.Minimal
        return if (!autoExpand && activeMusicTrack != null) {
            IslandState.NotificationWithMusic(
                notifications = notificationQueue.notifications,
                track = activeMusicTrack!!,
                isPlaying = isMusicPlaying,
                activeIndex = notificationQueue.activeIndex
            )
        } else {
            IslandState.Notification(
                notifications = notificationQueue.notifications,
                isExpanded = autoExpand,
                expandedByUser = false,
                activeIndex = notificationQueue.notifications.indexOfFirst { it.id == active.id }
                    .coerceAtLeast(0)
            )
        }
    }

    private fun synchronizeNotificationVisibility() {
        notificationVisibility.synchronize(notificationQueue.notifications.map { it.id })
        _unseenNotificationCount.value = notificationVisibility.unseenCount()
        // D-95: a queue change under another surface (lock-screen compact, fullscreen) still reaches the shown count.
        val shown = _publishedState.value
        if ((shown is IslandState.Notification || shown is IslandState.NotificationWithMusic) &&
            shown.withLiveQueue() != shown
        ) publishSurface(_currentState.value)
    }

    private fun markNotificationSeen(notificationId: String) {
        if (notificationVisibility.markSeen(notificationId)) {
            _unseenNotificationCount.value = notificationVisibility.unseenCount()
        }
    }

    private const val USER_IDLE_CLOSE_MS = 8000L
    private const val DEFAULT_COMPACT_IDLE_MS = 5000L
    private const val CALL_SUMMARY_DISPLAY_MILLIS = 6000L
    private const val CALL_RESTORE_WINDOW_MS = 10_000L
    private const val PREVIEW_RELEASE_GRACE_MS = 3_000L
    private const val REMOVAL_DEBOUNCE_MS = 350L
    private const val MIN_READABLE_MS = 3000L
    private const val LIVE_ACTIVITY_MAX_MS = 8 * 60 * 60 * 1000L
    internal const val FLASHLIGHT_CARD_MS = 2000L
    private const val RINGER_HOLD_MS = 2100L
    internal const val FLASHLIGHT_ACTIVITY_ID = "system_flashlight"
}
