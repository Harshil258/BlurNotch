package com.blur.notch.notificationbar.data.premium

import android.app.Activity
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadResult
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BannerAdConfiguration(
    val enabled: Boolean,
    val appId: String,
    val adUnitId: String
) {
    companion object {
        const val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/9214589741"

        fun fromReleaseConfig(config: ReleaseRuntimeConfig): BannerAdConfiguration {
            val appId = AdsInitializer.appId(config)
            val adUnitId = if (config.adsTestMode) TEST_BANNER_ID else config.bannerAdUnitId
            return BannerAdConfiguration(
                enabled = config.adsEnabled && appId.isNotBlank() && adUnitId.isNotBlank(),
                appId = appId,
                adUnitId = adUnitId
            )
        }
    }
}

sealed interface BannerAdStatus {
    data object Idle : BannerAdStatus
    data object Loading : BannerAdStatus
    data class Ready(val ad: BannerAd) : BannerAdStatus
    data class Failed(val message: String) : BannerAdStatus
    data object Unavailable : BannerAdStatus
}

/** Lifecycle-owned adapter for one adaptive banner slot. */
class MobileAdsBannerGateway(
    private val configuration: BannerAdConfiguration,
    private val adSize: AdSize,
    private val placement: String
) : AutoCloseable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _status = MutableStateFlow<BannerAdStatus>(
        if (configuration.enabled) BannerAdStatus.Idle else BannerAdStatus.Unavailable
    )
    val status: StateFlow<BannerAdStatus> = _status.asStateFlow()

    private var activeAd: BannerAd? = null
    private var loading = false
    private var closed = false

    fun preload() {
        if (closed || !configuration.enabled || loading || activeAd != null) return
        if (!AdRuntime.allows(AdFormat.BANNER)) {
            _status.value = BannerAdStatus.Unavailable
            return
        }
        loading = true
        _status.value = BannerAdStatus.Loading
        scope.launch {
            if (!AdsInitializer.awaitReady()) {
                loading = false
                _status.value = BannerAdStatus.Failed("Mobile Ads not initialized")
                return@launch
            }
            AdAnalytics.request(AdFormat.BANNER, placement, configuration.adUnitId)
            val result = BannerAd.load(BannerAdRequest.Builder(configuration.adUnitId, adSize).build())
            loading = false
            when (result) {
                is AdLoadResult.Success -> {
                    if (closed || !AdRuntime.allows(AdFormat.BANNER)) {
                        result.ad.destroy()
                        _status.value = BannerAdStatus.Unavailable
                        return@launch
                    }
                    result.ad.adEventCallback = object : BannerAdEventCallback {
                        override fun onAdImpression() = AdAnalytics.shown(AdFormat.BANNER, placement, configuration.adUnitId)
                        override fun onAdClicked() = AdAnalytics.click(AdFormat.BANNER, placement, configuration.adUnitId)
                        override fun onAdPaid(value: AdValue) =
                            AdAnalytics.paid(value, AdFormat.BANNER, configuration.adUnitId, placement)
                    }
                    activeAd = result.ad
                    _status.value = BannerAdStatus.Ready(result.ad)
                    AdAnalytics.loaded(AdFormat.BANNER, placement, configuration.adUnitId, result.ad.getResponseInfo())
                }

                is AdLoadResult.Failure -> {
                    _status.value = BannerAdStatus.Failed(result.error.message)
                    AdAnalytics.failedLoad(AdFormat.BANNER, placement, configuration.adUnitId, result.error.code.toString(), result.error.message)
                }
            }
        }
    }

    fun attach(adView: AdView, activity: Activity) {
        activeAd?.let { adView.registerBannerAd(it, activity) }
    }

    override fun close() {
        closed = true
        activeAd?.destroy()
        activeAd = null
        loading = false
        scope.cancel()
    }
}
