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

@Composable
fun LiveCapabilityBadge(
    status: LiveCapabilityStatus,
    modifier: Modifier = Modifier
) {
    val (label, tint) = when (status) {
        LiveCapabilityStatus.FULLY_LIVE -> "Works automatically" to AppTheme.colors.success
        LiveCapabilityStatus.CONDITIONALLY_LIVE -> "Works when app posts it" to AppTheme.colors.accent
        LiveCapabilityStatus.PREVIEW_ONLY -> "Preview only" to AppTheme.colors.warning
        LiveCapabilityStatus.UNSUPPORTED -> "Not available on Android" to AppTheme.colors.textTertiary
    }
    AppStatusPill(text = label, color = tint, modifier = modifier)
}

private fun capabilityStatusFor(label: String, category: String): LiveCapabilityStatus = when {
    label in setOf(
        "Music", "Music (Paused)", "Countdown Timer", "Active Stopwatch", "Alarm",
        "Incoming Call (System)", "Incoming Call (WhatsApp)", "Active Call (System)", "Call Summary",
        "Battery Charging", "Low Battery Alert", "Ringer Mode Alert", "Bluetooth Connected",
        "Single Notification", "Stacked Notifications", "Multi-Notification Carousel",
        "Alerts + Music Coexistence", "Download Progress", "Quick Controls"
    ) -> LiveCapabilityStatus.FULLY_LIVE

    category in setOf("Live", "Capture", "Calls", "Controls", "System") ||
        label in setOf(
            "Live Delivery (Blinkit)", "Flight", "Football Match", "Basketball Game",
            "Cricket Match", "Turn-by-Turn Navigation", "Voice Recording", "Screen Recording",
            "NearbyShare Activity", "Live Weather", "Flashlight HUD"
        ) -> LiveCapabilityStatus.CONDITIONALLY_LIVE

    else -> LiveCapabilityStatus.PREVIEW_ONLY
}

private data class StageMoodPalette(
    val base: Color,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val horizonTint: Color
)

// One stage for every activity: graphite with soft white and gold light, same as AppStage and the paywall hero.
private val LiveStagePalette = StageMoodPalette(
    base = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.stageBottom,
    primaryGlow = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.textSecondary,
    secondaryGlow = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.pro,
    horizonTint = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.textSecondary
)

@Suppress("UNUSED_PARAMETER")
private fun moodPaletteFor(category: String, label: String): StageMoodPalette = LiveStagePalette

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
    val catalog = remember { defaultPlaygroundCatalog }
    val categories = remember(catalog) {
        listOf("All") + catalog.map { it.experienceCategory() }.distinct()
    }

    var selectedActivityName by remember {
        mutableStateOf(catalog.firstOrNull { it.label == "Music" }?.label ?: catalog.first().label)
    }
    var isExpandedPreviewMode by remember { mutableStateOf(true) }
    var showExperiencePicker by remember { mutableStateOf(false) }
    var pickerCategory by remember { mutableStateOf("All") }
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
        if (catalogActivityFor(selectedActivityName, isExpandedPreviewMode) == null) {
            isCatalogRunning = false
            IslandStateManager.clearLiveActivity("preview-catalog")
        }
    }

    LaunchedEffect(isCatalogRunning, selectedActivityName, isExpandedPreviewMode) {
        val posted = catalogActivityFor(selectedActivityName, isExpandedPreviewMode)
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
                        title = "Timer",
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
                        title = "Stopwatch",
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
                        title = "Firmware Update",
                        subtitle = "$pct% · 2.4 MB/s",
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
                    title = "Firmware Update",
                    subtitle = "100% · Complete",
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
                        title = "Delivery",
                        subtitle = deliverySubtitle(deliveryProgress),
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
                    title = "Delivery",
                    subtitle = "Delivered",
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
                        title = "Directions",
                        subtitle = navigationSubtitle(navigationProgress),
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
                    title = "Directions",
                    subtitle = "Arrived",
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
                        subtitle = sportsSubtitle(sportsMinute),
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
                    subtitle = "Full time · 2–1",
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
                        subtitle = flightSubtitle(flightProgress),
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
                    subtitle = "Landed at JFK",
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
        when (selectedActivityName) {
            "Countdown Timer" -> LiveActivityInfo(
                id = "preview-timer",
                kind = LiveActivityKind.TIMER,
                title = "Timer",
                showChronometer = true,
                chronometerBaseElapsedRealtime = clockChronometerBase,
                chronometerCountDown = true,
                isExpanded = isExpandedPreviewMode,
                isRunning = if (isTimerRunning) timerRunningByCoordinator else true
            )
            "Active Stopwatch" -> LiveActivityInfo(
                id = "preview-stopwatch",
                kind = LiveActivityKind.STOPWATCH,
                title = "Stopwatch",
                subtitle = formatTimer(stopwatchSeconds),
                isExpanded = isExpandedPreviewMode,
                isRunning = isStopwatchRunning
            )
            "Alarm" -> LiveActivityInfo(
                id = "preview-alarm",
                kind = LiveActivityKind.ALARM,
                title = "7:00 AM",
                isExpanded = isExpandedPreviewMode
            )
            "Download Progress" -> LiveActivityInfo(
                id = "preview-download",
                kind = LiveActivityKind.DOWNLOAD,
                title = "Firmware Update",
                subtitle = if (downloadProgress >= 1f) {
                    "100% · Complete"
                } else {
                    "${(downloadProgress * 100).toInt()}% · 2.4 MB/s"
                },
                progress = downloadProgress,
                isExpanded = isExpandedPreviewMode
            )
            "Live Delivery (Blinkit)" -> LiveActivityInfo(
                id = "preview-delivery",
                kind = LiveActivityKind.DELIVERY,
                title = "Blinkit",
                subtitle = deliverySubtitle(deliveryProgress),
                progress = deliveryProgress,
                isExpanded = isExpandedPreviewMode,
                entityName = "Blinkit",
                secondaryText = "10 mins away",
                statusBadgeText = if (deliveryProgress >= 1f) "DELIVERED" else if (deliveryProgress >= 0.86f) "ARRIVING" else "ON THE WAY",
                primaryMetric = if (deliveryProgress >= 1f) "Delivered just now" else "Arrives in 10 mins",
                secondaryMetric = "Driver on the way",
                actionPhoneNumber = "18005550199",
                isLiveSource = false
            )
            "Football Match" -> LiveActivityInfo(
                id = "preview-sports",
                kind = LiveActivityKind.SPORTS,
                title = "UEFA Champions League",
                subtitle = sportsSubtitle(sportsMinute),
                progress = sportsMinute / 90f,
                isExpanded = isExpandedPreviewMode,
                entityName = "UEFA Champions League",
                secondaryText = "RMA 2 - 1 MCI",
                statusBadgeText = if (sportsMinute >= 90) "FULL TIME" else "$sportsMinute' LIVE",
                primaryMetric = "RMA 2",
                secondaryMetric = "1 MCI",
                isLiveSource = false
            )
            "Basketball Game" -> LiveActivityInfo(
                id = "preview-sports",
                kind = LiveActivityKind.SPORTS,
                title = "NBA Live",
                subtitle = "Q4 · 02:14",
                progress = 0.85f,
                isExpanded = isExpandedPreviewMode,
                sourceStyle = "basketball",
                entityName = "NBA",
                secondaryText = "LAL 104 - 98 GSW",
                statusBadgeText = "Q4 LIVE",
                primaryMetric = "LAL 104",
                secondaryMetric = "98 GSW",
                isLiveSource = false
            )
            "Cricket Match" -> LiveActivityInfo(
                id = "preview-sports",
                kind = LiveActivityKind.SPORTS,
                title = "India vs Australia",
                subtitle = "42.3 ov · Live",
                progress = 0.84f,
                isExpanded = isExpandedPreviewMode,
                sourceStyle = "cricket",
                entityName = "IND vs AUS",
                secondaryText = "IND 248/4",
                statusBadgeText = "42.3 OV",
                primaryMetric = "248/4",
                secondaryMetric = "AUS",
                isLiveSource = false
            )
            "Flight" -> LiveActivityInfo(
                id = "preview-flight",
                kind = LiveActivityKind.FLIGHT,
                title = "Delta Air Lines · DL 492",
                subtitle = flightSubtitle(flightProgress),
                progress = flightProgress,
                isExpanded = isExpandedPreviewMode,
                entityName = "Delta Air Lines · DL 492",
                secondaryText = "San Francisco to New York",
                statusBadgeText = if (flightProgress >= 1f) "LANDED" else "IN FLIGHT",
                primaryMetric = "Gate B14 · Terminal 2",
                secondaryMetric = flightSubtitle(flightProgress),
                isLiveSource = false
            )
            "Turn-by-Turn Navigation" -> LiveActivityInfo(
                id = "preview-navigation",
                kind = LiveActivityKind.NAVIGATION,
                title = "Google Maps",
                subtitle = navigationSubtitle(navigationProgress),
                progress = navigationProgress,
                isExpanded = isExpandedPreviewMode,
                entityName = "Market St & 4th",
                secondaryText = "Downtown · San Francisco",
                statusBadgeText = "IN 200 FT",
                primaryMetric = if (navigationProgress >= 1f) "Arrived" else "200 ft",
                secondaryMetric = "I-280 North",
                maneuverType = "right",
                isLiveSource = false
            )
            "Voice Recording" -> LiveActivityInfo(
                id = "preview-catalog",
                kind = LiveActivityKind.VOICE_MEMO,
                title = "Voice Memos",
                subtitle = "Recording · 00:45",
                isExpanded = isExpandedPreviewMode
            )
            "Screen Recording" -> LiveActivityInfo(
                id = "preview-catalog",
                kind = LiveActivityKind.SCREEN_RECORDING,
                title = "Screen Recording",
                subtitle = "00:32",
                isExpanded = isExpandedPreviewMode
            )
            "Live Weather" -> LiveActivityInfo(
                id = "preview-weather",
                kind = LiveActivityKind.WEATHER,
                title = "32°",
                subtitle = "Sunny",
                entityName = "Surat",
                secondaryText = "H:36°  L:24°",
                isExpanded = isExpandedPreviewMode
            )
            "Ask AI" -> LiveActivityInfo(
                id = "preview-ask-ai",
                kind = LiveActivityKind.ASK_AI,
                title = "Ask anything...",
                subtitle = "Assistant",
                isExpanded = isExpandedPreviewMode,
                isRunning = true
            )
            else -> null
        }
    }

    val singlePreviewNotification = remember {
        NotificationInfo(
            id = "single-msg",
            packageName = "com.whatsapp",
            appName = "Messages",
            title = "Sarah Jenkins",
            text = "Hey! Are we still meeting for lunch?",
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

    val stageTargetHeight: Dp = if (isCompactPresentation) 124.dp else when (activeIslandState) {
        IslandDemoState.MusicExpanded -> 196.dp
        IslandDemoState.ShortcutExpanded -> 180.dp
        IslandDemoState.ActionControlExpanded -> actionControlExpandedHeight(
            systemTilesCount = defaultActionSystemTiles.size,
            hasCustomActions = true,
            hasApps = true,
            hasContacts = false
        ) + 46.dp
        IslandDemoState.DeliveryExpanded -> 252.dp
        IslandDemoState.NotificationImage -> 260.dp
        IslandDemoState.SportsExpanded,
        IslandDemoState.CricketExpanded -> 224.dp
        IslandDemoState.FlightExpanded,
        IslandDemoState.AirplaneAlert,
        IslandDemoState.TransportActivity,
        IslandDemoState.ScreenMirroringAlert,
        IslandDemoState.FlightTrackerExpanded,
        IslandDemoState.MobileDataAlert,
        IslandDemoState.SubscriptionPricing,
        IslandDemoState.TransitRouteAlert,
        IslandDemoState.CallExpanded -> 232.dp
        IslandDemoState.VideoCallCallExpanded,
        IslandDemoState.SharedMediaCallExpanded -> 236.dp
        IslandDemoState.CallSummaryExpanded -> 182.dp
        IslandDemoState.WeatherExpanded -> 190.dp
        IslandDemoState.StandByClockExpanded -> 196.dp
        IslandDemoState.BasketballExpanded -> 234.dp
        IslandDemoState.NavigationExpanded -> 186.dp
        IslandDemoState.DownloadExpanded -> 124.dp
        else -> 168.dp
    }

    val stageHint = when {
        selectedActivityName == "Music" || selectedActivityName == "Music (Paused)" ->
            "Tap the island to play or pause"
        selectedSpec.supportsExpand ->
            if (isExpandedPreviewMode) "Tap island to collapse" else "Tap island to expand"
        else -> null
    }

    AppScreen(bottomInset = rememberDockBottomInset()) {
        // 1. Clean Editorial Header
        AppLargeTitle(
            modifier = Modifier.appReveal(0),
            title = "Live activities",
            subtitle = "Preview and interact with every island experience"
        )

        // 2. Single Scenario Switcher Bar
        AppCard(
            modifier = Modifier.appReveal(0),
            padding = AppTheme.spacing.md
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(AppTheme.radius.md))
                        .clickable(role = Role.Button) { showExperiencePicker = true }
                        .padding(horizontal = AppTheme.spacing.xs, vertical = 4.dp)
                ) {
                    AppText(
                        text = "${selectedSpec.experienceCategory().uppercase()} · ${selectedIndex + 1} OF ${catalog.size}",
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.accent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AppText(
                        text = selectedSpec.label,
                        style = AppTheme.typography.h3,
                        color = AppTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AppIconButton(
                    glyph = PillGlyph.ChevronLeft,
                    contentDescription = "Previous scenario",
                    onClick = {
                        val prev = if (selectedIndex > 0) selectedIndex - 1 else catalog.lastIndex
                        selectedActivityName = catalog[prev].label
                    }
                )
                AppIconButton(
                    glyph = PillGlyph.ChevronRight,
                    contentDescription = "Next scenario",
                    onClick = {
                        val next = (selectedIndex + 1) % catalog.size
                        selectedActivityName = catalog[next].label
                    }
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(AppTheme.radius.md))
                        .background(AppTheme.colors.surfaceVariant)
                        .clickable(role = Role.Button) { showExperiencePicker = true }
                        .padding(horizontal = AppTheme.spacing.md),
                    contentAlignment = Alignment.Center
                ) {
                    AppText(
                        text = "Browse",
                        style = AppTheme.typography.button,
                        color = AppTheme.colors.textPrimary
                    )
                }
            }
        }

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
                bluetoothDeviceName = "Earbuds",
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
                        ActionCustomShortcut(actionId = "torch", label = "Flashlight", iconKey = "torch", order = 0),
                        ActionCustomShortcut(actionId = "lock", label = "Lock Screen", iconKey = "lock", order = 1)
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
                    options = listOf("Compact", "Expanded"),
                    selectedIndex = if (isExpandedPreviewMode) 1 else 0,
                    onOptionSelected = { isExpandedPreviewMode = it == 1 },
                    modifier = Modifier.width(172.dp)
                )
            } else {
                AppText(
                    text = if (selectedSpec.compactState == IslandDemoState.Idle) "Hardware cutout" else "Alert card",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        if (anyOverlaySimulationActive) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppTheme.radius.md))
                    .background(AppTheme.colors.success.copy(alpha = 0.12f))
                    .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppText(
                    text = "Simulation pinned to your live overlay",
                    style = AppTheme.typography.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.success
                )
                AppText(
                    text = "Clear",
                    style = AppTheme.typography.caption,
                    fontWeight = FontWeight.SemiBold,
                    color = AppTheme.colors.error,
                    modifier = Modifier
                        .clickable { clearAllSimulations() }
                        .padding(horizontal = AppTheme.spacing.xs, vertical = 4.dp)
                )
            }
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
        AppSectionTitle("Interactive controls")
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
                    headline = selectedSpec.headline,
                    detail = selectedSpec.detail,
                    title = name,
                    supportsExpand = selectedSpec.supportsExpand,
                    isExpandedMode = isExpandedPreviewMode,
                    supportsLivePin = catalogActivityFor(name, isExpandedPreviewMode) != null,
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

        AppFootnote("Previews use sample payloads. Live system and app events appear automatically when active.")
    }

    if (showExperiencePicker) {
        val matchingSpecs = remember(pickerCategory, pickerSearchQuery, catalog) {
            val q = pickerSearchQuery.trim()
            catalog.filter { item ->
                val matchesCategory = pickerCategory == "All" || item.experienceCategory() == pickerCategory
                val matchesQuery = q.isEmpty() ||
                    item.label.contains(q, ignoreCase = true) ||
                    item.detail.contains(q, ignoreCase = true) ||
                    item.experienceCategory().contains(q, ignoreCase = true)
                matchesCategory && matchesQuery
            }
        }

        AppSheet(
            onDismiss = { showExperiencePicker = false },
            title = "All experiences",
            subtitle = "${catalog.size} Blur notch notification bar scenarios",
            showClose = true
        ) {
            AppSearchField(
                query = pickerSearchQuery,
                onQueryChange = { pickerSearchQuery = it },
                placeholder = "Search scenarios"
            )

            Spacer(modifier = Modifier.height(AppTheme.spacing.md))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
            ) {
                categories.forEach { category ->
                    AppChip(
                        label = category,
                        selected = pickerCategory == category,
                        onClick = { pickerCategory = category }
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

            if (matchingSpecs.isEmpty()) {
                AppText(
                    text = "No matching scenarios",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.padding(vertical = AppTheme.spacing.lg)
                )
            } else {
                AppListCard {
                    matchingSpecs.forEachIndexed { idx, spec ->
                        if (idx > 0) AppRowDivider()
                        val isCurrent = spec.label == selectedActivityName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedActivityName = spec.label
                                    showExperiencePicker = false
                                }
                                .heightIn(min = 56.dp)
                                .padding(
                                    horizontal = AppTheme.layout.cardPadding,
                                    vertical = AppTheme.spacing.sm
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = spec.label,
                                    style = AppTheme.typography.body,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isCurrent) AppTheme.colors.accent else AppTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                AppText(
                                    text = "${spec.experienceCategory()} · ${spec.detail}",
                                    style = AppTheme.typography.caption,
                                    color = AppTheme.colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                                PillIcon(
                                    glyph = PillGlyph.Check,
                                    tint = AppTheme.colors.accent,
                                    size = 16.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Spatial Glass-and-Titanium Viewport:
 * Concentric outer bezel (46dp) + inner display glass (44dp), mood-reactive atmospheric mesh canvas,
 * delicate horizon contour wave, and inline status glyphs that fade smoothly when the island expands.
 */
@Composable
private fun LiveStageViewport(
    palette: StageMoodPalette,
    targetHeight: Dp,
    showFlankingStatus: Boolean,
    hintText: String?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val outerShape = RoundedCornerShape(46.dp)
    val innerShape = RoundedCornerShape(44.dp)

    val animatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = AppMotion.layoutSpring(),
        label = "viewport_height"
    )
    val baseColor by animateColorAsState(palette.base, tween(500), label = "mood_base")
    val primaryGlow by animateColorAsState(palette.primaryGlow, tween(500), label = "mood_primary")
    val secondaryGlow by animateColorAsState(palette.secondaryGlow, tween(500), label = "mood_secondary")
    val horizonTint by animateColorAsState(palette.horizonTint, tween(500), label = "mood_horizon")

    val statusAlpha by animateFloatAsState(
        targetValue = if (showFlankingStatus) 0.90f else 0f,
        animationSpec = tween(220),
        label = "flank_status_alpha"
    )

    val rimBrush = Brush.verticalGradient(
        listOf(
            Color(0xFF8E8E93).copy(alpha = if (AppTheme.isDark) 0.45f else 0.55f),
            Color(0xFF3A3A3C).copy(alpha = 0.70f),
            Color(0xFF1C1C1E).copy(alpha = 0.85f)
        )
    )

    // Titanium outer hardware shell
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = animatedHeight)
            .shadow(
                elevation = 14.dp,
                shape = outerShape,
                ambientColor = primaryGlow.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(outerShape)
            .background(com.blur.notch.notificationbar.ui.theme.DarkColorTokens.background)
            .border(1.5.dp, rimBrush, outerShape)
            .padding(3.dp)
    ) {
        // Inner glass display surface
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = (animatedHeight - 6.dp).coerceAtLeast(80.dp))
                .clip(innerShape)
                .background(baseColor)
                .border(0.6.dp, Color.White.copy(alpha = 0.14f), innerShape),
            contentAlignment = Alignment.TopCenter
        ) {
            val canFitStatus = maxWidth >= 336.dp

            // Layered atmospheric mesh + subtle horizon light wave
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Primary ambient wash (upper-left)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryGlow.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.22f),
                        radius = w * 0.72f
                    )
                )
                // Secondary counter-wash (lower-right)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryGlow.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(w * 0.84f, h * 0.88f),
                        radius = w * 0.65f
                    )
                )
                // Soft top glass specular sheen
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                        startY = 0f,
                        endY = h * 0.30f
                    )
                )

                // Fluid horizon wave near lower edge of viewport
                val wavePath = Path().apply {
                    moveTo(0f, h * 0.76f)
                    cubicTo(
                        w * 0.28f, h * 0.60f,
                        w * 0.68f, h * 0.94f,
                        w, h * 0.70f
                    )
                }
                val waveFill = Path().apply {
                    addPath(wavePath)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = waveFill,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            horizonTint.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        startY = h * 0.58f,
                        endY = h
                    )
                )
                drawPath(
                    path = wavePath,
                    color = horizonTint.copy(alpha = 0.26f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Inline smartphone status bar flanking the compact Blur notch notification bar pill
            if (canFitStatus && statusAlpha > 0.01f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp, start = 22.dp, end = 22.dp)
                        .graphicsLayer { alpha = statusAlpha },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppText(
                        text = "9:41",
                        style = AppTheme.typography.caption,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PillIcon(glyph = PillGlyph.Cellular, tint = Color.White, size = 12.dp)
                        PillIcon(glyph = PillGlyph.Wifi, tint = Color.White, size = 12.dp)
                        PillIcon(glyph = PillGlyph.Battery, tint = Color.White, size = 15.dp)
                    }
                }
            }

            // Blur notch notification bar Pill + Optional subtle bottom hint inside the glass display
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 11.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                    content = content
                )
                if (hintText != null) {
                    Spacer(modifier = Modifier.height(if (showFlankingStatus) 34.dp else 10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AppTheme.radius.pill))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = AppTheme.spacing.md, vertical = 4.dp)
                    ) {
                        AppText(
                            text = hintText,
                            style = AppTheme.typography.caption,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun catalogActivityFor(label: String, isExpanded: Boolean): LiveActivityInfo? = when (label) {
    "Voice Recording" -> LiveActivityInfo("preview-catalog", LiveActivityKind.VOICE_MEMO, "Voice Memos", "Recording", isExpanded = isExpanded)
    "Screen Recording" -> LiveActivityInfo("preview-catalog", LiveActivityKind.SCREEN_RECORDING, "Screen Recording", "Recording", isExpanded = isExpanded)
    "NearbyShare Activity" -> LiveActivityInfo("preview-catalog", LiveActivityKind.AIR_DROP, "NearbyShare", "Receiving", progress = 0.68f, isExpanded = isExpanded)
    else -> null
}

// =============================================================================
// CALLS
// =============================================================================

@Composable
private fun CallScenarioCard(
    title: String,
    contact: ContactInfo,
    isIncoming: Boolean,
    isOngoing: Boolean,
    isSummary: Boolean,
    onSimulateAccept: () -> Unit,
    onSimulateEnd: () -> Unit,
    onSimulateIncoming: () -> Unit
) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.success.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(
                    glyph = if (isSummary) PillGlyph.EndCall else PillGlyph.Phone,
                    tint = if (isSummary) AppTheme.colors.textSecondary else AppTheme.colors.success,
                    size = 20.dp
                )
            }
            Spacer(modifier = Modifier.width(AppTheme.spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = contact.name,
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary
                )
                AppText(
                    text = when {
                        isIncoming -> "$title · Ringing preview"
                        isOngoing -> "04:12 · Active call controls"
                        else -> "Call ended · Redial & message actions"
                    },
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        when {
            isIncoming -> {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                    AppButton(
                        text = "Simulate answer",
                        glyph = PillGlyph.Phone,
                        onClick = onSimulateAccept,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false
                    )
                    AppButton(
                        text = "Simulate decline",
                        glyph = PillGlyph.EndCall,
                        style = AppButtonStyle.Secondary,
                        onClick = onSimulateEnd,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false
                    )
                }
            }
            isOngoing -> {
                AppButton(
                    text = "Simulate end call",
                    glyph = PillGlyph.EndCall,
                    style = AppButtonStyle.Destructive,
                    onClick = onSimulateEnd
                )
            }
            else -> {
                AppButton(
                    text = "Simulate incoming call",
                    glyph = PillGlyph.Phone,
                    style = AppButtonStyle.Secondary,
                    onClick = onSimulateIncoming
                )
            }
        }
    }
}

// =============================================================================
// GENERIC CONTEXT CARD
// =============================================================================

@Composable
private fun ExperienceDetailCard(
    headline: String,
    detail: String,
    title: String,
    supportsExpand: Boolean,
    isExpandedMode: Boolean,
    supportsLivePin: Boolean,
    isRunning: Boolean,
    onToggleExpand: () -> Unit,
    onToggleLivePin: () -> Unit,
    onReset: () -> Unit,
    onOpenQuickControls: () -> Unit,
    onOpenPermissions: () -> Unit
) {
    AppCard {
        AppText(
            text = headline,
            style = AppTheme.typography.h3,
            color = AppTheme.colors.textPrimary
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
        AppText(
            text = detail,
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        when {
            supportsLivePin -> {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                    AppButton(
                        text = if (isRunning) "Stop live preview" else "Pin to live island",
                        glyph = if (isRunning) PillGlyph.Stop else PillGlyph.Play,
                        onClick = onToggleLivePin,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false
                    )
                    AppButton(
                        text = "Reset",
                        glyph = PillGlyph.Reset,
                        style = AppButtonStyle.Secondary,
                        onClick = onReset,
                        modifier = Modifier.weight(0.75f),
                        fillMaxWidth = false
                    )
                }
            }
            title == "Quick Controls" -> {
                AppButton(
                    text = "Customize quick control tiles",
                    glyph = PillGlyph.Controls,
                    style = AppButtonStyle.Secondary,
                    onClick = onOpenQuickControls
                )
            }
            supportsExpand -> {
                AppButton(
                    text = if (isExpandedMode) "Show compact presentation" else "Show expanded presentation",
                    glyph = PillGlyph.Play,
                    style = AppButtonStyle.Secondary,
                    onClick = onToggleExpand
                )
            }
            else -> {
                AppButton(
                    text = "Review permissions",
                    glyph = PillGlyph.Shield,
                    style = AppButtonStyle.Secondary,
                    onClick = onOpenPermissions
                )
            }
        }
    }
}

// =============================================================================
// MUSIC
// =============================================================================

@Composable
private fun MusicActivityCard(
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val eqBar1 = transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq1"
    )
    val eqBar2 = transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq2"
    )
    val eqBar3 = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "eq3"
    )

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.music_album_art),
                contentDescription = "Heat Waves album artwork",
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(AppTheme.radius.md)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(AppTheme.spacing.md))

            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "Heat Waves",
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1
                )
                AppText(
                    text = "Glass Animals · Dreamland",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    maxLines = 1
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .height(20.dp)
                    .padding(start = AppTheme.spacing.sm)
            ) {
                listOf(
                    if (isPlaying) eqBar1.value else 0.35f,
                    if (isPlaying) eqBar2.value else 0.55f,
                    if (isPlaying) eqBar3.value else 0.30f
                ).forEach { fraction ->
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height((20f * fraction).dp)
                            .clip(RoundedCornerShape(AppTheme.radius.pill))
                            .background(if (isPlaying) AppTheme.colors.accent else AppTheme.colors.textTertiary)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        AppSlider(
            title = "Playback",
            value = progress,
            valueRange = 0f..100f,
            onValueChange = onSeek,
            valueFormatter = { value ->
                val current = (value * 2.41f).toInt()
                val remaining = (241 - current).coerceAtLeast(0)
                "${current / 60}:${(current % 60).toString().padStart(2, '0')} · -${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}"
            }
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TransportButton(
                glyph = PillGlyph.Backward,
                onClick = { onSeek((progress - 12f).coerceAtLeast(0f)) }
            )
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.accent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onTogglePlay
                    ),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(
                    glyph = if (isPlaying) PillGlyph.Pause else PillGlyph.Play,
                    tint = AppTheme.colors.onAccent,
                    size = 22.dp
                )
            }
            TransportButton(
                glyph = PillGlyph.Forward,
                onClick = { onSeek((progress + 12f).coerceAtMost(100f)) }
            )
        }
    }
}

@Composable
private fun TransportButton(glyph: PillGlyph, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(AppTheme.colors.surfaceVariant)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        PillIcon(glyph = glyph, tint = AppTheme.colors.textPrimary, size = 18.dp)
    }
}

// =============================================================================
// TIMER / STOPWATCH / ALARM / DOWNLOAD
// =============================================================================

@Composable
private fun TimerActivityCard(
    remainingSeconds: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText("Countdown Timer", style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = if (isRunning) "Counting down live" else "Ready to test",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = formatTimer(remainingSeconds),
                style = AppTheme.typography.h1,
                fontFamily = FontFamily.Monospace,
                color = if (isRunning) AppTheme.colors.accent else AppTheme.colors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppProgressBar(progress = (remainingSeconds / (5f * 60f)).coerceIn(0f, 1f))
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = if (isRunning) "Pause" else "Start",
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = "Reset",
                glyph = PillGlyph.Reset,
                style = AppButtonStyle.Secondary,
                onClick = onReset,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
        }
    }
}

@Composable
private fun StopwatchActivityCard(
    elapsedSeconds: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText("Stopwatch", style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = if (isRunning) "Elapsed time active" else "Tap start to run",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = formatTimer(elapsedSeconds),
                style = AppTheme.typography.h1,
                fontFamily = FontFamily.Monospace,
                color = if (isRunning) AppTheme.colors.success else AppTheme.colors.textPrimary
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = if (isRunning) "Pause" else "Start",
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = "Reset",
                glyph = PillGlyph.Reset,
                style = AppButtonStyle.Secondary,
                onClick = onReset,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
        }
    }
}

@Composable
private fun AlarmActivityCard(
    isExpandedMode: Boolean,
    onToggleExpand: () -> Unit
) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText("Wake Up Alarm", style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = "Appears automatically when an alarm fires",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = "7:00",
                style = AppTheme.typography.h1,
                fontFamily = FontFamily.Monospace,
                color = AppTheme.colors.warning
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        AppButton(
            text = if (isExpandedMode) "Show compact presentation" else "Show expanded presentation",
            glyph = PillGlyph.Play,
            style = AppButtonStyle.Secondary,
            onClick = onToggleExpand
        )
    }
}

@Composable
private fun DownloadActivityCard(
    progress: Float,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val pct = (progress * 100).toInt().coerceIn(0, 100)
    val tint = if (progress >= 1f) AppTheme.colors.success else AppTheme.colors.accent

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText("Firmware Update", style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = if (progress >= 1f) "Download complete" else "Downloading · 2.4 MB/s",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = "$pct%",
                style = AppTheme.typography.h2,
                fontFamily = FontFamily.Monospace,
                color = tint
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppProgressBar(progress = progress, color = tint)
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = if (isRunning) "Pause" else if (progress >= 1f) "Replay" else "Start",
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = "Reset",
                glyph = PillGlyph.Reset,
                style = AppButtonStyle.Secondary,
                onClick = onReset,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
        }
    }
}

private fun formatTimer(seconds: Int): String =
    "%02d:%02d".format(seconds / 60, seconds % 60)

private fun deliverySubtitle(progress: Float): String = when {
    progress >= 1f -> "Delivered"
    progress >= 0.86f -> "Arriving now"
    progress >= 0.72f -> "On the way"
    else -> "Picked up"
}

private fun navigationSubtitle(progress: Float): String = when {
    progress >= 1f -> "Arrived"
    progress >= 0.72f -> "Almost there · 3 min"
    progress >= 0.36f -> "Continue straight · 8 min"
    else -> "Leave now · 12 min"
}

private fun sportsSubtitle(minute: Int): String =
    if (minute >= 90) "Full time · 2–1" else "$minute' · 2–1"

private fun flightSubtitle(progress: Float): String = when {
    progress >= 1f -> "Landed at JFK"
    progress >= 0.72f -> "35 min remaining"
    progress >= 0.5f -> "1h 20m remaining"
    else -> "2h 15m remaining"
}

// =============================================================================
// DELIVERY
// =============================================================================

@Composable
private fun DeliveryActivityCard(
    progress: Float,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current
    val stageColor = if (progress >= 1f) AppTheme.colors.success else AppTheme.colors.warning

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "Blinkit · Grocery Order",
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1
                )
                AppText(
                    text = "Order #8492 · ${deliverySubtitle(progress)}",
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = if (progress >= 1f) "Just now" else "10 min",
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = stageColor
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DeliveryMilestone("Picked up", active = progress >= 0.2f, color = stageColor)
            DeliveryMilestone("On the way", active = progress >= 0.6f, color = stageColor)
            DeliveryMilestone("Delivered", active = progress >= 1f, color = AppTheme.colors.success)
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        AppProgressBar(progress = progress, color = stageColor)

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = if (isRunning) "Pause" else if (progress >= 1f) "Replay" else "Start",
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = "Reset",
                glyph = PillGlyph.Reset,
                style = AppButtonStyle.Secondary,
                onClick = onReset,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppTheme.radius.lg))
                .background(AppTheme.colors.surfaceVariant)
                .padding(AppTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Maps, tint = AppTheme.colors.accent, size = 17.dp)
            }
            Spacer(modifier = Modifier.width(AppTheme.spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "Marco · Delivery Partner",
                    style = AppTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.colors.textPrimary
                )
                AppText(
                    text = "4.9 rating · 1,240 deliveries",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.success.copy(alpha = 0.14f))
                    .clickable {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:18005550199"))
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        try { context.startActivity(intent) } catch (_: Exception) {}
                    },
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Phone, tint = AppTheme.colors.success, size = 16.dp)
            }
        }
    }
}

@Composable
private fun DeliveryMilestone(label: String, active: Boolean, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (active) color else AppTheme.colors.border)
        )
        AppText(
            text = label,
            style = AppTheme.typography.caption,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) AppTheme.colors.textPrimary else AppTheme.colors.textTertiary
        )
    }
}

// =============================================================================
// NAVIGATION
// =============================================================================

@Composable
private fun NavigationActivityCard(
    progress: Float,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current
    val navColor = if (progress >= 1f) AppTheme.colors.success else AppTheme.colors.accent

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(navColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(
                    glyph = PillGlyph.NavigationStraight,
                    tint = navColor,
                    size = 20.dp
                )
            }
            Spacer(modifier = Modifier.width(AppTheme.spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "Home to Studio",
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary
                )
                AppText(
                    text = navigationSubtitle(progress),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = if (progress >= 1f) "Arrived" else "12 min",
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = navColor
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppProgressBar(progress = progress, color = navColor)
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = if (isRunning) "Pause" else if (progress >= 1f) "Replay" else "Start",
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.NavigationStraight,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = "Maps",
                glyph = PillGlyph.Maps,
                style = AppButtonStyle.Secondary,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=37.7749,-122.4194(Destination)"))
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    try { context.startActivity(intent) } catch (_: Exception) {}
                },
                modifier = Modifier.weight(0.9f),
                fillMaxWidth = false
            )
            AppButton(
                text = "Reset",
                glyph = PillGlyph.Reset,
                style = AppButtonStyle.Secondary,
                onClick = onReset,
                modifier = Modifier.weight(0.85f),
                fillMaxWidth = false
            )
        }
    }
}

// =============================================================================
// SPORTS
// =============================================================================

private operator fun <T> List<T>.component6(): T = get(5)

@Composable
private fun SportsActivityCard(
    matchTitle: String,
    minute: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val (league, homeCode, homeName, scoreText, awayCode, awayName) = when (matchTitle) {
        "Basketball Game" -> listOf("NBA · Q4", "LAL", "LA Lakers", "104 – 98", "GSW", "Warriors")
        "Cricket Match" -> listOf("ODI · 42.3 ov", "IND", "India", "248/4", "AUS", "Australia")
        else -> listOf("UEFA Champions League", "RMA", "Real Madrid", "2 – 1", "MCI", "Man City")
    }
    val statusBadge = when (matchTitle) {
        "Basketball Game" -> "Q4 · LIVE"
        "Cricket Match" -> "42.3 OV · LIVE"
        else -> if (minute >= 90) "FULL TIME" else "$minute' ${if (isRunning) "LIVE" else "PAUSED"}"
    }

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = league,
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = AppTheme.colors.textSecondary
            )
            AppText(
                text = statusBadge,
                style = AppTheme.typography.caption,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.error,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppTheme.radius.lg))
                .background(AppTheme.colors.surfaceVariant)
                .padding(vertical = AppTheme.spacing.md, horizontal = AppTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TeamBadge(code = homeCode, name = homeName, modifier = Modifier.weight(1f))
            AppText(
                text = scoreText,
                style = AppTheme.typography.h1,
                fontFamily = FontFamily.Monospace,
                color = AppTheme.colors.textPrimary
            )
            TeamBadge(code = awayCode, name = awayName, modifier = Modifier.weight(1f))
        }

        if (matchTitle == "Football Match") {
            Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                AppButton(
                    text = if (isRunning) "Pause" else if (minute >= 90) "Replay" else "Start",
                    glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play,
                    onClick = onToggle,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = false
                )
                AppButton(
                    text = "Reset",
                    glyph = PillGlyph.Reset,
                    style = AppButtonStyle.Secondary,
                    onClick = onReset,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = false
                )
            }
        }
    }
}

@Composable
private fun TeamBadge(code: String, name: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.surface),
            contentAlignment = Alignment.Center
        ) {
            AppText(
                text = code,
                style = AppTheme.typography.caption,
                fontWeight = FontWeight.Bold,
                color = AppTheme.colors.textPrimary
            )
        }
        AppText(
            text = name,
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary,
            maxLines = 1
        )
    }
}

// =============================================================================
// FLIGHT
// =============================================================================

@Composable
private fun FlightActivityCard(
    progress: Float,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "flight_progress"
    )
    val flightTint = if (progress >= 1f) AppTheme.colors.success else AppTheme.colors.accent

    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(
                text = "Delta Air Lines · DL 492",
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = AppTheme.colors.textSecondary
            )
            AppText(
                text = when {
                    progress >= 1f -> "Landed"
                    isRunning -> "In flight"
                    else -> "On time"
                },
                style = AppTheme.typography.caption,
                fontWeight = FontWeight.SemiBold,
                color = flightTint
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                AppText(text = "SFO", style = AppTheme.typography.h1, color = AppTheme.colors.textPrimary)
                AppText(text = "San Francisco", style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = AppTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (animatedProgress > 0.02f) {
                    Box(
                        modifier = Modifier
                            .weight(animatedProgress)
                            .height(2.dp)
                            .background(flightTint)
                    )
                }
                PillIcon(
                    glyph = PillGlyph.Airplane,
                    tint = flightTint,
                    size = 18.dp,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.xs)
                )
                val remainingWeight = (1f - animatedProgress).coerceAtLeast(0f)
                if (remainingWeight > 0.02f) {
                    Box(
                        modifier = Modifier
                            .weight(remainingWeight)
                            .height(1.dp)
                            .background(AppTheme.colors.border)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                AppText(text = "JFK", style = AppTheme.typography.h1, color = AppTheme.colors.textPrimary)
                AppText(text = "New York", style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppTheme.radius.lg))
                .background(AppTheme.colors.surfaceVariant)
                .padding(AppTheme.spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FlightStat(label = "Gate", value = "B14")
            FlightStat(label = "Terminal", value = "T2")
            FlightStat(label = "Altitude", value = if (progress >= 1f) "Ground" else "36,000 ft")
            FlightStat(label = "Remaining", value = flightSubtitle(progress).removeSuffix(" remaining"))
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppProgressBar(progress = progress, color = flightTint)
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = if (isRunning) "Pause" else if (progress >= 1f) "Replay" else "Start",
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Airplane,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = "Reset",
                glyph = PillGlyph.Reset,
                style = AppButtonStyle.Secondary,
                onClick = onReset,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
        }
    }
}

@Composable
private fun FlightStat(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
        AppText(
            text = label.uppercase(),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textTertiary
        )
        AppText(
            text = value,
            style = AppTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.textPrimary
        )
    }
}
