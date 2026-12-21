package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.MusicTrack
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** D-109 review: tapping the stand-in shown while the source app is in front must not lose the hidden surface. */
class ForegroundStandInTapTest {
    private val voipKey = "0|com.whatsapp|12|null|10123"
    private val launcher = "com.google.android.apps.nexuslauncher"

    @Before fun setUp() = IslandStateManager.resetForTesting()
    @After fun tearDown() = IslandStateManager.resetForTesting()

    private fun shown() = IslandStateManager.currentState.value

    private fun voipCallBehindStandInMusic() {
        IslandStateManager.postNotificationOngoingCall(ContactInfo("Ava", ""), voipKey, "end", isDialing = false, muteActionId = "mute")
        IslandStateManager.postMusicPlayback(MusicTrack("Song", "Artist", packageName = "com.spotify.music"), isPlaying = true)
        IslandStateManager.setForegroundApp("com.whatsapp", emptySet())
        assertTrue("stand-in music while WhatsApp is in front", shown() is IslandState.Music)
        IslandStateManager.toggleExpansion()
        assertTrue("tap opens the stand-in", (shown() as IslandState.Music).isExpanded)
    }

    // Old: adopt overwrote the logical call; collapse rebuilt OngoingCall from activeCallContact with null source/end/mute ids.
    @Test fun reveals_bug_tappingStandInDropsTheVoipCallIdentity() {
        voipCallBehindStandInMusic()
        IslandStateManager.setForegroundApp(launcher, emptySet())
        IslandStateManager.collapseExpandedState()
        val call = shown() as IslandState.OngoingCall
        assertEquals(voipKey, call.sourceNotificationId)
        assertEquals("end", call.endActionId)
        assertEquals("mute", call.muteActionId)
    }

    // Old: resolveNotificationOngoingCall saw Music as current and returned; collapse revived the ended call.
    @Test fun reveals_bug_voipCallEndedWhileStandInOpenStaysAsZombie() {
        voipCallBehindStandInMusic()
        IslandStateManager.resolveNotificationOngoingCall(voipKey)
        IslandStateManager.setForegroundApp(launcher, emptySet())
        IslandStateManager.collapseExpandedState()
        assertFalse("ended call must not come back", shown() is IslandState.OngoingCall)
    }

    // Guard (expected green on old code too: the resolver re-picks the ride).
    @Test fun hiddenRideComesBackAfterTheStandInCloses() {
        val ride = LiveActivityInfo("ride", LiveActivityKind.RIDE, "Driver arriving", sourcePackage = "com.ubercab")
        IslandStateManager.postLiveActivity(ride)
        IslandStateManager.postMusicPlayback(MusicTrack("Song", "Artist", packageName = "com.spotify.music"), isPlaying = true)
        IslandStateManager.setForegroundApp("com.ubercab", emptySet())
        assertTrue(shown() is IslandState.Music)
        IslandStateManager.toggleExpansion()
        IslandStateManager.setForegroundApp(launcher, emptySet())
        IslandStateManager.collapseExpandedState()
        assertEquals("ride", (shown() as IslandState.LiveActivity).activity.id)
    }
}
