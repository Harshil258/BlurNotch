package com.blur.notch.notificationbar.service

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * ContentObserver observing system media volume and ringer changes to present floating notch HUD.
 */
class AudioVolumeObserver(
    private val context: Context,
    handler: Handler = Handler(Looper.getMainLooper())
) : ContentObserver(handler) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var previousVolume = -1
    private var previousRingerVolume = -1
    private var suppressRingerUntilMs = 0L
    private val preferences = AuroraPreferences(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile private var mediaHudAllowed = true
    @Volatile private var ringerHudAllowed = true

    fun register() {
        context.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI,
            true,
            this
        )
        previousVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        previousRingerVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        scope.launch {
            // Sound HUD toggles are free for every user (PremiumFeaturePolicy.soundSettingEnabled).
            combine(
                preferences.showVolumeIndicator,
                preferences.showRingerModeIndicator
            ) { volume, ringer -> volume to ringer }.collect { (media, ringer) ->
                mediaHudAllowed = media
                ringerHudAllowed = ringer
            }
        }
    }

    fun unregister() {
        context.contentResolver.unregisterContentObserver(this)
        scope.cancel()
    }

    fun syncFromBroadcast(stream: Int, value: Int) {
        when (stream) {
            AudioManager.STREAM_MUSIC -> previousVolume = value
            AudioManager.STREAM_RING -> previousRingerVolume = value
        }
    }

    fun syncRingerModeChange() {
        previousRingerVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        suppressRingerUntilMs = android.os.SystemClock.elapsedRealtime() + 800L
    }

    override fun onChange(selfChange: Boolean) {
        super.onChange(selfChange)

        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val currentRingerVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        val maxRingerVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
        val now = android.os.SystemClock.elapsedRealtime()

        if (currentRingerVolume != previousRingerVolume && maxRingerVolume > 0) {
            previousRingerVolume = currentRingerVolume
            if (now >= suppressRingerUntilMs) {
                val level = currentRingerVolume.toFloat() / maxRingerVolume.toFloat()
                android.util.Log.d(TAG, "ringer settings volume=$currentRingerVolume/$maxRingerVolume level=$level shown=$ringerHudAllowed")
                if (ringerHudAllowed) IslandStateManager.postVolumeLevel(level = level, isRinger = true)
            }
        }

        if (currentVolume != previousVolume && maxVolume > 0) {
            previousVolume = currentVolume
            val level = currentVolume.toFloat() / maxVolume.toFloat()
            android.util.Log.d(TAG, "media settings volume=$currentVolume/$maxVolume level=$level shown=$mediaHudAllowed")
            if (mediaHudAllowed) IslandStateManager.postVolumeLevel(level = level, isRinger = false)
        }
    }

    private companion object {
        const val TAG = "IslandVolume"
    }
}
