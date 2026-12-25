package com.blur.notch.notificationbar.ui.screens.style

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.model.DummyData
import com.blur.notch.notificationbar.data.style.IslandFill
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.data.style.ResolvedIslandStyle
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.LocalIslandStyle
import com.blur.notch.notificationbar.ui.screens.previewMusicTrack
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlin.math.cos
import kotlin.math.sin

/** The production pill, drawn with [sheet] instead of the live style. Preview-only: no real actions. */
@Composable
internal fun StyleIslandPreview(
    state: IslandDemoState,
    sheet: IslandStyleSheet,
    modifier: Modifier = Modifier,
    description: String = "",
    onExpandedChange: (Boolean) -> Unit = {},
    onTap: () -> Unit = { onExpandedChange(true) },
) {
    val context = LocalContext.current
    val track = remember(context) { previewMusicTrack(context) }
    CompositionLocalProvider(LocalIslandStyle provides sheet) {
        BlurNotchPill(
            state = state,
            modifier = modifier,
            onExpandedChange = onExpandedChange,
            onTap = onTap,
            idleWidget = com.blur.notch.notificationbar.ui.island.system.IdleWidgetInfo(
                com.blur.notch.notificationbar.ui.island.system.IdleWidgetKind.CLOCK, "9:41"
            ),
            mainContentDescription = description,
            musicTrack = track,
            notifications = DummyData.sampleNotifications.take(1),
            callContact = DummyData.sampleContacts.first(),
            callDurationSeconds = 252L,
            timerLabel = "04:32",
            timerProgress = 0.6f,
            liveActivityTitle = stringResource(R.string.w4h_preview_photos_backup),
            liveActivitySubtitle = stringResource(R.string.w4h_preview_count_of, 124, 200),
            liveActivityProgress = 0.62f,
            bluetoothDeviceName = stringResource(R.string.live_fixture_earbuds),
            bluetoothBatteryPercent = 85,
            batteryPercent = if (state == IslandDemoState.LowBatteryCompact || state == IslandDemoState.LowBatteryExpanded) 12 else 82,
        )
    }
}

/** Shrinks [content] (never enlarges it) so it sits inside the parent with [padding] on every side. */
@Composable
internal fun FitInside(padding: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val child = measurables.single().measure(Constraints())
        val pad = padding.roundToPx() * 2
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val fit = minOf(1f, (w - pad).toFloat() / child.width.coerceAtLeast(1), (h - pad).toFloat() / child.height.coerceAtLeast(1))
        layout(w, h) {
            child.placeWithLayer((w - child.width) / 2, (h - child.height) / 2) {
                scaleX = fit.coerceAtLeast(0f)
                scaleY = fit.coerceAtLeast(0f)
            }
        }
    }
}

internal fun IslandFill.brush(): Brush = when (this) {
    is IslandFill.Solid -> SolidColor(Color(argb))
    is IslandFill.Gradient -> {
        val rad = Math.toRadians(angle.toDouble())
        val dx = cos(rad).toFloat()
        val dy = sin(rad).toFloat()
        Brush.linearGradient(
            colors = argbs.map(::Color),
            start = Offset(0.5f - dx / 2, 0.5f - dy / 2) * SWATCH_SPAN,
            end = Offset(0.5f + dx / 2, 0.5f + dy / 2) * SWATCH_SPAN,
        )
    }
}

private const val SWATCH_SPAN = 100f

/** A small capsule in the family's resolved fill + border; a glance-level cue, not a render. */
@Composable
internal fun StyleSwatch(style: ResolvedIslandStyle, modifier: Modifier = Modifier, width: Dp = 40.dp, height: Dp = 18.dp) {
    val shape = RoundedCornerShape(height / 2)
    val border = style.border
    Box(
        modifier = modifier
            .size(width, height)
            .clip(shape)
            .background(AppTheme.colors.surfaceVariant)
            .background(style.fill.brush(), shape, alpha = style.opacity)
            .then(
                if (border != null) Modifier.border(border.widthDp.coerceAtMost(1.5f).dp, Color(border.argb), shape)
                else Modifier.border(AppTheme.stroke.hairline, AppTheme.colors.border, shape)
            )
    ) {
        style.accentArgb?.let { accent ->
            Box(
                Modifier
                    .padding(end = height / 4)
                    .size(height / 3)
                    .align(Alignment.CenterEnd)
                    .clip(CircleShape)
                    .background(Color(accent))
            )
        }
    }
}

