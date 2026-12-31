package com.blur.notch.notificationbar.service

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeReachedWelcomeTest {
    @Test
    fun homeReachedFlowBecomesTrueWhenMarked() = runTest {
        IslandStateManager.resetHomeReachedForTest()
        assertFalse(IslandStateManager.homeReached)
        var observed = false
        val waiter = launch {
            observed = IslandStateManager.homeReachedFlow.first { it }
        }
        testScheduler.runCurrent()
        assertFalse(observed)
        IslandStateManager.markHomeReached()
        waiter.join()
        assertTrue(observed)
        assertTrue(IslandStateManager.homeReached)
    }
}
