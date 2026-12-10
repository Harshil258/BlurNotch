package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdPreloader
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdPreloader
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdPreloader
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAdPreloader

/**
 * Next-Gen preloaders for the full-screen formats, buffer 1 each (4 of the SDK's 6-ad cap).
 * Started after [AdsInitializer] is ready, destroyed the moment [AdRuntime] stops allowing ads.
 */
object AdPreloadManager {
    private const val INTERSTITIAL = "interstitial"
    private const val APP_OPEN = "app_open"
    private const val REWARDED = "rewarded"
    private const val REWARDED_INTERSTITIAL = "rewarded_interstitial"
    private const val BUFFER_SIZE = 1

    private val activeUnits = mutableMapOf<String, String>()

    @Synchronized
    fun sync(config: ReleaseRuntimeConfig) {
        if (!AdsInitializer.ready.value) return
        if (!AdRuntime.allowsAny()) {
            stopAll()
            return
        }
        val interstitial = InterstitialAdConfiguration.fromReleaseConfig(config, canRequestAds = true)
        update(
            INTERSTITIAL, AdFormat.INTERSTITIAL,
            interstitial.adUnitId.takeIf {
                interstitial.enabled && (AdPlacements.isEnabled(AdPlacements.TAB_INTERSTITIAL, config) ||
                    AdPlacements.isEnabled(AdPlacements.SETTINGS_EXIT_INTERSTITIAL, config))
            }
        )
        val appOpen = AppOpenAdConfiguration.fromReleaseConfig(config, canRequestAds = true)
        update(APP_OPEN, AdFormat.APP_OPEN, appOpen.adUnitId.takeIf { appOpen.enabled })
        val rewarded = RewardedAdConfiguration.fromReleaseConfig(config, canRequestAds = true)
        update(REWARDED, AdFormat.REWARDED, rewarded.adUnitId.takeIf { rewarded.enabled })
        val bonus = RewardedInterstitialConfiguration.fromReleaseConfig(config, canRequestAds = true)
        update(REWARDED_INTERSTITIAL, AdFormat.REWARDED_INTERSTITIAL, bonus.adUnitId.takeIf { bonus.enabled })
    }

    @Synchronized
    fun stopAll() {
        if (activeUnits.isEmpty()) return
        InterstitialAdPreloader.destroyAll()
        AppOpenAdPreloader.destroyAll()
        RewardedAdPreloader.destroyAll()
        RewardedInterstitialAdPreloader.destroyAll()
        activeUnits.clear()
    }

    @Synchronized
    fun unitId(format: AdFormat): String = activeUnits[preloadId(format)].orEmpty()

    @Synchronized
    fun pollInterstitial(): InterstitialAd? =
        if (canPoll(AdFormat.INTERSTITIAL)) InterstitialAdPreloader.pollAd(INTERSTITIAL) else null

    @Synchronized
    fun pollAppOpen(): AppOpenAd? =
        if (canPoll(AdFormat.APP_OPEN)) AppOpenAdPreloader.pollAd(APP_OPEN) else null

    @Synchronized
    fun pollRewarded(): RewardedAd? =
        if (canPoll(AdFormat.REWARDED)) RewardedAdPreloader.pollAd(REWARDED) else null

    @Synchronized
    fun pollRewardedInterstitial(): RewardedInterstitialAd? =
        if (canPoll(AdFormat.REWARDED_INTERSTITIAL)) RewardedInterstitialAdPreloader.pollAd(REWARDED_INTERSTITIAL) else null

    private fun canPoll(format: AdFormat): Boolean = AdRuntime.allows(format) && preloadId(format) in activeUnits

    private fun update(id: String, format: AdFormat, unitId: String?) {
        val wanted = unitId?.takeIf { it.isNotBlank() && AdRuntime.allows(format) }
        val current = activeUnits[id]
        if (current == wanted) return
        if (current != null) {
            destroy(format, id)
            activeUnits.remove(id)
        }
        if (wanted == null) return
        val configuration = PreloadConfiguration(AdRequest.Builder(wanted).build(), BUFFER_SIZE)
        val callback = TelemetryCallback(format, wanted)
        val started = when (format) {
            AdFormat.INTERSTITIAL -> InterstitialAdPreloader.start(id, configuration, callback)
            AdFormat.APP_OPEN -> AppOpenAdPreloader.start(id, configuration, callback)
            AdFormat.REWARDED -> RewardedAdPreloader.start(id, configuration, callback)
            AdFormat.REWARDED_INTERSTITIAL -> RewardedInterstitialAdPreloader.start(id, configuration, callback)
            AdFormat.BANNER, AdFormat.NATIVE -> false
        }
        if (started) {
            activeUnits[id] = wanted
            AdAnalytics.request(format, id, wanted)
        }
    }

    private fun destroy(format: AdFormat, id: String) {
        when (format) {
            AdFormat.INTERSTITIAL -> InterstitialAdPreloader.destroy(id)
            AdFormat.APP_OPEN -> AppOpenAdPreloader.destroy(id)
            AdFormat.REWARDED -> RewardedAdPreloader.destroy(id)
            AdFormat.REWARDED_INTERSTITIAL -> RewardedInterstitialAdPreloader.destroy(id)
            AdFormat.BANNER, AdFormat.NATIVE -> Unit
        }
    }

    private fun preloadId(format: AdFormat): String = when (format) {
        AdFormat.INTERSTITIAL -> INTERSTITIAL
        AdFormat.APP_OPEN -> APP_OPEN
        AdFormat.REWARDED -> REWARDED
        AdFormat.REWARDED_INTERSTITIAL -> REWARDED_INTERSTITIAL
        AdFormat.BANNER, AdFormat.NATIVE -> ""
    }

    // Telemetry only: the SDK forbids start/poll/destroy from inside these callbacks.
    private class TelemetryCallback(private val format: AdFormat, private val unitId: String) : PreloadCallback {
        override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo) =
            AdAnalytics.loaded(format, preloadId, unitId, responseInfo)

        override fun onAdFailedToPreload(preloadId: String, adError: LoadAdError) =
            AdAnalytics.failedLoad(format, preloadId, unitId, adError.code.toString(), adError.message)
    }
}
