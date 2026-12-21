package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.data.analytics.StyleAnalytics
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.premium.TryOffer
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.screens.style.StyleIslandPreview
import com.blur.notch.notificationbar.ui.screens.style.headline
import com.blur.notch.notificationbar.ui.theme.AppTheme

// Must stay true to the D-87/D-88 free-vs-Pro matrix.
private val freeIncludes = listOf(
    "The full island on every state",
    "Colour, size, corners and flat top for every island",
    "Smooth, Snappy and Calm motion",
    "Style the Music island on its own",
    "Built-in presets, including Material You, and ${com.blur.notch.notificationbar.data.premium.StyleGate.FREE_USER_PRESETS} saved looks",
)

private val proAdds = listOf(
    "Style all 10 island types separately",
    "Gradient fills, frosted glass and animated glow",
    "Bouncy and Liquid motion",
    "9 Pro presets, including seasonal, and 50 saved looks",
    "Bigger Quick Controls and compact music controls",
    "Typefaces and bolder text",
    "Meeting countdown and face-unlock scan",
    "No ads on paid plans",
)

/** Upsell shown where the user hit a Pro style feature; never inside the island itself (D-86 §4). */
@Composable
fun ContextualPaywallSheet(
    trigger: String,
    feature: Feature?,
    previewSheet: IslandStyleSheet?,
    previewState: IslandDemoState?,
    onTry: (() -> Unit)?,
    onUnlockPro: () -> Unit,
    onDismiss: () -> Unit,
    tryOffer: TryOffer = TryOffer.NONE,
    tryHours: Int = 24,
    onTryDay: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val billingGateway = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val billingStatus by billingGateway.status.collectAsState()
    var restoring by remember { mutableStateOf(false) }
    LaunchedEffect(trigger, feature) {
        StyleAnalytics.paywallViewed(context, trigger, feature?.id)
        if (feature != null) StyleAnalytics.gateHit(context, feature.id, trigger)
    }

    HideIslandWhileVisible()

    val title = when {
        feature != null -> feature.headline()
        trigger == TRIGGER_TRIAL_ENDED -> "Your 60-second try has ended"
        else -> "Unlock the full Style Studio"
    }
    val dayTry = onTryDay?.takeIf { tryOffer != TryOffer.NONE }
    val subtitle = when {
        trigger == TRIGGER_TRIAL_ENDED -> "Your island is back to your own style. Keep the look with Pro."
        onTry != null -> "Try it on your real island for 60 seconds, or keep it with Pro."
        // A7: the reward and its end are stated before the ad.
        dayTry != null && tryOffer == TryOffer.REWARDED ->
            stringResource(R.string.feature_try_rewarded_disclosure, tryHours)
        dayTry != null -> stringResource(R.string.feature_try_free_disclosure, tryHours)
        feature != null && !feature.id.startsWith("style_") && !feature.id.startsWith("preset") ->
            "Pro unlocks this and every other Pro feature."
        else -> "Pro unlocks every style control and preset."
    }

    AppSheet(
        onDismiss = onDismiss,
        title = title,
        subtitle = subtitle,
        glyph = PillGlyph.Crown,
        accent = AppTheme.colors.pro,
        actions = {
            AppDialogActions(
                primary = "Unlock Pro",
                primaryGlyph = PillGlyph.Crown,
                primaryStyle = AppButtonStyle.Pro,
                onPrimary = {
                    onDismiss()
                    onUnlockPro()
                },
                secondary = when {
                    onTry != null -> "Try it for 60 s"
                    dayTry != null && tryOffer == TryOffer.REWARDED -> stringResource(R.string.feature_try_rewarded_cta, tryHours)
                    dayTry != null -> stringResource(R.string.feature_try_free_cta, tryHours)
                    else -> null
                },
                onSecondary = (onTry ?: dayTry)?.let { tryIt -> { onDismiss(); tryIt() } },
                tertiary = "Not now",
                onTertiary = onDismiss,
            )
        },
    ) {
        if (previewSheet != null) {
            AppStage(
                modifier = Modifier.appReveal(0),
                caption = "Preview",
                targetHeight = AppTheme.size.hero,
            ) {
                StyleIslandPreview(
                    state = previewState ?: IslandDemoState.MusicCompact,
                    sheet = previewSheet,
                    description = "Preview of the locked style",
                )
            }
            Spacer(Modifier.height(AppTheme.spacing.lg))
        }

        AppText(
            text = "Free includes",
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary,
            modifier = Modifier.appReveal(1),
        )
        Spacer(Modifier.height(AppTheme.spacing.xs))
        AppCheckList(items = freeIncludes, modifier = Modifier.appReveal(1))

        Spacer(Modifier.height(AppTheme.spacing.lg))
        AppText(
            text = "Pro adds",
            style = AppTheme.typography.caption,
            color = AppTheme.colors.pro,
            modifier = Modifier.appReveal(2),
        )
        Spacer(Modifier.height(AppTheme.spacing.xs))
        AppCheckList(items = proAdds, modifier = Modifier.appReveal(2))

        Spacer(Modifier.height(AppTheme.spacing.sm))
        AppTextButton(
            text = "Restore purchases",
            onClick = {
                billingGateway.clearStatus()
                restoring = true
                billingGateway.restorePurchases()
            },
            color = AppTheme.colors.textSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        if (restoring) {
            AppText(
                text = billingStatus ?: "Checking Google Play purchases…",
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

const val TRIGGER_TRIAL_ENDED = "trial_ended"

/**
 * D-102: every locked (non-style) Pro row opens this sheet for its feature. "Try free for 24 h" is a
 * one-time grant per feature; later tries need an opt-in rewarded ad, and only while ads may show.
 */
@Composable
fun LockedFeaturePaywall(
    feature: Feature,
    surface: String,
    onUnlockPro: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val config by com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig.updates
        .collectAsState(initial = com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig.current())
    val access by com.blur.notch.notificationbar.data.premium.AdRuntime.access.collectAsState()
    val trials by com.blur.notch.notificationbar.data.premium.FeatureTrials.active.collectAsState()
    val rewardedConfig = remember(config, access) {
        com.blur.notch.notificationbar.data.premium.RewardedAdConfiguration.fromReleaseConfig(config, access.canRequestAds)
            .let { it.copy(enabled = config.adsEnabled && access.canRequestAds && it.appId.isNotBlank() && it.adUnitId.isNotBlank()) }
    }
    val hours = config.featureTryHours
    val grant: suspend () -> Unit = {
        com.blur.notch.notificationbar.data.premium.FeatureTrials.grant(feature.id, hours, free = false)
    }
    val gateway = remember(rewardedConfig, feature) {
        com.blur.notch.notificationbar.data.premium.MobileAdsRewardedPassGateway(
            context, rewardedConfig, com.blur.notch.notificationbar.data.premium.AdPlacements.FEATURE_TRY, grant
        )
    }
    androidx.compose.runtime.DisposableEffect(gateway) { onDispose { gateway.close() } }
    val offer = com.blur.notch.notificationbar.data.premium.FeatureTryPolicy.offer(
        enabled = config.featureTryEnabled,
        active = com.blur.notch.notificationbar.data.premium.FeatureTryPolicy.isActive(trials[feature.id], System.currentTimeMillis()),
        freeUsed = com.blur.notch.notificationbar.data.premium.FeatureTrials.freeTryUsed(feature.id),
        rewardedAvailable = rewardedConfig.enabled &&
            com.blur.notch.notificationbar.data.premium.AdRuntime.allows(com.blur.notch.notificationbar.data.premium.AdFormat.REWARDED),
    )
    ContextualPaywallSheet(
        trigger = "gate_$surface",
        feature = feature,
        previewSheet = null,
        previewState = null,
        onTry = null,
        onUnlockPro = onUnlockPro,
        onDismiss = onDismiss,
        tryOffer = offer,
        tryHours = hours,
        onTryDay = {
            when (offer) {
                TryOffer.FREE -> {
                    com.blur.notch.notificationbar.data.premium.FeatureTrials.grant(feature.id, hours, free = true)
                    StyleAnalytics.featureTryStarted(context, feature.id, "free")
                }
                TryOffer.REWARDED -> {
                    val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                        .filterIsInstance<android.app.Activity>().firstOrNull()
                    if (activity != null) {
                        gateway.show(activity, onRewarded = { StyleAnalytics.featureTryStarted(context, feature.id, "rewarded") })
                    }
                }
                TryOffer.NONE -> Unit
            }
        },
    )
}
