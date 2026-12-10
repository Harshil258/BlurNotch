package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.ui.theme.AppIslandTokens
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.notification.NotificationPriorityPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlurNotchGeometryTest {
    private val tokens = AppIslandTokens()

    @Test
    fun allCollapsedStatesUseTheSharedCompactClassification() {
        assertTrue(IslandDemoState.Idle.isCompactPresentation())
        assertTrue(IslandDemoState.Minimal.isCompactPresentation())
        assertTrue(IslandDemoState.MusicCompact.isCompactPresentation())
        assertTrue(IslandDemoState.NotificationWithMusicCompact.isCompactPresentation())
        assertTrue(IslandDemoState.NotificationStacked.isCompactPresentation())
        assertTrue(!IslandDemoState.MusicCompact.usesCompanionBubble())
        assertTrue(!IslandDemoState.CallCompact.usesCompanionBubble())
        assertTrue(!IslandDemoState.ChargingCompact.usesCompanionBubble())
        assertTrue(!IslandDemoState.LowBatteryCompact.usesCompanionBubble())
        assertTrue(!IslandDemoState.SilentModeCompact.usesCompanionBubble())
        assertTrue(!IslandDemoState.VibrateModeCompact.usesCompanionBubble())
        assertTrue(!IslandDemoState.NormalModeCompact.usesCompanionBubble())
        assertTrue(IslandDemoState.NotificationWithMusicCompact.usesCompanionBubble())
        assertTrue(!IslandDemoState.NotificationStacked.usesCompanionBubble())
        assertTrue(IslandDemoState.BluetoothConnected.isCompactPresentation())
        assertTrue(IslandDemoState.BluetoothConnecting.isCompactPresentation())
    }

    @Test
    fun collapsedHeightsRespectReferenceCompactFamilies() {
        IslandDemoState.entries
            .filter { it.isCompactPresentation() }
            .forEach { state ->
                val expected = when (state) {
                    // vendor pill height (36.67pt) for idle, minimal and all compact states.
                    else -> PillIslandSpec.pillHeight
                }
                assertEquals(expected, state.resolvedHeight(tokens).value, .001f)
            }
    }

    @Test
    fun volumeHudExpandsToTheSameWidthAsOtherActions() {
        assertTrue(!IslandDemoState.MediaVolumeCompact.isCompactPresentation())
        assertTrue(!IslandDemoState.RingerVolumeCompact.isCompactPresentation())
        val media = IslandFamilyGeometry.target(IslandDemoState.MediaVolumeCompact)
        val ringer = IslandFamilyGeometry.target(IslandDemoState.RingerVolumeCompact)
        assertEquals(PillIslandSpec.expandedWidth, media.width, 0.01f)
        assertEquals(PillIslandSpec.expandedWidth, ringer.width, 0.01f)
        assertEquals(PillIslandSpec.pillHeight, media.height, 0.01f)
        assertEquals(PillIslandSpec.pillHeight, ringer.height, 0.01f)
    }

    @Test
    fun minimalServiceStateUsesTheSplitPresentation() {
        assertEquals(IslandDemoState.Minimal, mapIslandStateToDemoState(IslandState.Minimal))
    }

    @Test
    fun multipleNotificationsUseTheStackedPresentationUntilExpanded() {
        val notifications = listOf(
            NotificationInfo(id = "one", packageName = "com.example.one", appName = "One", title = "First", text = "First"),
            NotificationInfo(id = "two", packageName = "com.example.two", appName = "Two", title = "Second", text = "Second")
        )

        assertEquals(
            IslandDemoState.NotificationStacked,
            mapIslandStateToDemoState(IslandState.Notification(notifications = notifications))
        )
        assertEquals(
            IslandDemoState.NotificationExpanded,
            mapIslandStateToDemoState(IslandState.Notification(notifications = notifications, isExpanded = true))
        )
    }

    @Test
    fun onePriorityNotificationIsCompactWithoutFakeBadge() {
        val timer = NotificationInfo(
            id = "timer",
            packageName = "com.android.clock",
            appName = "Clock",
            title = "Timer",
            text = "01:24",
            category = "timer"
        )

        assertTrue(NotificationPriorityPolicy.isPriority(timer))
        assertEquals(
            IslandDemoState.NotificationCompact,
            mapIslandStateToDemoState(IslandState.Notification(notifications = listOf(timer)))
        )
    }
}
