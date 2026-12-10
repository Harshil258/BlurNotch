package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityKind
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveActivityAlertPolicyTest {
    @Test
    fun eachExistingAlertSettingGatesOnlyItsMatchingActivityFamily() {
        val settings = LiveActivityAlertSettings(
            mapsNavigation = false,
            alarm = false,
            timer = false,
            stopwatch = false,
            screenRecording = false,
            voiceRecording = false
        )

        listOf(
            LiveActivityKind.NAVIGATION,
            LiveActivityKind.ALARM,
            LiveActivityKind.TIMER,
            LiveActivityKind.STOPWATCH,
            LiveActivityKind.SCREEN_RECORDING,
            LiveActivityKind.VOICE_MEMO
        ).forEach { assertFalse("$it must follow its disabled setting", LiveActivityAlertPolicy.isEnabled(it, settings)) }
        assertTrue(LiveActivityAlertPolicy.isEnabled(LiveActivityKind.DELIVERY, settings))
    }

    @Test
    fun defaultsPreserveExistingLiveActivityBehavior() {
        LiveActivityKind.entries.forEach { kind ->
            assertTrue("$kind stays enabled by default", LiveActivityAlertPolicy.isEnabled(kind, LiveActivityAlertSettings()))
        }
    }

    @Test
    fun chronometerAlarmUsesAlarmPreferenceWhileCountdownUsesTimerPreference() {
        val alarmOff = LiveActivityAlertSettings(alarm = false, timer = true)
        val timerOff = LiveActivityAlertSettings(alarm = true, timer = false)

        assertFalse(LiveActivityAlertPolicy.isEnabled(LiveActivityKind.TIMER, alarmOff, "alarm"))
        assertTrue(LiveActivityAlertPolicy.isEnabled(LiveActivityKind.TIMER, alarmOff, "timer"))
        assertTrue(LiveActivityAlertPolicy.isEnabled(LiveActivityKind.TIMER, timerOff, "alarm"))
        assertFalse(LiveActivityAlertPolicy.isEnabled(LiveActivityKind.TIMER, timerOff, "timer"))
    }
}
