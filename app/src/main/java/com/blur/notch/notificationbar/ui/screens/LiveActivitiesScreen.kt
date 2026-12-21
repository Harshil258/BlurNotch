package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator
import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.QuietNativePlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.model.ActionUtilityAction
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.ActionAppShortcut
import com.blur.notch.notificationbar.data.model.ActionCustomShortcut
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.DummyData
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.LiveCapabilityStatus
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.model.defaultActionSystemTiles
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.actionControlExpandedHeight
import com.blur.notch.notificationbar.ui.components.isCompactPresentation
import com.blur.notch.notificationbar.ui.components.usesCompanionBubble
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppChip
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppLargeTitle
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppProgressBar
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme

import com.blur.notch.notificationbar.ui.screens.live.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.blur.notch.notificationbar.data.model.IslandActivationPolicy
import com.blur.notch.notificationbar.data.model.IslandActivationStatus
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.service.health.IslandHealth
import kotlinx.coroutines.launch

import androidx.compose.ui.res.stringResource

@Composable
fun LiveCapabilityBadge(
    status: LiveCapabilityStatus,
    modifier: Modifier = Modifier
) {
    val (label, tint) = when (status) {
        LiveCapabilityStatus.FULLY_LIVE -> R.string.live_cap_fully_live to AppTheme.colors.success
        LiveCapabilityStatus.CONDITIONALLY_LIVE -> R.string.live_cap_conditionally_live to AppTheme.colors.accent
        LiveCapabilityStatus.PREVIEW_ONLY -> R.string.live_cap_preview_only to AppTheme.colors.warning
        LiveCapabilityStatus.UNSUPPORTED -> R.string.live_cap_unsupported to AppTheme.colors.textTertiary
    }
    AppStatusPill(text = stringResource(label), color = tint, modifier = modifier)
}

/**
 * Live tab — Focused Experience Laboratory.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveActivitiesScreen(
    onNavigateQuickControl: () -> Unit = {},
    onNavigatePermissions: () -> Unit = {}
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val catalog = remember { defaultPlaygroundCatalog }
    val categories = remember(catalog) {
        listOf(ALL_CATEGORY) + catalog.map { it.experienceCategory() }.distinct()
    }

    var selectedActivityName by remember {
        mutableStateOf(catalog.firstOrNull { it.label == "Music" }?.label ?: catalog.first().label)
    }
    var isExpandedPreviewMode by remember { mutableStateOf(true) }
    var showExperiencePicker by remember { mutableStateOf(false) }
    var pickerCategory by remember { mutableStateOf(ALL_CATEGORY) }
    var pickerSearchQuery by remember { mutableStateOf("") }

    val selectedIndex = catalog.indexOfFirst { it.label == selectedActivityName }.coerceAtLeast(0)
    val selectedSpec = catalog[selectedIndex]
    val selectedCapability = capabilityStatusFor(selectedSpec.label, selectedSpec.experienceCategory())
    val moodPalette = remember(selectedSpec.label) {
        moodPaletteFor(selectedSpec.experienceCategory(), selectedSpec.label)
    }

    // Interactive simulation states
    var isMusicPlaying by remember { mutableStateOf(true) }
    var musicProgress by remember { mutableFloatStateOf(42f) }
    var timerRemainingSeconds by remember { mutableIntStateOf(5 * 60) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var stopwatchSeconds by remember { mutableIntStateOf(14) }
    var isStopwatchRunning by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0.64f) }
    var isDownloadRunning by remember { mutableStateOf(false) }
    var deliveryProgress by remember { mutableFloatStateOf(0.62f) }
    var isDeliveryRunning by remember { mutableStateOf(false) }
    var navigationProgress by remember { mutableFloatStateOf(0f) }
    var isNavigationRunning by remember { mutableStateOf(false) }
    var sportsMinute by remember { mutableIntStateOf(78) }
    var isSportsRunning by remember { mutableStateOf(false) }
    var flightProgress by remember { mutableFloatStateOf(0.46f) }
    var isFlightRunning by remember { mutableStateOf(false) }
    var isCatalogRunning by remember { mutableStateOf(false) }
    val timerRunningByCoordinator by IslandStateManager.timerRunning.collectAsState(initial = false)

    // Overlay state, same sources and policy as Home's activation card.
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    val isIslandEnabled by preferences.islandEnabled.collectAsState(initial = true)
    val health by IslandHealth.state.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        IslandHealth.refresh(context)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) IslandHealth.refresh(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val activation = IslandActivationPolicy.evaluate(
        overlayGranted = health.accessibilityEnabled,
        overlayConnected = health.accessibilityConnected,
        notificationsGranted = health.listenerEnabled,
        notificationsConnected = health.listenerConnected,
        islandEnabled = isIslandEnabled
    )
    val islandOff = activation.status != IslandActivationStatus.RUNNING &&
        activation.status != IslandActivationStatus.STARTING

    val anyOverlaySimulationActive = isTimerRunning || isStopwatchRunning || isDownloadRunning ||
        isDeliveryRunning || isNavigationRunning || isSportsRunning || isFlightRunning || isCatalogRunning

    LaunchedEffect(anyOverlaySimulationActive) {
        FullscreenAdCoordinator.demoRunning = anyOverlaySimulationActive
    }
    DisposableEffect(Unit) {
        onDispose { FullscreenAdCoordinator.demoRunning = false }
    }

    fun clearAllSimulations() {
        isTimerRunning = false
        isStopwatchRunning = false
        isDownloadRunning = false
        isDeliveryRunning = false
        isNavigationRunning = false
        isSportsRunning = false
        isFlightRunning = false
        isCatalogRunning = false
        IslandStateManager.clearLiveActivity("preview-timer")
        IslandStateManager.clearLiveActivity("preview-stopwatch")
        IslandStateManager.clearLiveActivity("preview-download")
        IslandStateManager.clearLiveActivity("preview-delivery")
        IslandStateManager.clearLiveActivity("preview-navigation")
        IslandStateManager.clearLiveActivity("preview-sports")
        IslandStateManager.clearLiveActivity("preview-flight")
        IslandStateManager.clearLiveActivity("preview-catalog")
    }

    DisposableEffect(Unit) {
        onDispose { clearAllSimulations() }
    }

    LaunchedEffect(selectedActivityName) {
        when (selectedActivityName) {
            "Music (Paused)" -> isMusicPlaying = false
            "Music" -> isMusicPlaying = true
        }
        if (selectedActivityName != "Countdown Timer") {
            isTimerRunning = false
            IslandStateManager.clearLiveActivity("preview-timer")
        }
        if (selectedActivityName != "Active Stopwatch") {
            isStopwatchRunning = false
            IslandStateManager.clearLiveActivity("preview-stopwatch")
        }
        if (selectedActivityName != "Download Progress") {
            isDownloadRunning = false
            IslandStateManager.clearLiveActivity("preview-download")
        }
        if (selectedActivityName != "Live Delivery (Blinkit)") {
            isDeliveryRunning = false
            IslandStateManager.clearLiveActivity("preview-delivery")
        }
        if (selectedActivityName != "Turn-by-Turn Navigation") {
            isNavigationRunning = false
            IslandStateManager.clearLiveActivity("preview-navigation")
        }
        if (selectedActivityName !in setOf("Football Match", "Basketball Game", "Cricket Match")) {
            isSportsRunning = false
            IslandStateManager.clearLiveActivity("preview-sports")
        }
        if (selectedActivityName != "Flight") {
            isFlightRunning = false
            IslandStateManager.clearLiveActivity("preview-flight")
        }
        if (catalogActivityFor(context, selectedActivityName, isExpandedPreviewMode) == null) {
            isCatalogRunning = false
            IslandStateManager.clearLiveActivity("preview-catalog")
        }
    }

    LaunchedEffect(isCatalogRunning, selectedActivityName, isExpandedPreviewMode) {
        val posted = catalogActivityFor(context, selectedActivityName, isExpandedPreviewMode)
        if (posted != null && isCatalogRunning) {
            IslandStateManager.postLiveActivity(posted)
        } else {
            IslandStateManager.clearLiveActivity("preview-catalog")
        }
    }

    LaunchedEffect(isTimerRunning, timerRunningByCoordinator, selectedActivityName) {
        if (selectedActivityName == "Countdown Timer" && isTimerRunning) {
            while (timerRemainingSeconds > 0) {
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = "preview-timer",
                        kind = LiveActivityKind.TIMER,
                        title = res.getString(R.string.live_payload_timer),
                        subtitle = formatTimer(timerRemainingSeconds),
                        progress = timerRemainingSeconds / (5f * 60f),
                        isExpanded = true,
                        isRunning = timerRunningByCoordinator
                    )
                )
                kotlinx.coroutines.delay(1000L)
                if (timerRunningByCoordinator) timerRemainingSeconds -= 1
            }
            isTimerRunning = false
            IslandStateManager.clearLiveActivity("preview-timer")
        }
    }

    LaunchedEffect(isStopwatchRunning, selectedActivityName) {
        if (selectedActivityName == "Active Stopwatch" && isStopwatchRunning) {
            while (true) {
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = "preview-stopwatch",
                        kind = LiveActivityKind.STOPWATCH,
                        title = res.getString(R.string.live_stopwatch_title),
                        subtitle = formatTimer(stopwatchSeconds),
                        isExpanded = true,
                        isRunning = true
                    )
                )
                kotlinx.coroutines.delay(1000L)
                stopwatchSeconds += 1
            }
        }
    }

    LaunchedEffect(isDownloadRunning, selectedActivityName) {
        if (selectedActivityName == "Download Progress" && isDownloadRunning) {
            while (downloadProgress < 1f) {
                val pct = (downloadProgress * 100).toInt().coerceIn(0, 100)
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = "preview-download",
                        kind = LiveActivityKind.DOWNLOAD,
                        title = res.getString(R.string.live_download_title),
                        subtitle = res.getString(R.string.live_payload_download_progress, pct),
                        progress = downloadProgress,
                        isExpanded = true
                    )
                )
                kotlinx.coroutines.delay(900L)
                downloadProgress = (downloadProgress + 0.05f).coerceAtMost(1f)
            }
            IslandStateManager.postLiveActivity(
                LiveActivityInfo(
                    id = "preview-download",
                    kind = LiveActivityKind.DOWNLOAD,
                    title = res.getString(R.string.live_download_title),
                    subtitle = res.getString(R.string.live_payload_download_complete),
                    progress = 1f,
                    isExpanded = true
                )
            )
            isDownloadRunning = false
        }
    }

    LaunchedEffect(isDeliveryRunning, selectedActivityName) {
        if (selectedActivityName == "Live Delivery (Blinkit)" && isDeliveryRunning) {
            while (deliveryProgress < 1f) {
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = "preview-delivery",
                        kind = LiveActivityKind.DELIVERY,
                        title = res.getString(R.string.live_payload_delivery),
                        subtitle = deliverySubtitle(context, deliveryProgress),
                        progress = deliveryProgress,
                        isExpanded = true
                    )
                )
                kotlinx.coroutines.delay(1500L)
                deliveryProgress = (deliveryProgress + 0.06f).coerceAtMost(1f)
            }
            IslandStateManager.postLiveActivity(
                LiveActivityInfo(
                    id = "preview-delivery",
                    kind = LiveActivityKind.DELIVERY,
                    title = res.getString(R.string.live_payload_delivery),
                    subtitle = res.getString(R.string.live_delivery_delivered),
                    progress = 1f,
                    isExpanded = true
                )
            )
            isDeliveryRunning = false
        }
    }

    LaunchedEffect(isNavigationRunning, selectedActivityName) {
        if (selectedActivityName == "Turn-by-Turn Navigation" && isNavigationRunning) {
            while (navigationProgress < 1f) {
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = "preview-navigation",
                        kind = LiveActivityKind.NAVIGATION,
                        title = res.getString(R.string.live_payload_directions),
                        subtitle = navigationSubtitle(context, navigationProgress),
                        progress = navigationProgress,
                        isExpanded = true
                    )
                )
                kotlinx.coroutines.delay(1200L)
                navigationProgress = (navigationProgress + 0.08f).coerceAtMost(1f)
            }
            IslandStateManager.postLiveActivity(
                LiveActivityInfo(
                    id = "preview-navigation",
                    kind = LiveActivityKind.NAVIGATION,
                    title = res.getString(R.string.live_payload_directions),
                    subtitle = res.getString(R.string.live_nav_arrived),
                    progress = 1f,
                    isExpanded = true
                )
            )
            isNavigationRunning = false
        }
    }

    LaunchedEffect(isSportsRunning, selectedActivityName) {
        if (selectedActivityName in setOf("Football Match", "Basketball Game", "Cricket Match") && isSportsRunning) {
            while (sportsMinute < 90) {
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = "preview-sports",
                        kind = LiveActivityKind.SPORTS,
                        title = "Champions League",
                        subtitle = sportsSubtitle(context, sportsMinute),
                        progress = sportsMinute / 90f,
                        isExpanded = true
                    )
                )
                kotlinx.coroutines.delay(2000L)
                sportsMinute += 1
            }
            IslandStateManager.postLiveActivity(
                LiveActivityInfo(
                    id = "preview-sports",
                    kind = LiveActivityKind.SPORTS,
                    title = "Champions League",
                    subtitle = res.getString(R.string.live_sports_full_time_score),
                    progress = 1f,
                    isExpanded = true
                )
            )
            isSportsRunning = false
        }
    }

    LaunchedEffect(isFlightRunning, selectedActivityName) {
        if (selectedActivityName == "Flight" && isFlightRunning) {
            while (flightProgress < 1f) {
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = "preview-flight",
                        kind = LiveActivityKind.FLIGHT,
                        title = "DL 492",
                        subtitle = flightSubtitle(context, flightProgress),
                        progress = flightProgress,
                        isExpanded = true
                    )
                )
                kotlinx.coroutines.delay(1800L)
                flightProgress = (flightProgress + 0.05f).coerceAtMost(1f)
            }
            IslandStateManager.postLiveActivity(
                LiveActivityInfo(
                    id = "preview-flight",
                    kind = LiveActivityKind.FLIGHT,
                    title = "DL 492",
                    subtitle = res.getString(R.string.live_flight_landed_at_jfk),
                    progress = 1f,
                    isExpanded = true
                )
            )
            isFlightRunning = false
        }
    }

    val activeIslandState = remember(selectedSpec, isExpandedPreviewMode) {
        if (!selectedSpec.supportsExpand) {
            selectedSpec.expandedState
        } else {
            selectedSpec.previewDemoState(isExpandedPreviewMode)
        }
    }

    val clockChronometerBase = remember(selectedActivityName) {
        when (selectedActivityName) {
            "Countdown Timer" -> SystemClock.elapsedRealtime() + 299_000L
            "Active Stopwatch" -> SystemClock.elapsedRealtime() - 14_000L
            else -> 0L
        }
    }

    val currentPreviewInfo = remember(
        selectedActivityName,
        isExpandedPreviewMode,
        deliveryProgress,
        flightProgress,
        sportsMinute,
        navigationProgress,
        downloadProgress,
        isTimerRunning,
        timerRunningByCoordinator,
        stopwatchSeconds,
        isStopwatchRunning,
        clockChronometerBase
    ) {
        previewInfoFor(
            context, selectedActivityName, isExpandedPreviewMode, deliveryProgress, flightProgress,
            sportsMinute, navigationProgress, downloadProgress, isTimerRunning, timerRunningByCoordinator,
            stopwatchSeconds, isStopwatchRunning, clockChronometerBase
        )
    }

    val singlePreviewNotification = remember {
        NotificationInfo(
            id = "single-msg",
            packageName = "com.whatsapp",
            appName = res.getString(R.string.live_fixture_messages_app),
            title = "Sarah Jenkins",
            text = res.getString(R.string.live_fixture_message_text),

            isPriority = true
        )
    }
    val multiPreviewNotifications = remember {
        listOf(
            singlePreviewNotification,
            DummyData.sampleNotifications[0],
            DummyData.sampleNotifications[1]
        )
    }
    val activeNotificationsForPreview = remember(selectedActivityName) {
        if (selectedActivityName == "Single Notification") listOf(singlePreviewNotification)
        else multiPreviewNotifications
    }

    val isCompactPresentation = !isExpandedPreviewMode || activeIslandState.isCompactPresentation()

    val stageTargetHeight: Dp = stageHeightFor(activeIslandState, isCompactPresentation)

    val stageHint = when {
        selectedActivityName == "Music" || selectedActivityName == "Music (Paused)" ->
            stringResource(R.string.live_hint_music)
        selectedSpec.supportsExpand ->
            stringResource(if (isExpandedPreviewMode) R.string.live_hint_collapse else R.string.live_hint_expand)
        else -> null
    }

    AppScreen(bottomInset = rememberDockBottomInset()) {
        // 1. Clean Editorial Header
        AppLargeTitle(
            modifier = Modifier.appReveal(0),
            title = stringResource(R.string.live_title),
            subtitle = stringResource(R.string.live_subtitle)
        )

        // Island off: demos still play here, but nothing reaches the real overlay.
        if (islandOff) {
            IslandOffBanner(
                needsPermission = activation.status != IslandActivationStatus.READY_OFF,
                onTurnOn = {
                    if (activation.status == IslandActivationStatus.READY_OFF) {
                        scope.launch { preferences.setIslandEnabled(true) }
                    } else {
                        onNavigatePermissions()
                    }
                },
                modifier = Modifier.appReveal(0)
            )
            AppSectionSpacer()
        }

        // 2. Single Scenario Switcher Bar
        ScenarioSwitcherCard(
            category = stringResource(categoryLabelRes(selectedSpec.experienceCategory())),
            label = stringResource(selectedSpec.title),
            position = selectedIndex + 1,
            total = catalog.size,
            onBrowse = { showExperiencePicker = true },
            onPrevious = {
                val prev = if (selectedIndex > 0) selectedIndex - 1 else catalog.lastIndex
                selectedActivityName = catalog[prev].label
            },
            onNext = {
                val next = (selectedIndex + 1) % catalog.size
                selectedActivityName = catalog[next].label
            },
            modifier = Modifier.appReveal(0)
        )

        AppSectionSpacer()

        // 3. Spatial Glass-and-Titanium Device Viewport
        LiveStageViewport(
            palette = moodPalette,
            targetHeight = stageTargetHeight,
            showFlankingStatus = isCompactPresentation &&
                activeIslandState != IslandDemoState.MediaVolumeCompact &&
                activeIslandState != IslandDemoState.RingerVolumeCompact &&
                !activeIslandState.usesCompanionBubble(),
            hintText = stageHint,
            modifier = Modifier.appReveal(1)
        ) {
            BlurNotchPill(
                state = activeIslandState,
                timerLabel = if (selectedActivityName == "Alarm") "7:00 AM" else formatTimer(timerRemainingSeconds),
                timerProgress = (timerRemainingSeconds / (5f * 60f)).coerceIn(0f, 1f),
                timerRunning = if (isTimerRunning) timerRunningByCoordinator else true,
                liveActivityInfo = currentPreviewInfo,
                musicTrack = previewMusicTrack(
                    context,
                    (musicProgress.coerceIn(0f, 100f) / 100f * PREVIEW_MUSIC_DURATION_MS).toLong()
                ),
                musicIsPlaying = isMusicPlaying,
                notifications = activeNotificationsForPreview,
                unseenNotificationCount = activeNotificationsForPreview.size,
                bluetoothDeviceName = stringResource(R.string.live_fixture_earbuds),
                bluetoothBatteryPercent = 85,
                batteryPercent = if (selectedActivityName == "Low Battery Alert") 10 else 85,
                callContact = if (selectedActivityName == "Incoming Call (WhatsApp)") {
                    DummyData.sampleContacts[2]
                } else {
                    DummyData.sampleContacts.first()
                },
                callDurationSeconds = 252L,
                callIsDialing = false,
                callSummary = if (selectedActivityName == "Call Summary") {
                    CallRecord(
                        id = "call_summary_demo",
                        contactName = DummyData.sampleContacts.first().name,
                        phoneNumber = DummyData.sampleContacts.first().phoneNumber,
                        startedAtMillis = System.currentTimeMillis() - 252_000L,
                        durationSeconds = 252L,
                        direction = CallDirection.INCOMING
                    )
                } else null,
                actionCustomActions = if (selectedActivityName == "Quick Controls") {
                    listOf(
                        ActionCustomShortcut(actionId = "torch", label = stringResource(R.string.live_fixture_flashlight), iconKey = "torch", order = 0),
                        ActionCustomShortcut(actionId = "lock", label = stringResource(R.string.live_fixture_lock_screen), iconKey = "lock", order = 1)
                    )
                } else emptyList(),
                actionApps = if (selectedActivityName == "Quick Controls") {
                    listOf(
                        ActionAppShortcut(packageName = "com.google.android.apps.maps", appName = "Maps", order = 0),
                        ActionAppShortcut(packageName = "com.spotify.music", appName = "Spotify", order = 1),
                        ActionAppShortcut(packageName = "com.whatsapp", appName = "WhatsApp", order = 2)
                    )
                } else emptyList(),
                onTap = {
                    when {
                        selectedActivityName == "Music" || selectedActivityName == "Music (Paused)" ->
                            isMusicPlaying = !isMusicPlaying
                        selectedSpec.supportsExpand ->
                            isExpandedPreviewMode = !isExpandedPreviewMode
                    }
                },
                onUtilityAction = { utility ->
                    when (utility) {
                        ActionUtilityAction.CALL_HISTORY -> {
                            selectedActivityName = "Call Summary"
                            isExpandedPreviewMode = true
                        }
                        ActionUtilityAction.ASK_AI -> {
                            selectedActivityName = "Ask AI"
                            isExpandedPreviewMode = true
                        }
                        ActionUtilityAction.SETTINGS,
                        ActionUtilityAction.EDIT -> onNavigateQuickControl()
                        else -> Unit
                    }
                },
                onControlAction = { action ->
                    when (action) {
                        IslandControlAction.IslandClose -> {
                            if (selectedActivityName == "Ask AI") {
                                selectedActivityName = "Quick Controls"
                                isExpandedPreviewMode = true
                            }
                        }
                        IslandControlAction.TimerToggle -> {
                            if (selectedActivityName == "Active Stopwatch") {
                                isStopwatchRunning = !isStopwatchRunning
                                if (!isStopwatchRunning) IslandStateManager.clearLiveActivity("preview-stopwatch")
                            } else if (!isTimerRunning) {
                                isTimerRunning = true
                                IslandStateManager.setTimerRunning(true)
                            } else {
                                IslandStateManager.toggleTimer()
                            }
                        }
                        IslandControlAction.TimerCancel -> {
                            isTimerRunning = false
                            IslandStateManager.cancelTimer()
                            IslandStateManager.clearLiveActivity("preview-timer")
                        }
                        IslandControlAction.TimerLap -> if (selectedActivityName == "Active Stopwatch") {
                            stopwatchSeconds = 0
                        }
                        IslandControlAction.TimerAddMinute -> timerRemainingSeconds += 60
                        IslandControlAction.MusicPlayPause -> isMusicPlaying = !isMusicPlaying
                        IslandControlAction.MusicNext -> musicProgress = (musicProgress + 15f).coerceAtMost(100f)
                        IslandControlAction.MusicPrevious -> musicProgress = (musicProgress - 15f).coerceAtLeast(0f)
                        IslandControlAction.CallAccept -> {
                            if (catalog.any { it.label == "Active Call (System)" }) {
                                selectedActivityName = "Active Call (System)"
                                isExpandedPreviewMode = true
                            }
                        }
                        IslandControlAction.CallDecline,
                        IslandControlAction.CallEnd -> {
                            if (catalog.any { it.label == "Call Summary" }) {
                                selectedActivityName = "Call Summary"
                                isExpandedPreviewMode = true
                            }
                        }
                        IslandControlAction.CallSummaryDismiss -> {
                            if (catalog.any { it.label == "Minimal / Idle Cutout" }) {
                                selectedActivityName = "Minimal / Idle Cutout"
                            }
                        }
                        IslandControlAction.ScreenMirroringStop,
                        IslandControlAction.MobileDataOk,
                        IslandControlAction.TransitEndRoute,
                        IslandControlAction.VoiceMemoStop,
                        IslandControlAction.ScreenRecordingStop,
                        IslandControlAction.NearbySharePause,
                        IslandControlAction.MovedUndo -> {
                            isCatalogRunning = false
                            IslandStateManager.clearLiveActivity("preview-catalog")
                        }
                        IslandControlAction.OpenSettings,
                        IslandControlAction.MobileDataSettings,
                        IslandControlAction.ShortcutOpen,
                        IslandControlAction.EarbudsOpen,
                        IslandControlAction.SatelliteMessage -> onNavigateQuickControl()
                        else -> Unit
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))

        // Capability + Compact/Expanded Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiveCapabilityBadge(status = selectedCapability)

            if (selectedSpec.supportsExpand) {
                AppSegmented(
                    options = listOf(stringResource(R.string.live_compact), stringResource(R.string.live_expanded)),
                    selectedIndex = if (isExpandedPreviewMode) 1 else 0,
                    onOptionSelected = { isExpandedPreviewMode = it == 1 },
                    modifier = Modifier.width(172.dp)
                )
            } else {
                AppText(
                    text = stringResource(
                        if (selectedSpec.compactState == IslandDemoState.Idle) R.string.live_hardware_cutout else R.string.live_alert_card
                    ),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        if (anyOverlaySimulationActive) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
            PinnedSimulationBanner(onClear = { clearAllSimulations() })
        }

        AppSectionSpacer()

        // Experiment (default off): never loads while a demo is pinned to the overlay.
        if (!anyOverlaySimulationActive) {
            QuietNativePlacement(
                placement = AdPlacements.LIVE_NATIVE,
                size = NativeAdSize.Medium,
                modifier = Modifier.padding(bottom = AppTheme.spacing.lg)
            )
        }

        // 4. Context-Specific Controls
        AppSectionTitle(stringResource(R.string.live_interactive_controls))
        AnimatedContent(
            targetState = selectedActivityName,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "live_activity_detail"
        ) { name ->
            when (name) {
                "Music", "Music (Paused)" -> MusicActivityCard(
                    isPlaying = isMusicPlaying,
                    progress = musicProgress,
                    onTogglePlay = { isMusicPlaying = !isMusicPlaying },
                    onSeek = { musicProgress = it }
                )

                "Incoming Call (System)",
                "Incoming Call (WhatsApp)",
                "Active Call (System)",
                "Call Summary" -> CallScenarioCard(
                    title = name,
                    contact = if (name == "Incoming Call (WhatsApp)") DummyData.sampleContacts[2] else DummyData.sampleContacts.first(),
                    isIncoming = name.startsWith("Incoming"),
                    isOngoing = name == "Active Call (System)",
                    isSummary = name == "Call Summary",
                    onSimulateAccept = {
                        selectedActivityName = "Active Call (System)"
                        isExpandedPreviewMode = true
                    },
                    onSimulateEnd = {
                        selectedActivityName = "Call Summary"
                        isExpandedPreviewMode = true
                    },
                    onSimulateIncoming = {
                        selectedActivityName = "Incoming Call (System)"
                        isExpandedPreviewMode = true
                    }
                )

                "Live Delivery (Blinkit)" -> DeliveryActivityCard(
                    progress = deliveryProgress,
                    isRunning = isDeliveryRunning,
                    onToggle = {
                        if (deliveryProgress >= 1f) deliveryProgress = 0.62f
                        isDeliveryRunning = !isDeliveryRunning
                    },
                    onReset = {
                        isDeliveryRunning = false
                        deliveryProgress = 0.62f
                        IslandStateManager.clearLiveActivity("preview-delivery")
                    }
                )

                "Football Match", "Basketball Game", "Cricket Match" -> SportsActivityCard(
                    matchTitle = name,
                    minute = sportsMinute,
                    isRunning = isSportsRunning,
                    onToggle = {
                        if (sportsMinute >= 90) sportsMinute = 0
                        isSportsRunning = !isSportsRunning
                    },
                    onReset = {
                        isSportsRunning = false
                        sportsMinute = 78
                        IslandStateManager.clearLiveActivity("preview-sports")
                    }
                )

                "Flight" -> FlightActivityCard(
                    progress = flightProgress,
                    isRunning = isFlightRunning,
                    onToggle = {
                        if (flightProgress >= 1f) flightProgress = 0.46f
                        isFlightRunning = !isFlightRunning
                    },
                    onReset = {
                        isFlightRunning = false
                        flightProgress = 0.46f
                        IslandStateManager.clearLiveActivity("preview-flight")
                    }
                )

                "Countdown Timer" -> TimerActivityCard(
                    remainingSeconds = timerRemainingSeconds,
                    isRunning = isTimerRunning && timerRunningByCoordinator,
                    onToggle = {
                        if (timerRemainingSeconds <= 0) timerRemainingSeconds = 5 * 60
                        if (!isTimerRunning) {
                            isTimerRunning = true
                            IslandStateManager.setTimerRunning(true)
                        } else {
                            IslandStateManager.toggleTimer()
                        }
                    },
                    onReset = {
                        isTimerRunning = false
                        timerRemainingSeconds = 5 * 60
                        IslandStateManager.cancelTimer()
                        IslandStateManager.clearLiveActivity("preview-timer")
                    }
                )

                "Active Stopwatch" -> StopwatchActivityCard(
                    elapsedSeconds = stopwatchSeconds,
                    isRunning = isStopwatchRunning,
                    onToggle = { isStopwatchRunning = !isStopwatchRunning },
                    onReset = {
                        isStopwatchRunning = false
                        stopwatchSeconds = 0
                        IslandStateManager.clearLiveActivity("preview-stopwatch")
                    }
                )

                "Alarm" -> AlarmActivityCard(
                    isExpandedMode = isExpandedPreviewMode,
                    onToggleExpand = { isExpandedPreviewMode = !isExpandedPreviewMode }
                )

                "Download Progress" -> DownloadActivityCard(
                    progress = downloadProgress,
                    isRunning = isDownloadRunning,
                    onToggle = {
                        if (downloadProgress >= 1f) downloadProgress = 0.10f
                        isDownloadRunning = !isDownloadRunning
                    },
                    onReset = {
                        isDownloadRunning = false
                        downloadProgress = 0.64f
                        IslandStateManager.clearLiveActivity("preview-download")
                    }
                )

                "Turn-by-Turn Navigation" -> NavigationActivityCard(
                    progress = navigationProgress,
                    isRunning = isNavigationRunning,
                    onToggle = {
                        if (navigationProgress >= 1f) navigationProgress = 0f
                        isNavigationRunning = !isNavigationRunning
                    },
                    onReset = {
                        isNavigationRunning = false
                        navigationProgress = 0f
                        IslandStateManager.clearLiveActivity("preview-navigation")
                    }
                )

                else -> ExperienceDetailCard(
                    headline = stringResource(selectedSpec.headline),
                    detail = stringResource(selectedSpec.detail),
                    title = name,
                    supportsExpand = selectedSpec.supportsExpand,
                    isExpandedMode = isExpandedPreviewMode,
                    supportsLivePin = catalogActivityFor(context, name, isExpandedPreviewMode) != null,
                    isRunning = isCatalogRunning,
                    onToggleExpand = { isExpandedPreviewMode = !isExpandedPreviewMode },
                    onToggleLivePin = { isCatalogRunning = !isCatalogRunning },
                    onReset = {
                        isCatalogRunning = false
                        IslandStateManager.clearLiveActivity("preview-catalog")
                    },
                    onOpenQuickControls = onNavigateQuickControl,
                    onOpenPermissions = onNavigatePermissions
                )
            }
        }

        AppFootnote(stringResource(R.string.live_footnote))
    }

    if (showExperiencePicker) {
        ExperiencePickerSheet(
            catalog = catalog,
            categories = categories,
            selectedLabel = selectedActivityName,
            category = pickerCategory,
            onCategoryChange = { pickerCategory = it },
            query = pickerSearchQuery,
            onQueryChange = { pickerSearchQuery = it },
            onSelect = {
                selectedActivityName = it
                showExperiencePicker = false
            },
            onDismiss = { showExperiencePicker = false }
        )
    }
}
