package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.data.model.DurationAccuracy
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun CallSummaryExpandedContent(
    record: CallRecord?,
    onControlAction: (IslandControlAction) -> Unit
) {
    val phoneNumber = record?.phoneNumber?.ifBlank { null }
    val name = record?.contactName?.ifBlank { null } ?: phoneNumber ?: "Call"
    val isMissed = record?.direction == CallDirection.MISSED
    val subtitle = listOfNotNull(callSummaryPhaseLabel(record), callSummaryElapsedLabel(record)).joinToString(" · ")
    val context = LocalContext.current
    val canCallBack = IslandActionCapability.canDial(context, phoneNumber) && canRenderIslandControl(IslandControlAction.CallSummaryRedial)
    val canMessage = IslandActionCapability.canSendSms(context, phoneNumber) && canRenderIslandControl(IslandControlAction.CallSummaryMessage)
    val redialLabel = if (isMissed) "Call back" else "Redial"
    val redial: @Composable (Modifier) -> Unit = { m ->
        IslandButton(redialLabel, { onControlAction(IslandControlAction.CallSummaryRedial) }, m, IslandButtonStyle.Primary, PillGlyph.Phone)
    }
    val message: @Composable (Modifier) -> Unit = { m ->
        IslandButton("Message", { onControlAction(IslandControlAction.CallSummaryMessage) }, m, glyph = PillGlyph.Chat)
    }
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        // Two-up only when both labels fit their half; otherwise stack full width (320dp / 200% font).
        val half = (maxWidth - IslandLayout.controlInset * 2 - IslandLayout.actionGap) / 2
        val stacked = canCallBack && canMessage && with(LocalDensity.current) {
            listOf(redialLabel, "Message").maxOf { measurer.measure(it, IslandType.action).size.width }.toDp()
        } + ButtonChrome > half
        IslandExpandedScaffold(
            title = name,
            subtitle = subtitle,
            leading = {
                ContactAvatar(name = name, avatarUri = record?.avatarUri, contentDescription = name,
                    modifier = Modifier.size(IslandLayout.avatar).clip(CircleShape))
            },
            onClose = { onControlAction(IslandControlAction.CallSummaryDismiss) },
            body = if (stacked) ({
                redial(Modifier.fillMaxWidth())
                message(Modifier.fillMaxWidth())
            }) else null,
            actions = if (!stacked && (canCallBack || canMessage)) ({
                if (canCallBack) redial(Modifier.weight(1f))
                if (canMessage) message(Modifier.weight(1f))
            }) else null
        )
    }
}

// IslandButton horizontal padding (2 × 13) + 15 glyph + 5 gap.
private val ButtonChrome = IslandLayout.actionHorizontalPadding * 2 + 20.dp

/** "2m 13s" for a measured call; null when missed or the duration is unknown. */
internal fun callSummaryElapsedLabel(record: CallRecord?): String? {
    if (record == null || record.direction == CallDirection.MISSED || record.durationAccuracy == DurationAccuracy.UNKNOWN) return null
    val s = record.durationSeconds.coerceAtLeast(0)
    val text = when {
        s < 60 -> "${s}s"
        s < 3600 -> "${s / 60}m ${s % 60}s"
        else -> "${s / 3600}h ${(s / 60) % 60}m"
    }
    return if (record.durationAccuracy == DurationAccuracy.INFERRED_WALL_CLOCK) "≈$text" else text
}

@Composable
internal fun CallSummaryActionButton(
    glyph: PillGlyph,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false
) {
    IslandActionPill(
        glyph = glyph,
        label = label,
        onClick = onClick,
        modifier = modifier,
        style = if (isPrimary) IslandActionStyle.Primary else IslandActionStyle.Tertiary)
}

internal fun formatCallDuration(durationSeconds: Long): String {
    val minutes = (durationSeconds / 60).coerceAtLeast(0)
    val seconds = (durationSeconds % 60).coerceAtLeast(0)
    return "%02d:%02d".format(minutes, seconds)
}

/** Unknown/estimated call durations must not become an exact zero-length call in the UI. */
internal fun callSummaryDurationLabel(record: CallRecord?): String = when {
    record == null -> ""
    record.direction == CallDirection.MISSED -> "Missed"
    record.durationAccuracy == DurationAccuracy.UNKNOWN -> "Duration unavailable"
    record.durationAccuracy == DurationAccuracy.INFERRED_WALL_CLOCK -> "≈${formatCallDuration(record.durationSeconds)}"
    else -> formatCallDuration(record.durationSeconds)
}

/** Distinguish call direction from phase so ended calls never sound like active ringing. */
internal fun callSummaryPhaseLabel(record: CallRecord?, isDemoPreview: Boolean = false): String = when (record?.direction) {
    CallDirection.INCOMING -> "Call ended · Incoming"
    CallDirection.OUTGOING -> "Outgoing call ended"
    CallDirection.MISSED -> "Missed call"
    null -> if (isDemoPreview) "Call ended · Incoming" else "Call ended"
}
