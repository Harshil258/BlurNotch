package com.blur.notch.notificationbar.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import com.blur.notch.notificationbar.data.analytics.AnalyticsConsentManager
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.dialogs.FeedbackDialog
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppInfoRow
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppHero
import com.blur.notch.notificationbar.ui.kit.AppHeroText
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.Tone

/**
 * App-owned About surface inspired by the reference diagnostics screen.
 * It deliberately exposes facts from the running device rather than static
 * marketing copy, while keeping the visual language inside our shared kit.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onRate: () -> Unit = {},
    onShare: () -> Unit = {},
    onNavigateFeedback: () -> Unit = {},
    onNavigateFAQ: () -> Unit = {},
    onNavigateHelpGuide: () -> Unit = {},
    onNavigateGiveUsTreat: () -> Unit = {}
) {
    val context = LocalContext.current
    val preferences = remember { AuroraPreferences(context) }
    val isPro by preferences.isProActive.collectAsState(initial = false)
    var showFeedback by remember { mutableStateOf(false) }
    val consentGateway = remember { com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime.gateway(context) }
    val consent by consentGateway.state.collectAsState()
    val consentManager = remember { AnalyticsConsentManager(context) }
    var analyticsOptIn by remember { mutableStateOf(consentManager.isAnalyticsOptedIn()) }
    val privacyOptionsRequired = com.blur.notch.notificationbar.data.premium.AdConsentPolicy.isPrivacyOptionsRequired(consent)
    val packageInfo = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    val versionName = packageInfo?.versionName ?: "—"
    val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        packageInfo?.longVersionCode?.toString() ?: "—"
    } else {
        @Suppress("DEPRECATION")
        packageInfo?.versionCode?.toString() ?: "—"
    }

    AppScreen(
        topBar = {
            AppTopBar(
                title = "About",
                subtitle = "App and device details",
                onBack = onBack
            )
        }
    ) {

        val appIcon = remember(context) {
            context.packageManager.getApplicationIcon(context.packageName).toBitmap().asImageBitmap()
        }
        AppListCard(modifier = Modifier.appReveal(0)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppTheme.spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AppHero(glow = AppTheme.colors.accent) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = "Blur notch notification bar",
                        modifier = Modifier.size(AppTheme.size.heroArt).clip(RoundedCornerShape(AppTheme.radius.lg))
                    )
                }
                AppHeroText(
                    title = "Blur notch notification bar",
                    subtitle = "Version $versionName",
                    pill = if (isPro) "Pro" else "Free",
                    pillTone = if (isPro) Tone.Pro else Tone.Neutral
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(
                    text = "A floating island for alerts and controls.",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        AppSectionSpacer()
        AppSectionTitle("Details", modifier = Modifier.appReveal(1))
        AppListCard(modifier = Modifier.appReveal(1)) {
            AppInfoRow(
                title = "Device",
                value = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
            )
            AppRowDivider()
            AppInfoRow(
                title = "Android",
                value = "${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}"
            )
            AppRowDivider()
            AppInfoRow(title = "App version", value = "$versionName ($versionCode)")
            AppRowDivider()
            AppInfoRow(title = "Developer", value = "Developer")
            AppRowDivider()
            AppInfoRow(
                title = "Theme",
                value = if (AppTheme.isDark) "Dark" else "Light"
            )
        }

        AppSectionSpacer()
        AppSectionTitle("Support", modifier = Modifier.appReveal(2))
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppNavRow(
                title = "Rate the app",
                subtitle = "Help us improve Blur notch notification bar",
                glyph = PillGlyph.Star,
                onClick = onRate
            )
            AppRowDivider()
            AppNavRow(
                title = "Send feedback",
                subtitle = "Share an idea or report a problem",
                glyph = PillGlyph.Sparkles,
                onClick = onNavigateFeedback
            )
            AppRowDivider()
            AppNavRow(
                title = "Share Blur notch notification bar",
                subtitle = "Invite someone to try the island",
                glyph = PillGlyph.Link,
                onClick = onShare
            )
            AppRowDivider()
            AppNavRow(
                title = "Help and FAQ",
                subtitle = "Answers to common questions",
                glyph = PillGlyph.Info,
                onClick = onNavigateFAQ
            )
            AppRowDivider()
            AppNavRow(
                title = "Gestures guide",
                subtitle = "Learn tap, hold and swipe shortcuts",
                glyph = PillGlyph.Controls,
                onClick = onNavigateHelpGuide
            )
            AppRowDivider()
            AppToggleRow(
                title = "Analytics",
                subtitle = "Share anonymous usage stats to help improve the app",
                glyph = PillGlyph.Shield,
                checked = analyticsOptIn,
                onCheckedChange = {
                    analyticsOptIn = it
                    consentManager.setAnalyticsOptedIn(it, consentGateway.state.value)
                }
            )
            if (privacyOptionsRequired) AppRowDivider()
            if (privacyOptionsRequired) AppNavRow(
                title = "Privacy and ads",
                subtitle = "Manage your ad privacy choices",
                glyph = PillGlyph.Lock,
                onClick = {
                    (context as? android.app.Activity)?.let { act ->
                        consentGateway.showPrivacyOptions(act) { consentManager.apply(consentGateway.state.value) }
                    }
                }
            )
        }

        AppFootnote("Notifications, caller details, and device signals stay on this device unless you explicitly use a platform share or feedback action.")
        com.blur.notch.notificationbar.ui.components.QuietBannerPlacement(
            placement = com.blur.notch.notificationbar.data.premium.AdPlacements.ABOUT_BANNER
        )
    }

    if (showFeedback) {
        FeedbackDialog(onDismiss = { showFeedback = false })
    }
}

fun Context.shareAuroraApp() {
    runCatching {
        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Blur notch notification bar")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Try Blur notch notification bar: https://play.google.com/store/apps/details?id=$packageName"
                    )
                },
                "Share Blur notch notification bar"
            )
        )
    }
}
