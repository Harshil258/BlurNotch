package com.blur.notch.notificationbar.service

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.TextView
import java.io.File
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationActionKind
import com.blur.notch.notificationbar.data.model.NotificationMessageInfo
import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.liveactivity.NotificationLiveActivityMapper
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertPolicy
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings
import com.blur.notch.notificationbar.data.liveactivity.LiveUpdatePolicy
import com.blur.notch.notificationbar.data.liveactivity.GenericLivePolicy
import com.blur.notch.notificationbar.data.notification.NotificationArtworkRepository
import com.blur.notch.notificationbar.data.notification.NotificationChronometerPolicy
import com.blur.notch.notificationbar.data.notification.CallNotificationPolicy
import com.blur.notch.notificationbar.data.notification.CallStyleActions
import com.blur.notch.notificationbar.data.notification.messageImageUri
import com.blur.notch.notificationbar.data.notification.classifyClockNotification
import com.blur.notch.notificationbar.data.notification.resolveNotificationContent
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.session.MediaSessionManager
import android.util.Log
import com.blur.notch.notificationbar.MainActivity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.os.Bundle
import android.os.UserHandle
import android.os.UserManager
import androidx.core.app.NotificationCompat
import com.blur.notch.notificationbar.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/**
 * Android NotificationListenerService implementation that catches incoming alerts and
 * dispatches them to the Blur notch notification bar engine.
 */
class IslandNotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "IslandNotificationListener"
        private const val POST_COALESCE_MS = 40L
        private const val MAX_TEXT_CHARS = 4000
        private val BLANK_LINES = Regex("""\n\s*\n""")
        /** W3-CUSTOM-BUTTONS: clickable views probed per layout (labels may dedupe below 3). */
        /** Registry slot base for custom-layout buttons, clear of Notification.actions indexes. */
        private const val CUSTOM_ACTION_INDEX_BASE = 100
        private const val PAUSED_CHANNEL_ID = "island_paused"
        private const val PAUSED_NOTIFICATION_ID = 4101
        private const val PAUSED_CHECK_DELAY_MS = 10_000L
        private const val HEARTBEAT_INTERVAL_MS = 60_000L
        private enum class PausedReason { OVERLAY_OFF, LISTENER_OFF }
        @Volatile private var pausedNotice: PausedReason? = null
        @Volatile private var lastHeartbeatAt = 0L

        /** #16: called on events the overlay already gets (no wakelock, no alarm); posts the paused notice while the listener is gone. */
        fun heartbeat(context: Context, islandActive: Boolean) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastHeartbeatAt < HEARTBEAT_INTERVAL_MS) return
            lastHeartbeatAt = now
            updatePausedNotice(context.applicationContext, islandActive)
        }

        // One low-importance notice while the overlay or the listener is down; tapping opens the app's re-enable path.
        private fun updatePausedNotice(context: Context, islandActive: Boolean) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val reason = when {
                !islandActive -> null
                !IslandOverlayService.isServiceActuallyConnected -> PausedReason.OVERLAY_OFF
                instance == null -> PausedReason.LISTENER_OFF
                else -> null
            }
            if (reason == pausedNotice) return
            if (reason == null) {
                manager.cancel(PAUSED_NOTIFICATION_ID)
                pausedNotice = null
                return
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(PAUSED_CHANNEL_ID, "Island status", NotificationManager.IMPORTANCE_LOW)
                )
            }
            val open = PendingIntent.getActivity(
                context,
                PAUSED_NOTIFICATION_ID,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notice = NotificationCompat.Builder(context, PAUSED_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(if (reason == PausedReason.LISTENER_OFF) "Blur Notch can't see notifications" else "Blur Notch is paused")
                .setContentText("Tap to turn it back on")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOnlyAlertOnce(true)
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            runCatching { manager.notify(PAUSED_NOTIFICATION_ID, notice) }
                .onSuccess { pausedNotice = reason }
            // D-100: the paused notice is also a stop in the 7-day health log.
            com.blur.notch.notificationbar.service.health.IslandHealthLog.recordStop(context, reason.name.lowercase())
        }
        private val backgroundKinds = setOf(
            NotificationActionKind.REPLY, NotificationActionKind.MARK_READ, NotificationActionKind.ARCHIVE,
            NotificationActionKind.DELETE, NotificationActionKind.MUTE, NotificationActionKind.THUMBS_UP,
            NotificationActionKind.THUMBS_DOWN, NotificationActionKind.SNOOZE
        )
        private val snoozeLabel = Regex("""\bsnooze\b""", RegexOption.IGNORE_CASE)
        private val appLabelCache = java.util.concurrent.ConcurrentHashMap<String, String>()

        @Volatile
        var instance: IslandNotificationListener? = null
            private set
        private val _knownScreenCapture = kotlinx.coroutines.flow.MutableStateFlow(false)
        val knownScreenCapture: kotlinx.coroutines.flow.StateFlow<Boolean> = _knownScreenCapture
    }

    private val listenerJob = SupervisorJob()
    private val crashGuard = CoroutineExceptionHandler { _, error ->
        NotificationDiagnostics.lifecycle("crash", "listener_scope", error.javaClass.simpleName)
        Log.e(TAG, "Listener coroutine failed", error)
    }
    private val scope = CoroutineScope(Dispatchers.Main + listenerJob + crashGuard)
    // Own user plus managed (work) profiles; refreshed on connect.
    @Volatile private var acceptedUsers: Set<UserHandle> = setOf(android.os.Process.myUserHandle())
    private var pausedCheckJob: kotlinx.coroutines.Job? = null
    private val mappedLiveActivityIds = mutableSetOf<String>()
    private data class NotificationLiveActivitySource(
        val kind: com.blur.notch.notificationbar.data.model.LiveActivityKind,
        val category: String?
    )
    private val notificationLiveActivityKinds = mutableMapOf<String, NotificationLiveActivitySource>()
    private val blinkitImagePaths = mutableMapOf<String, String>()
    private val genericLiveTicks = GenericLivePolicy.TickTracker()
    private val lyricTickerKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    private val systemAppCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
    // P1-2: scraped custom views per `key@postTime` (LRU 50, Motu parity); android.util.LruCache is thread-safe.
    private val customViewCache = android.util.LruCache<String, CustomViewCopy>(
        com.blur.notch.notificationbar.data.notification.CustomViewScrapePolicy.CACHE_SIZE
    )

    private fun isSystemApp(packageName: String): Boolean = systemAppCache.getOrPut(packageName) {
        runCatching {
            val flags = packageManager.getApplicationInfo(packageName, 0).flags
            flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0 &&
                flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP == 0
        }.getOrDefault(false)
    }
    @Volatile private var currentLiveActivityAlertSettings: LiveActivityAlertSettings? = null
    private lateinit var preferences: AuroraPreferences
    private lateinit var artworkRepository: NotificationArtworkRepository
    private var mediaSessionManager: MediaSessionManager? = null

    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        handleActiveSessionsChanged(controllers)
    }

    override fun onCreate() {
        super.onCreate()
        preferences = AuroraPreferences(applicationContext)
        artworkRepository = NotificationArtworkRepository(applicationContext)
        MediaPlaybackRegistry.initialize(applicationContext)
        // The saved list arrives after the first sessions, and it can change while an ignored app plays.
        scope.launch {
            ignoredMusicPackages.collect {
                val manager = mediaSessionManager ?: return@collect
                val component = ComponentName(this@IslandNotificationListener, IslandNotificationListener::class.java)
                runCatching { handleActiveSessionsChanged(manager.getActiveSessions(component)) }
            }
        }
        scope.launch {
            MediaPlaybackRegistry.snapshot.collectLatest { snapshot ->
                if (snapshot == null) {
                    IslandStateManager.stopMusic()
                    return@collectLatest
                }
                if (!preferences.musicIslandEnabled.first()) {
                    IslandStateManager.stopMusic(snapshot.packageName)
                    return@collectLatest
                }
                IslandStateManager.postMusicPlayback(
                    track = MusicTrack(
                        title = snapshot.title,
                        artist = snapshot.artist,
                        packageName = snapshot.packageName,
                        durationMs = snapshot.durationMs,
                        positionMs = snapshot.positionMs,
                        albumArtUri = snapshot.albumArtUri
                    ),
                    isPlaying = snapshot.isPlaying
                )
            }
        }
        scope.launch {
            preferences.liveActivityAlertSettings.collect { settings ->
                val previous = currentLiveActivityAlertSettings
                currentLiveActivityAlertSettings = settings
                if (previous == null || previous == settings) return@collect

                val activeByKey = activeSbnMap
                notificationLiveActivityKinds.toMap().forEach { (notificationId, source) ->
                    val wasEnabled = LiveActivityAlertPolicy.isEnabled(source.kind, previous, source.category)
                    val isEnabled = LiveActivityAlertPolicy.isEnabled(source.kind, settings, source.category)
                    when {
                        wasEnabled && !isEnabled -> suppressLiveActivitySource(notificationId)
                        !wasEnabled && isEnabled -> activeByKey[notificationId]?.let { source ->
                            schedule(source, restored = false)
                        }
                    }
                }
            }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        acceptedUsers = runCatching {
            (getSystemService(Context.USER_SERVICE) as UserManager).userProfiles.toSet()
        }.getOrNull().orEmpty() + android.os.Process.myUserHandle()
        PermissionUtils.sendPermissionsChangedBroadcast(this)
        setupMediaSessionListener()
        com.blur.notch.notificationbar.service.monitors.CalendarCountdownMonitor.start(this, scope)
        com.blur.notch.notificationbar.service.monitors.FaceScanMonitor.start(this, scope)
        pausedCheckJob?.cancel()
        pausedCheckJob = scope.launch {
            // Boot race: the accessibility service usually connects a few seconds after the listener.
            kotlinx.coroutines.delay(PAUSED_CHECK_DELAY_MS)
            syncPausedNotice()
        }
        // Rehydrate the reducer after the listener process/service reconnects;
        // Android does not guarantee that every existing notification is
        // reposted as a new callback.
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            if (PermissionUtils.isAccessibilityServiceEnabled(applicationContext)) {
                preferences.setIslandEnabled(true)
                preferences.setSetupDone(true)
            }
            if (preferences.islandEnabled.first()) {
                val currentNotifications = runCatching { activeNotifications }.getOrNull()
                    ?.filter(::isAcceptedUser) ?: return@launch
                currentNotifications.forEach { activeSbnMap[it.key] = it }
                android.util.Log.i(NotificationDiagnostics.TAG, "event=listener_connected snapshotSize=${currentNotifications.size}")
                IslandStateManager.reconcileNotificationSources(currentNotifications.mapTo(mutableSetOf()) { it.key })
                currentNotifications.sortedByDescending { it.postTime }.forEach { source ->
                    if (source.key !in pendingPosts) schedule(source, restored = true)
                }
            }
        }

        if (PermissionUtils.isAwaitingNotificationReturn) {
            PermissionUtils.isAwaitingNotificationReturn = false
            try {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra("permission_auto_resumed", true)
                }
                startActivity(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to launch MainActivity onListenerConnected", e)
            }
        }
    }

    suspend fun refreshCallSources() {
        val ids = IslandStateManager.callNotificationIds()
        if (ids.isEmpty()) return
        val previous = ids.associateWith { activeSbnMap[it] }
        val snapshot = kotlinx.coroutines.withContext(Dispatchers.IO) {
            runCatching { getActiveNotifications(ids.toTypedArray()) }.getOrNull()
        } ?: return
        if (instance !== this) return
        for (id in ids) {
            if (activeSbnMap[id] !== previous[id]) continue
            val source = snapshot.firstOrNull { it.key == id }
            if (source == null) {
                sourceEpochs.remove(id)
                pendingPosts.remove(id)?.cancel()
                activeSbnMap.remove(id)
                IslandStateManager.resolveNotificationOngoingCall(id)
                IslandStateManager.resolveNotificationIncomingCall(id)
            } else if (source.postTime != previous[id]?.postTime || source.notification.actions.isNullOrEmpty()) {
                activeSbnMap[id] = source
                schedule(source, restored = true)
            }
        }
    }

    override fun onListenerDisconnected() {
        com.blur.notch.notificationbar.service.monitors.CalendarCountdownMonitor.stop()
        com.blur.notch.notificationbar.service.monitors.FaceScanMonitor.stop()
        reconnectJob?.cancel()
        reconnectJob = null
        pausedCheckJob?.cancel()
        pausedCheckJob = null
        pendingPosts.values.forEach { it.cancel() }
        pendingPosts.clear()
        activeSbnMap.clear()
        clearScreenCapture()
        sourceEpochs.clear()
        knownRanking.clear()
        notificationLiveActivityKinds.clear()
        blinkitImagePaths.values.forEach { path -> runCatching { File(path).delete() } }
        blinkitImagePaths.clear()
        android.util.Log.i(NotificationDiagnostics.TAG, "event=listener_disconnected")
        com.blur.notch.notificationbar.service.health.IslandHealthLog.recordStop(applicationContext, "listener_disconnected")
        instance = null
        mappedLiveActivityIds.toList().forEach(IslandStateManager::clearLiveActivity)
        mappedLiveActivityIds.clear()
        IslandStateManager.clearNotificationSources()
        NotificationActionRegistry.clear()
        MediaPlaybackRegistry.clear()
        IslandStateManager.stopMusic()
        teardownMediaSessionListener()
        super.onListenerDisconnected()
        PermissionUtils.sendPermissionsChangedBroadcast(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                requestRebind(ComponentName(this, IslandNotificationListener::class.java))
            }
        }
    }

    override fun onDestroy() {
        com.blur.notch.notificationbar.service.monitors.CalendarCountdownMonitor.stop()
        com.blur.notch.notificationbar.service.monitors.FaceScanMonitor.stop()
        activeSbnMap.clear()
        clearScreenCapture()
        sourceEpochs.clear()
        knownRanking.clear()
        notificationLiveActivityKinds.clear()
        blinkitImagePaths.values.forEach { path -> runCatching { File(path).delete() } }
        blinkitImagePaths.clear()
        teardownMediaSessionListener()
        mappedLiveActivityIds.toList().forEach(IslandStateManager::clearLiveActivity)
        mappedLiveActivityIds.clear()
        IslandStateManager.clearNotificationSources()
        NotificationActionRegistry.clear()
        MediaPlaybackRegistry.clear()
        IslandStateManager.stopMusic()
        listenerJob.cancel()
        if (instance == this) {
            instance = null
        }
        PermissionUtils.sendPermissionsChangedBroadcast(this)
        super.onDestroy()
    }

    private fun setupMediaSessionListener() {
        try {
            mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val componentName = ComponentName(this, IslandNotificationListener::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(activeSessionsListener, componentName)
            val initialSessions = mediaSessionManager?.getActiveSessions(componentName)
            handleActiveSessionsChanged(initialSessions)
            Log.d(TAG, "MediaSessionListener setup complete, initial sessions count=${initialSessions?.size ?: 0}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to setup MediaSessionListener", e)
        }
    }

    private fun teardownMediaSessionListener() {
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        } catch (e: Exception) {
            // ignore
        }
        mediaSessionManager = null
    }

    private fun handleActiveSessionsChanged(controllers: List<MediaController>?) {
        if (controllers.isNullOrEmpty()) {
            MediaPlaybackRegistry.clear()
            IslandStateManager.stopMusic()
            return
        }

        // AUR-P2-018: Prioritize actively playing audio-first app session (Spotify, YT Music, etc.)
        // over video sessions to avoid session collisions and UI oscillation
        val ignored = ignoredMusicPackages.value
        val allowed = controllers.filterNot { it.packageName in ignored }
        if (allowed.isEmpty()) {
            MediaPlaybackRegistry.clear()
            IslandStateManager.stopMusic()
            return
        }

        // The shown session was ignored or is gone: it has no claim on the island any more.
        if (allowed.none { it.packageName == MediaPlaybackRegistry.currentPackage() }) MediaPlaybackRegistry.clear()

        val activeAudioController = allowed.firstOrNull { controller ->
            val isPlaying = controller.playbackState?.let {
                it.state == PlaybackState.STATE_PLAYING || it.state == PlaybackState.STATE_BUFFERING
            } == true
            isPlaying && MediaPlaybackRegistry.isAudioFirstApp(controller.packageName)
        }

        val activeController = activeAudioController ?: allowed.firstOrNull { controller ->
            val state = controller.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        } ?: allowed.first()

        MediaPlaybackRegistry.replace(activeController.sessionToken)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null || !isAcceptedUser(sbn)) return
        sourceEpochs.remove(sbn.key)
        activeSbnMap[sbn.key] = sbn
        NotificationDebugRecorder.posted(this, sbn, rankingFor(sbn.key))
        pendingRecordingClears.remove(sbn.key)?.cancel()
        IslandStateManager.cancelPendingRemoval(sbn.key)
        schedule(sbn, restored = false)
    }

    private val activeSbnMap = java.util.concurrent.ConcurrentHashMap<String, StatusBarNotification>()
    private var reconnectJob: kotlinx.coroutines.Job? = null
    private val pendingPosts = mutableMapOf<String, kotlinx.coroutines.Job>()
    private val screenCaptureKeys = mutableSetOf<String>()

    private fun updateScreenCapture(key: String, active: Boolean) {
        if (active) screenCaptureKeys.add(key) else screenCaptureKeys.remove(key)
        _knownScreenCapture.value = screenCaptureKeys.isNotEmpty()
    }

    private fun clearScreenCapture() {
        screenCaptureKeys.clear()
        if (instance === this) _knownScreenCapture.value = false
    }

    // Per-post prefs read from a hot StateFlow instead of a fresh DataStore collect each time.
    private val hotPrefs = mutableMapOf<kotlinx.coroutines.flow.Flow<*>, kotlinx.coroutines.flow.StateFlow<*>>()
    @Suppress("UNCHECKED_CAST")
    private val ignoredMusicPackages by lazy {
        preferences.ignoredMusicPackages.stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptySet())
    }

    private suspend fun <T> kotlinx.coroutines.flow.Flow<T>.hot(): T =
        (hotPrefs.getOrPut(this) { stateIn(scope) } as kotlinx.coroutines.flow.StateFlow<T>).value

    // Coalesces a burst of posts for one key into a single pass; the latest sbn wins.
    private fun schedule(sbn: StatusBarNotification, restored: Boolean) {
        val key = sbn.key
        pendingPosts.remove(key)?.cancel()
        pendingPosts[key] = scope.launch {
            kotlinx.coroutines.delay(POST_COALESCE_MS)
            pendingPosts.remove(key)
            // A malformed payload (BadParcelable, ClassCast in extras) must never take the listener down.
            try {
                processNotification(sbn, restored)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                NotificationDiagnostics.lifecycle("dropped", key, "process_failed:${error.javaClass.simpleName}")
                Log.w(TAG, "processNotification failed", error)
            }
        }
    }

    private val sourceEpochs = com.blur.notch.notificationbar.data.notification.NotificationSourceEpochs()
    private val pendingRecordingClears = mutableMapOf<String, kotlinx.coroutines.Job>()

    private data class RankState(val importance: Int, val matchesFilter: Boolean, val suspended: Boolean)
    private val knownRanking = mutableMapOf<String, RankState>()

    private fun Ranking.state() = RankState(
        importance = importance.coerceIn(0, 5),
        matchesFilter = matchesInterruptionFilter(),
        suspended = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && isSuspended
    )

    private fun rankingFor(key: String): Ranking? = runCatching {
        Ranking().takeIf { currentRanking.getRanking(key, it) }
    }.getOrNull()

    private fun isAcceptedUser(sbn: StatusBarNotification): Boolean = sbn.user in acceptedUsers

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        super.onNotificationRankingUpdate(rankingMap)
        if (rankingMap == null || instance !== this) return
        val visibleSources = IslandStateManager.notificationSourceIds()
        activeSbnMap.values.forEach { source ->
            val previous = knownRanking[source.key] ?: return@forEach
            val ranking = Ranking()
            if (rankingMap.getRanking(source.key, ranking) && ranking.state() != previous) {
                NotificationDiagnostics.lifecycle("ranking", source.key, "ranking_changed")
                schedule(source, restored = source.key !in visibleSources)
            }
        }
    }

    // Drops one source from every island surface (live activity, notification, actions) after it was gated out.
    private fun retractSource(key: String, event: String, reason: String) {
        NotificationDiagnostics.lifecycle(event, key, reason)
        sourceEpochs.remove(key)
        IslandStateManager.resolveNotificationOngoingCall(key)
        IslandStateManager.resolveNotificationIncomingCall(key)
        NotificationActionRegistry.remove(key)
        mappedLiveActivityIds.remove(key)
        removeBlinkitImage(key)
        IslandStateManager.clearLiveActivity(key)
        IslandStateManager.removeNotification(key)
    }

    @Suppress("DEPRECATION")
    private fun Bundle.bundleList(key: String): List<Bundle> = runCatching {
        when (val value = get(key)) {
            is List<*> -> value.filterIsInstance<Bundle>()
            is Array<*> -> value.filterIsInstance<Bundle>()
            else -> emptyList()
        }
    }.getOrDefault(emptyList())

    // ProgressStyle stores element colours as "colorInt"; 0 = the app accent.
    private fun Bundle.elementColor(): Int = getInt("colorInt", getInt("color", 0))

    private fun Bundle.text(key: String): String? =
        runCatching { getCharSequence(key) }.getOrNull()?.toString()?.take(MAX_TEXT_CHARS)?.replace(BLANK_LINES, "\n\n")

    private suspend fun processNotification(sbn: StatusBarNotification?, restored: Boolean) {
        if (sbn == null || !isAcceptedUser(sbn) || activeSbnMap[sbn.key] !== sbn) return

        // Ignore our own notifications
        if (isOwnNotification(sbn)) return
        syncPausedNotice()

        // Always invalidate any older suspended callback for this key, even if
        // the Island is disabled and this update itself is discarded.
        val sourceEpoch = sourceEpochs.begin(sbn.key)

        // Match the reference listener's global gate before notification/action
        // registries, call/media state, artwork, or reducer side effects.
        if (!preferences.islandEnabled.hot()) {
            NotificationDiagnostics.lifecycle("dropped", sbn.key, "island_disabled")
            return
        }
        if (sbn.packageName in preferences.blockedNotificationPackages.hot()) {
            retractSource(sbn.key, "dropped", "package_blocked_by_user")
            return
        }

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        // D-124: a Flyme lyric ticker from the playing app updates the music card's lyric line.
        com.blur.notch.notificationbar.data.media.LyricTickerPolicy.line(
            notification.flags, notification.tickerText, MediaPlaybackRegistry.currentPackage(), sbn.packageName
        )?.let { line ->
            if (preferences.tickerLyrics.hot()) MediaPlaybackRegistry.setLyricLine(line)
            lyricTickerKeys += sbn.key
        }
        val rankingNow = rankingFor(sbn.key)
        val rankState = rankingNow?.state()
        if (rankState?.suspended == true) {
            knownRanking[sbn.key] = rankState
            retractSource(sbn.key, "suppressed", "package_suspended")
            return
        }

        // Skip persistent system noise, while retaining useful live activities
        // such as media, calls, downloads, and chronometers.
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isMedia = isMediaNotification(notification, sbn.packageName)
        val templateName = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        // Reference skips LINE's duplicate BigText post that mirrors an already-shown message.
        if (sbn.packageName == "jp.naver.line.android" && templateName.contains("BigTextStyle") &&
            !extras.getString("line.message.id").isNullOrEmpty()) {
            NotificationDiagnostics.lifecycle("dropped", sbn.key, "line_duplicate")
            return
        }
        // Android 16 Live Update fields (D-86 #4); raw keys, read only on API 36+.
        val liveUpdateApi = Build.VERSION.SDK_INT >= 36
        val progressSegments = if (liveUpdateApi) extras.bundleList("android.progressSegments").map {
            com.blur.notch.notificationbar.data.model.LiveProgressSegment(it.getInt("length", 0), it.elementColor())
        } else emptyList()
        val progressPoints = if (liveUpdateApi) extras.bundleList("android.progressPoints").map {
            com.blur.notch.notificationbar.data.model.LiveProgressPoint(it.getInt("position", 0), it.elementColor())
        } else emptyList()
        // D-109: HyperOS / Samsung ongoing-activity extras count as Live Updates on any API level.
        val oemLiveKeys = extras.keySet().filter(LiveUpdatePolicy::isOemLiveKey)
        @Suppress("DEPRECATION")
        val samsungProgress = if (oemLiveKeys.isEmpty()) null else LiveUpdatePolicy.samsungProgress(oemLiveKeys.associateWith { extras.get(it) })
        val progressMax = LiveUpdatePolicy.progressMax(extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0), progressSegments)
            .takeIf { it > 0 } ?: samsungProgress?.second ?: 0
        val isPromotedOngoing = (liveUpdateApi && LiveUpdatePolicy.isPromoted(
            notification.flags,
            extras.getBoolean("android.requestPromotedOngoing", false),
            isOngoing
        )) || LiveUpdatePolicy.isOemPromoted(oemLiveKeys, isOngoing)
        val hasProgress = progressMax > 0 ||
            extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val showChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val chronometerCountDown = extras.getBoolean("android.chronometerCountDown", false)
        // Android 17 MetricStyle (Clock timer/stopwatch): the time lives in android.metrics, not the chronometer extras.
        @Suppress("DEPRECATION")
        val metricTime = (extras.get("android.metrics") as? java.util.ArrayList<*>)?.firstNotNullOfOrNull {
            (it as? android.os.Bundle)?.getBundle("value")
                ?.takeIf { v -> v.containsKey("zeroElapsedRealtime") || v.containsKey("pausedDuration") }
        }
        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) notification.channelId else null
        val callType = extras.getInt("android.callType", 0)
        val isCall = notification.category == Notification.CATEGORY_CALL || callType > 0
        val rawTitle = extras.text(Notification.EXTRA_TITLE)?.trim().orEmpty()
        val rawText = extras.text(Notification.EXTRA_TEXT)?.trim().orEmpty()
        val rawBigText = extras.text(Notification.EXTRA_BIG_TEXT)?.trim().orEmpty()
        val clockKind = classifyClockNotification(
            packageName = sbn.packageName,
            channelId = channelId,
            hasCustomContent = notification.contentView != null || metricTime != null,
            notificationCategory = notification.category,
            title = rawTitle.ifEmpty { null }
        )
        // Reference FloatingNotifService:1764 — progress posts from clock-like packages, or recognised
        // clock progress while the timer island is off, never reach the island; downloads always pass.
        if (hasProgress) {
            val pkg = sbn.packageName.lowercase()
            val clockLike = CLOCK_PACKAGE_TOKENS.any { it in pkg }
            if (clockLike || (clockKind != null && !preferences.liveAlertTimer.hot())) {
                retractSource(sbn.key, "dropped", "progress_gate")
                return
            }
        }
        // RemoteViews inflation and the PNG write stay off Main; state posts below run on Main.
        // Custom views (incl. DecoratedCustomViewStyle) are read only when the extras carry no copy.
        @Suppress("DEPRECATION")
        val customView = notification.contentView ?: notification.bigContentView
        // P1-2: any app, but only ongoing non-system posts without standard copy; strict time budget, cached per post.
        val scrapeKey = com.blur.notch.notificationbar.data.notification.CustomViewScrapePolicy.cacheKey(sbn.key, sbn.postTime)
        val customCopy = if (customView != null && com.blur.notch.notificationbar.data.notification.CustomViewScrapePolicy.shouldScrape(
                hasCustomView = true,
                clock = clockKind != null,
                ongoing = isOngoing,
                hasStandardText = rawTitle.isNotEmpty() || rawText.isNotEmpty(),
                systemApp = clockKind == null && isSystemApp(sbn.packageName),
            )) {
            customViewCache.get(scrapeKey) ?: run {
                // Not a child of this coroutine: blocking inflation can't be cancelled, so the timeout only stops the wait.
                val scrape = scope.async(Dispatchers.Default) {
                    extractCustomViewCopy(customView, clockKind?.fallbackTitle)?.also { customViewCache.put(scrapeKey, it) }
                }
                kotlinx.coroutines.withTimeoutOrNull(com.blur.notch.notificationbar.data.notification.CustomViewScrapePolicy.TIME_BUDGET_MS) { scrape.await() }
            }
        } else null
        val clockCopy = customCopy?.takeIf { clockKind != null }
        val blinkitCopy = if (
            sbn.packageName == "com.grofers.customerapp" && channelId == "live_order_updates"
        ) kotlinx.coroutines.withContext(Dispatchers.IO) {
            extractBlinkitDeliveryCopy(
                sbn.key,
                notification,
                allowImagePersistence = notification.visibility == Notification.VISIBILITY_PUBLIC
            )
        } else null
        if (!sourceEpochs.isCurrent(sbn.key, sourceEpoch)) return
        if (blinkitCopy?.imagePath != null) blinkitImagePaths[sbn.key] = blinkitCopy.imagePath

        // Skip empty group summary notifications that lack content
        if (isGroupSummary && rawTitle.isEmpty() && rawText.isEmpty() && rawBigText.isEmpty() && clockKind == null && !isMedia && !isCall) {
            return
        }
        val groupChildCount = if (isGroupSummary) {
            activeSbnMap.values.count { it.key != sbn.key && it.groupKey == sbn.groupKey }
        } else 0
        // Children are delivered on their own; a summary with children only duplicates them.
        if (isGroupSummary && groupChildCount > 0 && clockKind == null && !isMedia && !isCall) return
        val groupAlertBehavior = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notification.groupAlertBehavior
        } else Notification.GROUP_ALERT_ALL

        val rawAppName = appLabelCache[sbn.packageName] ?: kotlinx.coroutines.withContext(Dispatchers.IO) {
            try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
            } catch (e: Exception) {
                sbn.packageName
            }
        }.also { appLabelCache[sbn.packageName] = it }
        val appName = sanitizeAppName(rawAppName, sbn.packageName)
        val conversationTitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            extras.text(Notification.EXTRA_CONVERSATION_TITLE)?.trim()?.ifEmpty { null }
        } else null
        // MessagingStyle via public extras (Parcelable[] of Bundles); EXTRA_HISTORIC_MESSAGES is context only, never shown.
        val messageBundles: List<Bundle> = runCatching {
            @Suppress("DEPRECATION")
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)?.filterIsInstance<Bundle>().orEmpty()
        }.getOrDefault(emptyList())
        val isConversationSource = messageBundles.isNotEmpty() ||
            extras.containsKey(Notification.EXTRA_CONVERSATION_TITLE)
        val conversationMessages = messageBundles.mapNotNull(::messageInfo).takeLast(25)
        // D-109: the newest message is the user's own reply (sent from the island or the app): update quietly.
        val selfPerson = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) runCatching {
            @Suppress("DEPRECATION")
            extras.getParcelable<android.app.Person>(Notification.EXTRA_MESSAGING_PERSON)
        }.getOrNull() else null
        val lastSenderKey = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) runCatching {
            @Suppress("DEPRECATION")
            messageBundles.lastOrNull { messageInfo(it) != null }?.getParcelable<android.app.Person>("sender_person")?.key
        }.getOrNull() else null
        val ownOutgoing = com.blur.notch.notificationbar.data.notification.OwnMessagePolicy.isOwnOutgoing(
            conversationMessages.map { it.sender },
            extras.text(Notification.EXTRA_SELF_DISPLAY_NAME)?.trim() ?: (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) selfPerson?.name?.toString() else null),
            lastSenderKey = lastSenderKey,
            selfKey = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) selfPerson?.key else null,
            isGroup = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        )

        val content = resolveNotificationContent(
            appName = appName,
            title = rawTitle.ifEmpty { null } ?: blinkitCopy?.title ?: customCopy?.title,
            text = rawText.ifEmpty { null } ?: blinkitCopy?.subtitle ?: customCopy?.body,
            bigText = rawBigText.ifEmpty { null },
            subText = extras.text(Notification.EXTRA_SUB_TEXT),
            summaryText = extras.text(Notification.EXTRA_SUMMARY_TEXT),
            conversationTitle = conversationTitle,
            inboxLines = runCatching { extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES) }.getOrNull()
                ?.mapNotNull { it?.toString()?.take(MAX_TEXT_CHARS) }
                .orEmpty(),
            titleBig = extras.text(Notification.EXTRA_TITLE_BIG),
            lastMessageText = conversationMessages.lastOrNull()?.text,
            infoText = extras.text(Notification.EXTRA_INFO_TEXT),
            tickerText = notification.tickerText?.toString()?.take(MAX_TEXT_CHARS)
        )
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()

        val actionIntents = mutableMapOf<String, NotificationActionRegistry.Target>()
        val replyChoices = mutableListOf<String>()
        val actions = notification.actions.orEmpty().mapIndexedNotNull { index, action ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && action.isContextual) return@mapIndexedNotNull null
            val actionIntent = action.actionIntent ?: return@mapIndexedNotNull null
            val remoteInputs = action.remoteInputs.orEmpty()
            val choices = remoteInputs.flatMap { input -> input.choices.orEmpty().map { it.toString().trim() } }
                .filter { it.isNotEmpty() }
            if (remoteInputs.isNotEmpty() && remoteInputs.none { it.allowFreeFormInput } && choices.isEmpty()) {
                return@mapIndexedNotNull null
            }
            val isReply = remoteInputs.isNotEmpty()
            val semanticKind = semanticKind(action)
            val title = action.title?.toString()?.trim()?.ifEmpty { null }
            val kind = when {
                isReply -> NotificationActionKind.REPLY
                semanticKind == NotificationActionKind.GENERIC && title != null && snoozeLabel.containsMatchIn(title) ->
                    NotificationActionKind.SNOOZE
                else -> semanticKind
            }
            // Icon-only actions keep a label from their semantic meaning; unlabeled generic ones are unusable.
            val label = title ?: semanticLabel(kind) ?: return@mapIndexedNotNull null
            // Index alone can dispatch a different action after a source reorder.
            val actionId = NotificationActionRegistry.idFor(sbn.key, index, actionIntent)
            actionIntents[actionId] = NotificationActionRegistry.Target(
                pendingIntent = actionIntent,
                remoteInputs = remoteInputs.toList()
            )
            if (isReply && replyChoices.isEmpty()) {
                replyChoices += choices
                if (action.allowGeneratedReplies && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    rankingNow?.smartReplies?.mapTo(replyChoices) { it.toString() }
                }
            }
            NotificationActionInfo(
                id = actionId,
                label = label,
                isReply = isReply,
                isDestructive = semanticKind == NotificationActionKind.DELETE,
                kind = kind,
                requiresUnlock = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && action.isAuthenticationRequired,
                // Below API 31 the target type is unknown: semantic background kinds run in place, the rest launch.
                opensActivity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) actionIntent.isActivity else kind !in backgroundKinds
            )
        }
        // W3-CUSTOM-BUTTONS: a custom layout's own buttons stand in only when the post carries no standard actions.
        val customActions = if (actions.isNotEmpty()) emptyList() else customCopy?.buttons.orEmpty().mapIndexed { index, (label, intent) ->
            val actionId = NotificationActionRegistry.idFor(sbn.key, CUSTOM_ACTION_INDEX_BASE + index, intent)
            actionIntents[actionId] = NotificationActionRegistry.Target(intent)
            NotificationActionInfo(
                id = actionId,
                label = label,
                kind = NotificationActionKind.GENERIC,
                opensActivity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) intent.isActivity else true
            )
        }
        val callStyle = callStyleActions(extras, callType, sbn.key, actionIntents)
        val openActionId = notification.contentIntent?.let { intent ->
            val id = NotificationActionRegistry.idFor(sbn.key, -1, intent)
            val target = NotificationActionRegistry.Target(intent)
            actionIntents[id] = target
            actionIntents["open"] = target
            id
        }
        // C02 / PD-034: a real contentIntent always gets an explicit Open; the card never auto-launches the app.
        val resolvedActions = if (openActionId != null && actions.none { it.kind == NotificationActionKind.OPEN }) {
            actions + customActions + NotificationActionInfo(id = openActionId, label = "Open", kind = NotificationActionKind.OPEN)
        } else {
            actions + customActions
        }
        NotificationActionRegistry.replace(sbn.key, actionIntents)

        val category = clockKind?.takeIf { it.category == "stopwatch" }?.category ?: notification.category ?: clockKind?.category ?: if (callType > 0) Notification.CATEGORY_CALL else "general"
        val ranked = rankState != null
        val importance = rankState?.importance ?: 3
        knownRanking[sbn.key] = rankState ?: RankState(importance, matchesFilter = true, suspended = false)
        if (ranked && importance == 0) {
            retractSource(sbn.key, "suppressed", "blocked_ranking")
            return
        }
        val isOtp = com.blur.notch.notificationbar.data.notification.NotificationPriorityPolicy.evaluateOtp(
            content.title, content.compactText, content.expandedText
        )
        val isFinancial = com.blur.notch.notificationbar.data.notification.NotificationPriorityPolicy.evaluateFinancial(
            sbn.packageName, content.title, content.compactText, content.expandedText
        )
        val publicExtras = notification.publicVersion?.extras
        // D-120 (P1-1): an unclaimed ongoing post whose text ticks counts as a Live Update.
        val ticked = genericLiveTicks.observe(
            sbn.key, listOf(rawTitle, rawText, rawBigText, extras.text(Notification.EXTRA_SUB_TEXT), extras.text("android.shortCriticalText"))
        )
        val genericLive = !isPromotedOngoing && preferences.moreLiveUpdates.hot() && GenericLivePolicy.isLive(
            GenericLivePolicy.Input(
                ongoing = isOngoing,
                category = notification.category,
                systemApp = isSystemApp(sbn.packageName),
                importance = importance,
                texts = listOf(rawTitle, rawText, rawBigText, extras.text(Notification.EXTRA_SUB_TEXT), notification.tickerText?.toString(), customCopy?.title, customCopy?.body),
            ),
            ticked = ticked || (customCopy != null && rawTitle.isEmpty() && rawText.isEmpty())
        )
        val parsedMetric = parseMetricTime(
            pausedDuration = metricTime?.takeIf { it.containsKey("pausedDuration") }?.getLong("pausedDuration"),
            countDown = metricTime?.getBoolean("countDown") == true,
            zeroElapsedRealtime = metricTime?.takeIf { it.containsKey("zeroElapsedRealtime") }?.getLong("zeroElapsedRealtime")
        )
        var notifInfo = NotificationInfo(
            id = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = content.title,
            text = parsedMetric.pausedText ?: content.compactText,
            expandedText = content.expandedText,
            subText = content.subText,
            inboxLines = content.inboxLines,
            timestamp = sbn.postTime,
            isPriority = (if (ranked) importance >= 4 else notification.priority >= Notification.PRIORITY_HIGH) ||
                notification.fullScreenIntent != null ||
                category == Notification.CATEGORY_CALL ||
                category == Notification.CATEGORY_ALARM ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                    category == Notification.CATEGORY_NAVIGATION),
            category = category,
            groupKey = sbn.groupKey ?: sbn.packageName,
            isGroupSummary = isGroupSummary,
            groupChildCount = groupChildCount,
            isOngoing = isOngoing,
            isClearable = sbn.isClearable,
            progress = blinkitCopy?.progress?.coerceAtLeast(0)
                ?: customCopy?.progress?.takeIf { progressMax <= 0 }
                ?: (samsungProgress?.first?.takeIf { extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0) <= 0 }
                    ?: extras.getInt(Notification.EXTRA_PROGRESS, 0)).coerceIn(0, progressMax.coerceAtLeast(0)),
            progressMax = blinkitCopy?.progressMax?.coerceAtLeast(0) ?: progressMax.takeIf { it > 0 } ?: customCopy?.progressMax ?: 0,
            isProgressIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false),
            showChronometer = showChronometer || clockCopy?.hasChronometer == true || parsedMetric.isRunning,
            chronometerBaseElapsedRealtime = clockCopy?.chronometerBaseElapsedRealtime
                ?.takeIf { it > 0L }
                ?: parsedMetric.baseElapsedRealtime
                ?: NotificationChronometerPolicy.baseFromWallClock(
                    notificationWhenMillis = notification.`when`,
                    nowWallClockMillis = System.currentTimeMillis(),
                    nowElapsedRealtimeMillis = SystemClock.elapsedRealtime(),
                    enabled = showChronometer
                ),
            chronometerCountDown = clockCopy?.chronometerCountDown ?: (chronometerCountDown || metricTime?.getBoolean("countDown") == true),
            channelId = channelId.orEmpty(),
            sourceShortCriticalText = extras.text("android.shortCriticalText"),
            picturePath = blinkitCopy?.imagePath,
            template = template,
            isSensitive = com.blur.notch.notificationbar.data.notification.NotificationSensitiveContentPolicy.requiresProtection(
                notification.visibility != Notification.VISIBILITY_PUBLIC, content.title, content.expandedText
            ),
            hasContentIntent = notification.contentIntent != null,
            actions = resolvedActions,
            importance = importance,
            isConversation = isConversationSource,
            conversationTitle = conversationTitle,
            messages = conversationMessages,
            isOtp = isOtp,
            isFinancial = isFinancial,
            onlyAlertOnce = notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0,
            isGroupConversation = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false),
            isForegroundService = notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0,
            conversationKey = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) notification.shortcutId else null)
                ?: conversationTitle?.let { "${sbn.packageName}:$it" }
                ?: sbn.groupKey,
            replyChoices = replyChoices.distinct().take(6),
            accentColor = notification.color.takeIf {
                extras.getBoolean(Notification.EXTRA_COLORIZED, false) && it != Notification.COLOR_DEFAULT
            },
            hideOnLock = notification.visibility == Notification.VISIBILITY_SECRET,
            publicTitle = publicExtras?.text(Notification.EXTRA_TITLE)?.trim()?.ifEmpty { null },
            publicText = publicExtras?.text(Notification.EXTRA_TEXT)?.trim()?.ifEmpty { null },
            expandedTitle = extras.text(Notification.EXTRA_TITLE_BIG)?.trim()?.ifEmpty { null },
            infoText = extras.text(Notification.EXTRA_INFO_TEXT)?.trim()?.ifEmpty { null },
            showWhen = extras.getBoolean(Notification.EXTRA_SHOW_WHEN, true),
            isPromotedOngoing = isPromotedOngoing || genericLive,
            whenMillis = notification.`when`,
            progressSegments = progressSegments,
            progressPoints = progressPoints,
            progressTrackerIconPath = if (liveUpdateApi) artworkRepository.getCachedTrackerPath(sbn.key, sbn.postTime) else null
        )

        val mappedLiveActivity = NotificationLiveActivityMapper.map(notifInfo)
        updateScreenCapture(
            sbn.key,
            mappedLiveActivity?.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.SCREEN_RECORDING &&
                mappedLiveActivity.isRunning && notifInfo.isOngoing
        )
        if (mappedLiveActivity != null) {
            notificationLiveActivityKinds[sbn.key] = NotificationLiveActivitySource(
                kind = mappedLiveActivity.kind,
                category = notifInfo.category
            )
            val alertSettings = currentLiveActivityAlertSettings
                ?: preferences.liveActivityAlertSettings.first().also { currentLiveActivityAlertSettings = it }
            if (!LiveActivityAlertPolicy.isEnabled(mappedLiveActivity.kind, alertSettings, notifInfo.category)) {
                suppressLiveActivitySource(sbn.key)
                return
            }
        } else {
            notificationLiveActivityKinds.remove(sbn.key)
        }

        // Classify first: navigation, recording and other live work may have
        // neither a progress bar nor a chronometer. Ignore only unrecognized noise.
        val eventDecision = com.blur.notch.notificationbar.data.notification.NotificationEventPolicy.evaluate(
            notifInfo, restored, mappedLiveActivity != null,
            recognizedPausedTransfer = mappedLiveActivity?.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.DOWNLOAD && !mappedLiveActivity.isRunning
        )
        NotificationDiagnostics.decision(notifInfo, eventDecision, restored)
        if (eventDecision.kind == com.blur.notch.notificationbar.data.notification.NotificationEventKind.IGNORED) {
            retractSource(notifInfo.id, "dropped", "event_ignored")
            return
        }
        // Ignored foreground noise must not decode or write artwork on the UI thread.
        notifInfo = notifInfo.copy(
            imagePath = artworkRepository.getCachedAvatarPath(sbn.key, sbn.postTime),
            picturePath = artworkRepository.getCachedPicturePath(sbn.key, sbn.postTime, extras, blockPicture = notification.visibility == Notification.VISIBILITY_SECRET || isOtp || isFinancial) ?: blinkitCopy?.imagePath
        )

        // Lock-screen redaction lives in LockScreenPrivacyPolicy; only SECRET / OTP / financial pictures are never stored.
        val notifKey = sbn.key
        artworkRepository.processArtworkAsync(
            notificationId = notifKey,
            postTime = sbn.postTime,
            extras = extras,
            blockPicture = notification.visibility == Notification.VISIBILITY_SECRET || isOtp || isFinancial
        ) { avatarPath, picturePath ->
            IslandStateManager.updateNotificationArtwork(notifKey, avatarPath, picturePath)
        }

        if (instance !== this || activeSbnMap[sbn.key] !== sbn || !sourceEpochs.isCurrent(sbn.key, sourceEpoch)) return
        val missed = CallNotificationPolicy.isMissedCall(notifInfo)
        val incomingCallActionIds = CallNotificationPolicy.incomingActionIds(notifInfo, callStyle)
        val acceptActionId = incomingCallActionIds.first
        // "Incoming call banner" off covers app calls (WhatsApp, Meet) and the dialler's own notification too.
        val isOngoingCall = !missed && CallNotificationPolicy.isOngoing(notifInfo, callStyle)
        if (!missed && (acceptActionId != null || isOngoingCall) && !preferences.callBannerEnabled.hot()) {
            IslandStateManager.resolveNotificationIncomingCall(notifInfo.id)
            IslandStateManager.resolveNotificationOngoingCall(notifInfo.id)
            return
        }
        if (!missed && acceptActionId != null) {
            IslandStateManager.resolveNotificationOngoingCall(notifInfo.id)
            if (callStyle.callType > 0 && IslandStateManager.isCallUi(sbn.packageName)) {
                CallSessionCoordinator.onDiallerCaller(notifInfo.title, notifInfo.imagePath)
            }
            IslandStateManager.postNotificationIncomingCall(
                contact = ContactInfo(
                    name = notifInfo.title.ifBlank { notifInfo.appName },
                    phoneNumber = "",
                    avatarUri = notifInfo.imagePath
                ),
                notificationId = notifInfo.id,
                acceptActionId = acceptActionId,
                declineActionId = incomingCallActionIds.second
            )
            return
        }

        // A CallStyle source owns the incoming island only while it exposes an
        // answer action. Once the source becomes ongoing/connected, or stops
        // advertising call actions, release that transient island so the
        // native telephony producer or normal notification reducer can take
        // over.
        IslandStateManager.resolveNotificationIncomingCall(notifInfo.id)

        val isDialing = CallNotificationPolicy.isDialing(notifInfo, callStyle)
        val ongoingActionId = CallNotificationPolicy.ongoingActionId(notifInfo, callStyle)
        if (isOngoingCall && ongoingActionId != null) {
            // Not the published state: that hides the call while the dialler is in front, and the timer restarted at 0:00.
            if (callStyle.callType > 0 && IslandStateManager.isCallUi(sbn.packageName)) {
                CallSessionCoordinator.onDiallerCaller(notifInfo.title, notifInfo.imagePath)
            }
            if (!IslandStateManager.hasPhoneCall()) {
                IslandStateManager.postNotificationOngoingCall(
                    contact = ContactInfo(
                        name = notifInfo.title.ifBlank { notifInfo.appName },
                        phoneNumber = "",
                        avatarUri = notifInfo.imagePath
                    ),
                    notificationId = notifInfo.id,
                    endActionId = ongoingActionId,
                    isDialing = isDialing,
                    muteActionId = CallNotificationPolicy.muteActionId(notifInfo),
                    showDuration = preferences.callTimerEnabled.hot()
                )
            } else {
                IslandStateManager.updateCallDialing(isDialing)
            }
            return
        } else {
            // Apps can reuse the same key for a regular notification after hang-up.
            IslandStateManager.resolveNotificationOngoingCall(notifInfo.id)
        }

        // Call notifications are the authoritative source for the short
        // outgoing-call phase on devices that expose "Calling", "Dialing",
        // or "Ringing" copy. Reconcile only an existing telephony call so a
        // normal notification can never manufacture a call state.
        if (CallNotificationPolicy.isCall(notifInfo, callStyle) && resolvedActions.isNotEmpty()) {
            IslandStateManager.updateCallDialing(isDialing = isDialing)
        }

        run {
            if (isMedia && sbn.packageName in ignoredMusicPackages.value) return@run
            if (isMedia) {
                // MediaController calls are binder IPC: read them off Main, then own the session on Main.
                val media = kotlinx.coroutines.withContext(Dispatchers.Default) { readMedia(notification, sbn.packageName) }
                if (!MediaPlaybackRegistry.canTakeOwnership(sbn.packageName, media.isPlaying)) return@run
                media.token?.let(MediaPlaybackRegistry::replace)
                if (media.track != null) {
                    if (!MediaPlaybackRegistry.drivesIsland(sbn.packageName) && preferences.musicIslandEnabled.hot()) {
                        if (!sourceEpochs.isCurrent(sbn.key, sourceEpoch)) return@run
                        IslandStateManager.postMusicPlayback(media.track, media.isPlaying)
                    }
                    return@run
                }
            }

            // MetricStyle sources (Android 17 Clock) carry no title/text but are real live activities.
            // Raw copy is tested here: content.title falls back to the app name and is never blank.
            val hasCopy = rawTitle.isNotEmpty() || content.compactText.isNotBlank() || content.expandedText.isNotBlank() ||
                conversationTitle != null || customCopy != null || blinkitCopy != null
            if (mappedLiveActivity == null && !hasProgress && !hasCopy) {
                retractSource(sbn.key, "dropped", "empty_content")
                return@run
            }

            val autoExpand = preferences.autoExpand.hot()
            // D-87: a NOTIFICATIONS / global style preview duration replaces notif_preview_ms; the default style defers to it.
            val stylePreviewMs = com.blur.notch.notificationbar.data.style.IslandStyleRepository.getInstance(applicationContext)
                .effectiveSheet.hot()[com.blur.notch.notificationbar.data.style.StyleFamily.NOTIFICATIONS].previewMillis
            val previewMs = (if (stylePreviewMs != com.blur.notch.notificationbar.data.style.ResolvedIslandStyle.Default.previewMillis)
                stylePreviewMs.toLong() else preferences.notifPreviewMs.hot().toLong()).coerceIn(2_000L, 10_000L)
            val durationSeconds = ((previewMs + 999) / 1000).toInt()
            val effectiveDuration = com.blur.notch.notificationbar.data.notification.NotificationPriorityPolicy
                .recommendedDisplaySeconds(notifInfo, durationSeconds)
            if (!sourceEpochs.isCurrent(sbn.key, sourceEpoch)) {
                NotificationDiagnostics.lifecycle("dropped", sbn.key, "obsolete_callback")
                return@run
            }

            val liveActivity = mappedLiveActivity.takeIf {
                eventDecision.kind == com.blur.notch.notificationbar.data.notification.NotificationEventKind.ONGOING
            }
            // #15: an ended activity shows its done state for 2 s; its source then waits quietly in the pager.
            val finished = liveActivity == null && IslandStateManager.finishLiveActivity(notifInfo.id, notifInfo)
            when {
                liveActivity != null -> {
                    mappedLiveActivityIds += liveActivity.id
                    IslandStateManager.postNotificationBackedLiveActivity(liveActivity)
                }
                !finished -> {
                    mappedLiveActivityIds.remove(notifInfo.id)
                    IslandStateManager.clearLiveActivity(notifInfo.id)
                }
            }

            // PD-033: silent / low-importance channels, DND-held items, a showing bubble and a
            // GROUP_ALERT_CHILDREN summary never pop open on their own.
            val heldByDnd = rankState?.matchesFilter == false && !preferences.notifShowWhileDnd.hot()
            val expandSilent = preferences.notifExpandSilent.hot()
            com.blur.notch.notificationbar.data.notification.QuietAlertSettings.expandSilent = expandSilent
            val quietChannel = importance < 3 && !expandSilent
            val bubbleShowing = notification.flags and Notification.FLAG_BUBBLE != 0 &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && notification.bubbleMetadata != null
            val groupSilenced = isGroupSummary && groupAlertBehavior == Notification.GROUP_ALERT_CHILDREN
            val quiet = heldByDnd || quietChannel || bubbleShowing || groupSilenced || finished || ownOutgoing
            IslandStateManager.postNotification(
                notification = notifInfo.copy(suppressAutomaticPresentation = quiet),
                autoExpand = autoExpand && !quiet && !(notifInfo.isOngoing && hasProgress) &&
                    eventDecision.kind != com.blur.notch.notificationbar.data.notification.NotificationEventKind.ONGOING,
                displaySeconds = effectiveDuration,
                restored = restored,
                displayMs = previewMs
            )
        }
    }

    private var lastRemovalReason = 0

    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?, reason: Int) {
        lastRemovalReason = reason
        super.onNotificationRemoved(sbn, rankingMap, reason)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        val removalReason = lastRemovalReason
        val sourceRetracted = NotificationRetractionPolicy.isSourceRetraction(removalReason) &&
            !NotificationActionRegistry.actedRecently(sbn?.key.orEmpty())
        lastRemovalReason = 0
        if (sbn == null || !isAcceptedUser(sbn)) return
        activeSbnMap.remove(sbn.key)
        NotificationDebugRecorder.removed(this, sbn, removalReason)
        if (isOwnNotification(sbn)) return
        updateScreenCapture(sbn.key, active = false)
        pendingPosts.remove(sbn.key)?.cancel()
        sourceEpochs.remove(sbn.key)
        knownRanking.remove(sbn.key)
        genericLiveTicks.remove(sbn.key)
        if (lyricTickerKeys.remove(sbn.key)) MediaPlaybackRegistry.setLyricLine(null)
        notificationLiveActivityKinds.remove(sbn.key)
        NotificationDiagnostics.lifecycle("removed", sbn.key, if (sourceRetracted) "source_retracted" else "source_removed")
        // A retracted alert stays readable for a moment, so its buttons must keep working (D-79).
        if (!sourceRetracted) NotificationActionRegistry.remove(sbn.key)
        IslandStateManager.resolveNotificationIncomingCall(sbn.key)
        IslandStateManager.resolveNotificationOngoingCall(sbn.key)
        // Some players drop and re-post their notification between songs; a session that still plays keeps the island.
        val stillPlaying = MediaPlaybackRegistry.snapshot.value?.let { it.isPlaying && it.packageName == sbn.packageName } == true
        if (!stillPlaying && sbn.notification?.let { isMediaNotification(it, sbn.packageName) } == true) {
            MediaPlaybackRegistry.stopIfPackage(sbn.packageName)
            IslandStateManager.stopMusic(sbn.packageName)
        }
        removeBlinkitImage(sbn.key)
        artworkRepository.removeCachedArtwork(sbn.key)
        mappedLiveActivityIds.remove(sbn.key)
        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) sbn.notification?.channelId.orEmpty() else ""
        if (com.blur.notch.notificationbar.data.liveactivity.ReferenceRecordingNotificationCatalog
                .isVoiceRecordingSource(sbn.packageName, channelId)
        ) {
            // Reference onNotificationRemoved posts the voice-recording reset 800ms later; a repost
            // in that window (pause/resume re-notify) cancels it instead of flashing the island.
            val key = sbn.key
            pendingRecordingClears.remove(key)?.cancel()
            pendingRecordingClears[key] = scope.launch {
                kotlinx.coroutines.delay(800L)
                pendingRecordingClears.remove(key)
                IslandStateManager.clearLiveActivity(key)
            }
        }
        // The activity leaves together with its queued source, so no notification pill flashes in between.
        IslandStateManager.removeNotificationDebounced(sbn.key, sourceRetracted, keepActivity = sbn.key in pendingRecordingClears)
    }

    private fun suppressLiveActivitySource(notificationId: String) {
        artworkRepository.removeCachedArtwork(notificationId)
        retractSource(notificationId, "suppressed", "live_activity_disabled")
    }

    private data class CustomViewCopy(
        val title: String?,
        val body: String?,
        val hasChronometer: Boolean,
        val chronometerBaseElapsedRealtime: Long,
        val chronometerCountDown: Boolean,
        val progress: Int? = null,
        val progressMax: Int? = null,
        /** W3-CUSTOM-BUTTONS: labelled click targets lifted from the layout (API 31+), at most 3. */
        val buttons: List<Pair<String, android.app.PendingIntent>> = emptyList()
    )

    private class MediaRead(val token: MediaSession.Token?, val isPlaying: Boolean, val track: MusicTrack?)

    private data class BlinkitDeliveryCopy(
        val title: String,
        val subtitle: String,
        val progress: Int?,
        val progressMax: Int?,
        val imagePath: String?
    )

    /** Reads the same live-order RemoteViews fields used by REA's Blinkit controller. */
    private fun removeBlinkitImage(notificationId: String) {
        blinkitImagePaths.remove(notificationId)?.let { path -> runCatching { File(path).delete() } }
    }

    private fun extractBlinkitDeliveryCopy(
        notificationKey: String,
        notification: Notification,
        allowImagePersistence: Boolean
    ): BlinkitDeliveryCopy? {
        val remoteViews = notification.bigContentView ?: return null
        return runCatching {
            val root = remoteViews.apply(this, FrameLayout(this))
            val texts = mutableListOf<String>()
            var firstImage: Bitmap? = null
            var remoteProgress: Pair<Int, Int>? = null

            val firstContainer = (root as? ViewGroup)?.getChildAt(0) as? ViewGroup
            val referenceTitle = (firstContainer?.getChildAt(0) as? TextView)?.text?.toString()?.trim()
            val referenceSubtitle = (firstContainer?.getChildAt(1) as? TextView)?.text?.toString()?.trim()
            val referenceImage = ((root as? ViewGroup)?.getChildAt(1) as? android.widget.ImageView)?.drawable
            if (referenceImage != null && referenceImage.intrinsicWidth > 0 && referenceImage.intrinsicHeight > 0) {
                firstImage = Bitmap.createBitmap(
                    referenceImage.intrinsicWidth.coerceAtMost(512),
                    referenceImage.intrinsicHeight.coerceAtMost(512),
                    Bitmap.Config.ARGB_8888
                ).also { bitmap ->
                    val canvas = Canvas(bitmap)
                    referenceImage.setBounds(0, 0, canvas.width, canvas.height)
                    referenceImage.draw(canvas)
                }
            }

            fun collect(view: View) {
                if (view is TextView) {
                    view.text?.toString()?.trim()?.takeIf(String::isNotEmpty)?.let(texts::add)
                }
                if (firstImage == null && view is android.widget.ImageView) {
                    val drawable = view.drawable
                    if (drawable != null && drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                        firstImage = Bitmap.createBitmap(
                            drawable.intrinsicWidth.coerceAtMost(512),
                            drawable.intrinsicHeight.coerceAtMost(512),
                            Bitmap.Config.ARGB_8888
                        ).also { bitmap ->
                            val canvas = Canvas(bitmap)
                            drawable.setBounds(0, 0, canvas.width, canvas.height)
                            drawable.draw(canvas)
                        }
                    }
                }
                if (remoteProgress == null && view is android.widget.ProgressBar) {
                    remoteProgress = view.progress to view.max
                }
                if (view is ViewGroup) {
                    for (index in 0 until view.childCount) collect(view.getChildAt(index))
                }
            }

            collect(root)
            BlinkitDeliveryCopy(
                title = referenceTitle.orEmpty().ifBlank { texts.getOrNull(0).orEmpty() },
                subtitle = referenceSubtitle.orEmpty().ifBlank { texts.getOrNull(1).orEmpty() },
                progress = remoteProgress?.first,
                progressMax = remoteProgress?.second,
                imagePath = firstImage?.takeIf { allowImagePersistence }?.let { bitmap ->
                    val file = File(cacheDir, "blinkit_${notificationKey.hashCode()}_image.png")
                    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    file.absolutePath
                }
            )
        }.getOrNull()
    }

    // Walks any custom RemoteViews (clock, DecoratedCustomViewStyle, fully custom) for copy and a chronometer.
    private fun extractCustomViewCopy(views: android.widget.RemoteViews, clockTitle: String?): CustomViewCopy? = runCatching {
        // W3-CUSTOM-BUTTONS: RemoteViews.InteractionHandler is @hide in the public SDK (compileSdk 36), so we
        // can't intercept clicks; performClick() without it would SEND the PendingIntent. Button capture stays off.
        // ponytail: re-enable when a public click-intercept API exists (or render buttons from Notification.actions).
        val root = views.apply(this, FrameLayout(this))
        val texts = mutableListOf<String>()
        var hasChronometer = false
        var chronometerBaseElapsedRealtime = 0L
        var chronometerCountDown = false
        var progress: Pair<Int, Int>? = null
        var visited = 0

        // P1-2 size budget: at most MAX_VIEWS nodes and MAX_TEXTS strings per layout.
        fun collect(view: View) {
            if (++visited > com.blur.notch.notificationbar.data.notification.CustomViewScrapePolicy.MAX_VIEWS) return
            if (progress == null && view is android.widget.ProgressBar && view !is android.widget.SeekBar) {
                progress = com.blur.notch.notificationbar.data.notification.CustomViewScrapePolicy.progress(view.progress, view.max, view.isIndeterminate)
            }
            if (view is Chronometer) {
                hasChronometer = true
                chronometerBaseElapsedRealtime = view.base
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) chronometerCountDown = view.isCountDown
            }
            if (view is TextView && texts.size < com.blur.notch.notificationbar.data.notification.CustomViewScrapePolicy.MAX_TEXTS) {
                view.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { texts += it.take(MAX_TEXT_CHARS) }
            }
            if (view is ViewGroup) {
                for (index in 0 until view.childCount) collect(view.getChildAt(index))
            }
        }

        collect(root)
        val buttons = emptyList<Nothing>()
        if (!hasChronometer && texts.isEmpty() && progress == null && buttons.isEmpty()) return@runCatching null
        CustomViewCopy(
            title = clockTitle ?: texts.firstOrNull(),
            body = (if (clockTitle != null) texts else texts.drop(1)).joinToString(" · ").ifBlank { null },
            hasChronometer = hasChronometer,
            chronometerBaseElapsedRealtime = chronometerBaseElapsedRealtime,
            chronometerCountDown = chronometerCountDown,
            progress = progress?.first,
            progressMax = progress?.second,
            buttons = buttons
        )
    }.getOrNull()

    private fun mediaToken(extras: Bundle): MediaSession.Token? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
        } else {
            @Suppress("DEPRECATION")
            extras.getParcelable(Notification.EXTRA_MEDIA_SESSION) as? MediaSession.Token
        }
    }.getOrNull()

    // Binder IPC: call off Main. No session means not playing.
    private fun readMedia(notification: Notification, packageName: String): MediaRead {
        val extras = notification.extras ?: return MediaRead(null, isPlaying = false, track = null)
        val token = mediaToken(extras)
        val controller = token?.let { runCatching { MediaController(this, it) }.getOrNull() }
        val playback = controller?.let { runCatching { it.playbackState }.getOrNull() }
        val metadata = controller?.let { runCatching { it.metadata }.getOrNull() }
        val isPlaying = playback?.state == PlaybackState.STATE_PLAYING || playback?.state == PlaybackState.STATE_BUFFERING
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: extras.text(Notification.EXTRA_TITLE)
        val track = title?.takeIf { it.isNotBlank() }?.let {
            MusicTrack(
                title = it,
                artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: extras.text(Notification.EXTRA_TEXT).orEmpty(),
                packageName = packageName,
                durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
                positionMs = playback?.position ?: 0L,
                albumArtUri = metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
            )
        }
        return MediaRead(token, isPlaying, track)
    }

    private fun messageInfo(bundle: Bundle): NotificationMessageInfo? = runCatching {
        val imageUri = messageImageUri(bundle)
        val text = bundle.text("text")?.trim().orEmpty().ifEmpty { if (imageUri != null) "Photo" else "" }
        if (text.isEmpty()) return@runCatching null
        @Suppress("DEPRECATION")
        val sender = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            bundle.getParcelable<android.app.Person>("sender_person")?.name?.toString()
        } else null) ?: bundle.text("sender")
        NotificationMessageInfo(
            sender = sender?.trim()?.takeIf { it.isNotEmpty() },
            text = text,
            timestamp = bundle.getLong("time"),
            imageUri = imageUri?.toString()
        )
    }.getOrNull()

    private fun semanticKind(action: Notification.Action): NotificationActionKind =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            when (action.semanticAction) {
                Notification.Action.SEMANTIC_ACTION_REPLY -> NotificationActionKind.REPLY
                Notification.Action.SEMANTIC_ACTION_DELETE -> NotificationActionKind.DELETE
                Notification.Action.SEMANTIC_ACTION_ARCHIVE -> NotificationActionKind.ARCHIVE
                Notification.Action.SEMANTIC_ACTION_MARK_AS_READ -> NotificationActionKind.MARK_READ
                Notification.Action.SEMANTIC_ACTION_MUTE -> NotificationActionKind.MUTE
                Notification.Action.SEMANTIC_ACTION_THUMBS_UP -> NotificationActionKind.THUMBS_UP
                Notification.Action.SEMANTIC_ACTION_THUMBS_DOWN -> NotificationActionKind.THUMBS_DOWN
                Notification.Action.SEMANTIC_ACTION_CALL -> NotificationActionKind.CALL
                else -> NotificationActionKind.GENERIC
            }
        } else NotificationActionKind.GENERIC

    private fun semanticLabel(kind: NotificationActionKind): String? = when (kind) {
        NotificationActionKind.REPLY -> "Reply"
        NotificationActionKind.DELETE -> "Delete"
        NotificationActionKind.ARCHIVE -> "Archive"
        NotificationActionKind.MARK_READ -> "Mark as read"
        NotificationActionKind.MUTE -> "Mute"
        NotificationActionKind.THUMBS_UP -> "Like"
        NotificationActionKind.THUMBS_DOWN -> "Dislike"
        NotificationActionKind.CALL -> "Call"
        NotificationActionKind.SNOOZE -> "Snooze"
        else -> null
    }

    // API 31+ CallStyle: the answer/decline/hang-up PendingIntents identify the buttons, whatever their labels.
    private fun callStyleActions(
        extras: Bundle,
        callType: Int,
        key: String,
        targets: MutableMap<String, NotificationActionRegistry.Target>
    ): CallStyleActions {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return CallStyleActions(callType = callType)
        fun idOf(extra: String, slot: Int): String? {
            @Suppress("DEPRECATION")
            val intent = runCatching { extras.getParcelable(extra) as? PendingIntent }.getOrNull() ?: return null
            targets.entries.firstOrNull { it.value.pendingIntent == intent }?.key?.let { return it }
            return NotificationActionRegistry.idFor(key, slot, intent).also { targets[it] = NotificationActionRegistry.Target(intent) }
        }
        return CallStyleActions(
            callType = callType,
            answerId = idOf(Notification.EXTRA_ANSWER_INTENT, -2),
            declineId = idOf(Notification.EXTRA_DECLINE_INTENT, -3),
            hangUpId = idOf(Notification.EXTRA_HANG_UP_INTENT, -4)
        )
    }

    // Debug QA poster notifications (tag "d85:") are let through in debug builds.
    private fun isOwnNotification(sbn: StatusBarNotification): Boolean =
        sbn.packageName.removeSuffix(".debug") == packageName.removeSuffix(".debug") &&
            !(com.blur.notch.notificationbar.BuildConfig.DEBUG && sbn.tag?.startsWith("d85:") == true)

    private suspend fun syncPausedNotice() =
        updatePausedNotice(applicationContext, preferences.setupDone.hot() && preferences.islandEnabled.hot())

    private fun sanitizeAppName(rawLabel: String, packageName: String): String {
        if (rawLabel.isNotBlank() && !rawLabel.contains(".")) return rawLabel
        val meaningfulParts = packageName.split('.')
            .filter { it.isNotBlank() && it !in setOf("com", "org", "net", "io", "android", "apps", "app") }
        if (meaningfulParts.isEmpty()) return rawLabel.ifBlank { packageName }
        return meaningfulParts.joinToString(" ") { part ->
            part.replace('_', ' ')
                .split(' ')
                .filter { it.isNotBlank() }
                .joinToString(" ") { w ->
                    w.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase() else c.toString() }
                }
        }
    }

    // Reference treats MediaStyle templates, media sessions and music apps with custom views as media, not only CATEGORY_TRANSPORT.
    private fun isMediaNotification(notification: Notification, packageName: String): Boolean {
        if (notification.category == Notification.CATEGORY_TRANSPORT) return true
        val extras = notification.extras ?: return false
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        return template.contains("MediaStyle") ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
            packageName == "com.android.mediacenter" ||
            (packageName.contains("music") && notification.contentView != null)
    }

    private val CLOCK_PACKAGE_TOKENS = listOf("timer", "stopwatch", "clock", "alarm")
}

internal data class ParsedMetricTime(
    val pausedText: String?,
    val isRunning: Boolean,
    val baseElapsedRealtime: Long?
)

/** Parses Android 17 MetricStyle timer/stopwatch values (running or paused). */
internal fun parseMetricTime(
    pausedDuration: Long?,
    countDown: Boolean,
    zeroElapsedRealtime: Long?
): ParsedMetricTime {
    val pausedText = pausedDuration?.takeIf { it > 0L }?.let { millis ->
        if (countDown) {
            com.blur.notch.notificationbar.ui.island.expanded.formatTimer(millis / 1000)
        } else {
            com.blur.notch.notificationbar.ui.island.expanded.formatStopwatch(millis)
        }
    }
    val base = zeroElapsedRealtime?.takeIf { it > 0L }
    return ParsedMetricTime(
        pausedText = pausedText,
        isRunning = zeroElapsedRealtime != null,
        baseElapsedRealtime = base
    )
}
