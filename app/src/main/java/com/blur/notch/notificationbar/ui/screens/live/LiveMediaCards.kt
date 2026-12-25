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
// MUSIC
// =============================================================================

/** Moves only while music plays and motion is allowed; drawn, so a frame never recomposes the card. */
@Composable
private fun Equaliser(isPlaying: Boolean, modifier: Modifier = Modifier) {
    val color = if (isPlaying) AppTheme.colors.accent else AppTheme.colors.textTertiary
    val transition = if (isPlaying && !com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current) {
        rememberInfiniteTransition(label = "eq")
    } else null
    val bars = listOf(Triple(0.35f, 1f, 420), Triple(0.55f, 0.9f, 520), Triple(0.30f, 0.95f, 380)).map { (low, high, ms) ->
        low to transition?.animateFloat(low, high, infiniteRepeatable(tween(ms, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eq$ms")
    }
    Canvas(modifier.size(width = 15.dp, height = 20.dp)) {
        val width = 3.dp.toPx()
        bars.forEachIndexed { index, (still, level) ->
            val height = size.height * (level?.value ?: still)
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(index * width * 2, size.height - height),
                size = androidx.compose.ui.geometry.Size(width, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(width / 2f)
            )
        }
    }
}

@Composable
internal fun MusicActivityCard(
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit
) {
    AppCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.music_album_art),
                contentDescription = stringResource(R.string.live_music_artwork_cd, "Heat Waves"),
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

            Equaliser(isPlaying, Modifier.padding(start = AppTheme.spacing.sm))
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        AppSlider(
            title = stringResource(R.string.live_playback),
            value = progress,
            valueRange = 0f..100f,
            onValueChange = onSeek,
            valueFormatter = { value ->
                val current = (value * 2.41f).toInt()
                val remaining = ((100f - value) * 2.41f).toInt()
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
                label = stringResource(R.string.w4i_c_previous_track),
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
                        onClickLabel = stringResource(if (isPlaying) R.string.live_pause else R.string.w4i_i_play),
                        role = androidx.compose.ui.semantics.Role.Button,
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
                label = stringResource(R.string.w4i_c_next_track),
                onClick = { onSeek((progress + 12f).coerceAtMost(100f)) }
            )
        }
    }
}

@Composable
internal fun TransportButton(glyph: PillGlyph, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(AppTheme.colors.surfaceVariant)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = label,
                role = androidx.compose.ui.semantics.Role.Button,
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
internal fun TimerActivityCard(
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
                AppText(stringResource(R.string.live_timer_title), style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = stringResource(if (isRunning) R.string.live_timer_running else R.string.live_timer_ready),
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
                text = stringResource(if (isRunning) R.string.live_pause else R.string.live_start),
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

@Composable
internal fun StopwatchActivityCard(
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
                AppText(stringResource(R.string.live_stopwatch_title), style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = stringResource(if (isRunning) R.string.live_stopwatch_running else R.string.live_stopwatch_ready),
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
                text = stringResource(if (isRunning) R.string.live_pause else R.string.live_start),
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

@Composable
internal fun AlarmActivityCard(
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
                AppText(stringResource(R.string.live_alarm_title), style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = stringResource(R.string.live_alarm_body),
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
            text = stringResource(if (isExpandedMode) R.string.live_show_compact else R.string.live_show_expanded),
            glyph = PillGlyph.Play,
            style = AppButtonStyle.Secondary,
            onClick = onToggleExpand
        )
    }
}

@Composable
internal fun DownloadActivityCard(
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
                AppText(stringResource(R.string.live_download_title), style = AppTheme.typography.h3, color = AppTheme.colors.textPrimary)
                AppText(
                    text = stringResource(if (progress >= 1f) R.string.live_download_complete else R.string.live_download_running),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
            AppText(
                text = stringResource(R.string.live_percent, pct),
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
    }
}
