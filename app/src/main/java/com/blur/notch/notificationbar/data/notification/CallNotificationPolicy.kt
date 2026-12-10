package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo

/** CallStyle (API 31+) identity: action ids whose PendingIntent matches the style's answer/decline/hang-up extras. */
data class CallStyleActions(
    val callType: Int = 0,
    val answerId: String? = null,
    val declineId: String? = null,
    val hangUpId: String? = null
) {
    companion object {
        const val CALL_TYPE_INCOMING = 1
        const val CALL_TYPE_ONGOING = 2
        const val CALL_TYPE_SCREENING = 3
        val NONE = CallStyleActions()
    }
}

/** Pure interpretation of call-style notifications for call-state sync; labels are a pre-API-31 fallback. */
object CallNotificationPolicy {

    private val answerWords = Regex("""\b(answer|accept|pick up)\b""", RegexOption.IGNORE_CASE)
    private val declineWords = Regex("""\b(decline|reject|dismiss)\b""", RegexOption.IGNORE_CASE)
    private val hangUpWords = Regex("""\b(hang ?up|end call|end|terminate|leave)\b""", RegexOption.IGNORE_CASE)
    private val ongoingWords = Regex("""\b(ongoing|connected|call in progress)\b""", RegexOption.IGNORE_CASE)
    private val dialingWords = Regex("""\b(calling|dialing|ringing)\b""", RegexOption.IGNORE_CASE)
    private val missedCategories = setOf("missed_call", "missed_call_status")

    fun isCall(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean =
        style.callType > 0 ||
            notification.category.equals("call", ignoreCase = true) ||
            notification.category.equals("msg_call", ignoreCase = true) ||
            notification.template.contains("CallStyle", ignoreCase = true) ||
            notification.title.contains("incoming call", ignoreCase = true) ||
            notification.title.contains("ongoing call", ignoreCase = true)

    fun isIncoming(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean = when (style.callType) {
        CallStyleActions.CALL_TYPE_INCOMING, CallStyleActions.CALL_TYPE_SCREENING -> true
        CallStyleActions.CALL_TYPE_ONGOING -> false
        else -> isCall(notification, style) &&
            (labelled(notification, answerWords) != null || notification.title.contains("incoming", ignoreCase = true))
    }

    fun incomingActionIds(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Pair<String?, String?> {
        if (!isIncoming(notification, style)) return null to null
        val accept = style.answerId ?: labelled(notification, answerWords)
        // Screening calls expose hang-up rather than decline.
        val decline = style.declineId ?: style.hangUpId ?: labelled(notification, declineWords)
        return accept to decline
    }

    fun isOngoing(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean =
        style.callType == CallStyleActions.CALL_TYPE_ONGOING ||
            (isCall(notification, style) && !isIncoming(notification, style) &&
                (ongoingActionId(notification, style) != null || ongoingWords.containsMatchIn(copy(notification))))

    fun ongoingActionId(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): String? {
        if (!isCall(notification, style) || isIncoming(notification, style)) return null
        return style.hangUpId ?: labelled(notification, hangUpWords)
    }

    fun isDialing(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean =
        isCall(notification, style) && dialingWords.containsMatchIn(copy(notification))

    fun isMissedCall(notification: NotificationInfo): Boolean =
        notification.category.lowercase() in missedCategories ||
            notification.channelId.contains("missed_call", ignoreCase = true)

    private fun labelled(notification: NotificationInfo, words: Regex): String? =
        notification.actions.firstOrNull { words.containsMatchIn(it.label) }?.id

    private fun copy(notification: NotificationInfo): String =
        listOf(notification.title, notification.text, notification.subText.orEmpty()).joinToString(" ")
}
