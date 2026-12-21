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

internal data class StageMoodPalette(
    val base: Color,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val horizonTint: Color
)

// One stage for every activity: graphite with soft white and gold light, same as AppStage and the paywall hero.
internal val LiveStagePalette = StageMoodPalette(
    base = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.stageBottom,
    primaryGlow = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.textSecondary,
    secondaryGlow = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.pro,
    horizonTint = com.blur.notch.notificationbar.ui.theme.DarkColorTokens.textSecondary
)

@Suppress("UNUSED_PARAMETER")
internal fun moodPaletteFor(category: String, label: String): StageMoodPalette = LiveStagePalette

/**
 * Spatial Glass-and-Titanium Viewport:
 * Concentric outer bezel (46dp) + inner display glass (44dp), mood-reactive atmospheric mesh canvas,
 * delicate horizon contour wave, and inline status glyphs that fade smoothly when the island expands.
 */
@Composable
internal fun LiveStageViewport(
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

internal fun stageHeightFor(activeIslandState: IslandDemoState, isCompactPresentation: Boolean): Dp =
    if (isCompactPresentation) 124.dp else when (activeIslandState) {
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
