package com.blur.notch.notificationbar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.data.premium.AdConsentPolicy
import com.blur.notch.notificationbar.data.premium.AdFreePolicy
import com.blur.notch.notificationbar.data.premium.AdRuntime
import com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.AdPreloadManager
import com.blur.notch.notificationbar.data.premium.AdsInitializer
import com.blur.notch.notificationbar.data.premium.AppOpenAds
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator
import com.blur.notch.notificationbar.data.premium.PlayBillingPremiumAccessGateway
import com.blur.notch.notificationbar.data.analytics.AdAnalytics
import com.blur.notch.notificationbar.data.premium.PremiumFeaturePolicy
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.ui.navigation.AppKey
import com.blur.notch.notificationbar.ui.navigation.AppNavHost
import com.blur.notch.notificationbar.ui.navigation.blocksAppOpenAd
import com.blur.notch.notificationbar.ui.navigation.openOrBringForward
import com.blur.notch.notificationbar.ui.navigation.screenName
import com.blur.notch.notificationbar.ui.navigation.startupStack
import com.blur.notch.notificationbar.ui.screens.StartupSplashScreen
import androidx.navigation3.runtime.rememberNavBackStack
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.model.StartupRoute
import com.blur.notch.notificationbar.data.model.initialStartupRoute
import com.blur.notch.notificationbar.data.model.startupRouteForIntent
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.data.analytics.AnalyticsConsentManager
import com.blur.notch.notificationbar.data.analytics.AnalyticsUserPropertyManager
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.LocalAnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.LocalScreenDeduplicator
import com.blur.notch.notificationbar.data.analytics.ScreenDeduplicator
import com.blur.notch.notificationbar.ui.theme.AppThemeMode
import com.blur.notch.notificationbar.ui.localization.LocalAppLanguage
import com.blur.notch.notificationbar.service.CallActionLauncher
import com.blur.notch.notificationbar.service.CallSessionCoordinator
import com.blur.notch.notificationbar.service.CallSummaryNotifier
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {
    // Dialogs and ad views read the font size from the window's own context, not from AppTheme (D-146).
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(newBase)
        applyOverrideConfiguration(android.content.res.Configuration().apply { fontScale = 1f })
    }

    companion object {
        const val EXTRA_OPEN_NOTCH_SETTINGS = "open_notch_settings"
        const val EXTRA_OPEN_ACTION_ISLAND_EDITOR = "open_action_island_editor"
        const val EXTRA_OPEN_PREMIUM = "open_premium"
        const val EXTRA_OPEN_REWARDED_PASS = "open_rewarded_pass"
        const val EXTRA_OPEN_LIVE_ACTIVITY = "open_live_activity"
        const val EXTRA_OPEN_CALL_SUMMARY = "open_call_summary"
        const val EXTRA_OPEN_CALL_HISTORY = "open_call_history"
        const val EXTRA_OPEN_CALL_SETTINGS = "open_call_settings"
        const val EXTRA_POST_PREMIUM_EXPIRY = "post_premium_expiry"

        @Volatile
        var isActivityInForeground = false
            private set
    }

    private var pendingCallSummaryFromIntent by mutableStateOf<CallRecord?>(null)
    private var showCallHistoryFromIntent by mutableStateOf(false)
    private var pendingNavIntent by mutableStateOf<android.content.Intent?>(null)

    override fun onResume() {
        super.onResume()
        isActivityInForeground = true
        PlayBillingPremiumAccessGateway.getInstance(this).foregroundActivity = java.lang.ref.WeakReference(this)
    }

    override fun onPause() {
        isActivityInForeground = false
        val billing = PlayBillingPremiumAccessGateway.getInstance(this)
        if (billing.foregroundActivity?.get() === this) billing.foregroundActivity = null
        super.onPause()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractCallSummaryFromIntent(intent)
        extractExpiryFromIntent(intent)
        pendingNavIntent = intent
    }

    private fun extractExpiryFromIntent(intent: android.content.Intent) {
        if (intent.hasExtra(EXTRA_POST_PREMIUM_EXPIRY)) {
            val hours = intent.getIntExtra(EXTRA_POST_PREMIUM_EXPIRY, 0)
            com.blur.notch.notificationbar.service.IslandStateManager.postPremiumExpiry(hours)
        }
    }

    private fun extractCallSummaryFromIntent(intent: android.content.Intent) {
        if (intent.getBooleanExtra(EXTRA_OPEN_CALL_HISTORY, false)) {
            showCallHistoryFromIntent = true
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_CALL_SUMMARY, false)) {
            val recordId = intent.getStringExtra("call_record_id")
            val contactName = intent.getStringExtra("call_contact_name") ?: "Unknown Caller"
            val phoneNumber = intent.getStringExtra("call_phone_number") ?: "Unknown Caller"
            val durationSeconds = intent.getLongExtra("call_duration_seconds", 0L)
            val directionName = intent.getStringExtra("call_direction") ?: "MISSED"
            val direction = runCatching { CallDirection.valueOf(directionName) }
                .getOrDefault(CallDirection.MISSED)

            startActivity(com.blur.notch.notificationbar.ui.callend.CallEndActivity.intent(this, CallRecord(
                id = recordId ?: "${System.currentTimeMillis()}-$phoneNumber",
                contactName = contactName,
                phoneNumber = phoneNumber,
                startedAtMillis = System.currentTimeMillis(),
                durationSeconds = durationSeconds,
                direction = direction
            )))
        }
    }

    @Volatile
    private var appOpenBlocked = true
    @Volatile
    private var appOpenPlacementEnabled = false
    private var appOpenColdLaunch = true

    override fun onStart() {
        super.onStart()
        val backgroundMillis = FullscreenAdCoordinator.onForeground()
        // Every foreground re-reads Play: a renewal, cancellation or refund applies without a restart.
        PlayBillingPremiumAccessGateway.getInstance(this).run {
            reconcilePurchases()
            showInAppMessages(this@MainActivity)
        }
        if (!appOpenColdLaunch) {
            AppOpenAds.showIfEligible(this, appOpenBlocked, backgroundMillis, appOpenPlacementEnabled)
        }
        appOpenColdLaunch = false
    }

    override fun onStop() {
        FullscreenAdCoordinator.onBackground()
        super.onStop()
    }

    // Play flags Window.setStatusBarColor/setNavigationBarColor as deprecated edge-to-edge APIs; SystemBarStyle replaces them.
    private fun applySystemBars(dark: Boolean, navigationBarArgb: Int) {
        val transparent = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(
            statusBarStyle = if (dark) androidx.activity.SystemBarStyle.dark(transparent) else androidx.activity.SystemBarStyle.light(transparent, transparent),
            navigationBarStyle = if (dark) androidx.activity.SystemBarStyle.dark(navigationBarArgb) else androidx.activity.SystemBarStyle.light(navigationBarArgb, navigationBarArgb)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AdAnalytics.init(this)
        FullscreenAdCoordinator.init(this)
        com.blur.notch.notificationbar.service.engagement.Engagement.start(this)
        com.blur.notch.notificationbar.service.engagement.Engagement.noteOpened(this)
        if (savedInstanceState == null) FullscreenAdCoordinator.onSessionStart()
        // A recreated activity restores its state; only a fresh launch acts on the intent, or a rotation repeats it.
        if (savedInstanceState == null) {
            extractCallSummaryFromIntent(intent)
            extractExpiryFromIntent(intent)
            pendingNavIntent = intent
        }
        val initiallyDark = (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
        applySystemBars(initiallyDark, if (initiallyDark) android.graphics.Color.BLACK else android.graphics.Color.rgb(248, 249, 251))

        setContent {
            val systemDark = isSystemInDarkTheme()
            val context = LocalContext.current
            val preferences = remember { AuroraPreferences(context) }
            val scope = rememberCoroutineScope()
            val isDebugBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val releaseConfigProvider = remember(isDebugBuild) {
                AppReleaseRuntimeConfig.provider(context, isDebugBuild)
            }
            val releaseConfig by releaseConfigProvider.config.collectAsState()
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
            val entitlement by remember {
                EntitlementManager.getInstance(context)
            }.entitlement.collectAsState()
            val adsReady by AdsInitializer.ready.collectAsState()
            val adAccess by AdRuntime.access.collectAsState()
            val isProActive by preferences.isProActive.collectAsState(initial = false)
            val savedThemeMode by preferences.themeMode.collectAsState(initial = AppThemeMode.System.storageValue)
            val savedLanguage by preferences.languageCode.collectAsState(initial = "en")
            // D-121: the chosen app language drives stringResource() through a localized Resources,
            // so values-hi/gu/es/pt-rBR/in apply without changing the system locale.
            val appLanguage = com.blur.notch.notificationbar.data.model.AppLanguages.effectiveCode(savedLanguage)
            val systemConfiguration = androidx.compose.ui.platform.LocalConfiguration.current
            val localizedResources = remember(appLanguage, systemConfiguration) {
                val config = android.content.res.Configuration(systemConfiguration)
                config.setLocale(java.util.Locale.forLanguageTag(com.blur.notch.notificationbar.data.model.AppLanguages.localeTag(appLanguage)))
                context.createConfigurationContext(config).resources
            }
            val reduceMotion by preferences.reduceMotion.collectAsState(initial = false)
            val requestedThemeMode = AppThemeMode.fromStorage(savedThemeMode)
            val themeMode = if (
                PremiumFeaturePolicy.isLocked(PremiumFeaturePolicy.THEME_SETTINGS, isProActive)
            ) {
                AppThemeMode.System
            } else {
                requestedThemeMode
            }
            val isDarkTheme = when (themeMode) {
                AppThemeMode.System -> systemDark
                AppThemeMode.Light -> false
                AppThemeMode.Dark -> true
            }
            val analyticsTracker = remember { FirebaseAnalyticsTracker(context) }
            val screenDeduplicator = remember { ScreenDeduplicator(analyticsTracker) }
            val consentManager = remember { AnalyticsConsentManager(context) }
            val userPropertyManager = remember { AnalyticsUserPropertyManager(context, analyticsTracker) }

            LaunchedEffect(userPropertyManager) {
                userPropertyManager.syncImmediate()
                userPropertyManager.startObserving()
            }

            LaunchedEffect(consentSnapshot) {
                consentManager.apply(consentSnapshot)
            }

            val backStack = rememberNavBackStack()
            val topKey = backStack.lastOrNull() as? AppKey
            var requestedTab by remember { mutableStateOf<Int?>(null) }
            var openRewardedPass by remember { mutableStateOf(false) }

            LaunchedEffect(topKey) {
                topKey?.screenName()?.let(screenDeduplicator::onScreenVisible)
            }

            // First launch waits on splash until Remote Config arrives (max 8 s); returning launches enter right away.
            val configFetchedFlow = remember { MutableStateFlow(false) }
            var configFetched by remember { mutableStateOf(false) }
            LaunchedEffect(releaseConfigProvider) {
                releaseConfigProvider.refresh()
                configFetched = true
                configFetchedFlow.value = true
            }
            LaunchedEffect(releaseConfig, configFetched) {
                if (!configFetched) return@LaunchedEffect
                val entitlementManager = com.blur.notch.notificationbar.data.premium.EntitlementManager.getInstance(context)
                entitlementManager.trialManager.checkOrStartTrial(releaseConfig)
                entitlementManager.rewardedAccessManager.cleanupExpiredDays()
            }
            LaunchedEffect(consentGateway, releaseConfig.adsEnabled, topKey) {
                if (BuildConfig.ADS_IN_BUILD && releaseConfig.adsEnabled) {
                    consentGateway.request(this@MainActivity)
                }
            }
            LaunchedEffect(releaseConfig, canRequestAds, entitlement) {
                // Until entitlement has loaded, treat the user as ad-free so a paid user never triggers a request.
                FullscreenAdCoordinator.updateLimits(releaseConfig)
                AdRuntime.update(
                    // D-101: no ad of any format in the first adsGraceSessions sessions; D4: off in debug unless -Pads.
                    adsEnabled = BuildConfig.ADS_IN_BUILD && releaseConfig.adsEnabled && FullscreenAdCoordinator.adsAllowedInSession(),
                    canRequestAds = canRequestAds,
                    adFree = !entitlement.isResolved || AdFreePolicy.isAdFree(entitlement)
                )
                AdAnalytics.entitlementTier = entitlement.source.serializedName
                appOpenPlacementEnabled = AdPlacements.isEnabled(AdPlacements.APP_OPEN, releaseConfig)
                AdsInitializer.initializeIfAllowed(context, releaseConfig)
            }
            // React live when Remote Config finishes after entering MainHub (or flips grace/enable flags).
            val reachedMainHub = backStack.firstOrNull() == AppKey.MainHub
            var preloadAllowed by remember { mutableStateOf(false) }
            LaunchedEffect(reachedMainHub, releaseConfig, adAccess) {
                FullscreenAdCoordinator.updateLimits(releaseConfig)
                preloadAllowed = reachedMainHub && FullscreenAdCoordinator.adsAllowedInSession()
            }
            LaunchedEffect(adsReady, adAccess, releaseConfig, preloadAllowed) {
                if (preloadAllowed) AdPreloadManager.sync(releaseConfig)
            }
            LaunchedEffect(topKey) {
                appOpenBlocked = topKey == null || topKey.blocksAppOpenAd
            }

            // Cold and warm (singleTop) launches from the overlay land on the hub the same way.
            val applyNavIntent: () -> Unit = applyNavIntent@{
                val navIntent = pendingNavIntent ?: return@applyNavIntent
                if (backStack.firstOrNull() != AppKey.MainHub) return@applyNavIntent
                pendingNavIntent = null
                val premium = navIntent.getBooleanExtra(EXTRA_OPEN_PREMIUM, false)
                val rewardedPass = navIntent.getBooleanExtra(EXTRA_OPEN_REWARDED_PASS, false)
                when {
                    premium || rewardedPass -> requestedTab = 3
                    navIntent.getBooleanExtra(EXTRA_OPEN_LIVE_ACTIVITY, false) -> requestedTab = 2
                }
                if (rewardedPass) openRewardedPass = true
                if (premium) backStack.openOrBringForward(AppKey.Premium)
                if (navIntent.getBooleanExtra(EXTRA_OPEN_CALL_SETTINGS, false)) {
                    backStack.openOrBringForward(AppKey.CallSettings)
                }
                if (navIntent.getBooleanExtra(EXTRA_OPEN_NOTCH_SETTINGS, false)) {
                    backStack.openOrBringForward(AppKey.OtherNotchSettings)
                }
                if (navIntent.getBooleanExtra(EXTRA_OPEN_ACTION_ISLAND_EDITOR, false)) {
                    backStack.openOrBringForward(AppKey.ActionIslandEditor)
                }
                val nudgeDest = navIntent.getStringExtra(com.blur.notch.notificationbar.service.engagement.Engagement.EXTRA_DEST)
                val nudgeId = navIntent.getStringExtra(com.blur.notch.notificationbar.service.engagement.Engagement.EXTRA_ID)
                if (!nudgeId.isNullOrBlank()) {
                    com.blur.notch.notificationbar.service.engagement.Engagement.opened(this@MainActivity, nudgeId)
                }
                if (!nudgeDest.isNullOrBlank()) {
                    com.blur.notch.notificationbar.service.engagement.Engagement.keyFor(nudgeDest)?.let {
                        backStack.openOrBringForward(it)
                    }
                }
            }

            LaunchedEffect(Unit) {
                if (backStack.isNotEmpty()) return@LaunchedEffect
                if (!releaseConfigProvider.hasCachedConfig()) {
                    withTimeoutOrNull(8_000L) {
                        configFetchedFlow.first { it }
                    }
                }
                val launchIntent = pendingNavIntent
                val route = if (launchIntent?.getBooleanExtra("open_onboarding", false) == true) {
                    StartupRoute.ONBOARDING
                } else {
                    startupRouteForIntent(
                        initialStartupRoute(
                            onboardingCompleted = preferences.onboardingCompleted.first(),
                            languageSelectionCompleted = preferences.languageSelectionCompleted.first()
                        ),
                        openActionIslandEditor = launchIntent?.getBooleanExtra(EXTRA_OPEN_ACTION_ISLAND_EDITOR, false) == true
                    )
                }
                backStack.addAll(startupStack(route))
                // Only the two core permissions re-route, and only until setup was finished or skipped once.
                if (route == StartupRoute.MAIN_HUB && !preferences.setupDone.first() &&
                    !com.blur.notch.notificationbar.service.PermissionUtils.areCorePermissionsGranted(context)
                ) {
                    backStack.add(AppKey.SetupPermission)
                }
                // Preserve pending nudge/offer intent across onboarding/Splash so cold-start taps land correctly.
                if (backStack.first() == AppKey.MainHub) applyNavIntent()
                else if (launchIntent?.hasExtra(com.blur.notch.notificationbar.service.engagement.Engagement.EXTRA_DEST) != true) {
                    pendingNavIntent = null
                }
            }
            LaunchedEffect(pendingNavIntent, backStack.firstOrNull()) { applyNavIntent() }

            AppTheme(darkTheme = isDarkTheme) {
                val navigationBarArgb = AppTheme.colors.background.toArgb()
                val appIsDark = AppTheme.isDark
                SideEffect { applySystemBars(appIsDark, navigationBarArgb) }
                CompositionLocalProvider(
                    LocalAppLanguage provides appLanguage,
                    androidx.compose.ui.platform.LocalConfiguration provides localizedResources.configuration,
                    androidx.compose.ui.platform.LocalResources provides localizedResources,
                    com.blur.notch.notificationbar.ui.motion.LocalReducedMotion provides reduceMotion,
                    LocalAnalyticsTracker provides analyticsTracker,
                    LocalScreenDeduplicator provides screenDeduplicator
                ) {
                    Crossfade(
                        targetState = backStack.isNotEmpty(),
                        animationSpec = if (reduceMotion) snap() else tween(),
                        label = "root_navigation"
                    ) { ready ->
                        if (!ready) {
                            StartupSplashScreen()
                        } else {
                            AppNavHost(
                                backStack = backStack,
                                themeMode = themeMode,
                                onThemeModeChange = { mode ->
                                    scope.launch { preferences.setThemeMode(mode.storageValue) }
                                },
                                onOnboardingCompleted = {
                                    scope.launch { preferences.setOnboardingCompleted(true) }
                                },
                                requestedTab = requestedTab,
                                onRequestedTabConsumed = { requestedTab = null },
                                openRewardedPass = openRewardedPass,
                                onRewardedPassConsumed = { openRewardedPass = false },
                                onExitRequested = { finishAndRemoveTask() }
                            )
                        }
                    }

                    if (showCallHistoryFromIntent) {
                        val callHistoryRepo = remember { com.blur.notch.notificationbar.data.repository.CallHistoryRepository(context) }
                        val callRecords by callHistoryRepo.records.collectAsState(initial = emptyList())
                        com.blur.notch.notificationbar.ui.dialogs.CallHistorySheet(
                            records = callRecords,
                            onDismiss = { showCallHistoryFromIntent = false },
                            onCallClick = { CallActionLauncher.openCall(context, it) },
                            onClearHistory = { scope.launch { callHistoryRepo.clear() } }
                        )
                    }
                }
            }
        }
    }

}
