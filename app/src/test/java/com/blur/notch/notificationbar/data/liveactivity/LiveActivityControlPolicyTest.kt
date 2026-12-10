package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveActivityControlPolicyTest {
    @Test
    fun sourceBackedRecordingDoesNotExposeStopWithoutMatchingAction() {
        val activity = LiveActivityInfo(
            id = "source", kind = LiveActivityKind.SCREEN_RECORDING, title = "Recording",
            sourceNotificationId = "source",
            sourceActions = listOf(NotificationActionInfo("open", "Open"))
        )

        assertFalse(LiveActivityControlPolicy.supports(activity, IslandControlAction.ScreenRecordingStop))
        assertTrue(LiveActivityControlPolicy.supports(activity, IslandControlAction.VoiceMemoStop))
    }

    @Test
    fun sourceBackedRecordingExposesStopWhenActionCanBeDispatched() {
        val activity = LiveActivityInfo(
            id = "source", kind = LiveActivityKind.VOICE_MEMO, title = "Recording",
            sourceNotificationId = "source",
            sourceActions = listOf(NotificationActionInfo("stop", "Stop recording"))
        )

        assertTrue(LiveActivityControlPolicy.supports(activity, IslandControlAction.VoiceMemoStop))
        assertTrue(LiveActivityControlPolicy.supports(activity, IslandControlAction.ScreenRecordingStop))
    }

    @Test
    fun localPreviewRetainsReferenceStopControl() {
        val preview = LiveActivityInfo("preview", LiveActivityKind.SCREEN_RECORDING, "Recording")

        assertTrue(LiveActivityControlPolicy.supports(preview, IslandControlAction.ScreenRecordingStop))
    }

    @Test
    fun sourceBackedScoreboardOnlyExposesSourceSupportedActions() {
        val activity = LiveActivityInfo(
            id = "sports", kind = LiveActivityKind.SPORTS, title = "Match",
            sourceNotificationId = "notification",
            sourceHasContentIntent = false,
            sourceActions = listOf(NotificationActionInfo("refresh", "Refresh score"))
        )

        assertTrue(LiveActivityControlPolicy.supports(activity, IslandControlAction.SportsDismiss))
        assertTrue(LiveActivityControlPolicy.supports(activity, IslandControlAction.SportsRefresh))
        assertFalse(LiveActivityControlPolicy.supports(activity, IslandControlAction.SportsAllMatches))
    }

    @Test
    fun sourceBackedScoreboardUsesRealContentIntentForAllMatches() {
        val activity = LiveActivityInfo(
            id = "sports", kind = LiveActivityKind.SPORTS, title = "Match",
            sourceNotificationId = "notification", sourceHasContentIntent = true
        )

        assertTrue(LiveActivityControlPolicy.supports(activity, IslandControlAction.SportsAllMatches))
        assertFalse(LiveActivityControlPolicy.supports(activity, IslandControlAction.SportsRefresh))
    }
}
