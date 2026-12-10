package com.blur.notch.notificationbar.service

import android.service.notification.NotificationListenerService

/** D-79: an app cancelling its own fresh alert should not yank it before the user can read it. */
object NotificationRetractionPolicy {
    fun isSourceRetraction(reason: Int): Boolean = reason == NotificationListenerService.REASON_APP_CANCEL ||
        reason == NotificationListenerService.REASON_APP_CANCEL_ALL ||
        reason == NotificationListenerService.REASON_GROUP_SUMMARY_CANCELED

    fun removalDelayMs(arrivedAtMs: Long?, nowMs: Long, sourceRetracted: Boolean, debounceMs: Long, minReadableMs: Long): Long {
        if (!sourceRetracted || arrivedAtMs == null) return debounceMs
        return maxOf(debounceMs, arrivedAtMs + minReadableMs - nowMs)
    }
}
