package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundSourcePolicyTest {
    private val own = "com.blur.notch.notificationbar"
    private val store = "com.android.vending"
    private val download = LiveActivityInfo(id = "dl", kind = LiveActivityKind.DOWNLOAD, title = "App", sourcePackage = store)
    private val timer = LiveActivityInfo(id = "t", kind = LiveActivityKind.TIMER, title = "Timer", sourcePackage = "com.google.android.deskclock")
    private val alternative = IslandState.Minimal

    @Test
    fun systemSurfacesKeepThePreviousApp() {
        assertEquals(store, ForegroundSourcePolicy.nextForeground(store, "com.android.systemui", own, applicationWindow = true))
        assertEquals(store, ForegroundSourcePolicy.nextForeground(store, own, own, applicationWindow = true))
        assertEquals(store, ForegroundSourcePolicy.nextForeground(store, "com.google.android.inputmethod.latin", own, applicationWindow = false))
        assertEquals(store, ForegroundSourcePolicy.nextForeground(store, null, own, applicationWindow = true))
        assertEquals("com.google.android.apps.nexuslauncher",
            ForegroundSourcePolicy.nextForeground(store, "com.google.android.apps.nexuslauncher", own, applicationWindow = true))
    }

    @Test
    fun hidesTheActivityOfTheAppInFront() {
        val surface = IslandState.LiveActivity(download)
        assertSame(alternative, ForegroundSourcePolicy.visible(surface, store, true, false, emptySet()) { alternative })
    }

    @Test
    fun lockScreenOffSwitchAndOtherAppsShowEverything() {
        val surface = IslandState.LiveActivity(download)
        assertSame(surface, ForegroundSourcePolicy.visible(surface, store, true, locked = true, emptySet()) { alternative })
        assertSame(surface, ForegroundSourcePolicy.visible(surface, store, enabled = false, locked = false, emptySet()) { alternative })
        assertSame(surface, ForegroundSourcePolicy.visible(surface, "com.whatsapp", true, false, emptySet()) { alternative })
        assertSame(surface, ForegroundSourcePolicy.visible(surface, null, true, false, emptySet()) { alternative })
    }

    @Test
    fun userOpenedCardStaysAndCompanionFromTheAppDrops() {
        val opened = IslandState.LiveActivity(download.copy(isExpanded = true, expandedByUser = true))
        assertSame(opened, ForegroundSourcePolicy.visible(opened, store, true, false, emptySet()) { alternative })
        val paired = IslandState.LiveActivity(timer, companion = download)
        val shown = ForegroundSourcePolicy.visible(paired, store, true, false, emptySet()) { alternative } as IslandState.LiveActivity
        assertEquals(timer, shown.activity)
        assertNull(shown.companion)
    }

    @Test
    fun musicHidesWhileItsPlayerIsInFront() {
        val music = IslandState.Music(MusicTrack("Song", "Artist", packageName = "com.spotify.music"))
        assertSame(alternative, ForegroundSourcePolicy.visible(music, "com.spotify.music", true, false, emptySet()) { alternative })
        val expanded = music.copy(isExpanded = true)
        assertSame(expanded, ForegroundSourcePolicy.visible(expanded, "com.spotify.music", true, false, emptySet()) { alternative })
    }

    @Test
    fun callPillHidesWhileTheDialerOrVoipAppIsInFront() {
        val contact = ContactInfo("Ava", "")
        val phone = IslandState.OngoingCall(contact)
        val dialer = setOf("com.google.android.dialer")
        assertSame(alternative, ForegroundSourcePolicy.visible(phone, "com.google.android.dialer", true, false, dialer) { alternative })
        assertSame(phone, ForegroundSourcePolicy.visible(phone, "com.whatsapp", true, false, dialer) { alternative })
        val voip = IslandState.OngoingCall(contact, sourceNotificationId = "0|com.whatsapp|12|null|10123")
        assertSame(alternative, ForegroundSourcePolicy.visible(voip, "com.whatsapp", true, false, dialer) { alternative })
        assertSame(voip, ForegroundSourcePolicy.visible(voip, "com.google.android.dialer", true, false, dialer) { alternative })
    }

    @Test
    fun hidesOnlyMatchingUnlockedSources() {
        assertTrue(ForegroundSourcePolicy.hides(store, store, enabled = true, locked = false))
        assertFalse(ForegroundSourcePolicy.hides(null, store, enabled = true, locked = false))
        assertFalse(ForegroundSourcePolicy.hides(store, store, enabled = true, locked = true))
    }

    // Old: pkg == ownPackage always returned previous (store).
    // Review fix 2: opening Blur Notch itself is a real app switch, so the Play Store download shows again.
    @Test
    fun reveals_bug_ownActivityInFrontReplacesThePreviousApp() {
        assertEquals(own, ForegroundSourcePolicy.nextForeground(store, own, own, applicationWindow = true, appWindowPackage = own))
        // Our overlay over the Play Store is not an app switch.
        assertEquals(store, ForegroundSourcePolicy.nextForeground(store, own, own, applicationWindow = true, appWindowPackage = store))
    }

    // Old: SystemUI always returned previous (store), so recents kept the download hidden.
    // Review fix 3: SystemUI-drawn recents (full-screen SystemUI app window) leaves no app in front; the shade does not.
    @Test
    fun reveals_bug_systemUiRecentsClearsTheForegroundButTheShadeKeepsIt() {
        assertNull(ForegroundSourcePolicy.nextForeground(store, "com.android.systemui", own, applicationWindow = true, appWindowPackage = "com.android.systemui"))
        assertEquals(store, ForegroundSourcePolicy.nextForeground(store, "com.android.systemui", own, applicationWindow = true, appWindowPackage = store))
        assertEquals(store, ForegroundSourcePolicy.nextForeground(store, "com.android.systemui", own, applicationWindow = false, appWindowPackage = null))
    }
}
