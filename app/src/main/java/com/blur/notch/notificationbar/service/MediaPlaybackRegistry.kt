package com.blur.notch.notificationbar.service

import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.MediaMetadata
import android.media.session.PlaybackState
import com.blur.notch.notificationbar.data.media.MediaSeekPolicy
import com.blur.notch.notificationbar.data.media.MediaPlaybackPositionPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MediaPlaybackSnapshot(
    val packageName: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    val albumArtUri: String?,
    val supportedActions: Long = 0L,
    /** P1-10: the player's custom "like" action id, if it offers one. */
    val likeAction: com.blur.notch.notificationbar.data.media.MusicCardPolicy.LikeAction? = null,
    /** P1-10: PlaybackStateCompat shuffle / repeat mode; null when the player has none. */
    val shuffleMode: Int? = null,
    val repeatMode: Int? = null
)

/** Platform command boundary for the media actions rendered by the island. */
object MediaPlaybackRegistry {
    private var controller: MediaController? = null
    private var callback: MediaController.Callback? = null
    // P1-10: shuffle / repeat live only in the compat (androidx / media3) session API, not on the framework controller.
    private var compat: android.support.v4.media.session.MediaControllerCompat? = null
    private var compatCallback: android.support.v4.media.session.MediaControllerCompat.Callback? = null
    private val refreshScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var tickerJob: kotlinx.coroutines.Job? = null
    private var pauseTimeoutJob: kotlinx.coroutines.Job? = null
    private var lastSessionSwitchTimestamp: Long = 0L
    private val _snapshot = MutableStateFlow<MediaPlaybackSnapshot?>(null)
    val snapshot: StateFlow<MediaPlaybackSnapshot?> = _snapshot.asStateFlow()
    private val _lyricLine = MutableStateFlow<String?>(null)
    /** D-124: current on-device lyric line (Flyme ticker) for the playing song; null when none. */
    val lyricLine: StateFlow<String?> = _lyricLine.asStateFlow()

    fun currentPackage(): String? = controller?.packageName

    fun setLyricLine(line: String?) { _lyricLine.value = line }

    const val PAUSE_AUTO_COLLAPSE_DELAY_MS = 3500L
    private const val SESSION_SWITCH_DEBOUNCE_MS = 500L

    val audioOnlyPackages = setOf(
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        ("com." + "app" + "le.android.music"),
        "com.amazon.mp3",
        "deezer.android.app",
        "com.tidal.mobile",
        "com.soundcloud.android",
        "com.jio.media.jiobeats",
        "com.bsbportal.music",
        "com.gaana"
    )

    val videoStreamingPackages = setOf(
        "com.google.android.youtube",
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "in.startv.hotstar",
        "com.mxtech.videoplayer.ad",
        "com.mxtech.videoplayer.pro",
        "org.videolan.vlc",
        "tv.twitch.android.app"
    )

    fun isAudioFirstApp(packageName: String): Boolean =
        audioOnlyPackages.any { packageName.contains(it, ignoreCase = true) }

    fun isVideoStreamingApp(packageName: String): Boolean =
        videoStreamingPackages.any { packageName.contains(it, ignoreCase = true) }

    fun canTakeOwnership(candidatePackage: String, candidatePlaying: Boolean): Boolean {
        val current = controller ?: return true
        val currentPkg = current.packageName
        if (currentPkg.equals(candidatePackage, ignoreCase = true)) return true

        val currentPlaying = current.playbackState?.state == PlaybackState.STATE_PLAYING
        val isCurrentAudio = isAudioFirstApp(currentPkg)
        val isCandidateVideo = isVideoStreamingApp(candidatePackage)

        // AUR-P2-018: Audio-first stream has primary ownership lock over video sessions
        if (isCurrentAudio && currentPlaying && isCandidateVideo && !candidatePlaying) {
            return false
        }
        if (isCurrentAudio && currentPlaying && isCandidateVideo) {
            return false
        }

        // Debounce rapid switching between two media players (< 500ms)
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastSessionSwitchTimestamp < SESSION_SWITCH_DEBOUNCE_MS && !candidatePlaying) {
            return false
        }

        return true
    }

    fun replace(token: MediaSession.Token) {
        val next = runCatching { MediaControllerHolder.create(token) }.getOrNull() ?: return
        if (controller?.sessionToken == next.sessionToken) {
            publishSnapshot()
            return
        }

        val nextPkg = next.packageName
        val nextPlaying = next.playbackState?.state == PlaybackState.STATE_PLAYING
        if (!canTakeOwnership(nextPkg, nextPlaying)) {
            return
        }

        lastSessionSwitchTimestamp = android.os.SystemClock.elapsedRealtime()
        clearController()
        controller = next
        callback = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) {
                publishSnapshot()
            }

            override fun onMetadataChanged(metadata: MediaMetadata?) {
                publishSnapshot()
            }

            override fun onSessionDestroyed() {
                clearController()
            }
        }.also { next.registerCallback(it) }
        compat = runCatching {
            android.support.v4.media.session.MediaControllerCompat(
                MediaControllerHolder.appContext(),
                android.support.v4.media.session.MediaSessionCompat.Token.fromToken(next.sessionToken)
            )
        }.getOrNull()?.also { c ->
            compatCallback = object : android.support.v4.media.session.MediaControllerCompat.Callback() {
                override fun onSessionReady() = publishSnapshot()
                override fun onShuffleModeChanged(shuffleMode: Int) = publishSnapshot()
                override fun onRepeatModeChanged(repeatMode: Int) = publishSnapshot()
            }.also { runCatching { c.registerCallback(it, android.os.Handler(android.os.Looper.getMainLooper())) } }
        }
        publishSnapshot()
    }

    fun playPause() {
        val active = controller ?: return
        runCatching {
            if (active.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING) {
                active.transportControls.pause()
            } else {
                active.transportControls.play()
            }
        }
    }

    /** P1-10: cycle shuffle off <-> on. */
    fun toggleShuffle() {
        val mode = _snapshot.value?.shuffleMode ?: return
        runCatching { compat?.transportControls?.setShuffleMode(com.blur.notch.notificationbar.data.media.MusicCardPolicy.nextShuffleMode(mode)) }
    }

    /** P1-10: cycle repeat off -> all -> one -> off. */
    fun cycleRepeat() {
        val mode = _snapshot.value?.repeatMode ?: return
        runCatching { compat?.transportControls?.setRepeatMode(com.blur.notch.notificationbar.data.media.MusicCardPolicy.nextRepeatMode(mode)) }
    }

    fun sendCustomAction(action: String) {
        runCatching { controller?.transportControls?.sendCustomAction(action, null) }
    }

    /** P2-4 sleep timer: pause only (never starts playback). */
    fun pause() {
        runCatching { controller?.transportControls?.pause() }
    }

    fun skipNext() {
        runCatching { controller?.transportControls?.skipToNext() }
    }

    fun skipPrevious() {
        runCatching { controller?.transportControls?.skipToPrevious() }
    }

    fun seekTo(positionMs: Long) {
        runCatching { controller?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }
    }

    fun seekBy(deltaMs: Long) {
        val snapshot = _snapshot.value ?: return
        seekTo(MediaSeekPolicy.targetPosition(snapshot.positionMs, snapshot.durationMs, deltaMs))
    }

    fun openPlayer(context: android.content.Context): Boolean {
        val active = controller ?: return false
        val sent = runCatching {
            active.sessionActivity?.send(null, 0, null, null, null, null,
                NotificationActionRegistry.backgroundStartOptions()) != null
        }.getOrDefault(false)
        if (sent) return true
        val launch = context.packageManager.getLaunchIntentForPackage(active.packageName) ?: return false
        return runCatching {
            context.startActivity(launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun stopIfPackage(packageName: String) {
        if (controller?.packageName == packageName) clearController()
    }

    fun clear() {
        clearController()
    }

    private fun publishSnapshot() {
        val active = controller ?: run {
            pauseTimeoutJob?.cancel()
            pauseTimeoutJob = null
            _snapshot.value = null
            updateTicker(false)
            return
        }
        val metadata = active.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        if (title.isBlank()) {
            pauseTimeoutJob?.cancel()
            pauseTimeoutJob = null
            _snapshot.value = null
            updateTicker(false)
            return
        }
        val playbackState = active.playbackState
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING

        if (isPlaying) {
            pauseTimeoutJob?.cancel()
            pauseTimeoutJob = null
        } else {
            // AUR-P2-017: Auto-collapse paused media after 3.5s of paused state
            if (pauseTimeoutJob == null && _snapshot.value != null) {
                val currentController = controller
                pauseTimeoutJob = refreshScope.launch {
                    delay(PAUSE_AUTO_COLLAPSE_DELAY_MS)
                    if (controller === currentController) {
                        _snapshot.value = null
                        updateTicker(false)
                    }
                }
            }
        }

        _snapshot.value = MediaPlaybackSnapshot(
            packageName = active.packageName,
            title = title,
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            durationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
            positionMs = MediaPlaybackPositionPolicy.position(
                playbackState?.position ?: 0L,
                metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L,
                isPlaying,
                playbackState?.playbackSpeed ?: 0f,
                playbackState?.lastPositionUpdateTime ?: 0L,
                android.os.SystemClock.elapsedRealtime()
            ),
            isPlaying = isPlaying,
            albumArtUri = metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI),
            supportedActions = playbackState?.actions ?: 0L,
            likeAction = com.blur.notch.notificationbar.data.media.MusicCardPolicy.likeAction(
                playbackState?.customActions.orEmpty().map { it.action to it.name.toString() }
            ),
            shuffleMode = compat?.let { c ->
                com.blur.notch.notificationbar.data.media.MusicCardPolicy.shownMode(
                    playbackState?.actions ?: 0L, com.blur.notch.notificationbar.data.media.MusicCardPolicy.ACTION_SET_SHUFFLE_MODE,
                    runCatching { c.shuffleMode }.getOrNull()
                )
            },
            repeatMode = compat?.let { c ->
                com.blur.notch.notificationbar.data.media.MusicCardPolicy.shownMode(
                    playbackState?.actions ?: 0L, com.blur.notch.notificationbar.data.media.MusicCardPolicy.ACTION_SET_REPEAT_MODE,
                    runCatching { c.repeatMode }.getOrNull()
                )
            }
        )
        updateTicker(isPlaying)
    }

    private fun updateTicker(isPlaying: Boolean) {
        if (!isPlaying) {
            tickerJob?.cancel()
            tickerJob = null
            return
        }
        if (tickerJob?.isActive == true) return
        val currentController = controller ?: return
        tickerJob = refreshScope.launch {
            while (isActive && controller === currentController) {
                delay(1000L)
                publishSnapshot()
            }
        }
    }

    private fun clearController() {
        pauseTimeoutJob?.cancel()
        pauseTimeoutJob = null
        val previous = controller
        val previousCallback = callback
        if (previous != null && previousCallback != null) {
            runCatching { previous.unregisterCallback(previousCallback) }
        }
        val previousCompat = compat
        val previousCompatCallback = compatCallback
        if (previousCompat != null && previousCompatCallback != null) {
            runCatching { previousCompat.unregisterCallback(previousCompatCallback) }
        }
        compat = null
        compatCallback = null
        controller = null
        callback = null
        tickerJob?.cancel()
        tickerJob = null
        _snapshot.value = null
        _lyricLine.value = null
    }

    private object MediaControllerHolder {
        private lateinit var context: android.content.Context

        fun initialize(context: android.content.Context) {
            this.context = context.applicationContext
        }

        fun appContext(): android.content.Context = context

        fun create(token: MediaSession.Token): MediaController {
            check(::context.isInitialized) { "MediaPlaybackRegistry is not initialized" }
            return MediaController(context, token)
        }
    }

    fun initialize(context: android.content.Context) {
        MediaControllerHolder.initialize(context)
    }
}
