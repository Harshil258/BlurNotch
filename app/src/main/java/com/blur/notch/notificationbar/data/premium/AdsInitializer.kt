package com.blur.notch.notificationbar.data.premium

import android.content.Context
import com.blur.notch.notificationbar.BuildConfig
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The only `MobileAds.initialize` call: once, off the main thread, after consent and only for users who can see ads. */
object AdsInitializer {
    private const val READY_TIMEOUT_MILLIS = 15_000L
    private val started = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    /** Remote Config may override the manifest id; otherwise the build's id (test id unless a release property is set). */
    fun appId(config: ReleaseRuntimeConfig): String = config.mobileAdsAppId.ifBlank { BuildConfig.ADMOB_APP_ID }

    fun initializeIfAllowed(context: Context, config: ReleaseRuntimeConfig) {
        if (!AdRuntime.allowsAny() || !started.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val initConfig = InitializationConfig.Builder(appId(config))
            .setRequestConfiguration(
                RequestConfiguration.Builder().setTestDeviceIds(testDeviceIds()).build()
            )
            .build()
        scope.launch {
            runCatching {
                MobileAds.initialize(appContext, initConfig) { _ready.value = true }
            }.onFailure { started.set(false) }
        }
    }

    suspend fun awaitReady(): Boolean =
        withTimeoutOrNull(READY_TIMEOUT_MILLIS) { ready.first { it } } ?: false

    private fun testDeviceIds(): List<String> =
        if (!BuildConfig.DEBUG) emptyList()
        else BuildConfig.ADMOB_TEST_DEVICE_IDS.split(',').map(String::trim).filter(String::isNotEmpty)
}
