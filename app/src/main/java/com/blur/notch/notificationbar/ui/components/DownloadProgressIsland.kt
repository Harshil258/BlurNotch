package com.blur.notch.notificationbar.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import com.blur.notch.notificationbar.ui.island.compact.CompactIconPair
import com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import com.blur.notch.notificationbar.ui.localization.appString

private val DownloadBlue = Color(0xFF37A3DE)

@Composable
fun DownloadProgressExpandedContent(
    title: String,
    subtitle: String,
    progress: Float?,
    modifier: Modifier = Modifier,
    activity: LiveActivityInfo? = null,
    onSourceAction: ((String, String) -> Unit)? = null,
) = if (activity != null && activity.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.LIVE_UPDATE) {
    // ProgressStyle draws a bar (segments, points, tracker), never a spinner; an empty title reads "Updating…".
    val tracker by com.blur.notch.notificationbar.ui.island.kit.rememberFileBitmap(activity.trackerIconPath)
    val showBar = progress != null || activity.progressSegments.isNotEmpty()
    TransferProgressCard(
        title.ifBlank { appString("Updating…") }, subtitle, progress, activity, onSourceAction, modifier, showRing = false,
        body = if (!showBar) null else {
            {
                com.blur.notch.notificationbar.ui.island.kit.IslandProgressBar(
                    progress ?: 0f, com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue,
                    segments = activity.progressSegments, points = activity.progressPoints, tracker = tracker
                )
            }
        }
    ) {
        PackageIcon(activity.sourcePackage, Modifier.size(IslandLayout.avatar).clip(CircleShape), contentDescription = null)
    }
} else TransferProgressCard(title, subtitle, progress, activity, onSourceAction, modifier) {
    IslandGlyphTile(PillGlyph.NavigationStraight, DownloadBlue, Modifier.rotate(180f))
}

@Composable
internal fun TransferProgressCard(
    title: String,
    subtitle: String,
    progress: Float?,
    activity: LiveActivityInfo?,
    onSourceAction: ((String, String) -> Unit)?,
    modifier: Modifier = Modifier,
    showRing: Boolean = true,
    body: (@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit)? = null,
    leading: @Composable () -> Unit,
) {
    val sourceId = activity?.sourceNotificationId
    val actions = if (sourceId != null && onSourceAction != null) activity.sourceActions.filterNot { it.isReply } else emptyList()
    val paused = activity != null && !activity.isRunning && activity.progress != 1f
    val fraction = progress?.takeIf { it >= 0f }
    IslandExpandedScaffold(
        modifier = modifier,
        title = title.ifBlank { appString("Download") },
        status = appString("Paused").takeIf { paused },
        subtitle = subtitle.ifBlank { fraction?.let { (it * 100).toInt().toString() + "%" } },
        leading = leading,
        body = body,
        trailing = if (!showRing) null else {
            { CircularProgressRing(fraction, fraction == null && !paused, Modifier.size(IslandLayout.roundControl)) }
        },
        actions = if (sourceId == null || actions.isEmpty()) null else {
            {
                NotificationActionRow(sourceId, actions, enabled = true,
                    onActionSelected = { action -> onSourceAction?.invoke(sourceId, action.id) })
            }
        },
    )
}

/**
 * Compact representation for floating notch in layout_floating_small_real:
 * Left: Download Arrow icon
 * Center: Camera clearance
 * Right: Mini progress ring with percentage or spinning arc
 */
@Composable
fun DownloadProgressCompactContent(
    progress: Float?,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    done: Boolean = false,
) {
    val isIndeterminate = !isPaused && !done && (progress == null || progress < 0f)

    CompactPillSlots(modifier, leading = {
        Box(
            modifier = Modifier
                .size(CompactIconPair.leadingSize)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            PillIcon(
                glyph = PillGlyph.NavigationStraight,
                tint = Color(0xFF37A3DE),
                size = 14.dp,
                modifier = Modifier.rotate(180f)
            )
        }
    }, trailing = {
        com.blur.notch.notificationbar.ui.island.kit.IslandDoneMorph(done, size = CompactIconPair.trailingSize) {
            CircularProgressRing(
                progress = progress,
                isIndeterminate = isIndeterminate,
                modifier = Modifier.size(CompactIconPair.trailingSize)
            )
        }
    })
}

/**
 * CircularProgressView.java: 4dp ROUND-cap stroke, track #4037A3DE,
 * progress #37A3DE, determinate arc from -90°, indeterminate 90° arc
 * advancing 6° per 100ms (360° in 6s).
 */
@Composable
fun CircularProgressRing(
    progress: Float?,
    isIndeterminate: Boolean,
    modifier: Modifier = Modifier,
    strokeWidth: androidx.compose.ui.unit.Dp = 4.dp,
    trackColor: Color = Color(0x4037A3DE),
    arcColor: Color = Color(0xFF37A3DE)
) {
    // A ring with a real percentage does not spin, so it must not keep the screen drawing.
    val rotation = if (isIndeterminate && !LocalReducedMotion.current) rememberInfiniteTransition(label = "download_spin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    ) else null

    Canvas(modifier = modifier) {
        val stroke = strokeWidth.toPx()
        val diameter = size.minDimension - stroke
        val topLeft = Offset(stroke / 2f, stroke / 2f)
        val arcSize = Size(diameter, diameter)

        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        if (isIndeterminate) {
            val currentStart = -90f + (rotation?.value ?: 0f)
            drawArc(
                color = arcColor,
                startAngle = currentStart,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        } else {
            val sweep = ((progress ?: 0f).coerceIn(0f, 1f)) * 360f
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }
}