package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.IslandPresentationMode
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.defaultTransientDurationMillis
import com.blur.notch.notificationbar.data.model.isOngoing
import com.blur.notch.notificationbar.data.model.isTransientAlert
import com.blur.notch.notificationbar.data.model.presentationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveActivityLifecyclePolicyTest {

    @Test
    fun ongoingActivitiesVersusTransientAlertsClassification() {
        // Genuine ongoing background tasks
        assertFalse(LiveActivityKind.TIMER.isTransientAlert)
        assertFalse(LiveActivityKind.NAVIGATION.isTransientAlert)
        assertFalse(LiveActivityKind.VOICE_MEMO.isTransientAlert)
        assertFalse(LiveActivityKind.SCREEN_RECORDING.isTransientAlert)
        assertFalse(LiveActivityKind.SCREEN_MIRRORING_ALERT.isTransientAlert)
        assertFalse(LiveActivityKind.DELIVERY.isTransientAlert)
        assertFalse(LiveActivityKind.FLIGHT.isTransientAlert)
        assertFalse(LiveActivityKind.SPORTS.isTransientAlert)

        // Temporary status announcements
        assertTrue(LiveActivityKind.MOBILE_DATA_ALERT.isTransientAlert)
        assertTrue(LiveActivityKind.AIRPLANE_ALERT.isTransientAlert)
        assertTrue(LiveActivityKind.EARBUDS.isTransientAlert)
        assertTrue(LiveActivityKind.FIND_MY.isTransientAlert)
        assertTrue(LiveActivityKind.MOVED_TO_PHONE.isTransientAlert)
        assertTrue(LiveActivityKind.SHORTCUT.isTransientAlert)
    }

    @Test
    fun defaultTransientDurationsAreCalibrated() {
        assertEquals(4000L, LiveActivityKind.MOBILE_DATA_ALERT.defaultTransientDurationMillis)
        assertEquals(4000L, LiveActivityKind.AIRPLANE_ALERT.defaultTransientDurationMillis)
        assertEquals(3000L, LiveActivityKind.EARBUDS.defaultTransientDurationMillis)
        assertEquals(2500L, LiveActivityKind.SHORTCUT.defaultTransientDurationMillis)
    }

    @Test
    fun presentationModesAreExplicitlyReflected() {
        assertEquals(IslandPresentationMode.HIDDEN, IslandState.Hidden.presentationMode)
        assertEquals(IslandPresentationMode.COMPACT, IslandState.Minimal.presentationMode)

        val compactActivity = IslandState.LiveActivity(
            LiveActivityInfo("timer", LiveActivityKind.TIMER, "Timer", isExpanded = false)
        )
        assertEquals(IslandPresentationMode.COMPACT, compactActivity.presentationMode)

        val expandedActivity = IslandState.LiveActivity(
            LiveActivityInfo("timer", LiveActivityKind.TIMER, "Timer", isExpanded = true)
        )
        assertEquals(IslandPresentationMode.EXPANDED, expandedActivity.presentationMode)
    }

    @Test
    fun ongoingActivityStateReporting() {
        val timer = IslandState.LiveActivity(
            LiveActivityInfo("timer", LiveActivityKind.TIMER, "Timer")
        )
        assertTrue(timer.isOngoing)

        val mobileDataAlert = IslandState.LiveActivity(
            LiveActivityInfo("net", LiveActivityKind.MOBILE_DATA_ALERT, "Mobile Data")
        )
        assertFalse(mobileDataAlert.isOngoing)

        val airplaneAlert = IslandState.LiveActivity(
            LiveActivityInfo("plane", LiveActivityKind.AIRPLANE_ALERT, "Airplane Mode")
        )
        assertFalse(airplaneAlert.isOngoing)
    }

    @Test
    fun transientAlertsAreNotStickyUnderOwnershipPolicy() {
        val userOwnedTimer = IslandState.LiveActivity(
            LiveActivityInfo("timer", LiveActivityKind.TIMER, "Timer", isExpanded = true, expandedByUser = true)
        )
        assertTrue(com.blur.notch.notificationbar.data.model.IslandPresentationOwnershipPolicy.isUserOwned(userOwnedTimer))

        val transientAlert = IslandState.LiveActivity(
            LiveActivityInfo("net", LiveActivityKind.MOBILE_DATA_ALERT, "Mobile Data", isExpanded = true, expandedByUser = true)
        )
        assertFalse(com.blur.notch.notificationbar.data.model.IslandPresentationOwnershipPolicy.isUserOwned(transientAlert))
        assertFalse(com.blur.notch.notificationbar.data.model.IslandPresentationOwnershipPolicy.blocksTransient(transientAlert))
    }
}
