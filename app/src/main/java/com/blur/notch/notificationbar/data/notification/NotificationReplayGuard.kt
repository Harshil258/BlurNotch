package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo

/** Bounded, memory-only signatures prevent an expired preview replaying unchanged copy. */
class NotificationReplayGuard(private val capacity: Int = 80) {
    private data class ReplaySignature(
        val packageName: String,
        val title: String,
        val text: String,
        val expandedText: String,
        val subText: String?,
        val isPriority: Boolean,
        val category: String,
        val isOngoing: Boolean,
        val isClearable: Boolean,
        val progress: Int,
        val progressMax: Int,
        val isProgressIndeterminate: Boolean,
        val showChronometer: Boolean,
        val chronometerBase: Long,
        val actionsCount: Int,
        val messagesCount: Int,
        val conversationTitle: String?,
        val lastMessageText: String?,
        val lastMessageTime: Long
    )

    private val signatures = linkedMapOf<String, ReplaySignature>()

    fun isDuplicate(source: NotificationInfo): Boolean {
        // Artwork paths and group counts arrive asynchronously and must not make a repost look new.
        val signature = ReplaySignature(
            packageName = source.packageName,
            title = source.title,
            text = source.text,
            expandedText = source.expandedText,
            subText = source.subText,
            isPriority = source.isPriority,
            category = source.category,
            isOngoing = source.isOngoing,
            isClearable = source.isClearable,
            progress = source.progress,
            progressMax = source.progressMax,
            isProgressIndeterminate = source.isProgressIndeterminate,
            showChronometer = source.showChronometer,
            chronometerBase = source.chronometerBaseElapsedRealtime,
            actionsCount = source.actions.size,
            messagesCount = source.messages.size,
            conversationTitle = source.conversationTitle,
            lastMessageText = source.messages.lastOrNull()?.text,
            lastMessageTime = source.messages.lastOrNull()?.timestamp ?: 0L
        )
        val duplicate = signatures[source.id] == signature
        signatures.remove(source.id)
        signatures[source.id] = signature
        while (signatures.size > capacity.coerceAtLeast(1)) signatures.remove(signatures.keys.first())
        return duplicate
    }
    fun forget(id: String) { signatures.remove(id) }
    fun clear() { signatures.clear() }
}
