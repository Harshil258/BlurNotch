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
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RewardedAdConfiguration(
    val enabled: Boolean,
    val appId: String,
    val adUnitId: String,
    val passHours: Int = RewardedPassPolicy.DEFAULT_HOURS
) {
    companion object {
        const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

        fun disabled(): RewardedAdConfiguration = RewardedAdConfiguration(
            enabled = false,
            appId = "",
            adUnitId = ""
        )

        /** Debug-only Google test placement; release builds stay opt-in. */
        fun forBuild(isDebug: Boolean): RewardedAdConfiguration = if (isDebug) {
            RewardedAdConfiguration(
                enabled = true,
                appId = TEST_APP_ID,
                adUnitId = TEST_REWARDED_ID
            )
        } else {
            disabled()
        }

        fun fromReleaseConfig(
            config: ReleaseRuntimeConfig,
            canRequestAds: Boolean = true
        ): RewardedAdConfiguration {
            val appId = AdsInitializer.appId(config)
            val adUnitId = if (config.adsTestMode) TEST_REWARDED_ID else config.rewardedAdUnitId
            return RewardedAdConfiguration(
                enabled = config.adsEnabled && config.rewardedPassEnabled && canRequestAds &&
                    appId.isNotBlank() && adUnitId.isNotBlank(),
                appId = appId,
                adUnitId = adUnitId,
                passHours = config.rewardedPassHours.coerceIn(1, 168)
            )
        }
    }
}

/**
 * Opt-in rewarded pass. Pro time is granted only from the SDK reward callback, through
 * [RewardedAccessManager], so a pass never makes the user ad-free (paid-only, D-60).
 */
class MobileAdsRewardedPassGateway(
    context: Context,
    private val configuration: RewardedAdConfiguration,
    private val placement: String = AdPlacements.REWARDED_PASS,
    // D-102: a feature try grants only that feature; null keeps the legacy Pro-days pass.
    private val grant: (suspend () -> Unit)? = null
) : RewardedPassGateway {
    private val appContext = context.applicationContext
    private val preferences = AuroraPreferences(appContext)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _status = MutableStateFlow<String?>(null)
    override val status: StateFlow<String?> = _status.asStateFlow()

    override fun show(activity: Activity): RewardedPassResult = show(activity, {}, {}, {})

    fun show(
        activity: Activity,
        onRewarded: () -> Unit = {},
        onDismissed: () -> Unit = {},
        onFailed: (String) -> Unit = {}
    ): RewardedPassResult {
        val skip = if (!configuration.enabled) AdSkipReason.FLAG_OFF
        else AdRuntime.skipReason(AdFormat.REWARDED) ?: FullscreenAdCoordinator.rewardedSkipReason()
        val unavailable = when {
            skip == AdSkipReason.AD_FREE -> "Rewarded passes are included with an active paid membership."
            skip == AdSkipReason.CAP_DAILY -> "You've watched today's rewarded ads. Try again tomorrow."
            skip != null -> "Rewarded passes are not available right now."
            activity.isFinishing || activity.isDestroyed -> "Rewarded passes require an active app screen."
            else -> null
        }
        if (unavailable != null) {
            skip?.let { AdAnalytics.showSkipped(AdFormat.REWARDED, placement, it) }
            onFailed(unavailable)
            return RewardedPassResult.Unavailable(unavailable)
        }
        AdPreloadManager.pollRewarded()?.let { ad ->
            showLoadedAd(activity, ad, onRewarded, onDismissed, onFailed)
            return RewardedPassResult.Started("Opening rewarded ad…")
        }
        // The person asked for this ad, so a cold load is fine when the preloader is empty.
        scope.launch {
            if (!AdsInitializer.awaitReady()) {
                AdAnalytics.showSkipped(AdFormat.REWARDED, placement, AdSkipReason.NOT_READY)
                fail("Rewarded ad could not be loaded.", onFailed)
                return@launch
            }
            AdAnalytics.request(AdFormat.REWARDED, placement, configuration.adUnitId)
            RewardedAd.load(
                AdRequest.Builder(configuration.adUnitId).build(),
                object : AdLoadCallback<RewardedAd> {
                    override fun onAdLoaded(ad: RewardedAd) {
                        AdAnalytics.loaded(AdFormat.REWARDED, placement, configuration.adUnitId, ad.getResponseInfo())
                        mainHandler.post {
                            if (AdRuntime.allows(AdFormat.REWARDED) && !activity.isFinishing && !activity.isDestroyed) {
                                showLoadedAd(activity, ad, onRewarded, onDismissed, onFailed)
                            } else {
                                ad.destroy()
                            }
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        AdAnalytics.failedLoad(AdFormat.REWARDED, placement, configuration.adUnitId, adError.code.toString(), adError.message)
                        fail(adError.message.ifBlank { "Rewarded ad could not be loaded." }, onFailed)
                    }
                }
            )
        }
        return RewardedPassResult.Started("Preparing a rewarded pass…")
    }

    // The sheet closes before its ad opens. Cancelling here lost the reward of an ad already watched.
    override fun close() = Unit

    private fun showLoadedAd(
        activity: Activity,
        ad: RewardedAd,
        onRewarded: () -> Unit,
        onDismissed: () -> Unit,
        onFailed: (String) -> Unit
    ) {
        if (!FullscreenAdCoordinator.tryAcquire(this)) {
            ad.destroy()
            fail("Another ad is already open.", onFailed)
            return
        }
        var rewardGranted = false
        val unitId = AdPreloadManager.unitId(AdFormat.REWARDED).ifBlank { configuration.adUnitId }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                AdAnalytics.shown(AdFormat.REWARDED, placement, unitId, ad.getResponseInfo())
                AdAnalytics.rewardStarted(AdFormat.REWARDED, placement)
            }
            override fun onAdClicked() = AdAnalytics.click(AdFormat.REWARDED, placement, unitId)
            override fun onAdPaid(value: AdValue) = AdAnalytics.paid(value, AdFormat.REWARDED, unitId, placement)

            override fun onAdDismissedFullScreenContent() {
                AdAnalytics.dismissed(AdFormat.REWARDED, placement, unitId)
                if (!rewardGranted) AdAnalytics.rewardAbandoned(AdFormat.REWARDED, placement)
                mainHandler.post {
                    FullscreenAdCoordinator.release(this@MobileAdsRewardedPassGateway)
                    if (!rewardGranted) _status.value = "Rewarded ad dismissed."
                    onDismissed()
                }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                AdAnalytics.failedShow(AdFormat.REWARDED, placement, unitId, fullScreenContentError.code.toString(), fullScreenContentError.message)
                mainHandler.post { FullscreenAdCoordinator.release(this@MobileAdsRewardedPassGateway) }
                fail(fullScreenContentError.message.ifBlank { "Rewarded ad could not be shown." }, onFailed)
            }
        }
        FullscreenAdCoordinator.recordShown(AdFormat.REWARDED)
        ad.show(activity) { reward: RewardItem ->
            if (rewardGranted) return@show
            rewardGranted = true
            AdAnalytics.rewardEarned(AdFormat.REWARDED, placement, reward.type)
            scope.launch {
                val customGrant = grant
                if (customGrant != null) {
                    customGrant()
                    mainHandler.post(onRewarded)
                    return@launch
                }
                RewardedAccessManager(appContext, preferences)
                    .recordAdReward(daysToAdd = RewardedPassPolicy.rewardDays(configuration.passHours))
                val label = RewardedPassPolicy.durationLabel(configuration.passHours)
                mainHandler.post {
                    _status.value = "Rewarded pass active for $label."
                    onRewarded()
                }
            }
        }
    }

    private fun fail(message: String, onFailed: (String) -> Unit) {
        mainHandler.post {
            _status.value = message
            onFailed(message)
        }
    }
}
