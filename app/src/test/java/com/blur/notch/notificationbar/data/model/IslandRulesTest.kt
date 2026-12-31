package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandRulesTest {
    private val call = IslandState.IncomingCall(contact = ContactInfo(name = "Alex", phoneNumber = "1234"))
    private val music = IslandState.Music(track = MusicTrack(title = "Song", artist = "Artist"))

    @Test
    fun callsOnLockRuleControlsLockedCalls() {
        assertFalse(IslandRules.shouldHideForRules(call, locked = true, inGame = false, cameraBusy = false, landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(callsOnLock = true)))
        assertTrue(IslandRules.shouldHideForRules(call, locked = true, inGame = false, cameraBusy = false, landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(callsOnLock = false)))
    }

    @Test
    fun gameAndCameraRulesRespectCallsAndOverrides() {
        assertTrue(IslandRules.shouldHideForRules(music, locked = false, inGame = true, cameraBusy = false, landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(hideInGames = true)))
        assertFalse(IslandRules.shouldHideForRules(call, locked = false, inGame = true, cameraBusy = false, landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(hideInGames = true, callsInGames = true)))
        assertTrue(IslandRules.shouldHideForRules(call, locked = false, inGame = true, cameraBusy = false, landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(hideInGames = true, callsInGames = false)))
        assertTrue(IslandRules.shouldHideForRules(music, locked = false, inGame = false, cameraBusy = true, landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(cameraAside = true)))
        assertFalse(IslandRules.shouldHideForRules(call, locked = false, inGame = false, cameraBusy = true, landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(cameraAside = true)))
    }

    @Test
    fun keepInLandscapeOverridesLandscapeHideAll() {
        assertTrue(IslandRules.shouldHideForRules(music, locked = false, inGame = false, cameraBusy = false, landscape = true, landscapeHideAll = true, rules = IslandVisibilityRules(keepInLandscape = false)))
        assertFalse(IslandRules.shouldHideForRules(music, locked = false, inGame = false, cameraBusy = false, landscape = true, landscapeHideAll = true, rules = IslandVisibilityRules(keepInLandscape = true)))
    }
}
