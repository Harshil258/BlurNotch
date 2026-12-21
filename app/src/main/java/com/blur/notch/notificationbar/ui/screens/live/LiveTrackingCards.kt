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

// =============================================================================
// DELIVERY
// =============================================================================

@Composable
internal fun DeliveryActivityCard(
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
                    text = stringResource(R.string.live_delivery_order_title),
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary,
                    maxLines = 1
                )
                AppText(
                    text = stringResource(R.string.live_delivery_order_status, deliverySubtitle(context, progress)),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = if (progress >= 1f) stringResource(R.string.live_just_now) else stringResource(R.string.live_minutes, 10),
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
            DeliveryMilestone(stringResource(R.string.live_delivery_picked_up), active = progress >= 0.2f, color = stageColor)
            DeliveryMilestone(stringResource(R.string.live_delivery_on_the_way), active = progress >= 0.6f, color = stageColor)
            DeliveryMilestone(stringResource(R.string.live_delivery_delivered), active = progress >= 1f, color = AppTheme.colors.success)
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        AppProgressBar(progress = progress, color = stageColor)

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = stringResource(if (isRunning) R.string.live_pause else if (progress >= 1f) R.string.live_replay else R.string.live_start),
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = stringResource(R.string.live_reset),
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
                    text = stringResource(R.string.live_delivery_partner, "Marco"),
                    style = AppTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.colors.textPrimary
                )
                AppText(
                    text = stringResource(R.string.live_delivery_partner_stats),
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
internal fun DeliveryMilestone(label: String, active: Boolean, color: Color) {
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
internal fun NavigationActivityCard(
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
                    text = stringResource(R.string.live_nav_route),
                    style = AppTheme.typography.h3,
                    color = AppTheme.colors.textPrimary
                )
                AppText(
                    text = navigationSubtitle(context, progress),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = if (progress >= 1f) stringResource(R.string.live_nav_arrived) else stringResource(R.string.live_minutes, 12),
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
                text = stringResource(if (isRunning) R.string.live_pause else if (progress >= 1f) R.string.live_replay else R.string.live_start),
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.NavigationStraight,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = stringResource(R.string.live_nav_maps),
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
                text = stringResource(R.string.live_reset),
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
internal fun SportsActivityCard(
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
        "Basketball Game" -> stringResource(R.string.live_sports_badge_basketball)
        "Cricket Match" -> stringResource(R.string.live_sports_badge_cricket)
        else -> if (minute >= 90) stringResource(R.string.live_sports_full_time)
        else stringResource(if (isRunning) R.string.live_sports_badge_live else R.string.live_sports_badge_paused, minute)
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
                    text = stringResource(if (isRunning) R.string.live_pause else if (minute >= 90) R.string.live_replay else R.string.live_start),
                    glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play,
                    onClick = onToggle,
                    modifier = Modifier.weight(1f),
                    fillMaxWidth = false
                )
                AppButton(
                    text = stringResource(R.string.live_reset),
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
internal fun TeamBadge(code: String, name: String, modifier: Modifier = Modifier) {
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
internal fun FlightActivityCard(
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
                    progress >= 1f -> stringResource(R.string.live_flight_landed)
                    isRunning -> stringResource(R.string.live_flight_in_flight)
                    else -> stringResource(R.string.live_flight_on_time)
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
            FlightStat(label = stringResource(R.string.live_flight_gate), value = "B14")
            FlightStat(label = stringResource(R.string.live_flight_terminal), value = "T2")
            FlightStat(
                label = stringResource(R.string.live_flight_altitude),
                value = stringResource(if (progress >= 1f) R.string.live_flight_ground else R.string.live_flight_cruise_altitude)
            )
            FlightStat(label = stringResource(R.string.live_flight_remaining_label), value = flightRemaining(LocalContext.current, progress))

        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppProgressBar(progress = progress, color = flightTint)
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            AppButton(
                text = stringResource(if (isRunning) R.string.live_pause else if (progress >= 1f) R.string.live_replay else R.string.live_start),
                glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Airplane,
                onClick = onToggle,
                modifier = Modifier.weight(1f),
                fillMaxWidth = false
            )
            AppButton(
                text = stringResource(R.string.live_reset),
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
internal fun FlightStat(label: String, value: String) {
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
