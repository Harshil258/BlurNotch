package com.blur.notch.notificationbar.service.health

import com.blur.notch.notificationbar.service.health.IslandHealthLog.Entry
import com.blur.notch.notificationbar.service.health.IslandHealthLog.Kind
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandHealthLogTest {
    private val day = 86_400_000L

    @Test
    fun reconnectInTheSameBootAndInstallIsARestart() {
        assertEquals(Kind.RESTART, IslandHealthLog.classifyConnect(1_000L, 50L, bootAt = 31_000L, installAt = 50L))
        assertEquals(Kind.START, IslandHealthLog.classifyConnect(1_000L, 50L, bootAt = 500_000L, installAt = 50L))
        assertEquals(Kind.START, IslandHealthLog.classifyConnect(1_000L, 50L, bootAt = 1_000L, installAt = 60L))
        assertEquals(Kind.START, IslandHealthLog.classifyConnect(null, null, bootAt = 1_000L, installAt = 60L))
    }

    @Test
    fun countsStopsInTheLastSevenDaysMergingBursts() {
        val now = 30 * day
        val log = listOf(
            Entry(Kind.STOPPED, now - 8 * day, "listener"),
            Entry(Kind.START, now - 6 * day),
            Entry(Kind.STOPPED, now - 2 * day, "listener"),
            Entry(Kind.RESTART, now - 2 * day + 30_000L),
            Entry(Kind.RESTART, now - day)
        )
        assertEquals(2, IslandHealthLog.stopsWithin(log, now))
    }

    @Test
    fun encodesAndDecodesEntries() {
        val log = listOf(Entry(Kind.STOPPED, 5L, "listener,off\n"), Entry(Kind.START, 9L))
        assertEquals(listOf(Entry(Kind.STOPPED, 5L, "listener off"), Entry(Kind.START, 9L)),
            IslandHealthLog.decode(IslandHealthLog.encode(log)))
    }

    // Old: counted the user_disabled STOPPED and the RESTART 10 min later as 2.
    // Review fix 5: turning the island off (and back on) yourself is not Android stopping it.
    @Test
    fun reveals_bug_userDisableAndItsReEnableAreNotStops() {
        val now = 30 * day
        val log = listOf(
            Entry(Kind.STOPPED, now - day, IslandHealthLog.REASON_USER_DISABLED),
            Entry(Kind.RESTART, now - day + 600_000L, "service_rebound")
        )
        assertEquals(0, IslandHealthLog.stopsWithin(log, now))
        assertEquals(1, IslandHealthLog.stopsWithin(log + Entry(Kind.STOPPED, now - 3_600_000L, "accessibility_unbound"), now))
    }

    @Test
    fun countsOnlyTheLast24HoursForTheDayWindow() {
        val now = 30 * day
        val log = listOf(
            Entry(Kind.STOPPED, now - 2 * day, "listener"),
            Entry(Kind.STOPPED, now - day, "listener"), // exactly 24 h ago: outside
            Entry(Kind.STOPPED, now - 3_600_000L, "accessibility_unbound"),
            Entry(Kind.STOPPED, now - 60_000L, "listener")
        )
        assertEquals(2, IslandHealthLog.stopsWithin(log, now, IslandHealthLog.DAY_MS))
        assertEquals(4, IslandHealthLog.stopsWithin(log, now))
    }
}
