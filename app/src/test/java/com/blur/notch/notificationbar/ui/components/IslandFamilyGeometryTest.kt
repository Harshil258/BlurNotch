package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.*
import org.junit.Test

class IslandFamilyGeometryTest {
    @Test fun everySourceStateHasGeometryAndSafeNarrowBounds() {
        assertEquals(IslandDemoState.entries.toSet(), IslandFamilyGeometry.targets.keys)
        IslandDemoState.entries.forEach { state ->
            listOf(80f, 320f,360f,393f,430f).forEach { width ->
                val g = IslandFamilyGeometry.resolve(state,width)
                assertTrue("$state at $width", g.width in 0f..width)
                assertTrue(g.radius <= minOf(g.width,g.height)/2)
                assertTrue(g.height > 0)
            }
        }
    }
    @Test fun minimalHasIndependentOwnerGeometryWithoutCompanion() {
        val g = IslandFamilyGeometry.resolve(IslandDemoState.Minimal,393f)
        assertEquals(125.33f * 411f / 393f, g.width, 0.001f)
        assertEquals(36.67f * 411f / 393f, g.height, 0.001f)
        assertEquals(g.height / 2f, g.radius, 0.001f)
        assertFalse(IslandDemoState.Minimal.usesCompanionBubble())
    }
    @Test fun realCutoutAndMeasuredLargeContentCannotBeClippedToReference() {
        val g=IslandFamilyGeometry.resolve(IslandDemoState.Minimal,320f,cutoutWidth=140f,cutoutHeight=40f)
        assertEquals(140f,g.width,0.001f); assertEquals(40f,g.height,0.001f)
        val large=IslandFamilyGeometry.resolve(IslandDemoState.NotificationExpanded,320f,fontScale=2f,contentHeight=240f)
        assertEquals(240f,large.height,0.001f); assertEquals(44f * 411f / 393f,large.radius,0.001f)
    }
    @Test fun compactDoesNotScaleWithCanvasAndImageIsNotCompact() {
        assertEquals(PillIslandSpec.idleWidth,IslandFamilyGeometry.resolve(IslandDemoState.TimerCompact,430f).width,0.001f)
        assertEquals(PillIslandSpec.silentAlertWidth,IslandFamilyGeometry.resolve(IslandDemoState.SilentModeCompact,430f).width,0.001f)
        assertEquals(IslandGeometryFamily.ContextualAlert,IslandFamilyGeometry.target(IslandDemoState.TimerImage).family)
    }
    @Test fun expandedFamilyKeepsTheApprovedBaselineWhenItFits() {
        val callAt430 = IslandFamilyGeometry.resolve(IslandDemoState.CallSummaryExpanded, 430f)
        assertEquals(369f * 411f / 393f, callAt430.width, 0.001f)
        val musicAt430 = IslandFamilyGeometry.resolve(IslandDemoState.MusicExpanded, 430f)
        assertEquals(369f * 411f / 393f, musicAt430.width, 0.001f)
        val callAt393 = IslandFamilyGeometry.resolve(IslandDemoState.CallSummaryExpanded, 393f)
        assertEquals(369f * 411f / 393f, callAt393.width, 0.001f)
    }

    @Test fun everyFamilyKeepsItsHeightWhenTheAvailableWidthChanges() {
        for (state in IslandDemoState.entries) {
            val native = IslandFamilyGeometry.resolve(state, 411f)
            val narrow = IslandFamilyGeometry.resolve(state, 320f)
            assertEquals(state.name, native.height, narrow.height, 0.001f)
            assertEquals(state.name, minOf(native.width, 320f), narrow.width, 0.001f)
        }
    }

    @Test fun minimalStateResolvesIdenticallyAcrossBothMappers() {
        assertEquals(IslandDemoState.Minimal, resolveOverlayDemoState(com.blur.notch.notificationbar.data.model.IslandState.Minimal, 0))
        assertEquals(IslandDemoState.Minimal, mapIslandStateToDemoState(com.blur.notch.notificationbar.data.model.IslandState.Minimal))
        assertEquals(IslandDemoState.Idle, resolveOverlayDemoState(com.blur.notch.notificationbar.data.model.IslandState.Hidden, 0))
        assertEquals(IslandDemoState.Idle, mapIslandStateToDemoState(com.blur.notch.notificationbar.data.model.IslandState.Hidden))
    }

    @Test fun d89LiveCompactsHugWithTheIdlePillAsFloor() {
        val hugging = IslandDemoState.entries.filter { it.hugsContent }
        assertEquals(17, hugging.size)
        assertFalse(IslandDemoState.Idle.hugsContent)
        assertFalse(IslandDemoState.FaceUnlockCompact.hugsContent)
        assertFalse(IslandDemoState.SilentModeLarge.hugsContent)
        assertFalse(IslandDemoState.SilentModeCompact.hugsContent)
        hugging.forEach { assertEquals(it.name, PillIslandSpec.idleWidth, IslandFamilyGeometry.target(it).width, 0.001f) }
    }

    @Test fun d92CategoryTableSplitsLiveContentFromSystemIndicators() {
        fun of(rule: IslandWidthRule) = IslandDemoState.entries.filter { IslandFamilyGeometry.widthRule(it) == rule }.toSet()
        assertEquals(setOf(IslandDemoState.Idle, IslandDemoState.Minimal), of(IslandWidthRule.Minimal))
        assertEquals(setOf(
            IslandDemoState.MusicCompact, IslandDemoState.NotificationCompact, IslandDemoState.NotificationStacked,
            IslandDemoState.NotificationWithMusicCompact, IslandDemoState.CallCompact, IslandDemoState.TimerCompact,
            IslandDemoState.StopwatchCompact, IslandDemoState.NavigationCompact, IslandDemoState.DownloadCompact,
            IslandDemoState.DeliveryCompact, IslandDemoState.FlightCompact, IslandDemoState.SportsCompact,
            IslandDemoState.CricketCompact, IslandDemoState.BasketballCompact, IslandDemoState.VoiceMemoCompact,
            IslandDemoState.ActionControlCompact, IslandDemoState.IdleWidget,
        ), of(IslandWidthRule.LiveHug))
        assertEquals(INDICATOR_WIDTHS_393.keys, of(IslandWidthRule.IndicatorCapsule))
        IslandDemoState.entries.forEach {
            assertEquals(it.name, it.isCompactPresentation(), IslandFamilyGeometry.widthRule(it) != IslandWidthRule.Shaped)
        }
    }

    @Test fun d92IndicatorsKeepTheirMeasuredIosWidthAt393() {
        val at393 = PillIslandSpec.scaleForWidth(393)
        assertEquals(1f, at393, 0.0001f)
        INDICATOR_WIDTHS_393.forEach { (state, width) ->
            assertTrue(state.name, state.isIndicatorCapsule)
            assertEquals(state.name, width, IslandFamilyGeometry.target(state).width / PillIslandSpec.scale * at393, 0.01f)
            assertTrue(state.name, IslandFamilyGeometry.target(state).width > PillIslandSpec.idleWidth)
            // The window's compact budget never cuts a measured capsule on a 393 phone.
            val w = IslandFamilyGeometry.indicatorCapsuleWidth(state, 0f, 0f, 30f)
            assertEquals(state.name, w, IslandFamilyGeometry.shellWidth(state, 393f, w), 0.01f)
        }
    }

    @Test fun d92IndicatorGrowsOnlyWhenAPinnedWingWouldReachTheCamera() {
        val silent = IslandFamilyGeometry.target(IslandDemoState.SilentModeCompact).width
        assertEquals(silent, IslandFamilyGeometry.indicatorCapsuleWidth(IslandDemoState.SilentModeCompact, 61f, 42f, 30f), 0.001f)
        // Translated label: 140 dp trailing wing needs 2 x 140 + 30 + 2 x 10 (indicator clearance) around a 30 dp camera.
        assertEquals(330f, IslandFamilyGeometry.indicatorCapsuleWidth(IslandDemoState.SilentModeCompact, 61f, 140f, 30f), 0.001f)
        assertEquals(silent * 1.1f, IslandFamilyGeometry.indicatorCapsuleWidth(IslandDemoState.SilentModeCompact, 61f, 42f, 30f, 1.1f), 0.001f)
        assertEquals(silent * 0.8f, IslandFamilyGeometry.indicatorCapsuleWidth(IslandDemoState.SilentModeCompact, 61f, 42f, 30f, 0.8f), 0.001f)
        assertEquals(330f, IslandFamilyGeometry.indicatorCapsuleWidth(IslandDemoState.SilentModeCompact, 61f, 140f, 30f, 0.8f), 0.001f)
    }

    private companion object {
        val INDICATOR_WIDTHS_393 = mapOf(
            IslandDemoState.SilentModeCompact to 247.7f, IslandDemoState.NormalModeCompact to 211f,
            IslandDemoState.VibrateModeCompact to 232f, IslandDemoState.ChargingCompact to 313f,
            IslandDemoState.LowBatteryCompact to 313f, IslandDemoState.SystemEventAlert to 313f,
            IslandDemoState.BluetoothConnected to 230f, IslandDemoState.BluetoothConnecting to 230f,
            IslandDemoState.HotspotCompact to 160f, IslandDemoState.FaceCheckPill to 186.3f,
            IslandDemoState.FlashlightCompact to 172f, IslandDemoState.ScreenRecordingCompact to 172f,
            IslandDemoState.PrivacyDotCompact to 172f,
        )
    }

    @Test fun d89CentreGapClearsTheCameraWithAFloor() {
        assertEquals(38f, IslandFamilyGeometry.centreGap(30f), 0.001f)
        assertEquals(12f, IslandFamilyGeometry.centreGap(0f), 0.001f)
    }

    @Test fun d89HugWidthIsSymmetricAroundTheCameraAndClampsToIdle() {
        val idle = PillIslandSpec.idleWidth
        // Music: 7 + 24 art | 20.5 wave + 9.
        assertEquals(idle, IslandFamilyGeometry.compactHugWidth(31f, 29.5f, 30f), 0.001f)
        // Call: 14 + 15 + 5 + "4:12" | 25 wave + 14; the wider wing sets both slots.
        assertEquals(64f * 2 + 38f, IslandFamilyGeometry.compactHugWidth(64f, 39f, 30f), 0.001f)
        assertEquals(IslandFamilyGeometry.compactHugWidth(39f, 64f, 30f), IslandFamilyGeometry.compactHugWidth(64f, 39f, 30f), 0.001f)
    }

    @Test fun d89StyleWidthScaleAppliesOnTopButNeverSqueezesContent() {
        assertEquals(166f * 1.2f, IslandFamilyGeometry.compactHugWidth(64f, 39f, 30f, widthScale = 1.2f), 0.001f)
        assertEquals(PillIslandSpec.idleWidth * 0.8f, IslandFamilyGeometry.compactHugWidth(20f, 20f, 30f, widthScale = 0.8f), 0.001f)
        assertEquals(80f * 2 + 38f, IslandFamilyGeometry.compactHugWidth(80f, 10f, 30f, widthScale = 0.8f), 0.001f)
    }

    @Test fun d89ExpandedCardsAreConcentricWithTheScreenEdge() {
        listOf(IslandDemoState.ActionControlExpanded, IslandDemoState.TimerExpanded, IslandDemoState.MediaVolumeCompact,
            IslandDemoState.NotificationExpanded, IslandDemoState.MusicExpanded, IslandDemoState.RecordingSavedExpanded).forEach {
            assertTrue(it.name, IslandFamilyGeometry.isEdgeConcentric(it))
            assertEquals(it.name, 411f - 2 * 11f, IslandFamilyGeometry.shellWidth(it, 411f, topInset = 11f), 0.001f)
            assertEquals(it.name, 393f - 2 * 23f, IslandFamilyGeometry.shellWidth(it, 393f, topInset = 23f), 0.001f)
        }
        assertEquals(PillIslandSpec.expandedMaxWidth, IslandFamilyGeometry.shellWidth(IslandDemoState.MusicExpanded, 600f, topInset = 11f), 0.001f)
    }

    // Same chain as the overlay: mapper -> resolve (preferred) -> shellWidth with the window's real width and top inset.
    @Test fun d89StackedNotificationCardIsConcentricOnEveryWindow() {
        val items = (1..5).map {
            com.blur.notch.notificationbar.data.model.NotificationInfo("n$it", "pkg", "App", "Riya", "Hi")
        }
        val state = resolveOverlayDemoState(com.blur.notch.notificationbar.data.model.IslandState.Notification(items, isExpanded = true))
        assertEquals(IslandDemoState.NotificationExpanded, state)
        fun width(window: Float, top: Float) = IslandFamilyGeometry.shellWidth(
            state, window, IslandFamilyGeometry.resolve(state, window).width, compact = state.isCompactPresentation(), topInset = top)
        assertEquals(421.6f, width(443f, 10.7f), 0.5f)
        assertEquals(371f, width(393f, 11f), 0.5f)
        assertEquals(389f, width(411f, 11f), 0.5f)
        // Device 405.3 dp: a 1040 px window (40 px under the 1080 px display) at 2.4375 = 426.7 dp, minus 2 x 10.7.
        assertEquals(405.3f, width(1040f / 2.4375f, 10.7f), 0.5f)
    }

    @Test fun d89MeasuredShapesAndCompactsAreNotConcentricCards() {
        listOf(IslandDemoState.ChargingExpanded, IslandDemoState.SilentModeExpanded, IslandDemoState.SilentModeLarge,
            IslandDemoState.FlashlightExpanded, IslandDemoState.FaceUnlockCompact, IslandDemoState.MusicCompact, IslandDemoState.Idle).forEach {
            assertFalse(it.name, IslandFamilyGeometry.isEdgeConcentric(it))
        }
    }
}
