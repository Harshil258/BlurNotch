package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandContinuousShapeTest {
    @Test fun everyCardHasTheSameCurve() {
        assertEquals(.6f,IslandFamilyGeometry.cornerSmoothing(IslandDemoState.NotificationImage),0f)
        assertEquals(.6f,IslandFamilyGeometry.cornerSmoothing(IslandDemoState.CallExpanded),0f)
        val own = setOf(IslandDemoState.FlashlightExpanded, IslandDemoState.FaceUnlockCompact, IslandDemoState.FingerprintUnlockCompact)
        IslandDemoState.entries.filterNot { it in own }.forEach { state ->
            assertEquals(state.name, if (state.contentTier() == 0) 0f else .6f, IslandFamilyGeometry.cornerSmoothing(state), 0f)
            listOf(38f, 52f, 70f, 90f, 150f, 300f).forEach { height ->
                val shape = IslandFamilyGeometry.resolve(state, 411f, contentHeight = height)
                val wanted = minOf(PillIslandSpec.expandedRadius, shape.height / 2f, shape.width / 2f)
                assertEquals("$state at ${shape.height}", wanted, shape.radius, 0.01f)
            }
        }
        assertEquals(.6f,IslandFamilyGeometry.cornerSmoothing(IslandDemoState.MusicExpanded),0f)
        assertEquals(0f,IslandFamilyGeometry.cornerSmoothing(IslandDemoState.MusicCompact),0f)
    }
    @Test fun shortCapsulesRetainCircularEnds() {
        for (radius in listOf(16f,18f,18.335f,19f,43f)) {
            val q=islandCornerCurve(radius,radius)
            assertEquals(radius,q.reach,0.0001f)
            assertEquals(0f,q.smoothing,0.0001f)
            assertEquals(90f,q.arcDegrees,0.0001f)
        }
    }

    @Test fun measuredNavigationCornerHasContinuousTransitionsAtItsReferenceAnchors() {
        val q=islandCornerCurve(42f,185.36053f/2f)
        assertEquals(84f,q.reach,0.0001f)
        assertEquals(0f,q.arcDegrees,0.0001f)
        assertEquals(q.c,q.d,0.0001f)
        // Both axes reach the next straight edge without a gap or an overshoot.
        assertEquals(q.reach,q.a+q.b+q.c+q.d,0.0001f)
        assertEquals(283f,367f-q.reach,0.0001f)
    }

    @Test fun oversizedRadiiAndSmallSurfacesCannotProduceOverlappingCornersOrNaN() {
        for (budget in listOf(0f,.25f,18f,43f,63f,92.68f,220f)) {
            for (radius in listOf(0f,1f,18f,42f,44f,999f)) {
                val q=islandCornerCurve(radius,budget)
                assertTrue(q.radius.isFinite() && q.reach.isFinite())
                assertTrue(q.radius>=0f && q.radius<=budget)
                assertTrue(q.reach>=0f && q.reach<=budget+.0001f)
                assertTrue(q.smoothing in 0f..1f)
                assertTrue(q.arcDegrees in 0f..90f)
                assertTrue(q.a.isFinite() && q.b.isFinite() && q.c.isFinite() && q.d.isFinite())
            }
        }
    }
}
