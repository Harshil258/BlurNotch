package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.liveactivity.NotificationLiveActivityMapper
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.notification.NotificationEventKind
import com.blur.notch.notificationbar.data.notification.NotificationEventPolicy
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.ui.island.expanded.formatStopwatch
import com.blur.notch.notificationbar.ui.island.expanded.formatTimer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ActivityGlanceCollapseTest {
    @Before fun setUp() = IslandStateManager.resetForTesting()
    @After fun tearDown() = IslandStateManager.resetForTesting()

    private fun expanded() = (IslandStateManager.currentState.value as? IslandState.LiveActivity)?.activity?.isExpanded

    @Test fun manuallyExpandedOngoingActivitiesSurvivePauseAndTheOldGlanceDeadline() {
        val activities = listOf(LiveActivityKind.STOPWATCH, LiveActivityKind.TIMER, LiveActivityKind.DOWNLOAD,
            LiveActivityKind.SCREEN_RECORDING, LiveActivityKind.VOICE_MEMO, LiveActivityKind.NAVIGATION)
        for (kind in activities) {
            val source = LiveActivityInfo("source", kind, kind.name)
            IslandStateManager.postLiveActivity(source)
            IslandStateManager.toggleExpansion()
            IslandStateManager.postLiveActivity(source.copy(isRunning = false, subtitle = "Paused"))
            assertEquals(kind.name, true, expanded())
            assertEquals("Paused", (IslandStateManager.currentState.value as IslandState.LiveActivity).activity.subtitle)
            if (kind == LiveActivityKind.STOPWATCH) {
                Thread.sleep(1900L)
                assertEquals("old glance deadline elapsed", true, expanded())
            }
            IslandStateManager.toggleExpansion()
            assertEquals(kind.name, false, expanded())
            IslandStateManager.clearLiveActivity(source.id)
        }
    }

    @Test fun unrelatedHudTimeoutCannotReplaceExpandedNotification() {
        IslandStateManager.postCharging(80)
        IslandStateManager.postNotification(NotificationInfo("msg", "example.app", "Example", "Title", "Body"), true, 5)
        IslandStateManager.openNotifications()
        Thread.sleep(1900L)
        val current = IslandStateManager.currentState.value as IslandState.Notification
        assertTrue(current.isExpanded && current.expandedByUser)
    }

    @Test fun notificationPagingPreservesManualExpansion() {
        IslandStateManager.postNotification(NotificationInfo("first", "example.app", "Example", "First", "Body"), false, 5)
        IslandStateManager.postNotification(NotificationInfo("second", "example.app", "Example", "Second", "Body"), false, 5)
        IslandStateManager.openNotifications()
        IslandStateManager.selectNextNotification()
        val current = IslandStateManager.currentState.value as IslandState.Notification
        assertTrue(current.isExpanded && current.expandedByUser)
        assertEquals(1, current.activeIndex)
    }

    @Test fun removingTheOwnedSourceEndsItsPresentation() {
        val source = LiveActivityInfo("owned", LiveActivityKind.STOPWATCH, "Stopwatch", isRunning = false)
        IslandStateManager.postLiveActivity(source)
        IslandStateManager.toggleExpansion()
        IslandStateManager.clearLiveActivity(source.id)
        assertEquals(null, expanded())
    }

    @Test fun pausedGoogleAndColorOsStopwatchesKeepTheSpecializedSurface() {
        listOf("com.google.android.deskclock" to "Start", "com.coloros.alarmclock" to "Resume").forEach { (pkg, action) ->
            val source = NotificationInfo(
                id = pkg, packageName = pkg, appName = "Clock", title = "Stopwatch", text = "00:25 Paused",
                category = "stopwatch", isOngoing = false,
                actions = listOf(NotificationActionInfo("start", action), NotificationActionInfo("reset", "Reset")),
            )
            val activity = requireNotNull(NotificationLiveActivityMapper.map(source))
            assertEquals(LiveActivityKind.STOPWATCH, activity.kind)
            assertEquals(false, activity.isRunning)
            assertEquals(NotificationEventKind.ONGOING, NotificationEventPolicy.evaluate(source, recognizedActivity = true).kind)
            IslandStateManager.postNotificationBackedLiveActivity(activity.copy(isRunning = true))
            IslandStateManager.toggleExpansion()
            IslandStateManager.postNotificationBackedLiveActivity(activity)
            IslandStateManager.postNotification(source, autoExpand = true, displaySeconds = 5)
            val visible = (IslandStateManager.currentState.value as IslandState.LiveActivity).activity
            assertTrue(visible.isExpanded && visible.expandedByUser)
            assertEquals(source.actions, visible.sourceActions)
            IslandStateManager.clearLiveActivity(activity.id)
            IslandStateManager.onSourceNotificationRemoved(source.id)
        }
    }

    @Test fun callSummaryUsesTheChosenTimeAndSixSecondsByDefault() {
        val record = com.blur.notch.notificationbar.data.model.CallRecord(
            id = "c", contactName = "A", phoneNumber = "1", startedAtMillis = 0L, durationSeconds = 5L,
            direction = com.blur.notch.notificationbar.data.model.CallDirection.INCOMING
        )
        IslandStateManager.postCallSummary(record)
        assertEquals(6_000L, IslandStateManager.callSummaryArmedDelayMs)
        IslandStateManager.setCallSummaryMs(20_000L)
        IslandStateManager.postCallSummary(record)
        assertEquals(20_000L, IslandStateManager.callSummaryArmedDelayMs)
        IslandStateManager.setCallSummaryMs(6_000L) // Pro ended
        IslandStateManager.postCallSummary(record)
        assertEquals(6_000L, IslandStateManager.callSummaryArmedDelayMs)
    }

    @Test fun formatsMatchIos() {
        assertEquals("00:05.56", formatStopwatch(5_567))
        assertEquals("1:00:00.00", formatStopwatch(3_600_000))
        assertEquals("4:59", formatTimer(299))
        assertEquals("1:00:00", formatTimer(3_600))
        assertTrue(formatTimer(-3) == "0:00")
    }

    // Old: the setter only stored the value; the running 30 s job kept going.
    // Review fix 9: shortening "Close after" while a card is open re-arms the running timer.
    @Test fun reveals_bug_changingCloseAfterReArmsTheRunningIdleTimer() {
        try {
            IslandStateManager.openActionControl() // user-owned: arms the idle close
            assertTrue(IslandStateManager.currentState.value is IslandState.ActionControl)
            IslandStateManager.setUserIdleCloseMs(4_000L)
            assertEquals("re-armed at 4 s", 4_000L, IslandStateManager.userIdleArmedDelayMs)
            IslandStateManager.setUserIdleCloseMs(30_000L)
            assertEquals("re-armed at 30 s", 30_000L, IslandStateManager.userIdleArmedDelayMs)
        } finally {
            IslandStateManager.setUserIdleCloseMs(8_000L)
        }
    }

    @Test fun lockingEndsAPassingAlertInsteadOfFreezingIt() {
        IslandStateManager.postCharging(80)
        assertTrue(IslandStateManager.currentState.value is IslandState.Charging)
        IslandStateManager.onDeviceLocked()
        assertTrue(IslandStateManager.currentState.value !is IslandState.Charging)
    }
}
