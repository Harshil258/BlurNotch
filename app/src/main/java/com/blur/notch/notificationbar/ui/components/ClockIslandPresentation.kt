package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.ui.island.compact.CompactAlarmPill
import com.blur.notch.notificationbar.ui.island.compact.CompactTimerPill
import com.blur.notch.notificationbar.ui.island.compact.rememberChronometerSeconds
import com.blur.notch.notificationbar.ui.island.expanded.PillTimerExpanded
import com.blur.notch.notificationbar.ui.island.expanded.PillTimerSecondary
import com.blur.notch.notificationbar.ui.island.expanded.IslandAlarmExpanded
import com.blur.notch.notificationbar.ui.island.expanded.formatStopwatch
import com.blur.notch.notificationbar.ui.island.expanded.formatTimer
import com.blur.notch.notificationbar.ui.island.expanded.rememberStopwatchMillis
import androidx.compose.runtime.Composable

private val ClockTime = Regex("""\d{1,4}:\d{2}(?::\d{2})?(?:[.,]\d{1,3})?""")

@Composable
internal fun ClockIslandPresentation(
    state: IslandDemoState,
    activity: LiveActivityInfo?,
    timerLabel: String,
    timerRunning: Boolean,
    chronometerBase: Long,
    countDown: Boolean,
    onControlAction: (IslandControlAction) -> Unit,
    onSourceAction: ((String, String) -> Unit)?,
) {
    val compact = state.isCompactPresentation()
    val sourceTime = ClockTime.find(activity?.subtitle.orEmpty())?.value?.replace(',', '.')
    if (activity?.kind == LiveActivityKind.ALARM) {
        val firingTimer = isFiringClockTimer(activity)
        val time = if (firingTimer) sourceTime.orEmpty() else
            activity.subtitle.takeIf { ClockTime.containsMatchIn(it) }
                ?: activity.title.takeIf { ClockTime.containsMatchIn(it) }.orEmpty()
        if (compact) CompactAlarmPill(timeText = time.ifBlank { activity.title })
        else IslandAlarmExpanded(
            time = time,
            title = if (firingTimer) "Timer" else "Alarm",
            snoozeLabel = if (firingTimer) "Add 1 min" else "Snooze",
            onSnooze = if (firingTimer) {
                clockSourceAction(activity, onSourceAction, "Add 1 min", "+1 min", "Add minute")
            } else {
                clockSourceAction(activity, onSourceAction, "Snooze")
            },
            onStop = clockSourceAction(activity, onSourceAction, "Stop", "Dismiss", "Cancel"),
        )
        return
    }

    val stopwatch = state == IslandDemoState.StopwatchCompact || state == IslandDemoState.StopwatchExpanded
    val running = activity?.isRunning ?: timerRunning
    val time = when {
        stopwatch && !running && sourceTime != null -> sourceTime
        stopwatch && chronometerBase > 0L -> formatStopwatch(rememberStopwatchMillis(chronometerBase, running))
        !stopwatch && chronometerBase > 0L && running -> formatTimer(rememberChronometerSeconds(chronometerBase, countDown))
        else -> sourceTime ?: if (activity?.sourceNotificationId == null) ClockTime.find(timerLabel)?.value.orEmpty() else ""
    }
    if (compact) {
        CompactTimerPill(
            timeText = if (stopwatch) time.substringBefore('.') else time,
            stopwatch = stopwatch,
            centiseconds = if (stopwatch) time.substringAfter('.', "").takeIf { it.isNotEmpty() }?.padEnd(2, '0')?.take(2)?.toIntOrNull() else null,
        )
        return
    }

    val sourceId = activity?.sourceNotificationId
    if (stopwatch && sourceId != null) {
        val toggle = activity.sourceActions.firstOrNull { action ->
            action.label.equals(if (running) "Pause" else "Resume", ignoreCase = true) ||
                (!running && action.label.equals("Start", ignoreCase = true))
        }
        val secondary = PillTimerSecondary.entries.firstNotNullOfOrNull { type ->
            activity.sourceActions.firstOrNull { it.label.equals(type.name, ignoreCase = true) }?.let { type to it }
        }
        PillTimerExpanded(
            timeText = time,
            isRunning = running,
            secondary = secondary?.first ?: PillTimerSecondary.Reset,
            onToggleRunning = toggle?.takeIf { onSourceAction != null }?.let { action -> { onSourceAction?.invoke(sourceId, action.id); Unit } },
            onSecondary = secondary?.takeIf { onSourceAction != null }?.let { (_, action) -> { onSourceAction?.invoke(sourceId, action.id); Unit } },
        )
    } else if (activity != null && sourceId != null) {
        val cancel = clockSourceAction(activity, onSourceAction, "Cancel", "Stop", "Delete", "Reset")
        val addMinute = clockSourceAction(activity, onSourceAction, "Add 1 min", "+1 min", "+1:00")
        PillTimerExpanded(
            timeText = time,
            isRunning = running,
            secondary = if (cancel == null && addMinute != null) PillTimerSecondary.AddMinute else PillTimerSecondary.Cancel,
            onToggleRunning = if (running) clockSourceAction(activity, onSourceAction, "Pause")
                else clockSourceAction(activity, onSourceAction, "Resume", "Start"),
            onSecondary = cancel ?: addMinute
        )
    } else {
        PillTimerExpanded(
            timeText = time,
            isRunning = running,
            secondary = if (stopwatch) PillTimerSecondary.Reset else PillTimerSecondary.Cancel,
            onToggleRunning = { onControlAction(IslandControlAction.TimerToggle) },
            onSecondary = { onControlAction(if (stopwatch) IslandControlAction.TimerLap else IslandControlAction.TimerCancel) },
        )
    }
}

private fun clockSourceAction(
    activity: LiveActivityInfo,
    dispatch: ((String, String) -> Unit)?,
    vararg labels: String
): (() -> Unit)? {
    val source = activity.sourceNotificationId ?: return null
    val send = dispatch ?: return null
    val action = activity.sourceActions.firstOrNull { candidate ->
        labels.any { candidate.label.equals(it, ignoreCase = true) }
    } ?: return null
    return { send(source, action.id) }
}
