package com.blur.notch.notificationbar.ui.navigation

import com.blur.notch.notificationbar.ui.gallery.ComponentGalleryScreen
import com.blur.notch.notificationbar.ui.platform.openPlayStore
import com.blur.notch.notificationbar.ui.screens.AboutScreen
import com.blur.notch.notificationbar.ui.screens.AppBlacklistScreen
import com.blur.notch.notificationbar.ui.screens.BatteryOptimizationScreen
import com.blur.notch.notificationbar.ui.screens.BatterySettingsScreen
import com.blur.notch.notificationbar.ui.screens.BluetoothSettingsScreen
import com.blur.notch.notificationbar.ui.screens.CallSettingsScreen
import com.blur.notch.notificationbar.ui.screens.CameraAlignmentScreen
import com.blur.notch.notificationbar.ui.screens.DisplaySettingsScreen
import com.blur.notch.notificationbar.ui.screens.FAQScreen
import com.blur.notch.notificationbar.ui.screens.FeedbackScreen
import com.blur.notch.notificationbar.ui.screens.GesturesConfigScreen
import com.blur.notch.notificationbar.ui.screens.GiveUsTreatScreen
import com.blur.notch.notificationbar.ui.screens.HelpGuideScreen
import com.blur.notch.notificationbar.ui.screens.HideInAppsScreen
import com.blur.notch.notificationbar.ui.screens.LanguageScreen
import com.blur.notch.notificationbar.ui.screens.MainContainerScreen
import com.blur.notch.notificationbar.ui.screens.MusicSettingsScreen
import com.blur.notch.notificationbar.ui.screens.NotificationSettingsScreen
import com.blur.notch.notificationbar.ui.screens.notifications.NotificationGroupScreen
import com.blur.notch.notificationbar.ui.screens.OnboardingScreen
import com.blur.notch.notificationbar.ui.screens.OrderTrackingSettingsScreen
import com.blur.notch.notificationbar.ui.screens.OtherNotchSettingsScreen
import com.blur.notch.notificationbar.ui.screens.PermissionScreen
import com.blur.notch.notificationbar.ui.screens.PremiumScreen
import com.blur.notch.notificationbar.ui.screens.QuickControlScreen
import com.blur.notch.notificationbar.ui.screens.ReferralProgramScreen
import com.blur.notch.notificationbar.ui.screens.SoundSettingsScreen
import com.blur.notch.notificationbar.ui.screens.ThemeSettingsScreen
import com.blur.notch.notificationbar.ui.screens.WeatherSettingsScreen
import com.blur.notch.notificationbar.ui.screens.shareAuroraApp
import com.blur.notch.notificationbar.ui.screens.style.StyleEditorScreen
import com.blur.notch.notificationbar.ui.screens.style.StyleStudioScreen
import com.blur.notch.notificationbar.ui.screens.style.StyleTrialHost
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.AppThemeMode
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator
import com.blur.notch.notificationbar.BuildConfig
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.InterstitialAds
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

@Composable
fun AppNavHost(
    backStack: NavBackStack<NavKey>,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onOnboardingCompleted: () -> Unit,
    requestedTab: Int?,
    onRequestedTabConsumed: () -> Unit,
    openRewardedPass: Boolean,
    onRewardedPassConsumed: () -> Unit,
    onExitRequested: () -> Unit,
) {
    val context = LocalContext.current
    val navScope = rememberCoroutineScope()
    val isDarkTheme = AppTheme.isDark
    val open: (AppKey) -> Unit = { target ->
        val changed = backStack.lastOrNull() != target
        backStack.openOrBringForward(target)
        if (changed && target.countsForInterstitial) {
            FullscreenAdCoordinator.onTabSwitch()
            val activity = context as? Activity
            if (activity != null) {
                val config = AppReleaseRuntimeConfig.provider(context, BuildConfig.DEBUG).config.value
                val enabled = AdPlacements.isEnabled(AdPlacements.TAB_INTERSTITIAL, config)
                navScope.launch {
                    delay(NAV_AD_SETTLE_MILLIS)
                    InterstitialAds.showIfEligible(activity, AdPlacements.TAB_INTERSTITIAL, enabled, countTabSwitches = true)
                }
            }
        }
    }
    val back: () -> Unit = { backStack.pop() }
    val toPremium = { open(AppKey.Premium) }

    // D-90: the overlay flags its first-ever attach; the alignment step opens over the hub once.
    val preferences = remember { AuroraPreferences(context) }
    val alignmentPending by preferences.cameraAlignmentPending.collectAsState(initial = false)
    val topKey = backStack.lastOrNull()
    LaunchedEffect(topKey) {
        val appKey = topKey as? AppKey ?: return@LaunchedEffect
        com.blur.notch.notificationbar.service.engagement.Engagement.noteVisited(context, appKey)
        if (appKey == AppKey.MainHub) {
            com.blur.notch.notificationbar.service.IslandStateManager.markHomeReached()
            preferences.setHomeReached(true)
        }
    }
    var alignmentOpened by remember { mutableStateOf(false) }
    LaunchedEffect(alignmentPending, topKey) {
        if (alignmentPending && !alignmentOpened && topKey == AppKey.MainHub) {
            alignmentOpened = true
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
                preferences.clearCameraAlignmentPending()
            }
            open(AppKey.CameraAlignment("first_activation"))
        }
    }

    NavDisplay(
        backStack = backStack,
        onBack = back,
        sceneStrategies = listOf(remember { StackSceneStrategy<NavKey>() }),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        // Every scene is the stack scene (one key), which draws push, pop and the back gesture itself.
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        entryProvider = { navKey ->
            NavEntry(navKey, contentKey = navKey.toString()) { key ->
                when (val appKey = key as AppKey) {
                    AppKey.LanguageSelection -> LanguageScreen(
                        onBack = {},
                        onComplete = { backStack.resetTo(AppKey.Onboarding) }
                    )
                    AppKey.Onboarding -> OnboardingScreen(
                        onComplete = {
                            onOnboardingCompleted()
                            open(AppKey.SetupPermission)
                        },
                        onSkip = {
                            onOnboardingCompleted()
                            open(AppKey.SetupPermission)
                        }
                    )
                    AppKey.SetupPermission -> PermissionScreen(
                        onContinue = { backStack.resetTo(AppKey.MainHub) },
                        onBack = back
                    )
                    AppKey.MainHub -> MainContainerScreen(
                        requestedTab = requestedTab,
                        onRequestedTabConsumed = onRequestedTabConsumed,
                        openRewardedPass = openRewardedPass,
                        onRewardedPassConsumed = onRewardedPassConsumed,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        onOpen = open,
                        onExitRequested = onExitRequested
                    )
                    AppKey.ActionIslandEditor -> QuickControlScreen(onBack = back, onNavigateToPremium = toPremium)
                    AppKey.Premium -> PremiumScreen(onBack = back)
                    AppKey.DisplaySettings -> DisplaySettingsScreen(
                        onBack = back,
                        onNavigateToPremium = toPremium,
                        onCustomizeLook = { open(AppKey.StyleStudio) },
                        onAlignCamera = { open(AppKey.CameraAlignment("display_settings")) }
                    )
                    AppKey.Language -> LanguageScreen(onBack = back)
                    AppKey.NotificationSettings -> NotificationSettingsScreen(
                        onBack = back,
                        onNavigateToPremium = toPremium,
                        onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.NOTIFICATIONS)) },
                        onOpenGroup = { open(AppKey.NotificationGroupSettings(it)) }
                    )
                    is AppKey.NotificationGroupSettings -> NotificationGroupScreen(
                        group = appKey.group,
                        onBack = back,
                        onNavigateToPremium = toPremium,
                        onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.NOTIFICATIONS)) },
                        onOpenApps = { open(AppKey.AppBlacklist(com.blur.notch.notificationbar.ui.screens.BlacklistMode.NOTIFICATIONS)) }
                    )
                    AppKey.MusicSettings -> MusicSettingsScreen(
                        onBack = back,
                        onNavigateToPremium = toPremium,
                        onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.MUSIC)) }
                    )
                    AppKey.CallSettings -> CallSettingsScreen(
                        onBack = back,
                        onNavigateToPremium = toPremium,
                        onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.CALLS)) }
                    )
                    AppKey.BatterySettings -> BatterySettingsScreen(
                        onBack = back,
                        onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.POWER)) }
                    )
                    AppKey.SoundSettings -> SoundSettingsScreen(
                        onBack = back,
                        onNavigateToPremium = toPremium,
                        onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.HUDS)) }
                    )
                    AppKey.ThemeSettings -> ThemeSettingsScreen(
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        onBack = back,
                        onNavigateToPremium = toPremium
                    )
                    AppKey.QuickControl -> QuickControlScreen(onBack = back, onNavigateToPremium = toPremium)
                    AppKey.PermissionHub -> PermissionScreen(onContinue = back, onBack = back)
                    AppKey.ComponentGallery -> ComponentGalleryScreen(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = {
                            onThemeModeChange(if (isDarkTheme) AppThemeMode.Light else AppThemeMode.Dark)
                        },
                        onBack = back
                    )
                    AppKey.About -> AboutScreen(
                        onBack = back,
                        onRate = { openPlayStore(context) },
                        onShare = { context.shareAuroraApp() },
                        onNavigateFeedback = { open(AppKey.Feedback) },
                        onNavigateFAQ = { open(AppKey.FAQ) },
                        onNavigateHelpGuide = { open(AppKey.HelpGuide) }
                    )
                    AppKey.Feedback -> FeedbackScreen(onBack = back)
                    AppKey.Gestures -> GesturesConfigScreen(onBack = back, onNavigateToPremium = toPremium)
                    AppKey.HideInApps -> HideInAppsScreen(onBack = back)
                    AppKey.BatteryOptimization -> BatteryOptimizationScreen(onBack = back)
                    AppKey.BluetoothSettings -> BluetoothSettingsScreen(onBack = back, onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.CONNECTIVITY)) })
                    AppKey.WeatherSettings -> WeatherSettingsScreen(onBack = back, onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.LIVE)) })
                    AppKey.OtherNotchSettings -> OtherNotchSettingsScreen(onBack = back)
                    AppKey.FAQ -> FAQScreen(onBack = back, onNavigateFeedback = { open(AppKey.Feedback) })
                    AppKey.HelpGuide -> HelpGuideScreen(onBack = back, onNavigateGestures = { open(AppKey.Gestures) })
                    AppKey.OrderTracking -> OrderTrackingSettingsScreen(onBack = back, onStyleIsland = { open(AppKey.StyleEditor(StyleFamily.LIVE)) })
                    AppKey.GiveUsTreat -> GiveUsTreatScreen(onBack = back)
                    AppKey.ReferralProgram -> ReferralProgramScreen(onBack = back)
                    is AppKey.AppBlacklist -> AppBlacklistScreen(mode = appKey.mode, onBack = back)
                    AppKey.StyleStudio -> TaskCompleteInterstitial(appKey, backStack) {
                        StyleStudioScreen(
                            onBack = back,
                            onOpenEditor = { open(AppKey.StyleEditor(it)) },
                            onNavigateToPremium = toPremium
                        )
                    }
                    is AppKey.StyleEditor -> TaskCompleteInterstitial(appKey, backStack) {
                        StyleEditorScreen(
                            family = appKey.family,
                            onBack = back,
                            onNavigateToPremium = toPremium
                        )
                    }
                    is AppKey.CameraAlignment -> CameraAlignmentScreen(source = appKey.source, onDone = back)
                }
            }
        },
    )
    StyleTrialHost(onUnlockPro = toPremium)
}

/**
 * D-101: the only interstitial. Shown when the user leaves a style screen after finishing a task there
 * (style applied or preset saved) and pops back out, never on open, forward navigation, exit, tab switch or a settings edit. Caps in FullscreenAdPolicy.
 */
@Composable
private fun TaskCompleteInterstitial(key: AppKey, backStack: NavBackStack<NavKey>, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val upsell = remember { com.blur.notch.notificationbar.data.premium.UpsellStore(context) }
    val tasksAtEntry = remember { upsell.tasksTotal }
    DisposableEffect(Unit) {
        onDispose {
            val activity = context as? Activity ?: return@onDispose
            if (activity.isChangingConfigurations || activity.isFinishing || upsell.tasksTotal == tasksAtEntry) return@onDispose
            // Only a pop (back) leaves the editor: forward navigation (editor, paywall) keeps this key on the stack.
            // The paywall cooldown itself is enforced in FullscreenAdPolicy.interstitialSkipReason.
            if (key in backStack || backStack.lastOrNull() == AppKey.Premium) return@onDispose
            val config = AppReleaseRuntimeConfig.provider(context, BuildConfig.DEBUG).config.value
            InterstitialAds.showIfEligible(
                activity,
                AdPlacements.TASK_COMPLETE_INTERSTITIAL,
                AdPlacements.isEnabled(AdPlacements.TASK_COMPLETE_INTERSTITIAL, config),
                countTabSwitches = false,
                afterTask = true
            )
        }
    }
    content()
}

private const val NAV_AD_SETTLE_MILLIS = 300L

/** Forward screen navigations that count toward `screenCounterForInterstitial`. */
private val AppKey.countsForInterstitial: Boolean
    get() = this != AppKey.MainHub &&
        this != AppKey.LanguageSelection &&
        this != AppKey.Onboarding &&
        this != AppKey.SetupPermission &&
        this != AppKey.Premium &&
        this !is AppKey.CameraAlignment
