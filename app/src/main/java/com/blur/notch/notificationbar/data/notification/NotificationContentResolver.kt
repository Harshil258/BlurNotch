package com.blur.notch.notificationbar.data.notification

/** Normalized notification copy used by the island renderer. */
data class ResolvedNotificationContent(
    val title: String,
    val compactText: String,
    val expandedText: String,
    val subText: String?,
    val inboxLines: List<String> = emptyList()
)

/**
 * Chooses the richest available platform copy without coupling the domain to
 * Android Bundle details. Short text remains the compact value; big text is
 * reserved for the expanded experience.
 */
fun resolveNotificationContent(
    appName: String,
    title: String?,
    text: String?,
    bigText: String?,
    subText: String?,
    summaryText: String?,
    conversationTitle: String?,
    inboxLines: List<String> = emptyList(),
    titleBig: String? = null,
    lastMessageText: String? = null,
    infoText: String? = null,
    tickerText: String? = null
): ResolvedNotificationContent {
    // Tail fallbacks run only after the primary sources, so a post with any of those keeps its copy.
    val tail = titleBig.clean() ?: lastMessageText.clean() ?: infoText.clean() ?: tickerText.clean()
    val shortText = text.clean() ?: summaryText.clean() ?: bigText.clean() ?: subText.clean() ?: tail.orEmpty()
    val cleanInboxLines = inboxLines.mapNotNull { it.clean() }
    val expandedText = cleanInboxLines.takeIf { it.isNotEmpty() }?.joinToString("\n")
        ?: bigText.clean()
        ?: text.clean()
        ?: summaryText.clean()
        ?: subText.clean()
        ?: tail.orEmpty()
    return ResolvedNotificationContent(
        title = title.clean() ?: conversationTitle.clean() ?: appName,
        compactText = shortText,
        expandedText = expandedText,
        subText = subText.clean(),
        inboxLines = cleanInboxLines
    )
}

private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
