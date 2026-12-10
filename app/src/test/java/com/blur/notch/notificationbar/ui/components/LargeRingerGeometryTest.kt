package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.RingerModeType
import org.junit.Assert.assertEquals
import org.junit.Test

class LargeRingerGeometryTest {
    @Test fun largeFlagMapsToLargeStatesAndExpandedWins() {
        assertEquals(IslandDemoState.SilentModeLarge, resolveOverlayDemoState(IslandState.RingerMode(RingerModeType.SILENT, large = true, confirmed = false)))
        assertEquals(IslandDemoState.NormalModeLarge, resolveOverlayDemoState(IslandState.RingerMode(RingerModeType.NORMAL, large = true)))
        assertEquals(IslandDemoState.SilentModeCompact, resolveOverlayDemoState(IslandState.RingerMode(RingerModeType.SILENT)))
        assertEquals(IslandDemoState.RingerModeExpanded, resolveOverlayDemoState(IslandState.RingerMode(RingerModeType.SILENT, isExpanded = true, large = true)))
    }

    @Test fun largeRingerIsMeasuredPillSize() {
        val silent = IslandFamilyGeometry.target(IslandDemoState.SilentModeLarge)
        val ring = IslandFamilyGeometry.target(IslandDemoState.NormalModeLarge)
        assertEquals(285f * 411f / 393f, silent.width, 0.01f)
        assertEquals(258f * 411f / 393f, ring.width, 0.01f)
        assertEquals(56f * 411f / 393f, silent.height, 0.01f)
        assertEquals(28f * 411f / 393f, silent.radius, 0.01f)
        assertEquals(1.53f, silent.height / PillIslandSpec.pillHeight, 0.02f)
    }

    @Test fun largeRingerSwapsThroughWaistAndUsesBouncySpring() {
        assertEquals(IslandMorphKind.ViaWaist, planIslandMorph(IslandDemoState.SilentModeLarge, IslandDemoState.NormalModeLarge, 1f, 2f, false))
        assertEquals(true, IslandDemoState.SilentModeLarge.isLargeRinger())
        assertEquals(false, IslandDemoState.SilentModeCompact.isLargeRinger())
    }

    @Test fun timerExpandedIsPillCapsule() {
        val t = IslandFamilyGeometry.target(IslandDemoState.TimerExpanded)
        assertEquals(PillIslandSpec.expandedWidth, t.width, 0.01f) // D-89: rendered concentric, not 374
        assertEquals(86f * 411f / 393f, t.height, 0.01f)
        assertEquals(43f * 411f / 393f, t.radius, 0.01f)
    }

    @Test fun systemAlertsArePillSizedAndMapped() {
        val face = IslandFamilyGeometry.target(IslandDemoState.FaceUnlockCompact)
        assertEquals(145f * 411f / 393f, face.width, 0.01f)
        assertEquals(148f * 411f / 393f, face.height, 0.01f)
        val torch = IslandFamilyGeometry.target(IslandDemoState.FlashlightExpanded)
        assertEquals(241f * 411f / 393f, torch.width, 0.01f)
        assertEquals(348f * 411f / 393f, torch.height, 0.01f)
        assertEquals(73f * 411f / 393f, torch.radius, 0.01f)
        fun map(kind: com.blur.notch.notificationbar.data.model.LiveActivityKind, expanded: Boolean) = resolveOverlayDemoState(
            IslandState.LiveActivity(com.blur.notch.notificationbar.data.model.LiveActivityInfo("x", kind, "t", isExpanded = expanded)))
        assertEquals(IslandDemoState.FaceUnlockCompact, map(com.blur.notch.notificationbar.data.model.LiveActivityKind.FACE_UNLOCK, true))
        assertEquals(IslandDemoState.FlashlightExpanded, map(com.blur.notch.notificationbar.data.model.LiveActivityKind.FLASHLIGHT, true))
        assertEquals(IslandDemoState.FlashlightCompact, map(com.blur.notch.notificationbar.data.model.LiveActivityKind.FLASHLIGHT, false))
        assertEquals(true, IslandDemoState.SilentModeLarge.isPillMeasured())
    }
}
