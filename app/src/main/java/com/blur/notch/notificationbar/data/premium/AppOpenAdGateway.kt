package com.blur.notch.notificationbar.data.premium

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.analytics.AdSkipReason
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError

data class AppOpenAdConfiguration(
    val enabled: Boolean,
    val appId: String,
    val adUnitId: String
) {
    companion object {
        const val TEST_APP_ID = BannerAdConfiguration.TEST_APP_ID
        const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

        fun fromReleaseConfig(config: ReleaseRuntimeConfig, canRequestAds: Boolean): AppOpenAdConfiguration {
            val appId = AdsInitializer.appId(config)
            val adUnitId = if (config.adsTestMode) TEST_APP_OPEN_ID else config.appOpenAdUnitId
            return AppOpenAdConfiguration(
                enabled = config.adsEnabled && config.resumeAdEnabled && canRequestAds &&
                    appId.isNotBlank() && adUnitId.isNotBlank(),
                appId = appId,
                adUnitId = adUnitId
            )
        }
    }
}

/** Warm-resume app-open ad from the preloader (which also drops ads past the 4 h expiry). */
object AppOpenAds {
    private val mainHandler = Handler(Looper.getMainLooper())

    fun showIfEligible(activity: Activity, isBlocked: Boolean, backgroundMillis: Long, placementEnabled: Boolean) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (!FullscreenAdCoordinator.isAppOpenOpportunity(backgroundMillis)) return
        val format = AdFormat.APP_OPEN
        val placement = AdPlacements.APP_OPEN
        val reason = when {
            !placementEnabled -> AdSkipReason.FLAG_OFF
            else -> AdRuntime.skipReason(format)
                ?: (if (isBlocked) AdSkipReason.BLOCKED_SCREEN else null)
                ?: FullscreenAdCoordinator.appOpenSkipReason()
        }
        if (reason != null) {
            AdAnalytics.showSkipped(format, placement, reason)
            return
        }
        if (!FullscreenAdCoordinator.tryAcquire(this)) {
            AdAnalytics.showSkipped(format, placement, AdSkipReason.NOT_READY)
            return
        }
        val ad = AdPreloadManager.pollAppOpen()
        if (ad == null) {
            FullscreenAdCoordinator.release(this)
            AdAnalytics.showSkipped(format, placement, AdSkipReason.NOT_READY)
            return
        }
        val unitId = AdPreloadManager.unitId(format)
        ad.adEventCallback = object : AppOpenAdEventCallback {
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
                mainHandler.post { FullscreenAdCoordinator.release(this@AppOpenAds) }
            }
        }
        FullscreenAdCoordinator.recordShown(format)
        runCatching { ad.show(activity) }.onFailure { FullscreenAdCoordinator.release(this) }
    }
}
