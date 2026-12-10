package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NativeAdConfiguration(
    val enabled: Boolean,
    val appId: String,
    val adUnitId: String
) {
    companion object {
        const val TEST_APP_ID = BannerAdConfiguration.TEST_APP_ID
        const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"

        fun fromReleaseConfig(config: ReleaseRuntimeConfig): NativeAdConfiguration {
            val appId = AdsInitializer.appId(config)
            val adUnitId = if (config.adsTestMode) TEST_NATIVE_ID else config.nativeAdUnitId
            return NativeAdConfiguration(
                enabled = config.adsEnabled && appId.isNotBlank() && adUnitId.isNotBlank(),
                appId = appId,
                adUnitId = adUnitId
            )
        }
    }
}

sealed interface NativeAdStatus {
    data object Idle : NativeAdStatus
    data object Loading : NativeAdStatus
    data class Ready(val ad: NativeAd) : NativeAdStatus
    data class Failed(val message: String) : NativeAdStatus
    data object Unavailable : NativeAdStatus
}

/** Lifecycle-owned native loader for one slot; it never decides placement or premium state. */
class MobileAdsNativeAdGateway(
    private val configuration: NativeAdConfiguration,
    private val placement: String
) : AutoCloseable {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _status = MutableStateFlow<NativeAdStatus>(
        if (configuration.enabled) NativeAdStatus.Idle else NativeAdStatus.Unavailable
    )
    val status: StateFlow<NativeAdStatus> = _status.asStateFlow()

    @Volatile
    private var activeAd: NativeAd? = null
    @Volatile
    private var loading = false
    @Volatile
    private var closed = false

    fun preload() {
        if (activeAd == null) load()
    }

    /** Natives go stale after an hour; the old ad stays on screen until the new one is ready. */
    fun refresh() = load()

    private fun load() {
        if (closed || !configuration.enabled || loading) return
        if (!AdRuntime.allows(AdFormat.NATIVE)) {
            _status.value = NativeAdStatus.Unavailable
            return
        }
        loading = true
        if (activeAd == null) _status.value = NativeAdStatus.Loading
        scope.launch {
            if (!AdsInitializer.awaitReady()) {
                loading = false
                if (activeAd == null) _status.value = NativeAdStatus.Failed("Mobile Ads not initialized")
                return@launch
            }
            AdAnalytics.request(AdFormat.NATIVE, placement, configuration.adUnitId)
            val request = NativeAdRequest.Builder(configuration.adUnitId, listOf(NativeAd.NativeAdType.NATIVE)).build()
            NativeAdLoader.load(request, object : NativeAdLoaderCallback {
                override fun onNativeAdLoaded(nativeAd: NativeAd) {
                    loading = false
                    if (closed || !AdRuntime.allows(AdFormat.NATIVE)) {
                        nativeAd.destroy()
                        if (activeAd == null) _status.value = NativeAdStatus.Unavailable
                        return
                    }
                    nativeAd.adEventCallback = object : NativeAdEventCallback {
                        override fun onAdImpression() = AdAnalytics.shown(AdFormat.NATIVE, placement, configuration.adUnitId)
                        override fun onAdClicked() = AdAnalytics.click(AdFormat.NATIVE, placement, configuration.adUnitId)
                        override fun onAdPaid(value: AdValue) =
                            AdAnalytics.paid(value, AdFormat.NATIVE, configuration.adUnitId, placement)
                    }
                    val previous = activeAd
                    activeAd = nativeAd
                    _status.value = NativeAdStatus.Ready(nativeAd)
                    // Destroyed after the slot has recomposed onto the new ad.
                    if (previous != null) scope.launch { delay(500); previous.destroy() }
                    AdAnalytics.loaded(AdFormat.NATIVE, placement, configuration.adUnitId, nativeAd.getResponseInfo())
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    loading = false
                    if (activeAd == null) _status.value = NativeAdStatus.Failed(adError.message)
                    AdAnalytics.failedLoad(AdFormat.NATIVE, placement, configuration.adUnitId, adError.code.toString(), adError.message)
                }
            })
        }
    }

    override fun close() {
        closed = true
        activeAd?.destroy()
        activeAd = null
        loading = false
        scope.cancel()
    }
}
