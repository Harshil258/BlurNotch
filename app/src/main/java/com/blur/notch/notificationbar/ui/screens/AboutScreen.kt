package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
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
                title = stringResource(R.string.w4s_about),
                subtitle = stringResource(R.string.w4s_app_and_device_details),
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
                    subtitle = stringResource(R.string.w4s_version_2, versionName),
                    pill = if (isPro) "Pro" else stringResource(R.string.w4s_free),
                    pillTone = if (isPro) Tone.Pro else Tone.Neutral
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                AppText(
                    text = stringResource(R.string.w4s_a_floating_island_for_alerts_and),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4s_details), modifier = Modifier.appReveal(1))
        AppListCard(modifier = Modifier.appReveal(1)) {
            AppInfoRow(
                title = stringResource(R.string.w4s_device),
                value = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
            )
            AppRowDivider()
            AppInfoRow(
                title = "Android",
                value = "${Build.VERSION.RELEASE} · API ${Build.VERSION.SDK_INT}"
            )
            AppRowDivider()
            AppInfoRow(title = stringResource(R.string.w4s_app_version), value = "$versionName ($versionCode)")
            AppRowDivider()
            AppInfoRow(title = stringResource(R.string.w4s_developer), value = stringResource(R.string.w4s_developer))
            AppRowDivider()
            AppInfoRow(
                title = stringResource(R.string.w4s_theme),
                value = if (AppTheme.isDark) stringResource(R.string.w4s_dark) else stringResource(R.string.w4s_light)
            )
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4s_support), modifier = Modifier.appReveal(2))
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppNavRow(
                title = stringResource(R.string.w4s_rate_the_app),
                subtitle = stringResource(R.string.w4s_help_us_improve_blur_notch_notification),
                glyph = PillGlyph.Star,
                onClick = onRate
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_send_feedback),
                subtitle = stringResource(R.string.w4s_share_an_idea_or_report_a),
                glyph = PillGlyph.Sparkles,
                onClick = onNavigateFeedback
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_share_blur_notch_notification_bar),
                subtitle = stringResource(R.string.w4s_invite_someone_to_try_the_island),
                glyph = PillGlyph.Link,
                onClick = onShare
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_help_and_faq),
                subtitle = stringResource(R.string.w4s_answers_to_common_questions),
                glyph = PillGlyph.Info,
                onClick = onNavigateFAQ
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_gestures_guide),
                subtitle = stringResource(R.string.w4s_learn_tap_hold_and_swipe_shortcuts_2),
                glyph = PillGlyph.Controls,
                onClick = onNavigateHelpGuide
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_analytics),
                subtitle = stringResource(R.string.w4s_share_anonymous_usage_stats_to_help),
                glyph = PillGlyph.Shield,
                checked = analyticsOptIn,
                onCheckedChange = {
                    analyticsOptIn = it
                    consentManager.setAnalyticsOptedIn(it, consentGateway.state.value)
                }
            )
            if (privacyOptionsRequired) AppRowDivider()
            if (privacyOptionsRequired) AppNavRow(
                title = stringResource(R.string.w4s_privacy_and_ads),
                subtitle = stringResource(R.string.w4s_manage_your_ad_privacy_choices),
                glyph = PillGlyph.Lock,
                onClick = {
                    (context as? android.app.Activity)?.let { act ->
                        consentGateway.showPrivacyOptions(act) { consentManager.apply(consentGateway.state.value) }
                    }
                }
            )
        }

        AppFootnote(stringResource(R.string.w4s_notifications_caller_details_and_device))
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
                        getString(R.string.w4s_try_blur_notch_notification_bar_https, packageName)
                    )
                },
                getString(R.string.w4s_share_blur_notch_notification_bar)
            )
        )
    }
}
