package com.blur.notch.notificationbar.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PausedClockMetricTest {
    @Test
    fun pausedCountdownTimerFormatsAndDisablesChronometer() {
        val result = parseMetricTime(
            pausedDuration = 125_000L,
            countDown = true,
            zeroElapsedRealtime = null
        )
        assertEquals("2:05", result.pausedText)
        assertFalse(result.isRunning)
        assertNull(result.baseElapsedRealtime)
    }

    @Test
    fun pausedStopwatchFormatsWithHundredthsAndDisablesChronometer() {
        val result = parseMetricTime(
            pausedDuration = 5_567L,
            countDown = false,
            zeroElapsedRealtime = null
        )
        assertEquals("00:05.56", result.pausedText)
        assertFalse(result.isRunning)
        assertNull(result.baseElapsedRealtime)
    }

    @Test
    fun runningMetricEnablesChronometerAndKeepsBase() {
        val result = parseMetricTime(
            pausedDuration = null,
            countDown = true,
            zeroElapsedRealtime = 99_000L
        )
        assertNull(result.pausedText)
        assertTrue(result.isRunning)
        assertEquals(99_000L, result.baseElapsedRealtime)
    }
}
