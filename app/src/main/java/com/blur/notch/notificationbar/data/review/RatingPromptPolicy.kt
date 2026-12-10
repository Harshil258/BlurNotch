package com.blur.notch.notificationbar.data.review

/** Product-owned rules for the delayed, non-invasive review request. */
object RatingPromptPolicy {
    const val minimumAppOpens = 3
    const val maximumDismissals = 3
    const val dismissalCooldownMillis = 3L * 24L * 60L * 60L * 1000L
    const val reviewRequestIntervalMillis = 30L * 24L * 60L * 60L * 1000L

    fun shouldPrompt(
        appOpenCount: Int,
        hasRated: Boolean,
        dismissalCount: Int,
        lastDismissedAtMillis: Long,
        nowMillis: Long,
        enabled: Boolean = true,
        lastReviewRequestedAtMillis: Long = 0L
    ): Boolean {
        if (!enabled || hasRated) return false
        if (lastReviewRequestedAtMillis > 0L && nowMillis - lastReviewRequestedAtMillis < reviewRequestIntervalMillis) return false
        if (appOpenCount < minimumAppOpens || dismissalCount >= maximumDismissals) return false
        if (lastDismissedAtMillis > 0L && nowMillis - lastDismissedAtMillis < dismissalCooldownMillis) {
            return false
        }
        return true
    }
}
