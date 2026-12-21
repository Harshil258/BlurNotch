package com.blur.notch.notificationbar.service

import android.media.AudioManager

/**
 * Which volume stream a hardware or system volume change belongs to.
 * P2-10: call and alarm volume also get the island HUD; system, notification and DTMF stay with Android's own UI.
 */
object VolumeStreamPolicy {
    const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
    const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
    const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"

    enum class Kind { MEDIA, RINGER, CALL, ALARM }

    fun kind(stream: Int): Kind? = when (stream) {
        AudioManager.STREAM_MUSIC -> Kind.MEDIA
        AudioManager.STREAM_RING -> Kind.RINGER
        AudioManager.STREAM_VOICE_CALL -> Kind.CALL
        AudioManager.STREAM_ALARM -> Kind.ALARM
        else -> null
    }
}
