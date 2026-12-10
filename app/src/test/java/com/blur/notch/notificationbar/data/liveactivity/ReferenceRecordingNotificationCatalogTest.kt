package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReferenceRecordingNotificationCatalogTest {
    private fun source(packageName: String, channelId: String) = NotificationInfo(
        id = "recording-source",
        packageName = packageName,
        appName = "Recorder",
        title = "Active",
        text = "Background service",
        channelId = channelId,
        isOngoing = true
    )

    @Test
    fun mapsReferenceScreenRecorderPackageChannelWithoutLocalizedNotificationCopy() {
        val activity = NotificationLiveActivityMapper.map(
            source("com.nbow.screenrecorder", "channel_id")
        )

        assertEquals(LiveActivityKind.SCREEN_RECORDING, activity?.kind)
        assertEquals("recording-source", activity?.id)
    }

    @Test
    fun mapsReferenceSystemUiScreenRecordingChannel() {
        val activity = NotificationLiveActivityMapper.map(
            source("com.android.systemui", "screen_record")
        )

        assertEquals(LiveActivityKind.SCREEN_RECORDING, activity?.kind)
    }

    @Test
    fun mapsReferenceVoiceRecorderPackageAndExactChannel() {
        val activity = NotificationLiveActivityMapper.map(
            source("com.splendapps.voicerec", "CHANNEL_ID_RECORDER")
        )

        assertEquals(LiveActivityKind.VOICE_MEMO, activity?.kind)
    }

    @Test
    fun mapsReferenceGenericVoiceRecorderOnlyWhenPackageAndChannelBothMatchToken() {
        val activity = NotificationLiveActivityMapper.map(
            source("com.example.voicerecorder", "voicerecorder")
        )

        assertEquals(LiveActivityKind.VOICE_MEMO, activity?.kind)
    }

    @Test
    fun doesNotTreatNonRecordingVoiceChannelAsReferenceRecorder() {
        val activity = NotificationLiveActivityMapper.map(
            source("com.splendapps.voicerec", "ordinary_notifications")
        )

        assertNull(activity)
    }

    @Test
    fun mappedRecordingUsesNotificationChronometerOrPostTimeAsElapsedBase() {
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        val postedAt = System.currentTimeMillis() - 45_000L
        val screen = NotificationLiveActivityMapper.map(
            source("com.android.systemui", "screen_record").copy(timestamp = postedAt)
        )!!
        val voice = NotificationLiveActivityMapper.map(
            source("com.splendapps.voicerec", "CHANNEL_ID_RECORDER").copy(timestamp = postedAt)
        )!!

        assertTrue(screen.showChronometer)
        assertTrue(voice.showChronometer)
        assertTrue(screen.chronometerBaseElapsedRealtime in (nowElapsed - 50_000L)..(nowElapsed - 40_000L))
        assertTrue(voice.chronometerBaseElapsedRealtime in (nowElapsed - 50_000L)..(nowElapsed - 40_000L))
    }
}
