package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.model.lingerMillis
import com.blur.notch.notificationbar.data.notification.IslandSuppressionTombstoneRegistry

/** Live value of an activity for the detached circle (D-86 #9); null [text] = glyph only. */
data class ActivityLiveValue(
    val id: String,
    val kind: LiveActivityKind,
    val text: String?,
    val progress: Float?
)

/** D-86 #6 / #9 / #15: hide-return rule, end state and the detached-circle value. */
object LiveActivityLifecyclePolicy {
    const val PAGER_SUMMARY_MS = 15 * 60 * 1000L
    private const val TIMER_MILESTONE_MS = 10_000L
    private val clockKinds = setOf(
        LiveActivityKind.TIMER, LiveActivityKind.STOPWATCH, LiveActivityKind.SCREEN_RECORDING,
        LiveActivityKind.VOICE_MEMO, LiveActivityKind.LIVE_UPDATE
    )
    private val doneWords = listOf("complete", "delivered", "arrived", "finished", "done")

    /** A hidden activity returns only on a priority rise or a milestone; progress ticks never bring it back. */
    fun returnsAfterHide(hidden: LiveActivityInfo, incoming: LiveActivityInfo, nowElapsed: Long): Boolean =
        LiveActivityPrioritizer.rank(incoming.kind) > LiveActivityPrioritizer.rank(hidden.kind) ||
            (incoming.lingerMillis() != null && hidden.lingerMillis() == null) ||
            timerNearEnd(incoming, nowElapsed)

    private fun timerNearEnd(info: LiveActivityInfo, nowElapsed: Long): Boolean =
        info.kind == LiveActivityKind.TIMER && info.isRunning && info.showChronometer && info.chronometerCountDown &&
            info.chronometerBaseElapsedRealtime - nowElapsed in 0..TIMER_MILESTONE_MS

    fun isFailure(source: NotificationInfo): Boolean =
        "${source.title} ${source.text}".lowercase().let { "fail" in it || "couldn't" in it || "unsuccessful" in it }

    /** The end state of [last] once its source stopped being live, or null when it simply ends (cancel, no milestone). */
    fun finished(last: LiveActivityInfo, source: NotificationInfo): LiveActivityInfo? {
        val text = "${source.title} ${source.text} ${source.expandedText}".lowercase()
        if ("cancel" in text) return null
        val failed = isFailure(source)
        val progressComplete = !source.isProgressIndeterminate && source.progressMax > 0 && source.progress >= source.progressMax
        val done = when (last.kind) {
            LiveActivityKind.DOWNLOAD, LiveActivityKind.AIR_DROP -> progressComplete || !source.isOngoing
            LiveActivityKind.DELIVERY -> IslandSuppressionTombstoneRegistry.isDeliveredMilestone(source)
            LiveActivityKind.LIVE_UPDATE -> progressComplete || doneWords.any(text::contains)
            else -> return null
        }
        if (!done && !failed) return null
        val badge = when (last.kind) {
            LiveActivityKind.DELIVERY -> if (failed) "FAILED" else "DELIVERED"
            LiveActivityKind.LIVE_UPDATE -> if (failed) "Failed" else "Done"
            else -> if (failed) "Failed" else "100%"
        }
        return last.copy(
            progress = if (failed) last.progress else 1f,
            isRunning = false,
            isExpanded = false,
            expandedByUser = false,
            expiresAtMillis = null,
            showChronometer = false,
            statusBadgeText = badge,
            secondaryText = if (last.kind == LiveActivityKind.DOWNLOAD || last.kind == LiveActivityKind.AIR_DROP) badge else last.secondaryText,
            primaryMetric = if (last.kind == LiveActivityKind.LIVE_UPDATE) badge else last.primaryMetric
        )
    }

    fun needsClock(info: LiveActivityInfo): Boolean =
        info.kind in clockKinds && info.isRunning && info.showChronometer && info.chronometerBaseElapsedRealtime > 0L &&
            !(info.kind == LiveActivityKind.LIVE_UPDATE && !info.primaryMetric.isNullOrBlank())

    fun liveValue(info: LiveActivityInfo, nowElapsed: Long): ActivityLiveValue {
        val base = info.chronometerBaseElapsedRealtime
        val clock = info.showChronometer && base > 0L
        val text = when (info.kind) {
            LiveActivityKind.TIMER -> if (clock && info.chronometerCountDown) timerText(base - nowElapsed) else info.primaryMetric?.ifBlank { null }
            LiveActivityKind.STOPWATCH -> if (clock) clockText(nowElapsed - base) else null
            LiveActivityKind.SCREEN_RECORDING, LiveActivityKind.VOICE_MEMO -> if (clock) recordingText(nowElapsed - base) else null
            LiveActivityKind.LIVE_UPDATE -> info.primaryMetric?.ifBlank { null }
                ?: (if (clock) { if (info.chronometerCountDown) timerText(base - nowElapsed) else clockText(nowElapsed - base) } else null)
                ?: info.progress?.let(::percent)
            LiveActivityKind.DOWNLOAD, LiveActivityKind.AIR_DROP -> info.progress?.let(::percent)
            else -> info.primaryMetric?.ifBlank { null }
        }
        return ActivityLiveValue(info.id, info.kind, text, info.progress)
    }

    private fun percent(progress: Float) = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%"

    // Apple minimal timer: m:ss, whole minutes once over an hour.
    private fun timerText(remainingMs: Long): String {
        val seconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
        return if (seconds > 3600L) "${seconds / 60L}m" else mmss(seconds)
    }

    private fun recordingText(elapsedMs: Long): String {
        val seconds = elapsedMs.coerceAtLeast(0L) / 1000L
        return if (seconds < 60L) mmss(seconds) else "${seconds / 60L}m"
    }

    private fun clockText(elapsedMs: Long): String {
        val seconds = elapsedMs.coerceAtLeast(0L) / 1000L
        return if (seconds < 3600L) mmss(seconds) else "${seconds / 3600L}:${mmss(seconds % 3600L).padStart(5, '0')}"
    }

    private fun mmss(seconds: Long) = "${seconds / 60L}:${(seconds % 60L).toString().padStart(2, '0')}"
}
