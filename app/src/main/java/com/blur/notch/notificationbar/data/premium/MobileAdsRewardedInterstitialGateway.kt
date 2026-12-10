package com.blur.notch.notificationbar.data.premium

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.analytics.AdSkipReason
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAdEventCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

data class RewardedInterstitialConfiguration(
    val enabled: Boolean,
    val appId: String,
    val adUnitId: String
) {
    companion object {
        const val TEST_AD_UNIT_ID = "ca-app-pub-3940256099942544/5354046379"

        fun fromReleaseConfig(
            config: ReleaseRuntimeConfig,
            canRequestAds: Boolean
        ): RewardedInterstitialConfiguration {
            val appId = AdsInitializer.appId(config)
            val adUnitId = if (config.adsTestMode) TEST_AD_UNIT_ID else config.rewardedInterstitialAdUnitId
            return RewardedInterstitialConfiguration(
                enabled = config.adsEnabled && config.premiumRewardedAccessEnabled &&
                    canRequestAds && appId.isNotBlank() && adUnitId.isNotBlank(),
                appId = appId,
                adUnitId = adUnitId
            )
        }
    }
}

/**
 * Optional rewarded interstitial. Callers show an intro with a skip action before [show].
 * The reward is one extra Pro day; paid ad-free members never see the entry point.
 */
class MobileAdsRewardedInterstitialGateway(
    context: Context,
    private val configuration: RewardedInterstitialConfiguration
) : AutoCloseable {
    private val appContext = context.applicationContext
    private val preferences = AuroraPreferences(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val placement = AdPlacements.REWARDED_INTERSTITIAL_BONUS

    fun show(activity: Activity, onReward: () -> Unit, onFinished: () -> Unit) {
        val skip = if (!configuration.enabled) AdSkipReason.FLAG_OFF
        else AdRuntime.skipReason(AdFormat.REWARDED_INTERSTITIAL) ?: FullscreenAdCoordinator.rewardedSkipReason()
        if (skip != null || activity.isFinishing || activity.isDestroyed) {
            skip?.let { AdAnalytics.showSkipped(AdFormat.REWARDED_INTERSTITIAL, placement, it) }
            onFinished()
            return
        }
        AdPreloadManager.pollRewardedInterstitial()?.let {
            showLoadedAd(activity, it, onReward, onFinished)
            return
        }
        scope.launch {
            if (!AdsInitializer.awaitReady()) {
                AdAnalytics.showSkipped(AdFormat.REWARDED_INTERSTITIAL, placement, AdSkipReason.NOT_READY)
                onFinished()
                return@launch
            }
            AdAnalytics.request(AdFormat.REWARDED_INTERSTITIAL, placement, configuration.adUnitId)
            RewardedInterstitialAd.load(
                AdRequest.Builder(configuration.adUnitId).build(),
                object : AdLoadCallback<RewardedInterstitialAd> {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        AdAnalytics.loaded(AdFormat.REWARDED_INTERSTITIAL, placement, configuration.adUnitId, ad.getResponseInfo())
                        mainHandler.post {
                            if (AdRuntime.allows(AdFormat.REWARDED_INTERSTITIAL) && !activity.isFinishing && !activity.isDestroyed) {
                                showLoadedAd(activity, ad, onReward, onFinished)
                            } else {
                                ad.destroy()
                                onFinished()
                            }
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        AdAnalytics.failedLoad(AdFormat.REWARDED_INTERSTITIAL, placement, configuration.adUnitId, adError.code.toString(), adError.message)
                        mainHandler.post(onFinished)
                    }
                }
            )
        }
    }

    private fun showLoadedAd(
        activity: Activity,
        ad: RewardedInterstitialAd,
        onReward: () -> Unit,
        onFinished: () -> Unit
    ) {
        if (!FullscreenAdCoordinator.tryAcquire(this)) {
            ad.destroy()
            onFinished()
            return
        }
        val unitId = AdPreloadManager.unitId(AdFormat.REWARDED_INTERSTITIAL).ifBlank { configuration.adUnitId }
        var rewarded = false
        ad.adEventCallback = object : RewardedInterstitialAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                AdAnalytics.shown(AdFormat.REWARDED_INTERSTITIAL, placement, unitId, ad.getResponseInfo())
                AdAnalytics.rewardStarted(AdFormat.REWARDED_INTERSTITIAL, placement)
            }
            override fun onAdClicked() = AdAnalytics.click(AdFormat.REWARDED_INTERSTITIAL, placement, unitId)
            override fun onAdPaid(value: AdValue) =
                AdAnalytics.paid(value, AdFormat.REWARDED_INTERSTITIAL, unitId, placement)

            override fun onAdDismissedFullScreenContent() {
                AdAnalytics.dismissed(AdFormat.REWARDED_INTERSTITIAL, placement, unitId)
                if (!rewarded) AdAnalytics.rewardAbandoned(AdFormat.REWARDED_INTERSTITIAL, placement)
                finish()
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                AdAnalytics.failedShow(AdFormat.REWARDED_INTERSTITIAL, placement, unitId, fullScreenContentError.code.toString(), fullScreenContentError.message)
                finish()
            }

            private fun finish() {
                mainHandler.post {
                    FullscreenAdCoordinator.release(this@MobileAdsRewardedInterstitialGateway)
                    onFinished()
                }
            }
        }
        FullscreenAdCoordinator.recordShown(AdFormat.REWARDED_INTERSTITIAL)
        ad.show(activity) { reward: RewardItem ->
            if (rewarded || !AdRuntime.allows(AdFormat.REWARDED_INTERSTITIAL)) return@show
            rewarded = true
            AdAnalytics.rewardEarned(AdFormat.REWARDED_INTERSTITIAL, placement, reward.type)
            scope.launch {
                RewardedAccessManager(appContext, preferences)
                    .recordAdReward(daysToAdd = com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig.current().premiumRewardDaysPerAd)
                onReward()
            }
        }
    }

    override fun close() {
        scope.cancel()
    }
}
