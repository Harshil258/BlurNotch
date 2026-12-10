package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandMorphPlanTest {
    private fun plan(from: IslandDemoState, to: IslandDemoState, fromArea: Float = 100f, toArea: Float = 200f) =
        planIslandMorph(from, to, fromArea, toArea, reduceMotion = false)

    @Test fun reducedMotionSnaps() =
        assertEquals(IslandMorphKind.Snap, planIslandMorph(IslandDemoState.Minimal, IslandDemoState.SilentModeCompact, 1f, 2f, true))

    @Test fun growingOutOfEmptyIslandIsDirect() =
        assertEquals(IslandMorphKind.Direct, plan(IslandDemoState.Minimal, IslandDemoState.ChargingCompact))

    @Test fun returningToEmptyIslandDipsAndRegrows() =
        assertEquals(IslandMorphKind.Collapse, plan(IslandDemoState.SilentModeCompact, IslandDemoState.Minimal, 200f, 100f))

    @Test fun swapBetweenTwoContentsPassesThroughWaist() =
        assertEquals(IslandMorphKind.ViaWaist, plan(IslandDemoState.ScreenRecordingCompact, IslandDemoState.SilentModeCompact))

    @Test fun tapExpandOfSameActivityPassesThroughWaist() =
        assertEquals(IslandMorphKind.ViaWaist, plan(IslandDemoState.TimerCompact, IslandDemoState.TimerExpanded))

    @Test fun expandedSettlingIntoOwnCompactIsDirect() =
        assertEquals(IslandMorphKind.Direct, plan(IslandDemoState.TimerExpanded, IslandDemoState.TimerCompact, 400f, 100f))

    @Test fun domainStripsPresentationSuffix() {
        assertEquals("Music", IslandDemoState.MusicCompact.morphDomain())
        assertEquals("Music", IslandDemoState.MusicExpanded.morphDomain())
    }
}
