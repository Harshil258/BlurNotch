package com.blur.notch.notificationbar.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.libraries.ads.mobile.sdk.common.AdChoicesView
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.blur.notch.notificationbar.data.premium.AdAccessPolicy
import com.blur.notch.notificationbar.data.premium.AdFormat
import com.blur.notch.notificationbar.data.premium.AdRuntime
import com.blur.notch.notificationbar.data.premium.AdSurfacePolicy
import com.blur.notch.notificationbar.data.premium.NativeAdConfiguration
import com.blur.notch.notificationbar.data.premium.NativeAdStatus
import com.blur.notch.notificationbar.data.premium.MobileAdsNativeAdGateway
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.theme.AppTheme

private const val NATIVE_REFRESH_MILLIS = 60L * 60L * 1000L

/**
 * Native ad in the app's card language. The slot keeps the shimmer's height while loading and
 * only folds away (animated) after a definitive no-fill, so content below never jumps.
 */
@Composable
fun NativeAdCard(
    configuration: NativeAdConfiguration,
    canRequestAds: Boolean,
    placement: String,
    modifier: Modifier = Modifier,
    size: NativeAdSize = NativeAdSize.Big,
    onAdLoaded: () -> Unit = {},
    onAdFailed: (String) -> Unit = {}
) {
    val access by AdRuntime.access.collectAsState()
    if (LocalInspectionMode.current || !AdAccessPolicy.allows(AdFormat.NATIVE, access) || !AdSurfacePolicy.shouldShowNative(
            adsEnabled = configuration.enabled,
            isAdFree = access.adFree,
            adUnitConfigured = configuration.adUnitId.isNotBlank(),
            canRequestAds = canRequestAds
        )
    ) return

    val gateway = remember(configuration, placement) { MobileAdsNativeAdGateway(configuration, placement) }
    val status by gateway.status.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(gateway) {
        onDispose { gateway.close() }
    }
    LaunchedEffect(gateway) {
        gateway.preload()
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(NATIVE_REFRESH_MILLIS)
                gateway.refresh()
            }
        }
    }
    val failure = status as? NativeAdStatus.Failed
    LaunchedEffect(failure) {
        if (failure != null) {
            AdAnalytics.slotCollapsed(AdFormat.NATIVE, placement)
            onAdFailed(failure.message)
        }
    }

    AnimatedVisibility(
        visible = failure == null && status != NativeAdStatus.Unavailable,
        enter = EnterTransition.None,
        exit = shrinkVertically(tween(AD_SLOT_COLLAPSE_MILLIS)) + fadeOut(tween(AD_SLOT_COLLAPSE_MILLIS))
    ) {
        Box(modifier = modifier.fillMaxWidth().animateContentSize()) {
            when (val current = status) {
                is NativeAdStatus.Ready -> {
                    LaunchedEffect(current.ad) { onAdLoaded() }
                    val textColor = AppTheme.colors.textPrimary.toArgbCompat()
                    val secondaryColor = AppTheme.colors.textSecondary.toArgbCompat()
                    val accentColor = AppTheme.colors.accent.toArgbCompat()
                    val surfaceColor = AppTheme.colors.surfaceElevated.toArgbCompat()
                    AppCard {
                        key(current.ad) {
                            AndroidView(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = if (size == NativeAdSize.Medium) 90.dp else 220.dp),
                                factory = { viewContext ->
                                    buildNativeAdView(
                                        context = viewContext,
                                        ad = current.ad,
                                        size = size,
                                        surfaceColor = surfaceColor,
                                        textColor = textColor,
                                        secondaryColor = secondaryColor,
                                        accentColor = accentColor
                                    )
                                }
                            )
                        }
                    }
                }

                else -> NativeAdShimmer(size = size)
            }
        }
    }
}

private fun buildNativeAdView(
    context: android.content.Context,
    ad: NativeAd,
    size: NativeAdSize,
    surfaceColor: Int,
    textColor: Int,
    secondaryColor: Int,
    accentColor: Int
): NativeAdView {
    val density = context.resources.displayMetrics.density
    fun dp(value: Int): Int = (value * density).toInt()

    // The surrounding AppCard owns the surface, radius and padding; the ad view stays transparent.
    val nativeAdView = NativeAdView(context)

    val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }

    val header = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
    }
    val icon = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(dp(42), dp(42)).apply {
            marginEnd = dp(10)
        }
        scaleType = ImageView.ScaleType.CENTER_CROP
        ad.icon?.drawable?.let { setImageDrawable(it) }
        background = GradientDrawable().apply {
            setColor(surfaceColor)
            cornerRadius = dp(10).toFloat()
        }
    }
    header.addView(icon)

    val copy = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val label = TextView(context).apply {
        text = "Ad  ·  ${ad.advertiser.orEmpty().ifBlank { "Sponsored" }}"
        setTextColor(secondaryColor)
        textSize = 11f
    }
    val headline = TextView(context).apply {
        text = ad.headline.orEmpty()
        setTextColor(textColor)
        textSize = 15f
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    copy.addView(label)
    copy.addView(headline)
    header.addView(copy)

    val adChoices = AdChoicesView(context).apply {
        layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
    }
    header.addView(adChoices)
    root.addView(header)

    var mediaView: MediaView? = null
    var bodyView: TextView? = null

    if (size == NativeAdSize.Big) {
        val media = MediaView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(140)
            ).apply { topMargin = dp(8) }
            mediaContent = ad.mediaContent
        }
        root.addView(media)
        mediaView = media

        val body = TextView(context).apply {
            text = ad.body.orEmpty()
            setTextColor(secondaryColor)
            textSize = 13f
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(8), 0, dp(6))
        }
        root.addView(body)
        bodyView = body
    } else {
        // Space before CTA in Medium layout
        header.layoutParams = (header.layoutParams as LinearLayout.LayoutParams).apply {
            bottomMargin = dp(6)
        }
    }

    val callToAction = TextView(context).apply {
        text = ad.callToAction.orEmpty().ifBlank { "Learn more" }
        setTextColor(AndroidColor.WHITE)
        textSize = 14f
        gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        background = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(accentColor, blend(accentColor, AndroidColor.WHITE, 0.16f))
        ).apply { cornerRadius = dp(12).toFloat() }
        minimumHeight = dp(40)
    }
    root.addView(callToAction)

    nativeAdView.addView(
        root,
        FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT
        )
    )
    nativeAdView.headlineView = headline
    nativeAdView.bodyView = bodyView
    nativeAdView.callToActionView = callToAction
    nativeAdView.iconView = icon
    nativeAdView.adChoicesView = adChoices
    nativeAdView.registerNativeAd(ad, mediaView)
    return nativeAdView
}

private fun blend(base: Int, overlay: Int, amount: Float): Int {
    val clamped = amount.coerceIn(0f, 1f)
    fun channel(baseChannel: Int, overlayChannel: Int): Int =
        (baseChannel + (overlayChannel - baseChannel) * clamped).toInt()
    return AndroidColor.rgb(
        channel(AndroidColor.red(base), AndroidColor.red(overlay)),
        channel(AndroidColor.green(base), AndroidColor.green(overlay)),
        channel(AndroidColor.blue(base), AndroidColor.blue(overlay))
    )
}

private fun androidx.compose.ui.graphics.Color.toArgbCompat(): Int =
    android.graphics.Color.argb(
        (alpha * 255f).toInt().coerceIn(0, 255),
        (red * 255f).toInt().coerceIn(0, 255),
        (green * 255f).toInt().coerceIn(0, 255),
        (blue * 255f).toInt().coerceIn(0, 255)
    )
