package com.blur.notch.notificationbar.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import com.blur.notch.notificationbar.ui.kit.appGlass
import com.blur.notch.notificationbar.ui.kit.appGlassSource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.ScreenDeduplicator
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.AdConsentPolicy
import com.blur.notch.notificationbar.data.premium.AppAdConsentRuntime
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator
import com.blur.notch.notificationbar.data.premium.InterstitialAds
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.NativeAdConfiguration
import com.blur.notch.notificationbar.data.premium.PurchaseFunnel
import com.blur.notch.notificationbar.data.premium.PurchaseFunnelCatalog
import com.blur.notch.notificationbar.data.premium.PurchaseFunnelStore
import com.blur.notch.notificationbar.data.release.AppAnalytics
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.release.UpdateCheckRepository
import com.blur.notch.notificationbar.data.release.UpdateDecision
import com.blur.notch.notificationbar.data.release.UpdatePolicy
import com.blur.notch.notificationbar.data.release.UpdateType
import com.blur.notch.notificationbar.data.review.InAppReview
import com.blur.notch.notificationbar.data.review.RatingPromptRepository
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.dialogs.ExitConfirmationDialog
import com.blur.notch.notificationbar.ui.dialogs.PurchaseFunnelSheet
import com.blur.notch.notificationbar.ui.dialogs.ForceUpdateDialog
import com.blur.notch.notificationbar.ui.dialogs.SoftUpdateDialog
import com.blur.notch.notificationbar.ui.kit.AppBackground
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.navigation.AppKey
import com.blur.notch.notificationbar.ui.navigation.LocalIsKeptWarmBehindChild
import com.blur.notch.notificationbar.ui.platform.openUpdateDestination
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.AppThemeMode
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class NavTab(
    val label: String,
    val glyph: PillGlyph
)

private const val TAB_AD_SETTLE_MILLIS = 350L

/** Height reserved at the bottom of every root screen for the floating dock (excluding system nav bar). */
val BottomDockInset = 112.dp

/** Full bottom clearance including device navigation-bar / gesture insets. */
@Composable
fun rememberDockBottomInset(): Dp {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return BottomDockInset + navBarBottom
}

@Composable
fun MainContainerScreen(
    requestedTab: Int? = null,
    onRequestedTabConsumed: () -> Unit = {},
    openRewardedPass: Boolean = false,
    onRewardedPassConsumed: () -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.System,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onOpen: (AppKey) -> Unit = {},
    onExitRequested: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDebugBuild = (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val releaseConfigProvider = remember(isDebugBuild) {
        AppReleaseRuntimeConfig.provider(context, isDebugBuild)
    }
    val releaseConfig by releaseConfigProvider.config.collectAsState()
    val consentGateway = remember(isDebugBuild) {
        AppAdConsentRuntime.gateway(
            context,
            debugGeography = if (isDebugBuild) {
                com.google.android.ump.ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA
            } else {
                null
            }
        )
    }
    val consentSnapshot by consentGateway.state.collectAsState()
    val canRequestAds = AdConsentPolicy.canRequestAds(consentSnapshot)
    val ratingPromptRepository = remember { RatingPromptRepository(context) }
    val updateCheckRepository = remember { UpdateCheckRepository(context) }
    val preferences = remember { AuroraPreferences(context) }
    val analyticsTracker = remember { FirebaseAnalyticsTracker(context) }
    val screenDeduplicator = remember { ScreenDeduplicator(analyticsTracker) }
    val entitlement by remember { EntitlementManager.getInstance(context) }.entitlement.collectAsState()
    val isAdFree = entitlement.isAdFreePaidUser
    var selectedTab by rememberSaveable { mutableIntStateOf(requestedTab ?: 0) }
    val visitedTabs = remember { mutableStateListOf<Int>() }
    val covered = LocalIsKeptWarmBehindChild.current
    var showExitDialog by remember { mutableStateOf(false) }
    var activeFunnel by remember { mutableStateOf<PurchaseFunnel?>(null) }
    val funnelStore = remember { PurchaseFunnelStore(context) }
    var funnelClaimed by remember { mutableStateOf(false) }
    var updateDecision by remember { mutableStateOf<UpdateDecision?>(null) }

    LaunchedEffect(requestedTab) {
        requestedTab?.let {
            selectedTab = it
            onRequestedTabConsumed()
        }
    }
    LaunchedEffect(selectedTab) {
        if (selectedTab !in visitedTabs) visitedTabs += selectedTab
    }
    LaunchedEffect(selectedTab, covered) {
        if (covered) return@LaunchedEffect
        val screenName = when (selectedTab) {
            0 -> "main_tab_island"
            1 -> "main_tab_features"
            2 -> "main_tab_live"
            3 -> "main_tab_settings"
            else -> "main_tab_$selectedTab"
        }
        screenDeduplicator.onScreenVisible(screenName)
    }

    LaunchedEffect(releaseConfigProvider) {
        releaseConfigProvider.refresh()
    }
    LaunchedEffect(releaseConfig.analyticsEnabled, releaseConfig.analyticsEndpoint) {
        AppAnalytics.configure(releaseConfig.analyticsEnabled, releaseConfig.analyticsEndpoint)
    }
    LaunchedEffect(releaseConfig) {
        if (!releaseConfig.updateEnabled) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (!updateCheckRepository.shouldCheck(now, releaseConfig.updateCheckIntervalHours)) {
            return@LaunchedEffect
        }
        updateCheckRepository.markChecked(now)
        val decision = evaluateUpdate(context, releaseConfig)
        updateDecision = decision.takeUnless {
            it.type == UpdateType.SOFT &&
                updateCheckRepository.dismissedVersionCode() == it.latestVersionCode
        }
    }
    LaunchedEffect(Unit) {
        ratingPromptRepository.recordAppOpenOnce()
    }
    LaunchedEffect(isAdFree, covered, releaseConfig.premiumEnabled, releaseConfig.premiumPaywallEnabled) {
        if (isAdFree || covered || !releaseConfig.premiumEnabled || !releaseConfig.premiumPaywallEnabled) {
            activeFunnel = null
            return@LaunchedEffect
        }
        val today = LocalDate.now()
        if (funnelStore.lastShownDay() == today.toString()) return@LaunchedEffect
        if (!funnelClaimed && !FullscreenAdCoordinator.canInterrupt()) return@LaunchedEffect
        funnelClaimed = true
        FullscreenAdCoordinator.markInterrupted()
        activeFunnel = PurchaseFunnelCatalog.select(today, funnelStore.welcomeSeen())
    }
    LaunchedEffect(selectedTab, covered, releaseConfig.ratingEnabled) {
        if (selectedTab != 0 || covered || !releaseConfig.ratingEnabled) {
            return@LaunchedEffect
        }
        delay(60_000L)
        val activity = context as? Activity ?: return@LaunchedEffect
        if (FullscreenAdCoordinator.canInterrupt() && ratingPromptRepository.shouldPrompt(enabled = releaseConfig.ratingEnabled)) {
            FullscreenAdCoordinator.markInterrupted()
            ratingPromptRepository.markReviewRequested()
            InAppReview.request(activity)
        }
    }
    fun selectTab(nextTab: Int) {
        if (nextTab == selectedTab) return
        // Navigation never waits for an ad: switch first, then show once the fade-through has settled.
        selectedTab = nextTab
        FullscreenAdCoordinator.onTabSwitch()
        val activity = context as? Activity ?: return
        val enabled = AdPlacements.isEnabled(AdPlacements.TAB_INTERSTITIAL, releaseConfig)
        scope.launch {
            delay(TAB_AD_SETTLE_MILLIS)
            if (!FullscreenAdCoordinator.canInterrupt()) return@launch
            if (InterstitialAds.showIfEligible(activity, AdPlacements.TAB_INTERSTITIAL, enabled, countTabSwitches = true)) {
                FullscreenAdCoordinator.markInterrupted()
            }
        }
    }

    fun requestUpdateCheck() {
        scope.launch {
            releaseConfigProvider.refresh()
            val snapshot = releaseConfigProvider.config.first()
            val now = System.currentTimeMillis()
            updateCheckRepository.markChecked(now)
            val decision = evaluateUpdate(context, snapshot)
            updateDecision = decision.takeUnless {
                it.type == UpdateType.SOFT &&
                    updateCheckRepository.dismissedVersionCode() == it.latestVersionCode
            }
        }
    }

    BackHandler(enabled = !covered && selectedTab != 0) {
        selectTab(0)
    }
    BackHandler(enabled = !covered && selectedTab == 0 && !showExitDialog) {
        if (FullscreenAdCoordinator.canInterrupt()) {
            FullscreenAdCoordinator.markInterrupted()
            showExitDialog = true
        } else {
            onExitRequested()
        }
    }

    val tabs = remember {
        listOf(
            NavTab("Island", PillGlyph.Notch),
            NavTab("Features", PillGlyph.Controls),
            NavTab("Live", PillGlyph.Play),
            NavTab("Settings", PillGlyph.Settings)
        )
    }

    AppBackground {
        val reduceMotion = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
        val firstTab = remember { selectedTab }
        val dockHaze = dev.chrisbanes.haze.rememberHazeState()
        Box(modifier = Modifier.fillMaxSize()) {
          Box(modifier = Modifier.fillMaxSize().appGlassSource(dockHaze)) {
            for (tab in tabs.indices) {
                if (tab == selectedTab || tab in visitedTabs) key(tab) {
                    TabLayer(
                        selected = tab == selectedTab,
                        fadeInOnFirstShow = tab != firstTab,
                        reduceMotion = reduceMotion
                    ) {
                        when (tab) {
                            0 -> PlaygroundScreen(
                                onNavigateDisplaySettings = { onOpen(AppKey.DisplaySettings) },
                                onNavigateNotificationSettings = { onOpen(AppKey.NotificationSettings) },
                                onNavigateMusicSettings = { onOpen(AppKey.MusicSettings) },
                                onNavigateCallSettings = { onOpen(AppKey.CallSettings) },
                                onNavigateBatterySettings = { onOpen(AppKey.BatterySettings) },
                                onNavigateSoundSettings = { onOpen(AppKey.SoundSettings) },
                                onNavigateQuickControl = { onOpen(AppKey.QuickControl) },
                                onNavigatePermissions = { onOpen(AppKey.PermissionHub) },
                                onNavigateVault = { selectTab(3) },
                                onNavigateToPremium = { onOpen(AppKey.Premium) },
                                onNavigateFeatures = { selectTab(1) },
                                onNavigateLive = { selectTab(2) },
                                onNavigateBatteryOptimization = { onOpen(AppKey.BatteryOptimization) },
                                onAlignCamera = { onOpen(AppKey.CameraAlignment("home_tip")) }
                            )

                            1 -> StudioScreen(
                                onNavigateDisplay = { onOpen(AppKey.DisplaySettings) },
                                onNavigateNotifications = { onOpen(AppKey.NotificationSettings) },
                                onNavigateMusic = { onOpen(AppKey.MusicSettings) },
                                onNavigateCalls = { onOpen(AppKey.CallSettings) },
                                onNavigateBattery = { onOpen(AppKey.BatterySettings) },
                                onNavigateSound = { onOpen(AppKey.SoundSettings) },
                                onNavigateQuickControl = { onOpen(AppKey.QuickControl) },
                                onNavigateGestures = { onOpen(AppKey.Gestures) },
                                onNavigateHideInApps = { onOpen(AppKey.HideInApps) },
                                onNavigateBatteryOptimization = { onOpen(AppKey.BatteryOptimization) },
                                onNavigateBluetooth = { onOpen(AppKey.BluetoothSettings) },
                                onNavigateWeather = { onOpen(AppKey.WeatherSettings) },
                                onNavigateOtherNotch = { onOpen(AppKey.OtherNotchSettings) },
                                onOpenStyleEditor = { onOpen(AppKey.StyleEditor(it)) },
                                onNavigateOrderTracking = { onOpen(AppKey.OrderTracking) },
                                onNavigateBlockedNotificationApps = { onOpen(AppKey.AppBlacklist(BlacklistMode.NOTIFICATIONS)) },
                                onNavigateBlockedMusicApps = { onOpen(AppKey.AppBlacklist(BlacklistMode.MUSIC)) },
                                onNavigatePermissions = { onOpen(AppKey.PermissionHub) },
                                onNavigateStyleStudio = { onOpen(AppKey.StyleStudio) }
                            )

                            2 -> LiveActivitiesScreen(
                                onNavigateQuickControl = { onOpen(AppKey.QuickControl) },
                                onNavigatePermissions = { onOpen(AppKey.PermissionHub) }
                            )

                            3 -> SettingsVaultScreen(
                                onNavigatePermissions = { onOpen(AppKey.PermissionHub) },
                                onNavigateLanguage = { onOpen(AppKey.Language) },
                                onNavigateTheme = { onOpen(AppKey.ThemeSettings) },
                                onNavigateGallery = { onOpen(AppKey.ComponentGallery) },
                                onNavigateAbout = { onOpen(AppKey.About) },
                                onNavigatePremium = { onOpen(AppKey.Premium) },
                                onNavigateFeedback = { onOpen(AppKey.Feedback) },
                                onCheckForUpdates = ::requestUpdateCheck,
                                onNavigateHideInApps = { onOpen(AppKey.HideInApps) },
                                onNavigateBatteryOptimization = { onOpen(AppKey.BatteryOptimization) },
                                onNavigateOtherNotch = { onOpen(AppKey.OtherNotchSettings) },
                                onNavigateFAQ = { onOpen(AppKey.FAQ) },
                                onNavigateHelpGuide = { onOpen(AppKey.HelpGuide) },
                                onNavigateGiveUsTreat = { onOpen(AppKey.GiveUsTreat) },
                                onNavigateReferralProgram = { onOpen(AppKey.ReferralProgram) },
                                openPremiumOnLaunch = false,
                                openRewardedPassOnLaunch = openRewardedPass,
                                onRewardedPassConsumed = onRewardedPassConsumed,
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange
                            )
                        }
                    }
                }
            }
          }

            BottomNavigationDock(
                tabs = tabs,
                selectedTab = selectedTab,
                onSelect = ::selectTab,
                hazeState = dockHaze,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .zIndex(2f)
            )
        }
    }

    activeFunnel?.let { funnel ->
        PurchaseFunnelSheet(
            funnel = funnel,
            onDismiss = {
                funnelStore.markShown(LocalDate.now(), funnel)
                activeFunnel = null
            }
        )
    }

    if (showExitDialog) {
        ExitConfirmationDialog(
            onDismiss = { showExitDialog = false },
            onExit = {
                showExitDialog = false
                onExitRequested()
            },
            nativeAdConfiguration = remember(releaseConfig) {
                NativeAdConfiguration.fromReleaseConfig(releaseConfig)
            },
            canRequestAds = canRequestAds,
            isExitNativeEnabled = AdPlacements.isEnabled(AdPlacements.EXIT_NATIVE, releaseConfig)
        )
    }
    when (updateDecision?.type) {
        UpdateType.FORCE -> ForceUpdateDialog(
            versionCode = updateDecision?.latestVersionCode,
            notes = updateDecision?.notes.orEmpty(),
            onUpdateClick = {
                openUpdateDestination(context, releaseConfig.updateUrl)
            }
        )
        UpdateType.SOFT -> SoftUpdateDialog(
            versionCode = updateDecision?.latestVersionCode,
            changes = updateDecision?.notes.orEmpty(),
            onUpdateClick = {
                updateDecision = null
                openUpdateDestination(context, releaseConfig.updateUrl)
            },
            onDismiss = {
                updateDecision?.latestVersionCode?.let(updateCheckRepository::markDismissed)
                updateDecision = null
            }
        )
        UpdateType.NONE, null -> Unit
    }
}

private fun evaluateUpdate(
    context: android.content.Context,
    config: com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
): UpdateDecision = UpdatePolicy.decide(
    currentVersionCode = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0)
            ).longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode
        }
    }.getOrDefault(0),
    latestVersionCode = config.latestVersionCode,
    minimumVersionCode = config.minimumVersionCode,
    enabled = config.updateEnabled,
    notes = config.updateNotes.lines().map(String::trim).filter(String::isNotBlank)
)

@Composable
private fun TabLayer(
    selected: Boolean,
    fadeInOnFirstShow: Boolean,
    reduceMotion: Boolean,
    content: @Composable () -> Unit
) {
    val alpha = remember { Animatable(if (selected && !fadeInOnFirstShow) 1f else 0f) }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        val target = if (selected) 1f else 0f
        if (alpha.value == target) return@LaunchedEffect
        if (reduceMotion) {
            alpha.snapTo(target)
            scale.snapTo(1f)
            return@LaunchedEffect
        }
        if (selected) {
            val spec = tween<Float>(AppMotion.DurationMedium, easing = AppMotion.EaseOutExpo)
            scale.snapTo(0.97f)
            launch { scale.animateTo(1f, spec) }
            alpha.animateTo(1f, spec)
        } else {
            val spec = tween<Float>(AppMotion.DurationFast, easing = AppMotion.EaseInOut)
            launch { scale.animateTo(0.99f, spec) }
            alpha.animateTo(0f, spec)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (selected) 1f else 0f)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    if (selected || alpha.value > 0f) placeable.place(0, 0)
                }
            }
            .graphicsLayer {
                this.alpha = alpha.value
                scaleX = scale.value
                scaleY = scale.value
            }
    ) { content() }
}

@Composable
private fun BottomNavigationDock(
    tabs: List<NavTab>,
    selectedTab: Int,
    onSelect: (Int) -> Unit,
    hazeState: dev.chrisbanes.haze.HazeState,
    modifier: Modifier = Modifier
) {
    val dockShape = RoundedCornerShape(AppTheme.radius.pill)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = AppTheme.spacing.xl, vertical = AppTheme.spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        val reduceMotion = com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
        val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(62.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = dockShape,
                    ambientColor = AppTheme.colors.shadowStrong,
                    spotColor = AppTheme.colors.shadowStrong
                )
                .appGlass(dockShape, hazeState)
                .border(AppTheme.stroke.hairline, AppTheme.colors.glassEdge, dockShape)
                .padding(5.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            // One indicator springs between tabs, so the selection visibly travels.
            val indicatorX by androidx.compose.animation.core.animateDpAsState(
                targetValue = tabWidth * selectedTab,
                animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
                else androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 420f),
                label = "dock_indicator"
            )
            Box(
                modifier = Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(indicatorX.roundToPx(), 0) }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(dockShape)
                    .background(AppTheme.colors.accentSoft)
            )
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = selectedTab == index
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scaleState = animateFloatAsState(
                        targetValue = if (pressed) 0.92f else 1f,
                        animationSpec = AppMotion.pressSpring(),
                        label = "tab_scale"
                    )
                    val iconScale = remember { androidx.compose.animation.core.Animatable(1f) }
                    LaunchedEffect(isSelected) {
                        if (isSelected && !reduceMotion) {
                            iconScale.snapTo(0.8f)
                            iconScale.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 500f))
                        }
                    }
                    val tint by androidx.compose.animation.animateColorAsState(
                        if (isSelected) AppTheme.colors.accent else AppTheme.colors.textSecondary,
                        label = "tab_tint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .graphicsLayer {
                                val s = scaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(dockShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = androidx.compose.ui.semantics.Role.Tab,
                                onClick = {
                                    if (!isSelected) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        PillIcon(
                            glyph = tab.glyph,
                            tint = tint,
                            size = AppTheme.size.icon,
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale.value
                                scaleY = iconScale.value
                            }
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        AppText(
                            text = tab.label,
                            style = AppTheme.typography.caption.copy(fontSize = AppTheme.typography.badge.fontSize),
                            color = tint,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
