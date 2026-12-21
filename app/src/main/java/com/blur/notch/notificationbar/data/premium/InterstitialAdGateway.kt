package com.blur.notch.notificationbar.data.premium

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.analytics.AdSkipReason
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback

data class InterstitialAdConfiguration(
    val enabled: Boolean,
    val appId: String,
    val adUnitId: String
) {
    companion object {
        const val TEST_APP_ID = BannerAdConfiguration.TEST_APP_ID
        const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"

        fun fromReleaseConfig(config: ReleaseRuntimeConfig, canRequestAds: Boolean): InterstitialAdConfiguration {
            val appId = AdsInitializer.appId(config)
            val adUnitId = if (config.adsTestMode) TEST_INTERSTITIAL_ID else config.interstitialAdUnitId
            return InterstitialAdConfiguration(
                enabled = config.adsEnabled && canRequestAds && appId.isNotBlank() && adUnitId.isNotBlank(),
                appId = appId,
                adUnitId = adUnitId
            )
        }
    }
}

/** Shows a preloaded interstitial when the coordinator allows it; a missing ad never blocks navigation. */
object InterstitialAds {
    private val mainHandler = Handler(Looper.getMainLooper())

    /** Tab switches count toward the every-N rule; a settings exit only uses the shared budget. */
    fun showIfEligible(
        activity: Activity,
        placement: String,
        placementEnabled: Boolean,
        countTabSwitches: Boolean,
        afterTask: Boolean = false
    ): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        if (countTabSwitches && !FullscreenAdCoordinator.isTabInterstitialDue()) return false
        if (afterTask && !FullscreenAdCoordinator.isTaskInterstitialDue()) return false
        val format = AdFormat.INTERSTITIAL
        val reason = if (!placementEnabled) AdSkipReason.FLAG_OFF
        else AdRuntime.skipReason(format) ?: FullscreenAdCoordinator.interstitialSkipReason()
        if (reason != null) return skip(placement, reason, countTabSwitches)
        if (!FullscreenAdCoordinator.tryAcquire(this)) return skip(placement, AdSkipReason.NOT_READY, countTabSwitches)
        val ad = AdPreloadManager.pollInterstitial()
        if (ad == null) {
            FullscreenAdCoordinator.release(this)
            return skip(placement, AdSkipReason.NOT_READY, countTabSwitches)
        }
        val unitId = AdPreloadManager.unitId(format)
        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdShowedFullScreenContent() = AdAnalytics.shown(format, placement, unitId, ad.getResponseInfo())
            override fun onAdClicked() = AdAnalytics.click(format, placement, unitId)
            override fun onAdPaid(value: AdValue) = AdAnalytics.paid(value, format, unitId, placement)
            override fun onAdDismissedFullScreenContent() {
                AdAnalytics.dismissed(format, placement, unitId)
                finish()
            }
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                AdAnalytics.failedShow(format, placement, unitId, fullScreenContentError.code.toString(), fullScreenContentError.message)
                finish()
            }
            private fun finish() {
                mainHandler.post { FullscreenAdCoordinator.release(this@InterstitialAds) }
            }
        }
        FullscreenAdCoordinator.recordShown(format)
        runCatching { ad.show(activity) }.onFailure { FullscreenAdCoordinator.release(this) }
        return true
    }

    private fun skip(placement: String, reason: AdSkipReason, countTabSwitches: Boolean): Boolean {
        AdAnalytics.showSkipped(AdFormat.INTERSTITIAL, placement, reason)
        // Structural reasons won't clear on the next tab, so log them once per N switches, not every switch.
        if (countTabSwitches && reason in structuralReasons) FullscreenAdCoordinator.resetTabSwitches()
        return false
    }

    private val structuralReasons = setOf(AdSkipReason.FLAG_OFF, AdSkipReason.CONSENT, AdSkipReason.AD_FREE)
}
