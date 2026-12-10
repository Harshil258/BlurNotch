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
    }

    @Test
    fun linkedAndSystemStreamsStayWithTheSystemPanel() {
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_ACCESSIBILITY))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_NOTIFICATION))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_ALARM))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_VOICE_CALL))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_SYSTEM))
        assertNull(VolumeStreamPolicy.kind(AudioManager.STREAM_DTMF))
        assertNull(VolumeStreamPolicy.kind(-1))
    }
}
