package com.blur.notch.notificationbar.data.model

import android.content.pm.ApplicationInfo
import android.os.Build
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

    @Test
    fun runtimeSignalsAndGameCategoryWireCorrectly() {
        val alarm = IslandState.LiveActivity(
            activity = LiveActivityInfo(id = "a", kind = LiveActivityKind.ALARM, title = "Alarm")
        )
        assertTrue(IslandRules.isGameCategory(ApplicationInfo.CATEGORY_GAME, 0, Build.VERSION_CODES.O))
        assertFalse(IslandRules.isGameCategory(ApplicationInfo.CATEGORY_PRODUCTIVITY, 0, Build.VERSION_CODES.O))
        @Suppress("DEPRECATION")
        assertTrue(IslandRules.isGameCategory(ApplicationInfo.CATEGORY_UNDEFINED, ApplicationInfo.FLAG_IS_GAME, Build.VERSION_CODES.N))
        assertTrue(IslandRules.shouldHideForRules(music, locked = false, signals = IslandRuntimeSignals(inGame = true, cameraBusy = false), landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(hideInGames = true)))
        assertTrue(IslandRules.shouldHideForRules(music, locked = false, signals = IslandRuntimeSignals(inGame = false, cameraBusy = true), landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(cameraAside = true)))
        assertFalse(IslandRules.shouldHideForRules(alarm, locked = false, signals = IslandRuntimeSignals(inGame = true, cameraBusy = true), landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(hideInGames = true, cameraAside = true)))
        assertFalse(IslandRules.shouldHideForRules(call, locked = false, signals = IslandRuntimeSignals(inGame = true, cameraBusy = true), landscape = false, landscapeHideAll = false, rules = IslandVisibilityRules(hideInGames = true, callsInGames = true, cameraAside = true)))
    }

    @Test
    fun cameraAndMicPrivacyDotsSurviveDefaultRulesAndInGame() {
        val privacyDot = IslandState.LiveActivity(
            activity = LiveActivityInfo(id = "privacy_dot", kind = LiveActivityKind.PRIVACY_INDICATOR, title = "Camera")
        )
        assertFalse(
            "camera privacy dot must not be hidden when camera is busy with default rules",
            IslandRules.shouldHideForRules(
                state = privacyDot,
                locked = false,
                signals = IslandRuntimeSignals(inGame = false, cameraBusy = true),
                landscape = false,
                landscapeHideAll = false,
                rules = IslandVisibilityRules()
            )
        )
        assertFalse(
            "mic/camera privacy dot must remain visible while playing a game (D-162)",
            IslandRules.shouldHideForRules(
                state = privacyDot,
                locked = false,
                signals = IslandRuntimeSignals(inGame = true, cameraBusy = false),
                landscape = true,
                landscapeHideAll = true,
                rules = IslandVisibilityRules()
            )
        )
        assertFalse(
            "locking from a game must not keep non-game lock-screen content hidden",
            IslandRules.shouldHideForRules(
                state = music,
                locked = true,
                signals = IslandRuntimeSignals(inGame = true, cameraBusy = false),
                landscape = false,
                landscapeHideAll = false,
                rules = IslandVisibilityRules(hideInGames = true)
            )
        )
    }
}
