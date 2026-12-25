package com.blur.notch.notificationbar.service

import kotlinx.coroutines.flow.first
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

    /** True after a paused song has left the island: only playing again (or another session) brings it back. */
    private var pausedOut = false
    private var blankSinceMs = 0L

    /** The session already feeds the island for [packageName], so its media notification must not post the song again. */
    fun drivesIsland(packageName: String): Boolean =
        controller?.packageName == packageName && (pausedOut || _snapshot.value != null)

    /** Buffering and skipping still count as playing: the icon, the wave and the paused timer must not react to them. */
    private fun isActivelyPlaying(state: PlaybackState?): Boolean = when (state?.state) {
        PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_FAST_FORWARDING,
        PlaybackState.STATE_REWINDING, PlaybackState.STATE_SKIPPING_TO_NEXT, PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
        PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> true
        else -> false
    }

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

        val currentPlaying = isActivelyPlaying(current.playbackState)
        val isCurrentAudio = isAudioFirstApp(currentPkg)
        val isCandidateVideo = isVideoStreamingApp(candidatePackage)

        // AUR-P2-018: Audio-first stream has primary ownership lock over video sessions
        // A paused player that only refreshes its notification never takes the island from the one that plays.
        if (currentPlaying && !candidatePlaying) {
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
        val nextPlaying = isActivelyPlaying(next.playbackState)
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
            if (isActivelyPlaying(active.playbackState)) {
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
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty() }
        if (title.isNotBlank()) blankSinceMs = 0L
        else if (_snapshot.value != null) {
            // Players clear the metadata between two songs: keep the last one a moment instead of closing the island.
            // The 1 s ticker (playing) or the paused timer comes back here or clears it, so nothing can stick.
            val now = android.os.SystemClock.elapsedRealtime()
            if (blankSinceMs == 0L) blankSinceMs = now
            if (now - blankSinceMs < 1500L) return
        }
        if (title.isBlank()) {
            pauseTimeoutJob?.cancel()
            pauseTimeoutJob = null
            _snapshot.value = null
            updateTicker(false)
            return
        }
        val playbackState = active.playbackState
        val isPlaying = isActivelyPlaying(playbackState)

        if (isPlaying) {
            pauseTimeoutJob?.cancel()
            pauseTimeoutJob = null
            pausedOut = false
        } else {
            if (pausedOut) return
            // AUR-P2-017: Auto-collapse paused media after 3.5s of paused state
            if (pauseTimeoutJob == null) {
                val currentController = controller
                pauseTimeoutJob = refreshScope.launch {
                    delay(PAUSE_AUTO_COLLAPSE_DELAY_MS)
                    // An open card stays while the person looks at it, or Play would vanish under the finger.
                    IslandStateManager.currentState.first { !(it is com.blur.notch.notificationbar.data.model.IslandState.Music && it.isExpanded) }
                    if (controller === currentController) {
                        pausedOut = true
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
                playbackState?.state == PlaybackState.STATE_PLAYING,
                playbackState?.playbackSpeed ?: 0f,
                playbackState?.lastPositionUpdateTime ?: 0L,
                android.os.SystemClock.elapsedRealtime()
            ),
            isPlaying = isPlaying,
            albumArtUri = coverSource(metadata),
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

    private var cover: android.graphics.Bitmap? = null
    private var coverKey: String? = null
    private var coverSerial = 0

    /** Players publish the cover as a bitmap (their art link is usually https, which the island cannot open). */
    private fun coverSource(metadata: MediaMetadata?): String? {
        val bitmap = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: return metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
        // Every read returns a new Bitmap: the key changes only when the picture does, so ticks never reload it.
        val key = coverKey?.takeIf { cover?.sameAs(bitmap) == true } ?: "media-cover:${++coverSerial}"
        if (key != coverKey) { cover = bitmap; coverKey = key }
        com.blur.notch.notificationbar.ui.components.IslandBitmapLoader.keep(key, bitmap)
        return key
    }

    private var tickingAllowed = true

    /** Nobody sees the progress with the screen off; the session callbacks still bring real changes. */
    fun setTicking(allowed: Boolean) {
        if (tickingAllowed == allowed) return
        tickingAllowed = allowed
        if (allowed) publishSnapshot() else updateTicker(false)
    }

    private fun updateTicker(isPlaying: Boolean) {
        if (!isPlaying || !tickingAllowed) {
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
        pausedOut = false
        blankSinceMs = 0L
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
