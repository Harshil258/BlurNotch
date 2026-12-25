package com.blur.notch.notificationbar.ui.components

import android.text.format.DateUtils
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import com.blur.notch.notificationbar.ui.localization.appString
import com.blur.notch.notificationbar.ui.motion.AppMotion
import androidx.compose.animation.animateContentSize
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.notification.NotificationLayoutPolicy
import com.blur.notch.notificationbar.data.notification.NotificationLayoutRecipe
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandBadge
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import com.blur.notch.notificationbar.ui.island.kit.IslandProgressBar
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion

// Body text sits at the 24 text inset; the scaffold already applies the 16 control inset.
// The scaffold body already sits on the 24 text inset.
private val TextPad = Modifier
private const val PreviewBodyLines = 4
private const val ClearedBodyAlpha = 0.4f
private const val PlaceholderPictureRatio = 2f
private const val MaxPictureHeightFraction = 0.75f
private val ExpandedBodyMaxHeight = 240.dp

/**
 * The one expanded notification card (D-25/D-28/D-85): same header for every variant
 * (identity · title · "App · time · n of N" · close), one body, ≤3 equal-width actions.
 */
@Composable
fun AdaptiveNotificationCard(
    notification: NotificationInfo,
    modifier: Modifier = Modifier,
    pagerLabel: String? = null,
    isNew: Boolean = false,
    isReplying: Boolean = false,
    replyAction: NotificationActionInfo? = null,
    onSendReply: (String) -> Unit = {},
    onCancelReply: () -> Unit = {},
    onActionSelected: (NotificationActionInfo) -> Unit = {},
    onDismiss: (() -> Unit)? = null,
    onHeightChange: ((Dp) -> Unit)? = null,
    isSelected: Boolean = true,
    isUserExpanded: Boolean = false,
    isCleared: Boolean = false,
    onBackgroundActionDone: () -> Unit = {}
) {
    val density = LocalDensity.current
    val recipe = remember(notification) { NotificationLayoutPolicy.recipe(notification) }
    val headline = NotificationLayoutPolicy.headline(notification)
    val dismissible = onDismiss != null
    val reply = replyAction?.takeIf { isReplying }
    val nowLabel = appString("now")
    val messageFrom = appString("Message from %1\$s, %2\$s").format(headline, notification.appName)
    val dismissLabel = appString("Dismiss notification")
    val subtitle = remember(notification.appName, headline, notification.timestamp, pagerLabel, nowLabel) {
        listOfNotNull(
            notification.appName.takeIf { it.isNotBlank() && it != headline },
            relativeTime(notification.timestamp, nowLabel),
            pagerLabel
        ).joinToString(" · ")
    }
    val body = NotificationLayoutPolicy.bodyText(notification).takeIf { it.isNotBlank() && it != headline }
    val clearedLabel = appString("Cleared")
    val clearedAlpha by animateFloatAsState(
        targetValue = if (isCleared) ClearedBodyAlpha else 1f,
        animationSpec = if (LocalReducedMotion.current) snap<Float>() else tween<Float>(AppMotion.DurationMedium),
        label = "notification_cleared"
    )

    IslandExpandedScaffold(
        title = headline,
        subtitle = subtitle,
        modifier = modifier
            .onSizeChanged { size -> with(density) { onHeightChange?.invoke(size.height.toDp()) } }
            .semantics {
                contentDescription = messageFrom
                if (dismissible) customActions = listOf(CustomAccessibilityAction(dismissLabel) { onDismiss?.invoke(); true })
            }
            .testTag("adaptive_notification_card"),
        titleBadge = when {
            isCleared -> {
                { IslandBadge(clearedLabel, Color.White, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            }
            isNew -> {
                {
                    IslandBadge("NEW", IslandAccent.blue, Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = "New notification" }
                        .testTag("notification_new_indicator"))
                }
            }
            else -> null
        },
        leading = { NotificationIdentity(notification) },
        onClose = if (dismissible) onDismiss else null,
        body = when {
            reply != null -> {
                {
                    InlineReplyBox(reply, onSendReply, onCancelReply, notification.id, recipient = headline,
                        choices = notification.replyChoices)
                }
            }
            hasBody(notification, recipe, body) -> {
                {
                    Column(
                        Modifier.alpha(clearedAlpha),
                        verticalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)
                    ) { NotificationBody(notification, recipe, headline, body, isUserExpanded) }
                }
            }
            else -> null
        },
        actions = if (reply == null && !isCleared && notification.actions.isNotEmpty()) {
            {
                NotificationActionRow(notification.id, notification.actions, isSelected, onActionSelected, onBackgroundActionDone)
            }
        } else null
    )
}

private fun hasBody(n: NotificationInfo, recipe: NotificationLayoutRecipe, body: String?): Boolean = when (recipe) {
    NotificationLayoutRecipe.PROGRESS, NotificationLayoutRecipe.LARGE_MEDIA,
    NotificationLayoutRecipe.THUMBNAIL_ALERT, NotificationLayoutRecipe.INBOX_DIGEST -> true
    NotificationLayoutRecipe.CONVERSATION -> n.messages.isNotEmpty()
    NotificationLayoutRecipe.TIMER -> n.chronometerBaseElapsedRealtime > 0L || body != null
    NotificationLayoutRecipe.GROUP_SUMMARY -> body != null || n.groupChildCount > 1
    NotificationLayoutRecipe.NAVIGATION -> n.text.isNotBlank() || n.subText != null
    NotificationLayoutRecipe.TEXT_ALERT -> body != null
}

private fun relativeTime(timestamp: Long, nowLabel: String): String {
    val now = System.currentTimeMillis()
    return if (now - timestamp < DateUtils.MINUTE_IN_MILLIS) nowLabel
    else DateUtils.getRelativeTimeSpanString(timestamp, now, DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString()
}

/** Sender artwork, else the app icon, else a glyph tile: always a 40 circle. */
@Composable
private fun NotificationIdentity(n: NotificationInfo) {
    val circle = Modifier.size(IslandLayout.avatar).clip(CircleShape)
    when {
        n.imagePath != null -> NotificationArtwork(n.imagePath, n.packageName, circle, "${n.appName} sender artwork")
        n.packageName.isNotBlank() -> PackageIcon(n.packageName, circle, "${n.appName} icon")
        else -> IslandGlyphTile(PillGlyph.Bell, IslandAccent.blue)
    }
}

@Composable
private fun ColumnScope.NotificationBody(n: NotificationInfo, recipe: NotificationLayoutRecipe, headline: String, body: String?, expanded: Boolean) {
    val lines = if (expanded) Int.MAX_VALUE else PreviewBodyLines
    when (recipe) {
        NotificationLayoutRecipe.PROGRESS -> {
            body?.let { IslandLine(it, IslandType.body, TextPad, maxLines = lines) }
            val percent = NotificationLayoutPolicy.progressPercent(n)
            // The caption only repeats the body when the app already wrote the percentage there.
            NotificationProgress(NotificationLayoutPolicy.determinateProgress(n), percent?.takeIf { body?.contains("$it%") != true })
        }
        NotificationLayoutRecipe.LARGE_MEDIA, NotificationLayoutRecipe.THUMBNAIL_ALERT -> {
            body?.let { IslandLine(it, IslandType.body, TextPad, maxLines = lines) }
            NotificationImage(n)
        }
        NotificationLayoutRecipe.CONVERSATION -> {
            val messages = n.messages.takeLast(3)
            val earlier = n.messages.size - messages.size
            if (earlier > 0) IslandLine(appString("+%d earlier").format(earlier), IslandType.caption, TextPad)
            messages.forEach { m ->
                val sender = m.sender?.takeIf { it.isNotBlank() && it != headline }
                IslandLine(if (sender != null) "$sender: ${m.text}" else m.text, IslandType.body, TextPad, maxLines = if (expanded) Int.MAX_VALUE else 2)
            }
        }
        NotificationLayoutRecipe.INBOX_DIGEST -> {
            val lines = if (expanded) n.inboxLines else n.inboxLines.take(5)
            lines.forEach { IslandLine(it, IslandType.body, TextPad, maxLines = if (expanded) Int.MAX_VALUE else 1) }
            val remaining = n.inboxLines.size - lines.size
            if (remaining > 0) IslandLine(appString("+%d more").format(remaining), IslandType.caption, TextPad)
        }
        NotificationLayoutRecipe.TIMER -> {
            if (n.chronometerBaseElapsedRealtime > 0L) Box(TextPad) {
                NotificationChronometerText(n.chronometerBaseElapsedRealtime, n.chronometerCountDown,
                    fontSize = IslandType.value.fontSize, color = IslandAccent.orange)
            }
            body?.let { IslandLine(it, IslandType.body, TextPad, maxLines = lines) }
        }
        NotificationLayoutRecipe.NAVIGATION -> {
            val detail = listOfNotNull(n.text.takeIf { it.isNotBlank() }, n.subText).joinToString(" · ")
            IslandLine(detail, IslandType.body, TextPad, maxLines = lines)
        }
        NotificationLayoutRecipe.GROUP_SUMMARY -> {
            body?.let { IslandLine(it, IslandType.body, TextPad, maxLines = lines) }
            if (n.groupChildCount > 1) IslandLine("${n.groupChildCount} notifications", IslandType.caption, TextPad)
        }
        NotificationLayoutRecipe.TEXT_ALERT -> body?.let {
            if (!expanded) IslandLine(it, IslandType.body, TextPad, maxLines = PreviewBodyLines)
            else {
                val scroll = rememberScrollState()
                Box(Modifier.heightIn(max = ExpandedBodyMaxHeight).verticalScroll(scroll, enabled = scroll.maxValue > 0)) {
                    IslandLine(it, IslandType.body, TextPad, maxLines = Int.MAX_VALUE)
                }
            }
        }
    }
}

@Composable
private fun NotificationProgress(fraction: Float?, percent: Int?) {
    val sweep = if (fraction == null && !LocalReducedMotion.current) {
        val value by rememberInfiniteTransition(label = "notification_progress").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse), label = "sweep"
        )
        value
    } else null
    IslandProgressBar(
        fraction ?: sweep ?: 0.3f, IslandAccent.blue,
        TextPad.testTag("notification_progress").semantics {
            progressBarRangeInfo = fraction?.let { ProgressBarRangeInfo(it, 0f..1f) } ?: ProgressBarRangeInfo.Indeterminate
        }
    )
    percent?.let { IslandLine("$it%", IslandType.caption, TextPad) }
}

/** BigPicture fitted inside the card width at its own aspect ratio, capped at 0.75 × width, card radius. */
@Composable
private fun NotificationImage(n: NotificationInfo) {
    val state = rememberSourceImage(n.picturePath ?: n.imagePath)
    if (state == IslandImageState.Failed) return
    val shape = RoundedCornerShape(AppTheme.island.expandedCardCorner)
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val ratio = (state as? IslandImageState.Ready)?.bitmap?.let { it.width.toFloat() / it.height.coerceAtLeast(1) }
            ?: PlaceholderPictureRatio
        val maxPictureHeight = maxWidth * MaxPictureHeightFraction
        val naturalHeight = maxWidth / ratio
        val height = naturalHeight.coerceAtMost(maxPictureHeight)
        val width = if (naturalHeight > maxPictureHeight) maxPictureHeight * ratio else maxWidth
        IslandImage(
            state = state,
            contentDescription = "${n.appName} attached image",
            // R-37: the box settles from the placeholder ratio to the real one instead of jumping.
            modifier = Modifier
                .animateContentSize(if (LocalReducedMotion.current) androidx.compose.animation.core.snap() else AppMotion.islandSpring())
                .size(width, height).clip(shape).background(IslandLayout.surfaceRaised),
            readyModifier = Modifier.testTag("notification_artwork_loaded")
        )
    }
}
