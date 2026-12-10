package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FiringClockTimerTest {
    @Test fun clockFiringTimerIsDetectedFromItsActions() {
        val actions = listOf(NotificationActionInfo("0", "Stop"), NotificationActionInfo("1", "Add 1 min"))
        assertTrue(isFiringClockTimer(LiveActivityInfo("f", LiveActivityKind.ALARM, "", sourceActions = actions)))
        assertTrue(isFiringClockTimer(LiveActivityInfo("f", LiveActivityKind.ALARM, "Timer")))
        assertFalse(isFiringClockTimer(LiveActivityInfo("a", LiveActivityKind.ALARM, "Alarm")))
        assertFalse(isFiringClockTimer(LiveActivityInfo("t", LiveActivityKind.TIMER, "Timer", sourceActions = actions)))
    }
}
