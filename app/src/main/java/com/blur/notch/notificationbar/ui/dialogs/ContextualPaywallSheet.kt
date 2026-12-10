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
    "4 built-in presets and 3 saved looks",
)

private val proAdds = listOf(
    "Style all 10 island types separately",
    "Gradient fills, frosted glass and animated glow",
    "Bouncy and Liquid motion",
    "8 Pro presets, including seasonal, and 50 saved looks",
    "Bigger Quick Controls and compact music controls",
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
    val subtitle = when {
        trigger == TRIGGER_TRIAL_ENDED -> "Your island is back to your own style. Keep the look with Pro."
        onTry != null -> "Try it on your real island for 60 seconds, or keep it with Pro."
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
                secondary = if (onTry != null) "Try it for 60 s" else null,
                onSecondary = onTry?.let { tryIt -> { onDismiss(); tryIt() } },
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
