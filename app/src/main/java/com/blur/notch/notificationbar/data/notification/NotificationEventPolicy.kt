package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo

enum class NotificationEventKind { IGNORED, TRANSIENT, ONGOING }
data class NotificationEventDecision(val kind: NotificationEventKind, val reason: String)

/** A source remaining in the shade is not a reason to occupy the island. */
object NotificationEventPolicy {
    fun evaluate(source: NotificationInfo, restored: Boolean = false,
                 recognizedActivity: Boolean = false, recognizedPausedTransfer: Boolean = false): NotificationEventDecision {
        val callOrAlarm = source.category in setOf("call", "alarm", "emergency")
        val progressActive = source.isProgressIndeterminate ||
            (source.progressMax > 0 && source.progress < source.progressMax)
        val progressComplete = !source.isProgressIndeterminate && source.progressMax > 0 && source.progress >= source.progressMax

        // Reference app echo suppression: WhatsApp outgoing messages & Telegram container summaries
        val isSelfMessageEcho = source.packageName.contains("whatsapp") &&
            (source.text.contains(": You", ignoreCase = true) ||
             source.text.contains("：You") ||
             source.text.contains("− You") ||
             source.title.equals("You", ignoreCase = true))

        val isContainerSummaryOnly = source.packageName == "org.telegram.messenger" &&
            source.actions.isEmpty() &&
            source.text.contains("new messages from", ignoreCase = true)

        if (isSelfMessageEcho || isContainerSummaryOnly) {
            return NotificationEventDecision(NotificationEventKind.IGNORED, "self_echo_or_container_summary")
        }

        val live = recognizedPausedTransfer || progressActive || (source.isOngoing && !progressComplete && (recognizedActivity ||
            source.showChronometer || source.chronometerBaseElapsedRealtime > 0 ||
            source.category in setOf("navigation", "timer", "stopwatch", "call", "transport"))) ||
            // Android 17 Clock posts grouped running timers as non-ongoing custom views with a chronometer.
            (recognizedActivity && (source.category == "stopwatch" || (source.category == "timer" && source.showChronometer)))
        // D-95: an unmapped quiet ongoing progress bar ("Sending messages…", sync) is background work, not news.
        val silentProgress = progressActive && source.isOngoing && !source.isClearable && source.importance in 1..2 &&
            !recognizedActivity && !recognizedPausedTransfer && !callOrAlarm && !source.isPromotedOngoing &&
            !source.showChronometer && source.category !in setOf("navigation", "timer", "stopwatch", "call", "transport")
        return when {
            source.importance == 0 -> NotificationEventDecision(NotificationEventKind.IGNORED, "blocked")
            silentProgress -> NotificationEventDecision(NotificationEventKind.IGNORED, "silent_progress")
            live -> NotificationEventDecision(NotificationEventKind.ONGOING, "active_capability")
            source.importance < 3 && !callOrAlarm -> NotificationEventDecision(NotificationEventKind.IGNORED, "silent")
            source.isOngoing && !callOrAlarm && !progressComplete ->
                NotificationEventDecision(NotificationEventKind.IGNORED, "background_without_activity")
            restored && source.category != "call" -> NotificationEventDecision(NotificationEventKind.TRANSIENT, "eligible_snapshot_entry")
            else -> NotificationEventDecision(NotificationEventKind.TRANSIENT, "new_relevant_event")
        }
    }

    fun remainingMillis(deadline: Long, now: Long): Long = (deadline - now).coerceAtLeast(0)
    fun deadline(previous: Long?, now: Long, durationMillis: Long): Long =
        previous ?: (now + durationMillis.coerceIn(1000L, 60000L))
}
