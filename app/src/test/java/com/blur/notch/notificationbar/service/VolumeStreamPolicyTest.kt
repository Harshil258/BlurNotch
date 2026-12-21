package com.blur.notch.notificationbar.service

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VolumeStreamPolicyTest {
    @Test
    fun mediaAndRingerStreamsDriveTheIsland() {
        assertEquals(VolumeStreamPolicy.Kind.MEDIA, VolumeStreamPolicy.kind(AudioManager.STREAM_MUSIC))
        assertEquals(VolumeStreamPolicy.Kind.RINGER, VolumeStreamPolicy.kind(AudioManager.STREAM_RING))
        // P2-10 (was: left to the system panel).
        assertEquals(VolumeStreamPolicy.Kind.CALL, VolumeStreamPolicy.kind(AudioManager.STREAM_VOICE_CALL))
        assertEquals(VolumeStreamPolicy.Kind.ALARM, VolumeStreamPolicy.kind(AudioManager.STREAM_ALARM))
    }

    @Test
    fun linkedAndSystemStreamsStayWithTheSystemPanel() {
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_ACCESSIBILITY))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_NOTIFICATION))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_SYSTEM))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_DTMF))
        assertNull(VolumeStreamPolicy.kind(-1))
    }
}
