package com.blur.notch.notificationbar.data.notification

/**
 * A MessagingStyle post whose newest message is the user's own reply never pops the island again.
 * Own = the message's Person is the MessagingStyle user: by Person key when both have one; by name only in a group
 * (a 1:1 contact may share the user's name). A message with no sender is never own: system lines ("Alice added Bob")
 * have none either. ponytail: apps that post the user's reply with a null sender alert again; add a match on the
 * text we just sent from the island if that shows up.
 */
object OwnMessagePolicy {
    fun isOwnOutgoing(senders: List<String?>, selfName: String?, lastSenderKey: String? = null, selfKey: String? = null, isGroup: Boolean = false): Boolean {
        if (senders.isEmpty()) return false
        if (!lastSenderKey.isNullOrBlank() && !selfKey.isNullOrBlank()) return lastSenderKey == selfKey
        val last = senders.last()?.trim().orEmpty()
        if (last.isEmpty() || !isGroup) return false
        return !selfName.isNullOrBlank() && last == selfName.trim()
    }
}
