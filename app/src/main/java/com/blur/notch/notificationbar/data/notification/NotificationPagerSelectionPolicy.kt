package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo

/** A page index alone is stale as soon as a notification is inserted/removed. */
object NotificationPagerSelectionPolicy {
    fun settledIndex(ids: List<String>, settledKey: Any?): Int? =
        if (settledKey !is String) null else ids.indexOf(settledKey).takeIf { it >= 0 }

    /** D-163: unread items behind a running activity or song; its own source notifications are already on the island. */
    fun waitingBadge(queue: List<NotificationInfo>, activityIds: Set<String>, seen: (String) -> Boolean): UnreadBadge? {
        // Newest last, whatever order the queue is in: the chip shows it and opens on it.
        val waiting = queue.filterNot { it.id in activityIds || seen(it.id) }.sortedBy { it.timestamp }
        return waiting.lastOrNull()?.let { last -> UnreadBadge(waiting.map { it.id }, last.packageName) }
    }
}
