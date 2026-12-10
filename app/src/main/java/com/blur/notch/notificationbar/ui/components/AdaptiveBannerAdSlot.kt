package com.blur.notch.notificationbar.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.premium.AdAccessPolicy
import com.blur.notch.notificationbar.data.premium.AdFormat
import com.blur.notch.notificationbar.data.premium.AdRuntime
import com.blur.notch.notificationbar.data.premium.AdSurfacePolicy
import com.blur.notch.notificationbar.data.premium.BannerAdConfiguration
import com.blur.notch.notificationbar.data.premium.BannerAdStatus
import com.blur.notch.notificationbar.data.premium.MobileAdsBannerGateway
import com.blur.notch.notificationbar.ui.theme.AppTheme

internal const val AD_SLOT_COLLAPSE_MILLIS = 220

private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

/**
 * Premium-aware inline adaptive banner. It reserves the banner height while loading and
 * folds away (animated) only after a definitive no-fill; Pro users never get a view.
 */
@Composable
fun AdaptiveBannerAdSlot(
    configuration: BannerAdConfiguration,
    canRequestAds: Boolean,
    placement: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val access by AdRuntime.access.collectAsState()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(320)
    val adaptiveSize = remember(screenWidthDp) {
        com.google.android.libraries.ads.mobile.sdk.banner.AdSize
            .getLargeAnchoredAdaptiveBannerAdSize(context, screenWidthDp)
    }

    if (LocalInspectionMode.current || !AdAccessPolicy.allows(AdFormat.BANNER, access) || !AdSurfacePolicy.shouldShowBanner(
            adsEnabled = configuration.enabled,
            isAdFree = access.adFree,
            adUnitConfigured = configuration.adUnitId.isNotBlank(),
            canRequestAds = canRequestAds
        )
    ) return

    val gateway = remember(configuration, adaptiveSize, placement) {
        MobileAdsBannerGateway(configuration, adaptiveSize, placement)
    }
    val status by gateway.status.collectAsState()

    DisposableEffect(gateway) {
        onDispose { gateway.close() }
    }
    LaunchedEffect(gateway) {
        gateway.preload()
    }
    val failed = status is BannerAdStatus.Failed
    LaunchedEffect(failed) {
        if (failed) AdAnalytics.slotCollapsed(AdFormat.BANNER, placement)
    }

    AnimatedVisibility(
        visible = !failed && status != BannerAdStatus.Unavailable,
        enter = EnterTransition.None,
        exit = shrinkVertically(tween(AD_SLOT_COLLAPSE_MILLIS)) + fadeOut(tween(AD_SLOT_COLLAPSE_MILLIS))
    ) {
        val slotModifier = modifier.fillMaxWidth().height(adaptiveSize.height.dp)
        when (status) {
            is BannerAdStatus.Ready -> AndroidView(
                modifier = slotModifier,
                factory = { viewContext ->
                    com.google.android.libraries.ads.mobile.sdk.banner.AdView(viewContext).also { view ->
                        viewContext.findActivity()?.let { activity -> gateway.attach(view, activity) }
                    }
                }
            )

            else -> Box(
                slotModifier
                    .clip(RoundedCornerShape(AppTheme.radius.md))
                    .background(AppTheme.colors.surfaceElevated)
            )
        }
    }
}
