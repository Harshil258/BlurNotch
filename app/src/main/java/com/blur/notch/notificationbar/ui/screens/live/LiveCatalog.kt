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

internal fun capabilityStatusFor(label: String, category: String): LiveCapabilityStatus = when {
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

internal fun catalogActivityFor(context: Context, label: String, isExpanded: Boolean): LiveActivityInfo? = when (label) {
    "Voice Recording" -> LiveActivityInfo("preview-catalog", LiveActivityKind.VOICE_MEMO, context.getString(R.string.live_payload_voice_memos), context.getString(R.string.live_payload_recording), isExpanded = isExpanded)
    "Screen Recording" -> LiveActivityInfo("preview-catalog", LiveActivityKind.SCREEN_RECORDING, context.getString(R.string.live_payload_screen_recording), context.getString(R.string.live_payload_recording), isExpanded = isExpanded)
    "NearbyShare Activity" -> LiveActivityInfo("preview-catalog", LiveActivityKind.AIR_DROP, "NearbyShare", context.getString(R.string.live_payload_receiving), progress = 0.68f, isExpanded = isExpanded)
    else -> null
}

/** "N of M on" for the picker: how many scenarios in [items] work automatically on a real device. */
internal fun autoLiveCount(items: List<com.blur.notch.notificationbar.ui.screens.PlaygroundStateItem>): Int =
    items.count { capabilityStatusFor(it.label, it.category) == LiveCapabilityStatus.FULLY_LIVE }

internal fun formatTimer(seconds: Int): String =
    "%02d:%02d".format(seconds / 60, seconds % 60)

internal fun deliverySubtitle(context: Context, progress: Float): String = context.getString(
    when {
        progress >= 1f -> R.string.live_delivery_delivered
        progress >= 0.86f -> R.string.live_delivery_arriving
        progress >= 0.72f -> R.string.live_delivery_on_the_way
        else -> R.string.live_delivery_picked_up
    }
)

internal fun navigationSubtitle(context: Context, progress: Float): String = when {
    progress >= 1f -> context.getString(R.string.live_nav_arrived)
    progress >= 0.72f -> context.getString(R.string.live_nav_almost_there, 3)
    progress >= 0.36f -> context.getString(R.string.live_nav_continue_straight, 8)
    else -> context.getString(R.string.live_nav_leave_now, 12)
}

internal fun sportsSubtitle(context: Context, minute: Int): String =
    if (minute >= 90) context.getString(R.string.live_sports_full_time_score)
    else context.getString(R.string.live_sports_minute_score, minute)

/** Time left without the "remaining" suffix (the flight card's Remaining stat). */
internal fun flightRemaining(context: Context, progress: Float): String = when {
    progress >= 1f -> context.getString(R.string.live_flight_landed_at_jfk)
    progress >= 0.72f -> context.getString(R.string.live_flight_left_35m)
    progress >= 0.5f -> context.getString(R.string.live_flight_left_1h20m)
    else -> context.getString(R.string.live_flight_left_2h15m)
}

internal fun flightSubtitle(context: Context, progress: Float): String =
    if (progress >= 1f) flightRemaining(context, progress)
    else context.getString(R.string.live_flight_remaining, flightRemaining(context, progress))
