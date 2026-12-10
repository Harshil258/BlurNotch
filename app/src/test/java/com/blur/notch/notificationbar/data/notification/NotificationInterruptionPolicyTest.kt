package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationInterruptionPolicyTest {

    @Test
    fun quickControlsRemainVisible() {
        assertDecision(
            IslandState.ActionControl(notificationCount = 2),
            NotificationPresentationDecision.KEEP_QUICK_CONTROLS
        )
    }

    @Test
    fun expandedNotificationUpdatesWithoutChangingUserSurface() {
        assertDecision(
            IslandState.Notification(listOf(notification()), isExpanded = true),
            NotificationPresentationDecision.UPDATE_EXPANDED_NOTIFICATION
        )
    }

    @Test
    fun compactMusicStaysParentAndHostsArrivalAsChild() {
        val music = IslandState.Music(MusicTrack("Song", "Artist"))
        assertDecision(music, NotificationPresentationDecision.DEFER)
        assertEquals(ChildHost.MUSIC, NotificationInterruptionPolicy.childHost(music))
    }

    @Test
    fun expandedMusicDefersNotification() {
        assertDecision(
            IslandState.Music(MusicTrack("Song", "Artist"), isExpanded = true),
            NotificationPresentationDecision.DEFER
        )
    }

    @Test
    fun liveWorkAndCallsCannotBeReplaced() {
        assertDecision(
            IslandState.LiveActivity(
                LiveActivityInfo("timer", LiveActivityKind.TIMER, "Timer", "01:00")
            ),
            NotificationPresentationDecision.DEFER
        )
        assertDecision(
            IslandState.IncomingCall(ContactInfo("Alice", "+1")),
            NotificationPresentationDecision.DEFER
        )
        assertDecision(
            IslandState.OngoingCall(ContactInfo("Alice", "+1")),
            NotificationPresentationDecision.DEFER
        )
    }

    @Test
    fun ordinaryPreviewOutranksStatusHud() {
        // UX doc §7.4 / PD-031: HUDs (rank 8) yield to an ordinary preview (rank 7).
        assertDecision(
            IslandState.Charging(batteryPercent = 80),
            NotificationPresentationDecision.PRESENT
        )
    }

    @Test
    fun authoritativeAlarmCanInterruptControlsButNotACall() {
        val alarm = notification().copy(category = "alarm", title = "Wake up")
        assertEquals(
            NotificationPresentationDecision.PRESENT,
            NotificationInterruptionPolicy.decide(IslandState.ActionControl(), alarm)
        )
        assertEquals(
            NotificationPresentationDecision.DEFER,
            NotificationInterruptionPolicy.decide(
                IslandState.OngoingCall(ContactInfo("Alice", "+1")),
                alarm
            )
        )
    }

    @Test
    fun ordinaryNotificationCannotReplaceVisibleCriticalAlert() {
        val alarm = notification().copy(id = "alarm", category = "alarm", title = "Wake up")
        assertEquals(
            NotificationPresentationDecision.DEFER,
            NotificationInterruptionPolicy.decide(
                IslandState.Notification(listOf(alarm)),
                notification().copy(id = "message-2")
            )
        )
    }

    private fun assertDecision(
        state: IslandState,
        expected: NotificationPresentationDecision
    ) {
        assertEquals(expected, NotificationInterruptionPolicy.decide(state))
    }

    private fun notification() = NotificationInfo(
        id = "message",
        packageName = "test.messages",
        appName = "Messages",
        title = "Alice",
        text = "Hello"
    )
}
