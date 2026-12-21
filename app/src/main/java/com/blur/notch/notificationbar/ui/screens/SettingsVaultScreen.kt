package com.blur.notch.notificationbar.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.blur.notch.notificationbar.data.model.AppLanguages
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.AdConsentPolicy
import com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.EntitlementSource
import com.blur.notch.notificationbar.data.premium.AdFreePolicy
import com.blur.notch.notificationbar.data.premium.NativeAdConfiguration
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.premium.PremiumAccessResult
import com.blur.notch.notificationbar.data.premium.RewardedAdConfiguration
import com.blur.notch.notificationbar.data.premium.RewardedPassPolicy
import com.blur.notch.notificationbar.data.release.AppAnalytics
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.release.ReleaseConfigRefreshPolicy
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.NativeAdCard
import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.RemoveAdsInlineCta
import com.blur.notch.notificationbar.ui.dialogs.AdRewardDialog
import com.blur.notch.notificationbar.ui.dialogs.FeedbackDialog
import com.blur.notch.notificationbar.ui.dialogs.LegalDocumentDialog
import com.blur.notch.notificationbar.ui.dialogs.NoInternetDialog
import com.blur.notch.notificationbar.ui.dialogs.ProPaywallSheet
import com.blur.notch.notificationbar.ui.dialogs.RatingDialog
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppInfoRow
import com.blur.notch.notificationbar.ui.kit.AppLargeTitle
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.platform.openExternalUrl
import com.blur.notch.notificationbar.ui.platform.openPlayStore
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.AppThemeMode
import kotlinx.coroutines.launch

/**
 * Settings tab — global preferences, membership, display behavior,
 * permissions & privacy, and support. Feature-specific configurations live in Features.
 */
@Composable
fun SettingsVaultScreen(
    onNavigatePermissions: () -> Unit = {},
    onNavigateLanguage: () -> Unit = {},
    onNavigateTheme: () -> Unit = {},
    onNavigateGallery: () -> Unit = {},
    onNavigateAbout: () -> Unit = {},
    onNavigatePremium: () -> Unit = {},
    onNavigateFeedback: () -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onNavigateHideInApps: () -> Unit = {},
    onNavigateBatteryOptimization: () -> Unit = {},
    onNavigateOtherNotch: () -> Unit = {},
    onNavigateFAQ: () -> Unit = {},
    onNavigateHelpGuide: () -> Unit = {},
    onNavigateGiveUsTreat: () -> Unit = {},
    onNavigateReferralProgram: () -> Unit = {},
    openPremiumOnLaunch: Boolean = false,
    openRewardedPassOnLaunch: Boolean = false,
    onRewardedPassConsumed: () -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.System,
    onThemeModeChange: (AppThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val preferences = remember { AuroraPreferences(context) }
    val premiumGateway = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val isDebugBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val releaseEndpoint = remember {
        context.getString(com.blur.notch.notificationbar.R.string.release_config_endpoint)
    }
    val releaseConfigProvider = remember(isDebugBuild) {
        AppReleaseRuntimeConfig.provider(context, isDebugBuild)
    }
    val releaseConfig by releaseConfigProvider.config.collectAsState()
    val releaseRefreshError by releaseConfigProvider.lastRefreshError.collectAsState(initial = null)
    val nativeConfiguration = remember(releaseConfig) {
        NativeAdConfiguration.fromReleaseConfig(releaseConfig)
    }
    val consentGateway = remember(isDebugBuild) {
        AppAdConsentRuntime.gateway(
            context = context,
            debugGeography = if (isDebugBuild) {
                com.google.android.ump.ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA
            } else null
        )
    }
    val consentSnapshot by consentGateway.state.collectAsState()
    val canRequestAds = AdConsentPolicy.canRequestAds(consentSnapshot)
    val rewardedConfiguration = remember(releaseConfig, canRequestAds) {
        RewardedAdConfiguration.fromReleaseConfig(
            releaseConfig,
            canRequestAds = canRequestAds
        )
    }
    val scope = rememberCoroutineScope()
    var releaseRefreshAttempt by remember { mutableIntStateOf(0) }
    var isRefreshingRelease by remember { mutableStateOf(false) }
    var showNoInternetDialog by remember { mutableStateOf(false) }


    LaunchedEffect(consentGateway, releaseConfig.adsEnabled) {
        if (releaseConfig.adsEnabled) {
            (context as? Activity)?.let(consentGateway::request)
        }
    }
    LaunchedEffect(releaseConfigProvider, releaseRefreshAttempt) {
        isRefreshingRelease = true
        releaseConfigProvider.refresh()
        isRefreshingRelease = false
    }
    LaunchedEffect(releaseEndpoint, releaseRefreshError) {
        if (ReleaseConfigRefreshPolicy.shouldPrompt(releaseEndpoint, releaseRefreshError)) {
            showNoInternetDialog = true
        }
        if (releaseRefreshError == null) {
            showNoInternetDialog = false
        }
    }
    LaunchedEffect(releaseConfig.analyticsEnabled, releaseConfig.analyticsEndpoint) {
        AppAnalytics.configure(
            enabled = releaseConfig.analyticsEnabled,
            endpoint = releaseConfig.analyticsEndpoint
        )
    }

    val billingStatus by premiumGateway.status.collectAsState(initial = null)

    val entitlementManager = remember { EntitlementManager.getInstance(context) }
    val entitlementSnapshot by entitlementManager.entitlement.collectAsState()
    val isPaidPro = entitlementSnapshot.isActive && entitlementSnapshot.source in setOf(
        EntitlementSource.WEEKLY, EntitlementSource.MONTHLY, EntitlementSource.YEARLY, EntitlementSource.LIFETIME
    )
    val isAdFree = entitlementSnapshot.isAdFreePaidUser
    var nativeLoaded by remember(nativeConfiguration, isAdFree, canRequestAds) { mutableStateOf(false) }
    val proExpiresAt by preferences.proExpiresAt.collectAsState(initial = null)
    val appVersion = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }
    val savedLanguage by preferences.languageCode.collectAsState(initial = "en")
    val alwaysOnTop by preferences.alwaysOnTop.collectAsState(initial = true)
    val showOnLockScreen by preferences.showOnLockScreen.collectAsState(initial = true)
    val reduceMotion by preferences.reduceMotion.collectAsState(initial = false)

    var showPaywall by remember { mutableStateOf(openPremiumOnLaunch) }
    var premiumMessage by remember { mutableStateOf<String?>(null) }
    var showFeedback by remember { mutableStateOf(false) }
    var showRating by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }
    var showRewardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openPremiumOnLaunch) {
        if (openPremiumOnLaunch) showPaywall = true
    }

    LaunchedEffect(openRewardedPassOnLaunch) {
        if (openRewardedPassOnLaunch) {
            showRewardDialog = AdFreePolicy.showsRewardedEntryPoints(entitlementSnapshot)
            onRewardedPassConsumed()
        }
    }

    AppScreen(bottomInset = rememberDockBottomInset()) {
        AppLargeTitle(
            title = "Settings",
            subtitle = "Global preferences, membership, and privacy",
            modifier = Modifier.appReveal(0)
        )

        // ---------------------------------------------------------------
        // 1. Membership
        // ---------------------------------------------------------------
        AppSectionTitle("Membership")
        AppCard(modifier = Modifier.appReveal(1)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = when {
                            entitlementSnapshot.source == EntitlementSource.LIFETIME -> "Blur notch notification bar Pro Lifetime"
                            entitlementSnapshot.source in listOf(EntitlementSource.WEEKLY, EntitlementSource.MONTHLY, EntitlementSource.YEARLY) -> "Blur notch notification bar Pro"
                            entitlementSnapshot.isTrial -> "Free trial"
                            entitlementSnapshot.isRewarded -> "Pro pass"
                            else -> "Unlock Blur notch notification bar Pro"
                        },
                        style = AppTheme.typography.body,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                    AppText(
                        text = when {
                            entitlementSnapshot.source == EntitlementSource.LIFETIME -> androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.membership_lifetime)
                            isPaidPro && entitlementSnapshot.isAutoRenewing -> androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.membership_renews, entitlementSnapshot.planDisplayName)
                            isPaidPro -> androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.membership_ends, entitlementSnapshot.planDisplayName)
                            entitlementSnapshot.isTrial -> "${entitlementSnapshot.remainingDays} days left in your trial"
                            entitlementSnapshot.isRewarded -> "${entitlementSnapshot.remainingDays} days left on your pass"
                            else -> "Remove ads and style every island type in the Style Studio"
                        },
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                AppStatusPill(
                    text = when {
                        entitlementSnapshot.source == EntitlementSource.LIFETIME -> "Lifetime"
                        entitlementSnapshot.source in listOf(EntitlementSource.WEEKLY, EntitlementSource.MONTHLY, EntitlementSource.YEARLY) -> "Active"
                        entitlementSnapshot.isTrial -> "Trial · ${entitlementSnapshot.remainingDays}d"
                        entitlementSnapshot.isRewarded -> "Pass · ${entitlementSnapshot.remainingDays}d"
                        else -> "Free"
                    },
                    color = if (entitlementSnapshot.isActive) AppTheme.colors.success else AppTheme.colors.textTertiary
                )
            }

            if (!isPaidPro) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.md))

                AppButton(
                    text = "See Pro plans",
                    onClick = onNavigatePremium,
                    glyph = PillGlyph.Crown,
                    style = AppButtonStyle.Primary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
                AppText(
                    text = "Prices come from Google Play.",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
                (premiumMessage ?: billingStatus)?.let { message ->
                    AppText(
                        text = message,
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary
                    )
                }
                if (entitlementSnapshot.isRewarded) {
                    AppText(
                        text = "A rewarded pass stays active for ${RewardedPassPolicy.durationLabel(rewardedConfiguration.passHours)} on this device.",
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textTertiary
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
                // D-106: Play's subscription centre (P3); lifetime has nothing to manage.
                if (entitlementSnapshot.source != EntitlementSource.LIFETIME) {
                    AppButton(
                        text = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.membership_manage),
                        glyph = PillGlyph.Settings,
                        style = AppButtonStyle.Secondary,
                        onClick = { com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway.getInstance(context).openManageSubscription(context) }
                    )
                }
            }

            if (nativeConfiguration.enabled && AdPlacements.isEnabled(AdPlacements.SETTINGS_NATIVE, releaseConfig)) {
                NativeAdCard(
                    configuration = nativeConfiguration,
                    canRequestAds = canRequestAds,
                    placement = AdPlacements.SETTINGS_NATIVE,
                    modifier = Modifier.padding(top = AppTheme.spacing.lg),
                    size = if (releaseConfig.bigNativePercentage > 0) NativeAdSize.Big else NativeAdSize.Medium,
                    onAdLoaded = { nativeLoaded = true }
                )
                if (nativeLoaded) {
                    RemoveAdsInlineCta(
                        placement = AdPlacements.SETTINGS_NATIVE,
                        modifier = Modifier.align(Alignment.End),
                        onClick = onNavigatePremium
                    )
                }
            }
        }

        run {
            Spacer(modifier = Modifier.height(AppTheme.spacing.md))
            AppListCard {
                if (!isPaidPro && rewardedConfiguration.enabled) {
                    AppNavRow(
                        title = "Try Pro with an ad",
                        subtitle = "${RewardedPassPolicy.durationLabel(rewardedConfiguration.passHours)} of Pro features",
                        glyph = PillGlyph.Play,
                        onClick = { showRewardDialog = true }
                    )
                    AppRowDivider()
                }
                AppNavRow(
                    title = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.membership_restore),
                    subtitle = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.membership_restore_subtitle),
                    glyph = PillGlyph.Reset,
                    onClick = {
                        premiumMessage = when (val result = premiumGateway.restorePurchases()) {
                            is PremiumAccessResult.Unavailable -> result.message
                            is PremiumAccessResult.Started -> result.message
                        }
                    }
                )
            }
        }

        AppSectionSpacer()

        // ---------------------------------------------------------------
        // 2. Appearance & Language
        // ---------------------------------------------------------------
        AppSectionTitle("Appearance")
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppNavRow(
                title = "Theme",
                subtitle = "Match system, light, or dark appearance",
                value = themeMode.label,
                glyph = PillGlyph.Moon,
                onClick = onNavigateTheme
            )
            // D-121: hidden while English is the only translated language.
            if (AppLanguages.all.size > 1) {
                AppRowDivider()
                AppNavRow(
                    title = "App language",
                    subtitle = "Choose from ${AppLanguages.all.size} supported languages",
                    value = AppLanguages.displayName(savedLanguage),
                    glyph = PillGlyph.Globe,
                    onClick = onNavigateLanguage
                )
            }
        }

        AppSectionSpacer()

        // ---------------------------------------------------------------
        // 3. Global Display & Behavior
        // ---------------------------------------------------------------
        AppSectionTitle("Display and behavior")
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppToggleRow(
                title = "Always on top",
                subtitle = "Keep the Blur notch notification bar visible over other apps",
                checked = alwaysOnTop,
                glyph = PillGlyph.Notch,
                onCheckedChange = { value -> scope.launch { preferences.setAlwaysOnTop(value) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Show on lock screen",
                subtitle = "Display live island states while your device is locked",
                checked = showOnLockScreen,
                glyph = PillGlyph.Lock,
                onCheckedChange = { value -> scope.launch { preferences.setShowOnLockScreen(value) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Reduce motion",
                subtitle = "Replace spring animations with simple fades",
                checked = reduceMotion,
                glyph = PillGlyph.Sparkles,
                onCheckedChange = { value -> scope.launch { preferences.setReduceMotion(value) } }
            )
        }

        AppSectionSpacer()

        // D-122: free full-setup backup and restore.
        SetupBackupSection(modifier = Modifier.appReveal(3), onNavigateToPremium = onNavigatePremium)

        AppSectionSpacer()

        // ---------------------------------------------------------------
        // 4. Permissions & Privacy
        // ---------------------------------------------------------------
        AppSectionTitle("Permissions and privacy")
        AppListCard(modifier = Modifier.appReveal(4)) {
            AppNavRow(
                title = "Permissions",
                subtitle = "Manage Accessibility, Notification, and system access",
                glyph = PillGlyph.Shield,
                onClick = onNavigatePermissions
            )
            AppRowDivider()
            AppNavRow(
                title = "Keep alive and battery",
                subtitle = "Exempt Blur notch notification bar from aggressive background battery limits",
                glyph = PillGlyph.Power,
                onClick = onNavigateBatteryOptimization
            )
            AppRowDivider()
            AppNavRow(
                title = "Privacy policy",
                subtitle = "How on-device data is handled",
                glyph = PillGlyph.Shield,
                onClick = {
                    if (!openExternalUrl(context, releaseConfig.privacyUrl)) {
                        showPrivacy = true
                    }
                }
            )
            AppRowDivider()
            AppNavRow(
                title = "Terms of service",
                subtitle = "Rules and disclosures for using Blur notch notification bar",
                glyph = PillGlyph.Info,
                onClick = {
                    if (!openExternalUrl(context, releaseConfig.termsUrl)) {
                        showTerms = true
                    }
                }
            )
        }

        AppSectionSpacer()

        // ---------------------------------------------------------------
        // 5. Support & About
        // ---------------------------------------------------------------
        AppSectionTitle("Support and about")
        AppListCard(modifier = Modifier.appReveal(5)) {
            AppNavRow(
                title = "Help and FAQ",
                subtitle = "Answers to common setup questions",
                glyph = PillGlyph.Info,
                onClick = onNavigateFAQ
            )
            AppRowDivider()
            AppNavRow(
                title = "Gestures guide",
                subtitle = "Learn tap, hold, and swipe shortcuts",
                glyph = PillGlyph.Controls,
                onClick = onNavigateHelpGuide
            )
            AppRowDivider()
            AppNavRow(
                title = "Rate the app",
                glyph = PillGlyph.Star,
                accent = AppTheme.colors.pro,
                onClick = { showRating = true }
            )
            AppRowDivider()
            AppNavRow(
                title = "Send feedback",
                glyph = PillGlyph.Bell,
                onClick = onNavigateFeedback
            )
            if (isDebugBuild) {
                AppRowDivider()
                AppNavRow(
                    title = "Component gallery",
                    subtitle = "Preview shared UI kit controls",
                    glyph = PillGlyph.Sparkles,
                    onClick = onNavigateGallery
                )
            }
            AppRowDivider()
            AppNavRow(
                title = "Share the app",
                subtitle = "Send Blur notch notification bar to a friend",
                glyph = PillGlyph.Link,
                onClick = { context.shareApp() }
            )
            AppRowDivider()
            AppNavRow(
                title = "Check for updates",
                glyph = PillGlyph.Reset,
                onClick = onCheckForUpdates
            )
            AppRowDivider()
            AppNavRow(
                title = "About",
                subtitle = "App and device details",
                glyph = PillGlyph.Info,
                onClick = onNavigateAbout
            )
            AppRowDivider()
            AppInfoRow(title = "Version", value = appVersion)
        }

        AppFootnote("Notification and call data is processed locally on your device.")
    }

    if (showPaywall) {
        ProPaywallSheet(
            onDismiss = { showPaywall = false },
            onSelectPlan = { planId ->
                premiumMessage = when (val result = premiumGateway.startPurchase(planId)) {
                    is PremiumAccessResult.Unavailable -> result.message
                    is PremiumAccessResult.Started -> result.message
                }
                showPaywall = false
            }
        )
    }
    if (showRewardDialog) {
        AdRewardDialog(
            onDismiss = { showRewardDialog = false },
            onNavigateToPremium = {
                showRewardDialog = false
                onNavigatePremium()
            }
        )
    }
    if (showFeedback) {
        FeedbackDialog(onDismiss = { showFeedback = false })
    }
    if (showRating) {
        RatingDialog(
            onDismiss = { showRating = false },
            onRateClick = {
                showRating = false
                openPlayStore(context)
            }
        )
    }
    if (showPrivacy) {
        LegalDocumentDialog(
            title = "Privacy policy",
            paragraphs = listOf(
                "Blur notch notification bar is developed and operated by the Developer.",
                "Blur notch notification bar processes only notifications, contacts, phone state, and device signals strictly required for the features you enable.",
                "Notification content, caller details, and call records stay entirely on your device and are never uploaded or transmitted to any server.",
                "All advertising complies with Google AdMob policies and UMP consent standards. No private data is ever shared with advertising partners.",
                "You can revoke any optional permission from Android Settings at any time."
            ),
            onDismiss = { showPrivacy = false }
        )
    }
    if (showTerms) {
        LegalDocumentDialog(
            title = "Terms of service",
            paragraphs = listOf(
                "Blur notch notification bar is an overlay and notification utility developed by the Developer.",
                "System controls are executed through official Android permissions and APIs. The app does not bypass platform security restrictions.",
                "Blur notch notification bar Pro subscriptions, lifetime purchases, and rewarded ad passes unlock premium customization features as described in the store listing.",
                "Subscriptions can be managed or cancelled at any time through Google Play Subscriptions."
            ),
            onDismiss = { showTerms = false }
        )
    }
    if (showNoInternetDialog) {
        NoInternetDialog(
            isRetrying = isRefreshingRelease,
            onRetry = { releaseRefreshAttempt += 1 },
            onOpenNetworkSettings = {
                showNoInternetDialog = false
                com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator.suppressNextAppOpen()
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
                )
            },
            onDismiss = { showNoInternetDialog = false }
        )
    }
}

private fun android.content.Context.shareApp() {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "Try Blur notch notification bar — a calm, local-first island for calls, media and notifications.\n" +
                "https://play.google.com/store/apps/details?id=$packageName"
        )
    }
    runCatching {
        startActivity(Intent.createChooser(shareIntent, "Share Blur notch notification bar"))
    }
}
