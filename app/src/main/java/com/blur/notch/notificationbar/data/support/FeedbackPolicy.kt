package com.blur.notch.notificationbar.data.support

/** Pure rules for preparing user feedback before handing it to a mail client. */
object FeedbackPolicy {
    const val maxCommentLength = 500

    fun canSubmit(rating: Int, comment: String): Boolean =
        rating in 1..5 && comment.isNotBlank()

    fun trimComment(comment: String): String = comment.take(maxCommentLength)

    /** P1-12: island health lines for the support email, so a "doesn't show" report is answerable. */
    fun diagnostics(snapshot: com.blur.notch.notificationbar.service.health.IslandHealthSnapshot): String {
        fun yn(v: Boolean) = if (v) "yes" else "no"
        return listOf(
            "Accessibility: on ${yn(snapshot.accessibilityEnabled)}, running ${yn(snapshot.accessibilityConnected)}",
            "Notification access: on ${yn(snapshot.listenerEnabled)}, running ${yn(snapshot.listenerConnected)}",
            "Draw over apps: ${yn(snapshot.overlayPermission)}",
            "Battery unrestricted: ${yn(snapshot.batteryExempt)}",
            "Stops this week: ${snapshot.stopsThisWeek}"
        ).joinToString("\n")
    }
}
