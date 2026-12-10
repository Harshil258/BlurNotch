package com.blur.notch.notificationbar.data.liveactivity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveActivitySurfacePolicyTest {
    @Test
    fun specializedSourceOwnsItsNotificationSurface() {
        assertTrue(
            LiveActivitySurfacePolicy.usesSpecializedSurface(
                activeNotificationId = "maps-route",
                specializedNotificationIds = setOf("maps-route")
            )
        )
    }

    @Test
    fun ordinaryNotificationsKeepTheNotificationSurface() {
        assertFalse(
            LiveActivitySurfacePolicy.usesSpecializedSurface(
                activeNotificationId = "chat-message",
                specializedNotificationIds = setOf("maps-route")
            )
        )
        assertFalse(
            LiveActivitySurfacePolicy.usesSpecializedSurface(
                activeNotificationId = null,
                specializedNotificationIds = setOf("maps-route")
            )
        )
    }

    @Test
    fun firingAlarmOutranksQueuedNotificationsButOngoingTimerDoesNot() {
        val alarm = com.blur.notch.notificationbar.data.model.LiveActivityInfo("a", com.blur.notch.notificationbar.data.model.LiveActivityKind.ALARM, "Timer")
        val timer = com.blur.notch.notificationbar.data.model.LiveActivityInfo("t", com.blur.notch.notificationbar.data.model.LiveActivityKind.TIMER, "Timer")
        org.junit.Assert.assertTrue(LiveActivitySurfacePolicy.outranksQueuedNotifications(listOf(timer, alarm)))
        org.junit.Assert.assertFalse(LiveActivitySurfacePolicy.outranksQueuedNotifications(listOf(timer)))
    }
}
