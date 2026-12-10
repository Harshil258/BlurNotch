package com.blur.notch.notificationbar.data.release

import com.blur.notch.notificationbar.data.premium.FullscreenAdHistory
import com.blur.notch.notificationbar.data.premium.FullscreenAdLimits
import com.blur.notch.notificationbar.data.premium.FullscreenAdPolicy
import com.blur.notch.notificationbar.data.premium.PremiumBillingCatalog
import com.blur.notch.notificationbar.data.premium.PremiumFeaturePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteConfigWiringTest {

    @Test
    fun premiumFeaturesDecideWhatIsPro() {
        val config = ReleaseRuntimeConfig(premiumFeatures = listOf(PremiumFeaturePolicy.THEME_SETTINGS))
        assertTrue(PremiumFeaturePolicy.isPremium(PremiumFeaturePolicy.THEME_SETTINGS, config))
        assertFalse(PremiumFeaturePolicy.isPremium(PremiumFeaturePolicy.QUICK_CONTROL, config))
    }

    @Test
    fun gatesKillSwitchMakesEverythingFree() {
        val config = ReleaseRuntimeConfig(premiumFeatureGatesEnabled = false)
        assertFalse(PremiumFeaturePolicy.isPremium(PremiumFeaturePolicy.THEME_SETTINGS, config))
    }

    @Test
    fun callEndControlFollowsItsSwitch() {
        assertTrue(PremiumFeaturePolicy.isPremium(PremiumFeaturePolicy.CALL_END_CUSTOMIZATION, ReleaseRuntimeConfig()))
        val off = ReleaseRuntimeConfig(callEndPremiumControlEnabled = false)
        assertFalse(PremiumFeaturePolicy.isPremium(PremiumFeaturePolicy.CALL_END_DISABLE, off))
        assertFalse(PremiumFeaturePolicy.isPremium(PremiumFeaturePolicy.CALL_END_CUSTOMIZATION, off))
    }

    @Test
    fun remotePlanIdsReplaceBuiltInIdsAndBlankKeepsThem() {
        val catalog = PremiumBillingCatalog.fromConfig(ReleaseRuntimeConfig(weeklyPlanId = "remote_weekly", yearlyPlanId = " "))
        assertEquals("remote_weekly", catalog.plan("weekly")?.productId)
        assertEquals("blurnotch_yearly", catalog.plan("yearly")?.productId)
    }

    @Test
    fun firstInterstitialWaitsForAdsStartFromScreen() {
        val limits = FullscreenAdLimits(interstitialEvery = 2, adsStartFromScreen = 5)
        assertFalse(FullscreenAdPolicy.isTabInterstitialDue(FullscreenAdHistory(tabSwitches = 3), limits))
        assertTrue(FullscreenAdPolicy.isTabInterstitialDue(FullscreenAdHistory(tabSwitches = 5), limits))
        assertTrue(FullscreenAdPolicy.isTabInterstitialDue(FullscreenAdHistory(tabSwitches = 2, lastInterstitialAt = 1L), limits))
    }
}
