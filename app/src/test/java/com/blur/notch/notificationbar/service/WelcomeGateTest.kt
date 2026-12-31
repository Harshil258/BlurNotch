package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.model.IslandState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeGateTest {
    @Test
    fun doesNotMarkOrPostWhileCameraAlignmentIsPendingOrActive() = runTest {
        val welcomeShown = MutableStateFlow(false)
        val homeReached = MutableStateFlow(true)
        val alignmentPending = MutableStateFlow(true)
        val calibrationActive = MutableStateFlow(false)
        val state = MutableStateFlow<IslandState>(IslandState.Minimal)
        var marks = 0
        var posts = 0

        val job = launch {
            WelcomeGate.awaitAndPostWelcome(
                welcomeShown = welcomeShown,
                homeReached = homeReached,
                alignmentPending = alignmentPending,
                calibrationActive = calibrationActive,
                currentState = state,
                isWindowAttached = { true },
                settleDelayMs = 0L,
                markShown = { marks++; welcomeShown.value = true },
                postWelcome = { posts++ }
            )
        }
        advanceUntilIdle()
        assertEquals("must not mark shown while alignment pending", 0, marks)
        assertEquals("must not post while alignment pending", 0, posts)

        alignmentPending.value = false
        calibrationActive.value = true
        advanceUntilIdle()
        assertEquals("must not mark shown while calibration active", 0, marks)
        assertEquals("must not post while calibration active", 0, posts)

        calibrationActive.value = false
        job.join()
        assertEquals(1, marks)
        assertEquals(1, posts)
        assertTrue(welcomeShown.value)
    }

    @Test
    fun doesNotMarkOrPostUntilHomeReachedBecomesTrue() = runTest {
        val welcomeShown = MutableStateFlow(false)
        val homeReached = MutableStateFlow(false)
        val alignmentPending = MutableStateFlow(false)
        val calibrationActive = MutableStateFlow(false)
        val state = MutableStateFlow<IslandState>(IslandState.Minimal)
        var marks = 0
        var posts = 0

        val job = launch {
            WelcomeGate.awaitAndPostWelcome(
                welcomeShown = welcomeShown,
                homeReached = homeReached,
                alignmentPending = alignmentPending,
                calibrationActive = calibrationActive,
                currentState = state,
                isWindowAttached = { true },
                settleDelayMs = 0L,
                markShown = { marks++; welcomeShown.value = true },
                postWelcome = { posts++ }
            )
        }
        advanceUntilIdle()
        assertFalse(welcomeShown.value)
        assertEquals("must not mark shown before Home is reached", 0, marks)
        assertEquals("must not post before Home is reached", 0, posts)

        homeReached.value = true
        job.join()
        assertEquals(1, marks)
        assertEquals(1, posts)
        assertTrue(welcomeShown.value)
    }

    @Test
    fun abortsWithoutPostingIfWelcomeAlreadyShown() = runTest {
        var posts = 0
        val result = WelcomeGate.awaitAndPostWelcome(
            welcomeShown = MutableStateFlow(true),
            homeReached = MutableStateFlow(true),
            alignmentPending = MutableStateFlow(false),
            calibrationActive = MutableStateFlow(false),
            currentState = MutableStateFlow(IslandState.Minimal),
            isWindowAttached = { true },
            settleDelayMs = 0L,
            markShown = { posts++ },
            postWelcome = { posts++ }
        )
        assertFalse(result)
        assertEquals(0, posts)
    }
}
