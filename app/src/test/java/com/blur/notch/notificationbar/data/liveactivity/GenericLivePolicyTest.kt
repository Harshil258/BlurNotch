package com.blur.notch.notificationbar.data.liveactivity

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GenericLivePolicyTest {
    private fun input(
        ongoing: Boolean = true,
        category: String? = null,
        systemApp: Boolean = false,
        importance: Int = 3,
        texts: List<String?> = listOf("Parking", "42 min left"),
    ) = GenericLivePolicy.Input(ongoing, category, systemApp, importance, texts)

    @Test
    fun tickingOngoingPostIsLive() {
        val ticks = GenericLivePolicy.TickTracker()
        assertFalse(ticks.observe("k", listOf("Parking", "42 min left")))
        assertTrue(ticks.observe("k", listOf("Parking", "41 min left")))
        // Stays live even when a repost repeats the same text.
        assertTrue(ticks.observe("k", listOf("Parking", "41 min left")))
        assertTrue(GenericLivePolicy.isLive(input(), ticked = true))
        assertFalse(GenericLivePolicy.isLive(input(), ticked = false))
    }

    @Test
    fun removedKeyStartsOver() {
        val ticks = GenericLivePolicy.TickTracker()
        ticks.observe("k", listOf("a")); ticks.observe("k", listOf("b"))
        ticks.remove("k")
        assertFalse(ticks.observe("k", listOf("c")))
    }

    @Test
    fun lruForgetsOldestKey() {
        val ticks = GenericLivePolicy.TickTracker(capacity = 2)
        ticks.observe("a", listOf("1")); ticks.observe("b", listOf("1")); ticks.observe("c", listOf("1"))
        assertFalse(ticks.observe("a", listOf("2")))
    }

    @Test
    fun filtersRejectNoise() {
        assertFalse(GenericLivePolicy.isLive(input(ongoing = false), ticked = true))
        assertFalse(GenericLivePolicy.isLive(input(category = "service"), ticked = true))
        assertFalse(GenericLivePolicy.isLive(input(category = "sys"), ticked = true))
        assertFalse(GenericLivePolicy.isLive(input(systemApp = true), ticked = true))
        assertFalse(GenericLivePolicy.isLive(input(importance = 1), ticked = true))
        assertFalse(GenericLivePolicy.isLive(input(texts = listOf("Mumbai", "31°C Sunny")), ticked = true))
        assertFalse(GenericLivePolicy.isLive(input(texts = listOf("Now 72 ℉")), ticked = true))
    }

    @Test
    fun liveCategoriesNeedNoTick() {
        assertTrue(GenericLivePolicy.isLive(input(category = "workout"), ticked = false))
        assertTrue(GenericLivePolicy.isLive(input(category = "location_sharing"), ticked = false))
    }
}
