package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.blur.notch.notificationbar.R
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.FontWeight
import com.blur.notch.notificationbar.data.model.AppLanguages
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.AdConsentPolicy
import com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.EntitlementSource
import com.blur.notch.notificationbar.data.premium.NativeAdConfiguration
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.premium.PremiumAccessResult
import com.blur.notch.notificationbar.data.release.AppAnalytics
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.release.ReleaseConfigRefreshPolicy
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.NativeAdCard
import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.RemoveAdsInlineCta
import com.blur.notch.notificationbar.ui.dialogs.FeedbackDialog
import com.blur.notch.notificationbar.ui.dialogs.LegalDocumentDialog
import com.blur.notch.notificationbar.ui.dialogs.NoInternetDialog
import com.blur.notch.notificationbar.ui.dialogs.ProPaywallSheet
import com.blur.notch.notificationbar.ui.dialogs.RatingDialog
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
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
    val res = LocalResources.current
    val preferences = remember { AuroraPreferences(context) }
    val premiumGateway = remember { PlayBillingPremiumAccessGateway.getInstance(context) }
    val isDebugBuild = com.blur.notch.notificationbar.BuildConfig.DEBUG
    val releaseEndpoint = remember {
        res.getString(com.blur.notch.notificationbar.R.string.release_config_endpoint)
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

    LaunchedEffect(openPremiumOnLaunch) {
        if (openPremiumOnLaunch) showPaywall = true
    }

    // M-16: the all-Pro rewarded pass is gone; just acknowledge a stale deep link.
    LaunchedEffect(openRewardedPassOnLaunch) {
        if (openRewardedPassOnLaunch) onRewardedPassConsumed()
    }

    AppScreen(bottomInset = rememberDockBottomInset()) {
        AppLargeTitle(
            title = stringResource(R.string.w4s_settings),
            subtitle = androidx.compose.ui.res.stringResource(
                com.blur.notch.notificationbar.R.string.settings_subtitle_format,
                appVersion,
                androidx.compose.ui.res.stringResource(
                    when {
                        entitlementSnapshot.source == EntitlementSource.LIFETIME -> com.blur.notch.notificationbar.R.string.settings_plan_lifetime
                        isPaidPro -> com.blur.notch.notificationbar.R.string.settings_plan_pro
                        entitlementSnapshot.isTrial -> com.blur.notch.notificationbar.R.string.settings_plan_trial
                        // Legacy rewarded passes (retired in M-16) still grant Pro until they run out.
                        entitlementSnapshot.isRewarded && entitlementSnapshot.isActive -> com.blur.notch.notificationbar.R.string.settings_plan_pro
                        else -> com.blur.notch.notificationbar.R.string.settings_plan_free
                    }
                )
            ),
            modifier = Modifier.appReveal(0)
        )

        // ---------------------------------------------------------------
        // 1. Membership
        // ---------------------------------------------------------------
        AppSectionTitle(stringResource(R.string.w4s_membership))
        AppCard(modifier = Modifier.appReveal(1)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = when {
                            entitlementSnapshot.source == EntitlementSource.LIFETIME -> stringResource(R.string.w4s_blur_notch_notification_bar_pro_lifetime)
                            entitlementSnapshot.source in listOf(EntitlementSource.WEEKLY, EntitlementSource.MONTHLY, EntitlementSource.YEARLY) -> "Blur notch notification bar Pro"
                            entitlementSnapshot.isTrial -> stringResource(R.string.w4s_free_trial)
                            else -> stringResource(R.string.w4s_unlock_blur_notch_notification_bar_pro)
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
                            entitlementSnapshot.isTrial -> pluralStringResource(R.plurals.w4s_trial_days_left, entitlementSnapshot.remainingDays, entitlementSnapshot.remainingDays)
                            else -> stringResource(R.string.w4s_remove_ads_and_style_every_island)
                        },
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                AppStatusPill(
                    text = when {
                        entitlementSnapshot.source == EntitlementSource.LIFETIME -> stringResource(R.string.w4s_lifetime)
                        entitlementSnapshot.source in listOf(EntitlementSource.WEEKLY, EntitlementSource.MONTHLY, EntitlementSource.YEARLY) -> stringResource(R.string.style_active)
                        entitlementSnapshot.isTrial -> stringResource(R.string.w4s_trial_d, entitlementSnapshot.remainingDays)
                        else -> stringResource(R.string.w4s_free)
                    },
                    color = if (entitlementSnapshot.isActive) AppTheme.colors.success else AppTheme.colors.textTertiary
                )
            }

            if (!isPaidPro) {
                Spacer(modifier = Modifier.height(AppTheme.spacing.md))

                AppButton(
                    text = stringResource(R.string.trial_keep_pro),
                    onClick = onNavigatePremium,
                    glyph = PillGlyph.Crown,
                    style = AppButtonStyle.Primary
                )
                Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
                AppText(
                    text = stringResource(R.string.w4s_prices_come_from_google_play),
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
        AppSectionTitle(stringResource(R.string.style_tab_appearance))
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppNavRow(
                title = stringResource(R.string.w4s_theme),
                subtitle = stringResource(R.string.w4s_match_system_light_or_dark_appearance),
                value = themeMode.label,
                glyph = PillGlyph.Moon,
                onClick = onNavigateTheme
            )
            // D-121: hidden while English is the only translated language.
            if (AppLanguages.all.size > 1) {
                AppRowDivider()
                AppNavRow(
                    title = stringResource(R.string.w4s_app_language),
                    subtitle = stringResource(R.string.w4s_choose_from_supported_languages, AppLanguages.all.size),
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
        AppSectionTitle(stringResource(R.string.w4s_display_and_behavior))
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_always_on_top),
                subtitle = stringResource(R.string.w4s_keep_the_blur_notch_notification_bar),
                checked = alwaysOnTop,
                glyph = PillGlyph.Notch,
                onCheckedChange = { value -> scope.launch { preferences.setAlwaysOnTop(value) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_show_on_lock_screen),
                subtitle = stringResource(R.string.w4s_display_live_island_states_while_your),
                checked = showOnLockScreen,
                glyph = PillGlyph.Lock,
                onCheckedChange = { value -> scope.launch { preferences.setShowOnLockScreen(value) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_reduce_motion),
                subtitle = stringResource(R.string.w4s_replace_spring_animations_with_simple_fa),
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
        AppSectionTitle(stringResource(R.string.w4s_permissions_and_privacy))
        AppListCard(modifier = Modifier.appReveal(4)) {
            AppNavRow(
                title = stringResource(R.string.w4s_permissions),
                subtitle = stringResource(R.string.w4s_manage_accessibility_notification_and_sy),
                glyph = PillGlyph.Shield,
                onClick = onNavigatePermissions
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_keep_alive_and_battery),
                subtitle = stringResource(R.string.w4s_exempt_blur_notch_notification_bar_from),
                glyph = PillGlyph.Power,
                onClick = onNavigateBatteryOptimization
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_privacy_policy),
                subtitle = stringResource(R.string.w4s_how_on_device_data_is_handled),
                glyph = PillGlyph.Shield,
                onClick = {
                    if (!openExternalUrl(context, releaseConfig.privacyUrl)) {
                        showPrivacy = true
                    }
                }
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_terms_of_service),
                subtitle = stringResource(R.string.w4s_rules_and_disclosures_for_using_blur),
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
        AppSectionTitle(stringResource(R.string.w4s_support_and_about))
        AppListCard(modifier = Modifier.appReveal(5)) {
            AppNavRow(
                title = stringResource(R.string.w4s_help_and_faq),
                subtitle = stringResource(R.string.w4s_answers_to_common_setup_questions),
                glyph = PillGlyph.Info,
                onClick = onNavigateFAQ
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_gestures_guide),
                subtitle = stringResource(R.string.w4s_learn_tap_hold_and_swipe_shortcuts),
                glyph = PillGlyph.Controls,
                onClick = onNavigateHelpGuide
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_rate_the_app),
                glyph = PillGlyph.Star,
                accent = AppTheme.colors.pro,
                onClick = { showRating = true }
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_send_feedback),
                glyph = PillGlyph.Bell,
                onClick = onNavigateFeedback
            )
            if (isDebugBuild) {
                AppRowDivider()
                AppNavRow(
                    title = stringResource(R.string.w4s_component_gallery),
                    subtitle = stringResource(R.string.w4s_preview_shared_ui_kit_controls),
                    glyph = PillGlyph.Sparkles,
                    onClick = onNavigateGallery
                )
            }
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_share_the_app),
                subtitle = stringResource(R.string.w4s_send_blur_notch_notification_bar_to),
                glyph = PillGlyph.Link,
                onClick = { context.shareApp() }
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_check_for_updates),
                glyph = PillGlyph.Reset,
                onClick = onCheckForUpdates
            )
            AppRowDivider()
            AppNavRow(
                title = stringResource(R.string.w4s_about),
                subtitle = stringResource(R.string.w4s_app_and_device_details),
                glyph = PillGlyph.Info,
                onClick = onNavigateAbout
            )
            AppRowDivider()
            AppInfoRow(title = stringResource(R.string.w4s_version), value = appVersion)
        }

        AppSectionSpacer()
        // W2-Settings: privacy footer → the FAQ's Privacy answers (what we read, what leaves the phone).
        AppListCard {
            AppNavRow(
                title = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.settings_privacy_footer_title),
                subtitle = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.settings_privacy_footer_subtitle),
                glyph = PillGlyph.Shield,
                onClick = onNavigateFAQ
            )
        }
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
            title = stringResource(R.string.w4s_privacy_policy),
            paragraphs = listOf(
                stringResource(R.string.w4s_blur_notch_notification_bar_is_developed),
                stringResource(R.string.w4s_blur_notch_notification_bar_processes_on),
                stringResource(R.string.w4s_notification_content_caller_details_and),
                stringResource(R.string.w4s_all_advertising_complies_with_google_adm),
                stringResource(R.string.w4s_you_can_revoke_any_optional_permission)
            ),
            onDismiss = { showPrivacy = false }
        )
    }
    if (showTerms) {
        LegalDocumentDialog(
            title = stringResource(R.string.w4s_terms_of_service),
            paragraphs = listOf(
                stringResource(R.string.w4s_blur_notch_notification_bar_is_an),
                stringResource(R.string.w4s_system_controls_are_executed_through_off),
                stringResource(R.string.w4s_blur_notch_notification_bar_pro_subscrip),
                stringResource(R.string.w4s_subscriptions_can_be_managed_or_cancelle)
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
            getString(R.string.w4s_try_blur_notch_notification_bar_a) + "\n" +
                "https://play.google.com/store/apps/details?id=$packageName"
        )
    }
    runCatching {
        startActivity(Intent.createChooser(shareIntent, getString(R.string.w4s_share_blur_notch_notification_bar)))
    }
}
