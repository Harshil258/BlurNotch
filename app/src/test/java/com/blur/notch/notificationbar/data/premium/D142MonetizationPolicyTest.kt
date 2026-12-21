package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.analytics.AdSkipReason
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D-142: M-15..M-21 pure rules. */
class D142MonetizationPolicyTest {
    private val limits = FullscreenAdLimits()
    private val hour = 3_600_000L
    private val installedAt = 1_000_000_000L

    @Test
    fun noAdsWithin48HoursOfInstallEvenAfterTheSessionGrace() {
        val sessions = limits.adsGraceSessions + 1
        assertFalse(FullscreenAdPolicy.adsAllowed(sessions, installedAt, installedAt + 47 * hour, limits))
        assertTrue(FullscreenAdPolicy.adsAllowed(sessions, installedAt, installedAt + 48 * hour, limits))
        // Session grace still applies after the calendar grace.
        assertFalse(FullscreenAdPolicy.adsAllowed(limits.adsGraceSessions, installedAt, installedAt + 72 * hour, limits))
        // Unknown install time falls back to the session grace alone.
        assertTrue(FullscreenAdPolicy.adsAllowed(sessions, 0L, installedAt, limits))
    }

    @Test
    fun fullScreenAdsSkipDuringInstallGrace() {
        val now = installedAt + 10 * hour
        val history = FullscreenAdHistory(sessions = 10, tabSwitches = 10, installedAt = installedAt)
        assertEquals(AdSkipReason.FIRST_SESSION, FullscreenAdPolicy.interstitialSkipReason(history, limits, now, 1L))
        assertEquals(AdSkipReason.FIRST_SESSION, FullscreenAdPolicy.appOpenSkipReason(history, limits, now))
        assertNull(FullscreenAdPolicy.interstitialSkipReason(history, limits, installedAt + 49 * hour, 1L))
    }

    @Test
    fun graceHoursComeFromRemoteConfig() {
        assertEquals(48 * hour, FullscreenAdLimits.from(ReleaseRuntimeConfig()).adsGraceMillis)
        assertEquals(0L, FullscreenAdLimits.from(ReleaseRuntimeConfig(adsGraceHours = 0)).adsGraceMillis)
    }

    @Test
    fun quickControlsFirstFourSlotsAreFree() {
        val tiles = listOf(1, 2, 3, 4, 5, 6)
        assertEquals(listOf(1, 2, 3, 4), QuickControlSlots.usable(tiles, pro = false))
        assertEquals(tiles, QuickControlSlots.usable(tiles, pro = true))
        assertTrue(QuickControlSlots.canAdd(3, pro = false))
        assertFalse(QuickControlSlots.canAdd(4, pro = false))
        assertTrue(QuickControlSlots.canAdd(4, pro = true))
    }

    // Red-green: before the fix the screen edited the 4-item free view and saved it back, so this
    // toggle ran on usable(stored) and storage lost tiles 5..6 (assert below fails). Now the edit
    // starts from the full stored list and only the island read is cut to the free slots.
    @Test
    fun freeUserEditKeepsStoredExtras() {
        val tiles = com.blur.notch.notificationbar.data.model.ActionSystemTile.entries.take(6)
        val stored = com.blur.notch.notificationbar.data.model.ActionIslandConfig(systemTiles = tiles)
        assertEquals(tiles.take(4), QuickControlSlots.limit(stored, pro = false).systemTiles)

        val edited = QuickControlSlots.toggle(stored.systemTiles, tiles[0])
        assertEquals(tiles.drop(1), edited)
        assertTrue(edited.containsAll(tiles.drop(4)))
        assertTrue(QuickControlSlots.isLocked(4, pro = false))
        assertFalse(QuickControlSlots.isLocked(4, pro = true))
    }

    @Test
    fun freeSavedPresetsAreFive() {
        assertEquals(5, StyleGate.FREE_USER_PRESETS)
    }

    @Test
    fun rewardedShortcutsAreRetiredByDefault() {
        val config = ReleaseRuntimeConfig()
        assertFalse(config.premiumRewardedAccessEnabled)
        assertFalse(config.rewardedPassEnabled)
    }
}
