package com.blur.notch.notificationbar.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.BuildConfig
import com.blur.notch.notificationbar.data.premium.AdAccessPolicy
import com.blur.notch.notificationbar.data.premium.AdConsentPolicy
import com.blur.notch.notificationbar.data.premium.AdFormat
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.AdRuntime
import com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime
import com.blur.notch.notificationbar.data.premium.BannerAdConfiguration
import com.blur.notch.notificationbar.data.premium.NativeAdConfiguration
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig

/**
 * Inline banner for quiet screens, switched per placement from Remote Config. Visibility comes
 * from [AdRuntime], so screens never read premium status themselves.
 */
@Composable
fun QuietBannerPlacement(
    placement: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val access by AdRuntime.access.collectAsState()
    if (!AdAccessPolicy.allows(AdFormat.BANNER, access)) return
    val releaseConfig by remember { AppReleaseRuntimeConfig.provider(context, BuildConfig.DEBUG) }.config.collectAsState()
    if (!AdPlacements.isEnabled(placement, releaseConfig)) return
    val consent by remember { AppAdConsentRuntime.gateway(context) }.state.collectAsState()
    val configuration = remember(releaseConfig) { BannerAdConfiguration.fromReleaseConfig(releaseConfig) }
    AdaptiveBannerAdSlot(
        configuration = configuration,
        canRequestAds = AdConsentPolicy.canRequestAds(consent),
        placement = placement,
        modifier = modifier
    )
}

/** Same contract as [QuietBannerPlacement] for an in-feed native card. */
@Composable
fun QuietNativePlacement(
    placement: String,
    size: NativeAdSize,
    modifier: Modifier = Modifier,
    // ponytail: shown whenever the slot may load an ad, even if this fill fails; fine for a "Remove ads" link.
    footer: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null
) {
    // M-21 (D-142): the Features tab gets the compact adaptive banner, never a Medium native card.
    if (placement in compactBannerPlacements) {
        QuietBannerPlacement(placement = placement, modifier = modifier)
        return
    }
    val context = LocalContext.current
    val access by AdRuntime.access.collectAsState()
    if (!AdAccessPolicy.allows(AdFormat.NATIVE, access)) return
    val releaseConfig by remember { AppReleaseRuntimeConfig.provider(context, BuildConfig.DEBUG) }.config.collectAsState()
    if (!AdPlacements.isEnabled(placement, releaseConfig)) return
    val consent by remember { AppAdConsentRuntime.gateway(context) }.state.collectAsState()
    val configuration = remember(releaseConfig) { NativeAdConfiguration.fromReleaseConfig(releaseConfig) }
    androidx.compose.foundation.layout.Column(modifier) {
        NativeAdCard(
            configuration = configuration,
            canRequestAds = AdConsentPolicy.canRequestAds(consent),
            placement = placement,
            size = size
        )
        footer?.invoke(this)
    }
}

private val compactBannerPlacements = setOf(AdPlacements.LIVE_NATIVE)
