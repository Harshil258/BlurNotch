package com.blur.notch.notificationbar.data.liveactivity

/**
 * Decides when a notification-backed activity owns the visible surface.
 * The notification remains in the queue; this only chooses its richer island
 * presentation until the user explicitly opens notifications.
 */
object LiveActivitySurfacePolicy {
    fun usesSpecializedSurface(
        activeNotificationId: String?,
        specializedNotificationIds: Set<String>
    ): Boolean = activeNotificationId != null && activeNotificationId in specializedNotificationIds

    /** UX §7.4 rank 4: a firing alarm/timer keeps the island over ordinary queued notifications. */
    fun outranksQueuedNotifications(activities: Collection<com.blur.notch.notificationbar.data.model.LiveActivityInfo>): Boolean =
        activities.any { it.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.ALARM }
}
