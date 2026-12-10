package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.IslandState

/**
 * Decides how a notification queue mutation may affect the surface the user is
 * currently viewing. Source state may always update; presentation state may not.
 */
enum class NotificationPresentationDecision {
    PRESENT,
    KEEP_QUICK_CONTROLS,
    UPDATE_EXPANDED_NOTIFICATION,
    UPDATE_NOTIFICATION_QUEUE,
    DEFER
}

object NotificationInterruptionPolicy {

    /** A source removal updates the visible queue without presenting it as a new alert. */
    fun decideAfterRemoval(current: IslandState): NotificationPresentationDecision = when (current) {
        is IslandState.Notification,
        is IslandState.NotificationWithMusic -> NotificationPresentationDecision.UPDATE_NOTIFICATION_QUEUE
        is IslandState.ActionControl -> NotificationPresentationDecision.KEEP_QUICK_CONTROLS
        else -> NotificationPresentationDecision.DEFER
    }

    fun decide(
        current: IslandState,
        incoming: com.blur.notch.notificationbar.data.model.NotificationInfo? = null
    ): NotificationPresentationDecision {
        val visibleNotification = when (current) {
            is IslandState.Notification -> current.notifications.getOrNull(current.activeIndex)
            is IslandState.NotificationWithMusic -> current.notifications.getOrNull(current.activeIndex)
            else -> null
        }
        if (incoming != null && !isCriticalInterruption(incoming) &&
            visibleNotification?.let(::isCriticalInterruption) == true
        ) {
            return NotificationPresentationDecision.DEFER
        }
        if (incoming != null && isCriticalInterruption(incoming) &&
            current !is IslandState.IncomingCall && current !is IslandState.OngoingCall
        ) {
            return NotificationPresentationDecision.PRESENT
        }
        return when (current) {
        is IslandState.ActionControl -> NotificationPresentationDecision.KEEP_QUICK_CONTROLS
        is IslandState.Notification -> if (current.isExpanded) {
            NotificationPresentationDecision.UPDATE_EXPANDED_NOTIFICATION
        } else {
            NotificationPresentationDecision.PRESENT
        }
        // D-85: music stays the parent; the arrival emerges below it as a child.
        is IslandState.Music -> NotificationPresentationDecision.DEFER
        is IslandState.NotificationWithMusic,
        is IslandState.Minimal -> NotificationPresentationDecision.PRESENT
        // PD-031 / §7.4: status HUDs rank below an ordinary preview, so a message replaces them.
        is IslandState.Charging,
        is IslandState.RingerVolume,
        is IslandState.MediaVolume,
        is IslandState.BluetoothDevice -> NotificationPresentationDecision.PRESENT
        is IslandState.RingerMode -> if (current.isExpanded) NotificationPresentationDecision.DEFER else NotificationPresentationDecision.PRESENT
        is IslandState.IncomingCall,
        is IslandState.OngoingCall,
        is IslandState.CallSummary,
        is IslandState.LiveActivity,
        is IslandState.PremiumExpiry,
        is IslandState.Welcome,
        is IslandState.Hidden -> NotificationPresentationDecision.DEFER
        }
    }

    /** D-85: the non-notification surface that keeps the island while an arrival emerges below it. */
    fun childHost(current: IslandState): ChildHost = when (current) {
        is IslandState.LiveActivity -> ChildHost.ACTIVITY
        is IslandState.OngoingCall -> ChildHost.CALL
        is IslandState.Music -> ChildHost.MUSIC
        is IslandState.ActionControl -> ChildHost.QUICK_CONTROLS
        is IslandState.RingerMode -> if (current.isExpanded) ChildHost.ACTIVITY else ChildHost.NONE
        else -> ChildHost.NONE
    }

    fun isCriticalInterruption(notification: com.blur.notch.notificationbar.data.model.NotificationInfo): Boolean {
        val category = notification.category.lowercase()
        return category == "alarm" || category == "emergency" || NotificationPriorityPolicy.isFinancialOrOtp(notification)
    }
}
