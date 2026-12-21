package com.blur.notch.notificationbar.data.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomViewScrapePolicyTest {

    @Test
    fun scrapesOnlyOngoingThirdPartyPostsWithoutStandardCopy() {
        assertTrue(CustomViewScrapePolicy.shouldScrape(true, clock = false, ongoing = true, hasStandardText = false, systemApp = false))
        assertFalse(CustomViewScrapePolicy.shouldScrape(true, clock = false, ongoing = false, hasStandardText = false, systemApp = false))
        assertFalse(CustomViewScrapePolicy.shouldScrape(true, clock = false, ongoing = true, hasStandardText = true, systemApp = false))
        assertFalse(CustomViewScrapePolicy.shouldScrape(true, clock = false, ongoing = true, hasStandardText = false, systemApp = true))
        assertFalse(CustomViewScrapePolicy.shouldScrape(false, clock = true, ongoing = true, hasStandardText = false, systemApp = false))
    }

    @Test
    fun clockPostsAlwaysScraped() {
        assertTrue(CustomViewScrapePolicy.shouldScrape(true, clock = true, ongoing = false, hasStandardText = true, systemApp = true))
    }

    @Test
    fun cacheKeyChangesWithPostTime() {
        assertEquals("0|pkg|1|null|10@5", CustomViewScrapePolicy.cacheKey("0|pkg|1|null|10", 5L))
        assertTrue(CustomViewScrapePolicy.cacheKey("k", 1L) != CustomViewScrapePolicy.cacheKey("k", 2L))
    }

    @Test
    fun progressNeedsDeterminateMax() {
        assertEquals(40 to 100, CustomViewScrapePolicy.progress(40, 100, indeterminate = false))
        assertEquals(100 to 100, CustomViewScrapePolicy.progress(150, 100, indeterminate = false))
        assertNull(CustomViewScrapePolicy.progress(40, 0, indeterminate = false))
        assertNull(CustomViewScrapePolicy.progress(40, 100, indeterminate = true))
    }

    @Test
    fun buttonsAreLabelledDedupedAndCappedAtThree() {
        val picked = CustomViewScrapePolicy.buttons(
            listOf(
                Triple("  Pause ", null, 1),
                Triple(null, "Stop", 2),
                Triple("", null, 3), // unlabelled icon: dropped
                Triple("pause", null, 4), // duplicate label: dropped
                Triple("Skip", null, 5),
                Triple("Extra", null, 6), // past the cap
            )
        )
        assertEquals(listOf("Pause" to 1, "Stop" to 2, "Skip" to 5), picked)
        assertEquals(CustomViewScrapePolicy.MAX_BUTTONS, picked.size)
    }
}
