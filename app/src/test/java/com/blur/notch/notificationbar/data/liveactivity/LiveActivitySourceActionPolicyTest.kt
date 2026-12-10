package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveActivitySourceActionPolicyTest {

    @Test
    fun prefersUndoOrContinuationActionOverNotificationOpen() {
        val notification = notification(hasContentIntent = true).copy(
            actions = listOf(
                NotificationActionInfo("0", "Undo"),
                NotificationActionInfo("1", "Open")
            )
        )

        assertEquals("0", LiveActivitySourceActionPolicy.primaryActionId(notification))
    }

    @Test
    fun usesContentIntentWhenNoSemanticActionExists() {
        val notification = notification(hasContentIntent = true)

        assertEquals("open", LiveActivitySourceActionPolicy.primaryActionId(notification))
    }

    @Test
    fun exposesRealStopActionForRecordingActivity() {
        val notification = notification(hasContentIntent = true).copy(
            actions = listOf(NotificationActionInfo("stop", "Stop recording"))
        )

        assertEquals("stop", LiveActivitySourceActionPolicy.primaryActionId(notification))
    }

    @Test
    fun doesNotInventSourceAction() {
        assertNull(LiveActivitySourceActionPolicy.primaryActionId(notification()))
    }

    private fun notification(hasContentIntent: Boolean = false) = NotificationInfo(
        id = "find-my",
        packageName = "com.google.android.apps.adm",
        appName = "Locator Device",
        title = "Device located",
        text = "Nearby",
        isOngoing = true,
        hasContentIntent = hasContentIntent
    )
}
