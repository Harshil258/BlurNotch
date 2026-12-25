package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandPresentationMapperTest {
    @Test fun unsupportedCompactActivitiesNeverExposeDiagnosticRedOwner() {
        val dedicated = setOf(
            LiveActivityKind.TIMER, LiveActivityKind.DELIVERY, LiveActivityKind.FLIGHT,
            LiveActivityKind.RIDE, // D-109: rides reuse the delivery renderer
            LiveActivityKind.SPORTS, LiveActivityKind.NAVIGATION,
            LiveActivityKind.SCREEN_RECORDING, LiveActivityKind.VOICE_MEMO,
            LiveActivityKind.ALARM, LiveActivityKind.STOPWATCH, LiveActivityKind.HOTSPOT,
            LiveActivityKind.FLASHLIGHT, LiveActivityKind.FACE_UNLOCK, LiveActivityKind.DOWNLOAD,
            LiveActivityKind.PRIVACY_INDICATOR, // D-38: the dot is its compact form
            LiveActivityKind.AIR_DROP, LiveActivityKind.TRANSIT_ROUTE_ALERT, // progress ring / arrow + line name
            LiveActivityKind.LIVE_UPDATE // D-86 #4: rides the download recipe with its own compact pill
        )
        LiveActivityKind.entries.filterNot { it in dedicated }.forEach { kind ->
            val state = IslandState.LiveActivity(LiveActivityInfo("source", kind, "Activity", isExpanded = false))
            assertEquals(kind.name, IslandDemoState.Idle, resolveOverlayDemoState(state, 0))
        }
        val liveUpdate = IslandState.LiveActivity(LiveActivityInfo("source", LiveActivityKind.LIVE_UPDATE, "Activity"))
        assertEquals(IslandDemoState.DownloadCompact, resolveOverlayDemoState(liveUpdate, 0))
    }

    @Test fun navigationExpandedMapsToDedicatedNavigationRenderer() {
        val navExpanded = IslandState.LiveActivity(LiveActivityInfo("nav_pkg", LiveActivityKind.NAVIGATION, "Navigation", isExpanded = true))
        val resolved = resolveOverlayDemoState(navExpanded, 0)
        assertEquals(IslandDemoState.NavigationExpanded, resolved)
    }

    @Test fun basketballNotificationUsesBasketballCompactAndExpandedRenderers() {
        val compact = IslandState.LiveActivity(
            LiveActivityInfo("basketball", LiveActivityKind.SPORTS, "NBA 104 - 98", primaryMetric = "104 - 98", sourceStyle = "basketball")
        )
        val expanded = IslandState.LiveActivity(
            LiveActivityInfo("basketball", LiveActivityKind.SPORTS, "NBA 104 - 98", primaryMetric = "104 - 98", isExpanded = true, sourceStyle = "basketball")
        )

        assertEquals(IslandDemoState.BasketballCompact, resolveOverlayDemoState(compact, 0))
        assertEquals(IslandDemoState.BasketballExpanded, resolveOverlayDemoState(expanded, 0))
    }

    @Test fun cricketNotificationUsesCricketCompactAndExpandedRenderers() {
        val compact = IslandState.LiveActivity(
            LiveActivityInfo("cricket", LiveActivityKind.SPORTS, "India vs Australia", primaryMetric = "120/3", sourceStyle = "cricket")
        )
        val expanded = IslandState.LiveActivity(
            LiveActivityInfo("cricket", LiveActivityKind.SPORTS, "India vs Australia", primaryMetric = "120/3", isExpanded = true, sourceStyle = "cricket")
        )

        assertEquals(IslandDemoState.CricketCompact, resolveOverlayDemoState(compact, 0))
        assertEquals(IslandDemoState.CricketExpanded, resolveOverlayDemoState(expanded, 0))
    }

    @Test fun activeRecordingActivitiesHaveCompactAndExpandedPresentations() {
        listOf(
            LiveActivityKind.SCREEN_RECORDING to IslandDemoState.ScreenRecordingCompact,
            LiveActivityKind.VOICE_MEMO to IslandDemoState.VoiceMemoCompact
        ).forEach { (kind, compact) ->
            assertEquals(compact, resolveOverlayDemoState(
                IslandState.LiveActivity(LiveActivityInfo(
                    "source", kind, "Recording", isExpanded = false, sourceNotificationId = "source", isLiveSource = true
                )), 0
            ))
            val expanded = when (kind) {
                LiveActivityKind.SCREEN_RECORDING -> IslandDemoState.ScreenRecordingExpanded
                else -> IslandDemoState.VoiceMemoExpanded
            }
            assertEquals(expanded, resolveOverlayDemoState(
                IslandState.LiveActivity(LiveActivityInfo(
                    "source", kind, "Recording", isExpanded = true, sourceNotificationId = "source", isLiveSource = true
                )), 0
            ))
        }
    }

    @Test fun incomingCallMapsToCallAvatarsForRingingPresentation() {
        val incoming = IslandState.IncomingCall(ContactInfo("Alice Smith", "+1234567890"), declineActionId = "action_decline")
        val resolved = resolveOverlayDemoState(incoming, 0)
        assertEquals(IslandDemoState.CallAvatars, resolved)
    }

    @Test fun ongoingConnectedCallMapsToCallExpandedWhenExpanded() {
        val ongoingExpanded = IslandState.OngoingCall(ContactInfo("Bob Jones", "+1987654321"), durationSeconds = 120, isExpanded = true)
        val resolved = resolveOverlayDemoState(ongoingExpanded, 0)
        assertEquals(IslandDemoState.CallExpanded, resolved)
    }

    @Test fun ongoingConnectedCallMapsToCallCompactWhenCompact() {
        val ongoingCompact = IslandState.OngoingCall(ContactInfo("Bob Jones", "+1987654321"), durationSeconds = 120, isExpanded = false)
        val resolved = resolveOverlayDemoState(ongoingCompact, 0)
        assertEquals(IslandDemoState.CallCompact, resolved)
    }
}
