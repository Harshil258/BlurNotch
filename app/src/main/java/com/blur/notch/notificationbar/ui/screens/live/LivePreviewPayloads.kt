package com.blur.notch.notificationbar.ui.screens.live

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
import android.content.Context
import androidx.compose.ui.res.stringResource

/**
 * Sample payload shown on the preview stage for [name]. Brand / place names are fixtures
 * (not localized); status words come from string resources.
 */
internal fun previewInfoFor(
    context: Context,
    name: String,
    isExpandedPreviewMode: Boolean,
    deliveryProgress: Float,
    flightProgress: Float,
    sportsMinute: Int,
    navigationProgress: Float,
    downloadProgress: Float,
    isTimerRunning: Boolean,
    timerRunningByCoordinator: Boolean,
    stopwatchSeconds: Int,
    isStopwatchRunning: Boolean,
    clockChronometerBase: Long
): LiveActivityInfo? = when (name) {
    // ponytail: brand, team, place and score values are sample fixtures and stay literal.
    "Countdown Timer" -> LiveActivityInfo(
        id = "preview-timer",
        kind = LiveActivityKind.TIMER,
        title = context.getString(R.string.live_payload_timer),
        showChronometer = true,
        chronometerBaseElapsedRealtime = clockChronometerBase,
        chronometerCountDown = true,
        isExpanded = isExpandedPreviewMode,
        isRunning = if (isTimerRunning) timerRunningByCoordinator else true
    )
    "Active Stopwatch" -> LiveActivityInfo(
        id = "preview-stopwatch",
        kind = LiveActivityKind.STOPWATCH,
        title = context.getString(R.string.live_stopwatch_title),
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
        title = context.getString(R.string.live_download_title),
        subtitle = if (downloadProgress >= 1f) {
            context.getString(R.string.live_payload_download_complete)
        } else {
            context.getString(R.string.live_payload_download_progress, (downloadProgress * 100).toInt())
        },
        progress = downloadProgress,
        isExpanded = isExpandedPreviewMode
    )
    "Live Delivery (Blinkit)" -> LiveActivityInfo(
        id = "preview-delivery",
        kind = LiveActivityKind.DELIVERY,
        title = "Blinkit",
        subtitle = deliverySubtitle(context, deliveryProgress),
        progress = deliveryProgress,
        isExpanded = isExpandedPreviewMode,
        entityName = "Blinkit",
        secondaryText = context.getString(R.string.live_payload_mins_away, 10),
        statusBadgeText = context.getString(
            if (deliveryProgress >= 1f) R.string.live_payload_badge_delivered
            else if (deliveryProgress >= 0.86f) R.string.live_payload_badge_arriving
            else R.string.live_payload_badge_on_the_way
        ),
        primaryMetric = if (deliveryProgress >= 1f) context.getString(R.string.live_payload_delivered_just_now)
        else context.getString(R.string.live_payload_arrives_in, 10),
        secondaryMetric = context.getString(R.string.live_payload_driver_on_the_way),
        actionPhoneNumber = "18005550199",
        isLiveSource = false
    )
    "Football Match" -> LiveActivityInfo(
        id = "preview-sports",
        kind = LiveActivityKind.SPORTS,
        title = "UEFA Champions League",
        subtitle = sportsSubtitle(context, sportsMinute),
        progress = sportsMinute / 90f,
        isExpanded = isExpandedPreviewMode,
        entityName = "UEFA Champions League",
        secondaryText = "RMA 2 - 1 MCI",
        statusBadgeText = if (sportsMinute >= 90) context.getString(R.string.live_sports_full_time)
        else context.getString(R.string.live_sports_badge_live, sportsMinute),
        primaryMetric = "RMA 2",
        secondaryMetric = "1 MCI",
        isLiveSource = false
    )
    "Basketball Game" -> LiveActivityInfo(
        id = "preview-sports",
        kind = LiveActivityKind.SPORTS,
        title = context.getString(R.string.w4h_payload_league_live, "NBA"),
        subtitle = "Q4 · 02:14",
        progress = 0.85f,
        isExpanded = isExpandedPreviewMode,
        sourceStyle = "basketball",
        entityName = "NBA",
        secondaryText = "LAL 104 - 98 GSW",
        statusBadgeText = context.getString(R.string.w4h_payload_quarter_live, 4),
        primaryMetric = "LAL 104",
        secondaryMetric = "98 GSW",
        isLiveSource = false
    )
    "Cricket Match" -> LiveActivityInfo(
        id = "preview-sports",
        kind = LiveActivityKind.SPORTS,
        title = "India vs Australia",
        subtitle = context.getString(R.string.w4h_payload_overs_live, "42.3"),
        progress = 0.84f,
        isExpanded = isExpandedPreviewMode,
        sourceStyle = "cricket",
        entityName = "IND vs AUS",
        secondaryText = "IND 248/4",
        statusBadgeText = context.getString(R.string.w4h_payload_overs_badge, "42.3"),
        primaryMetric = "248/4",
        secondaryMetric = "AUS",
        isLiveSource = false
    )
    "Flight" -> LiveActivityInfo(
        id = "preview-flight",
        kind = LiveActivityKind.FLIGHT,
        title = "Delta Air Lines · DL 492",
        subtitle = flightSubtitle(context, flightProgress),
        progress = flightProgress,
        isExpanded = isExpandedPreviewMode,
        entityName = "Delta Air Lines · DL 492",
        secondaryText = context.getString(R.string.w4h_payload_route, "San Francisco", "New York"),
        statusBadgeText = context.getString(
            if (flightProgress >= 1f) R.string.live_payload_badge_landed else R.string.live_payload_badge_in_flight
        ),
        primaryMetric = context.getString(R.string.w4h_payload_gate_terminal, "B14", "2"),
        secondaryMetric = flightSubtitle(context, flightProgress),
        isLiveSource = false
    )
    "Turn-by-Turn Navigation" -> LiveActivityInfo(
        id = "preview-navigation",
        kind = LiveActivityKind.NAVIGATION,
        title = "Google Maps",
        subtitle = navigationSubtitle(context, navigationProgress),
        progress = navigationProgress,
        isExpanded = isExpandedPreviewMode,
        entityName = "Market St & 4th",
        secondaryText = "Downtown · San Francisco",
        statusBadgeText = context.getString(R.string.w4h_payload_in_distance_badge, "200 FT"),
        primaryMetric = if (navigationProgress >= 1f) context.getString(R.string.live_nav_arrived) else "200 ft",
        secondaryMetric = "I-280 North",
        maneuverType = "right",
        isLiveSource = false
    )
    "Voice Recording" -> LiveActivityInfo(
        id = "preview-catalog",
        kind = LiveActivityKind.VOICE_MEMO,
        title = context.getString(R.string.live_payload_voice_memos),
        subtitle = context.getString(R.string.live_payload_recording_elapsed, "00:45"),
        isExpanded = isExpandedPreviewMode
    )
    "Screen Recording" -> LiveActivityInfo(
        id = "preview-catalog",
        kind = LiveActivityKind.SCREEN_RECORDING,
        title = context.getString(R.string.live_payload_screen_recording),
        subtitle = "00:32",
        isExpanded = isExpandedPreviewMode
    )
    "Live Weather" -> LiveActivityInfo(
        id = "preview-weather",
        kind = LiveActivityKind.WEATHER,
        title = "32°",
        subtitle = context.getString(R.string.live_payload_sunny),
        entityName = "Surat",
        secondaryText = "H:36°  L:24°",
        isExpanded = isExpandedPreviewMode
    )
    "Ask AI" -> LiveActivityInfo(
        id = "preview-ask-ai",
        kind = LiveActivityKind.ASK_AI,
        title = context.getString(R.string.live_payload_ask_anything),
        subtitle = context.getString(R.string.live_payload_assistant),

        isExpanded = isExpandedPreviewMode,
        isRunning = true
    )
    else -> null
}
