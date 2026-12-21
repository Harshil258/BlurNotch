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
// CALLS
// =============================================================================

@Composable
internal fun CallScenarioCard(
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
                        isIncoming -> stringResource(R.string.live_call_ringing, title)
                        isOngoing -> stringResource(R.string.live_call_active)
                        else -> stringResource(R.string.live_call_ended)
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
                        text = stringResource(R.string.live_call_simulate_answer),
                        glyph = PillGlyph.Phone,
                        onClick = onSimulateAccept,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false
                    )
                    AppButton(
                        text = stringResource(R.string.live_call_simulate_decline),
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
                    text = stringResource(R.string.live_call_simulate_end),
                    glyph = PillGlyph.EndCall,
                    style = AppButtonStyle.Destructive,
                    onClick = onSimulateEnd
                )
            }
            else -> {
                AppButton(
                    text = stringResource(R.string.live_call_simulate_incoming),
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
internal fun ExperienceDetailCard(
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
                        text = stringResource(if (isRunning) R.string.live_stop_preview else R.string.live_pin_to_island),
                        glyph = if (isRunning) PillGlyph.Stop else PillGlyph.Play,
                        onClick = onToggleLivePin,
                        modifier = Modifier.weight(1f),
                        fillMaxWidth = false
                    )
                    AppButton(
                        text = stringResource(R.string.live_reset),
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
                    text = stringResource(R.string.live_customize_tiles),
                    glyph = PillGlyph.Controls,
                    style = AppButtonStyle.Secondary,
                    onClick = onOpenQuickControls
                )
            }
            supportsExpand -> {
                AppButton(
                    text = stringResource(if (isExpandedMode) R.string.live_show_compact else R.string.live_show_expanded),
                    glyph = PillGlyph.Play,
                    style = AppButtonStyle.Secondary,
                    onClick = onToggleExpand
                )
            }
            else -> {
                AppButton(
                    text = stringResource(R.string.live_review_permissions),

                    glyph = PillGlyph.Shield,
                    style = AppButtonStyle.Secondary,
                    onClick = onOpenPermissions
                )
            }
        }
    }
}
