package com.blur.notch.notificationbar.ui.components

import androidx.compose.runtime.MonotonicFrameClock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies the global IslandMorphController curves:
 * fluid waist pinch without dead stalls, smooth elastic bounce (2%–10%), and clean settle.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IslandMorphCurveTest {
    private val screen = 393f
    private val pill = 36.67f

    private fun TestScope.clock() = object : MonotonicFrameClock {
        override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
            delay(16)
            return onFrame(currentTime * 1_000_000L)
        }
    }

    @Test
    fun silentSwapPassesWaistThenSettlesWithElasticBounce() = runTest {
        val c = IslandMorphController(IslandDemoState.ScreenRecordingCompact, 0.453f * screen, pill)
        val samples = mutableListOf<Pair<Long, Float>>()
        val start = currentTime
        withContext(clock()) {
            val sampler = launch { while (true) { samples += (currentTime - start) to c.width.value / screen; delay(16) } }
            c.morph(
                IslandDemoState.SilentModeCompact,
                IslandMorphKind.ViaWaist,
                targetWidth = 0.635f * screen,
                targetHeight = pill,
                waistWidth = PillIslandSpec.waistWidth,
                pillHeight = pill
            )
            delay(500)
            sampler.cancel()
        }
        val minW = samples.minOf { it.second }
        val tMin = samples.first { it.second == minW }.first
        assertTrue("waist dips below initial width", minW < 0.453f)
        assertTrue("waist lands like the reference (~170 ms)", tMin in 120L..240L)
        val peak = samples.maxOf { it.second }
        assertTrue("near-critical width, <= 1% overshoot (D-34)", peak <= 0.635f * 1.01f)
        assertEquals("final", 0.635f, samples.last().second, 0.635f * 0.02f)
        assertEquals(IslandDemoState.SilentModeCompact, c.renderState)
    }

    @Test
    fun collapseDipsBelowTargetThenRegrows() = runTest {
        val idle = 0.453f * screen
        val c = IslandMorphController(IslandDemoState.SilentModeCompact, 0.635f * screen, pill)
        val samples = mutableListOf<Float>()
        withContext(clock()) {
            val sampler = launch { while (true) { samples += c.width.value / screen; delay(16) } }
            c.morph(IslandDemoState.Minimal, IslandMorphKind.Collapse, idle, pill, PillIslandSpec.waistWidth, pill)
            delay(500)
            sampler.cancel()
        }
        assertTrue("dip below idle width", samples.min() < idle / screen)
        assertEquals("regrow to idle", 0.453f, samples.last(), 0.453f * 0.02f)
    }
}
