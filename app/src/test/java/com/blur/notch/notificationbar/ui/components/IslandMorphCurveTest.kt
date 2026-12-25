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
 * one movement per change, no squeeze or bounce back, and content that is never blank.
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

    private fun shape(state: IslandDemoState, width: Float, height: Float = pill, measured: Boolean = true) =
        IslandShape(state, width, height, height / 2f, 0f, measured)

    private suspend fun TestScope.record(c: IslandMorphController, action: suspend kotlinx.coroutines.CoroutineScope.() -> Unit): List<Float> {
        val samples = mutableListOf<Float>()
        withContext(clock()) {
            val sampler = launch { while (true) { samples += c.width.value; delay(16) } }
            action()
            delay(900)
            sampler.cancel()
        }
        return samples
    }

    /** The width may only move towards its target; [slack] dp covers the last soft settle. */
    private fun assertOneWay(samples: List<Float>, slack: Float = 1.5f) {
        val up = samples.last() >= samples.first()
        samples.zipWithNext().forEach { (a, b) ->
            assertTrue("went back from $a to $b", if (up) b >= a - slack else b <= a + slack)
        }
        assertTrue("overshoot", samples.all { it in minOf(samples.first(), samples.last()) - slack..maxOf(samples.first(), samples.last()) + slack })
    }

    @Test
    fun onePillReplacingAnotherNeverSqueezesFirst() = runTest {
        val c = IslandMorphController(IslandDemoState.ScreenRecordingCompact, 180f, pill)
        assertOneWay(record(c) { launch { c.shapeTo(shape(IslandDemoState.SilentModeCompact, 250f), IslandMotionProfile.Smooth, false) } })
        assertEquals(250f, c.width.value, 0.5f)
    }

    @Test
    fun samesizeSwapDoesNotMoveTheShell() = runTest {
        val c = IslandMorphController(IslandDemoState.MusicCompact, 200f, pill)
        val samples = record(c) { launch { c.shapeTo(shape(IslandDemoState.TimerCompact, 200f), IslandMotionProfile.Smooth, false) } }
        assertTrue(samples.all { kotlin.math.abs(it - 200f) < 0.01f })
    }

    @Test
    fun collapseToIdleGoesStraightHome() = runTest {
        val c = IslandMorphController(IslandDemoState.MusicExpanded, 380f, 170f)
        assertOneWay(record(c) { launch { c.shapeTo(shape(IslandDemoState.Minimal, 130f), IslandMotionProfile.Smooth, false) } })
    }

    @Test
    fun aLateMeasurementBendsTheSameMovement() = runTest {
        val c = IslandMorphController(IslandDemoState.Minimal, 250f, pill)
        val samples = record(c) {
            launch { c.shapeTo(shape(IslandDemoState.TimerCompact, 150f, measured = false), IslandMotionProfile.Smooth, false) }
            delay(20)
            launch { c.shapeTo(shape(IslandDemoState.TimerCompact, 300f), IslandMotionProfile.Smooth, false) }
        }
        assertOneWay(samples)
        assertEquals(300f, samples.last(), 0.5f)
    }

    @Test
    fun contentIsNeverBlankDuringASwap() = runTest {
        val c = IslandMorphController(IslandDemoState.MusicCompact, 200f, pill)
        withContext(clock()) {
            val sampler = launch { while (true) { assertTrue(c.content.value + c.underAlpha.value > 0.3f); delay(8) } }
            c.showContent(IslandDemoState.TimerCompact, IslandMotionProfile.Smooth, false)
            sampler.cancel()
        }
        assertEquals(IslandDemoState.TimerCompact, c.renderState)
        assertEquals(null, c.underState)
        assertEquals(1f, c.content.value, 0.001f)
    }
}
