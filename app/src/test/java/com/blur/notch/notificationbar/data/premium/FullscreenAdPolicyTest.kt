package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.analytics.AdSkipReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FullscreenAdPolicyTest {
    private val limits = FullscreenAdLimits()
    private val now = 100_000_000L
    private val today = 100L
    private val eligible = FullscreenAdHistory(sessions = 4, tabSwitches = 4, day = today)

    @Test
    fun interstitialNeedsFourSwitchesAndPassesWhenEligible() {
        assertTrue(FullscreenAdPolicy.isTabInterstitialDue(eligible, limits))
        assertFalse(FullscreenAdPolicy.isTabInterstitialDue(eligible.copy(tabSwitches = 3), limits))
        assertNull(FullscreenAdPolicy.interstitialSkipReason(eligible, limits, now, today))
    }

    @Test
    fun interstitialRespectsGraceCapAndCooldowns() {
        assertEquals(AdSkipReason.FIRST_SESSION, FullscreenAdPolicy.interstitialSkipReason(eligible.copy(sessions = 3), limits, now, today))
        assertEquals(AdSkipReason.CAP_DAILY, FullscreenAdPolicy.interstitialSkipReason(eligible.copy(interstitialsToday = 6), limits, now, today))
        assertNull(FullscreenAdPolicy.interstitialSkipReason(eligible.copy(interstitialsToday = 6, day = today - 1), limits, now, today))
        assertEquals(AdSkipReason.COOLDOWN, FullscreenAdPolicy.interstitialSkipReason(eligible.copy(lastFullscreenAt = now - 59_000), limits, now, today))
        assertEquals(AdSkipReason.COOLDOWN, FullscreenAdPolicy.interstitialSkipReason(eligible.copy(lastInterstitialAt = now - 89_000), limits, now, today))
    }

    @Test
    fun appOpenNeedsThirdSessionAndFourHourGap() {
        val history = FullscreenAdHistory(sessions = 4)
        assertNull(FullscreenAdPolicy.appOpenSkipReason(history, limits, now))
        assertEquals(AdSkipReason.FIRST_SESSION, FullscreenAdPolicy.appOpenSkipReason(history.copy(sessions = 3), limits, now))
        assertEquals(AdSkipReason.COOLDOWN, FullscreenAdPolicy.appOpenSkipReason(history.copy(lastAppOpenAt = now - 3_600_000), limits, now))
        assertEquals(AdSkipReason.COOLDOWN, FullscreenAdPolicy.appOpenSkipReason(history.copy(lastFullscreenAt = now - 30_000), limits, now))
    }

    @Test
    fun rewardedCapsAtThreePerDayAndRecordingUpdatesHistory() {
        var history = FullscreenAdHistory(sessions = 1, tabSwitches = 5)
        repeat(3) { history = FullscreenAdPolicy.recordShown(history, AdFormat.REWARDED, now, today) }
        assertEquals(AdSkipReason.CAP_DAILY, FullscreenAdPolicy.rewardedSkipReason(history, limits, today))
        assertNull(FullscreenAdPolicy.rewardedSkipReason(history, limits, today + 1))
        history = FullscreenAdPolicy.recordShown(history, AdFormat.INTERSTITIAL, now, today)
        assertEquals(0, history.tabSwitches)
        assertEquals(1, history.interstitialsToday)
        assertEquals(now, history.lastFullscreenAt)
    }

    @Test
    fun noAdOfAnyKindInTheFirstThreeSessions() {
        assertFalse(FullscreenAdPolicy.adsAllowedInSession(3, limits))
        assertTrue(FullscreenAdPolicy.adsAllowedInSession(4, limits))
    }

    @Test
    fun taskInterstitialNeedsTwoCompletedTasksAndResetsWhenShown() {
        assertFalse(FullscreenAdPolicy.isTaskInterstitialDue(eligible.copy(tasksSinceInterstitial = 1), limits.copy(interstitialEvery = 2)))
        assertTrue(FullscreenAdPolicy.isTaskInterstitialDue(eligible.copy(tasksSinceInterstitial = 2), limits.copy(interstitialEvery = 2)))
        val shown = FullscreenAdPolicy.recordShown(eligible.copy(tasksSinceInterstitial = 2), AdFormat.INTERSTITIAL, now, today)
        assertEquals(0, shown.tasksSinceInterstitial)
    }

    @Test
    fun noFullscreenAdWithinFiveMinutesOfAPaywall() {
        val afterPaywall = eligible.copy(lastPaywallAt = now - 299_000)
        assertEquals(AdSkipReason.PAYWALL_COOLDOWN, FullscreenAdPolicy.interstitialSkipReason(afterPaywall, limits, now, today))
        assertEquals(AdSkipReason.PAYWALL_COOLDOWN, FullscreenAdPolicy.appOpenSkipReason(afterPaywall, limits, now))
        assertNull(FullscreenAdPolicy.interstitialSkipReason(eligible.copy(lastPaywallAt = now - 301_000), limits, now, today))
    }

    @Test
    fun calmDefaultsCapInterstitialsAtThreeADayAndThreeMinutesApart() {
        val calm = FullscreenAdLimits.from(com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig())
        assertEquals(AdSkipReason.CAP_DAILY, FullscreenAdPolicy.interstitialSkipReason(eligible.copy(interstitialsToday = 3), calm, now, today))
        assertEquals(AdSkipReason.COOLDOWN, FullscreenAdPolicy.interstitialSkipReason(eligible.copy(lastInterstitialAt = now - 179_000), calm, now, today))
        assertEquals(2, calm.interstitialEvery)
    }

    @Test
    fun adFreeIsPaidOnly() {
        assertFalse(AdFreePolicy.isAdFree(EntitlementSnapshot(isPro = true, isTrial = true)))
        assertTrue(AdFreePolicy.isAdFree(EntitlementSnapshot(isPro = true, isAdFree = true)))
        assertFalse(AdFreePolicy.showsRewardedEntryPoints(EntitlementSnapshot(isPro = true, isAdFree = true)))
    }
}
