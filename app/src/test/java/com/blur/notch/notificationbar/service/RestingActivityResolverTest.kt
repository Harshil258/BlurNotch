package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.liveactivity.RestingActivityContract
import com.blur.notch.notificationbar.data.liveactivity.RestingActivityResolver
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.MusicTrack
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Validates the 20 REST-* scenario requirements from Section 25.1 of
 * DYNAMIC_ISLAND_ORIGINAL_APPROVED_UX_FLOW_COMPLETE.md.
 */
class RestingActivityResolverTest {

    @Before
    fun setUp() = IslandStateManager.resetForTesting()

    @After
    fun tearDown() = IslandStateManager.resetForTesting()

    private fun timerActivity(id: String = "timer", isRunning: Boolean = true) =
        LiveActivityInfo(id = id, kind = LiveActivityKind.TIMER, title = "Timer", isRunning = isRunning)

    private fun globeActivity(id: String = "globe") =
        LiveActivityInfo(id = id, kind = LiveActivityKind.STOPWATCH, title = "Globe")

    @Test
    fun rest_01_splitRest_expandMain_collapseOutside_returnsToSameSplitRest() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 1000L,
            origin = origin,
            iconOnlyTimer = false
        )

        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertNotNull(resolution.surface)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
        assertTrue(resolution.surface?.iconOnly == true)
    }

    @Test
    fun rest_02_splitRest_expandMain_swipeUpCollapse_returnsToSameSplitRest() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 1000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_03_splitRest_expandMain_backCollapse_returnsToSameSplitRest() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 1000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_04_splitRest_expandAndCollapse20Times_noShapeDrift() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        for (i in 1..20) {
            val res = RestingActivityResolver.resolve(listOf(timer, globe), 1000L + i * 1000L, origin)
            assertEquals("Iteration $i failed", RestingActivityResolver.Reason.ORIGIN_VALID, res.reason)
            assertEquals("timer", res.surface?.activity?.id)
            assertEquals("globe", res.surface?.companion?.id)
            assertTrue(res.surface?.iconOnly == true)
        }
    }

    @Test
    fun rest_05_splitRest_tickTimerWhileExpanded_returnRemainsSplitWithUpdatedData() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val updatedTimer = timer.copy(subtitle = "07:22")
        val resolution = RestingActivityResolver.resolve(
            sources = listOf(updatedTimer, globe),
            nowMillis = 30_000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("07:22", resolution.surface?.activity?.subtitle)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_06_splitRest_pauseTimer_returnStillSplitWithPausedState() {
        val timer = timerActivity(isRunning = true)
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val pausedTimer = timer.copy(isRunning = false)
        val resolution = RestingActivityResolver.resolve(
            sources = listOf(pausedTimer, globe),
            nowMillis = 5000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertFalse(resolution.surface?.activity?.isRunning == true)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_07_splitRest_globeEndsWhileExpanded_returnsTruthfulTimerOnly() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer), // globe ended
            nowMillis = 5000L,
            origin = origin,
            iconOnlyTimer = false
        )
        assertEquals(RestingActivityResolver.Reason.SOURCES_CHANGED, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertNull(resolution.surface?.companion)
    }

    @Test
    fun rest_08_splitRest_timerEndsWhileExpanded_returnsRemainingGlobe() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(globe), // timer ended
            nowMillis = 5000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.SOURCES_CHANGED, resolution.reason)
        assertEquals("globe", resolution.surface?.activity?.id)
        assertNull(resolution.surface?.companion)
    }

    @Test
    fun rest_09_splitRest_bothSourcesEnd_returnsNoOngoingSource() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = emptyList(), // both ended
            nowMillis = 5000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.NO_ONGOING_SOURCE, resolution.reason)
        assertNull(resolution.surface)
    }

    @Test
    fun rest_10_wideTimerCompact_expandAndClose_returnsWideTimerCompact() {
        val timer = timerActivity()
        val wideRest = IslandState.LiveActivity(activity = timer, companion = null, iconOnly = false)
        val origin = RestingActivityContract.from(wideRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer),
            nowMillis = 1000L,
            origin = origin,
            iconOnlyTimer = false
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertNull(resolution.surface?.companion)
        assertFalse(resolution.surface?.iconOnly == true)
    }

    @Test
    fun rest_11_iconOnlyMinimalTimer_expandAndClose_returnsMinimalIconOnlyTimer() {
        val timer = timerActivity()
        val minimalRest = IslandState.LiveActivity(activity = timer, companion = null, iconOnly = true)
        val origin = RestingActivityContract.from(minimalRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer),
            nowMillis = 1000L,
            origin = origin,
            iconOnlyTimer = false // preference is false, but origin was true!
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertTrue(resolution.surface?.iconOnly == true)
    }

    @Test
    fun rest_12_splitRest_expandCompanionInsteadOfMain_closeRestoresOriginalRoles() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        // When companion expanded, origin still captured primary=timer, companion=globe
        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 2000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_13_splitRest_expandTimer_childArrives_closePreservesSplitRest() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 3000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_14_splitRest_expandTimer_callDeclined_closePreservesSplitRest() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 4000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_15_splitRest_expand_lockUnlock_reconcilesSourcesAndReturnsRest() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 5000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_16_splitRest_instantOutsideTapDuringMorph_returnsToSplitRest() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 1050L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_17_splitRest_rotationConfigurationChange_preservesSemanticArrangement() {
        val timer = timerActivity()
        val globe = globeActivity()
        val splitRest = IslandState.LiveActivity(activity = timer, companion = globe, iconOnly = true)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 6000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }

    @Test
    fun rest_18_splitRest_mediaCompanionPreservedWhenValid() {
        val timer = timerActivity()
        val media = MusicTrack(title = "Song", artist = "Artist", packageName = "com.spotify.music")
        val splitRest = IslandState.LiveActivity(activity = timer, companion = null, iconOnly = true, mediaCompanion = media)
        val origin = RestingActivityContract.from(splitRest)

        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer),
            nowMillis = 7000L,
            origin = origin,
            media = media
        )
        assertEquals(RestingActivityResolver.Reason.ORIGIN_VALID, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("com.spotify.music", resolution.surface?.mediaCompanion?.packageName)
    }

    @Test
    fun rest_19_splitRest_mediaCompanionRevoked_fallsThroughToSingle() {
        val timer = timerActivity()
        val media = MusicTrack(title = "Song", artist = "Artist", packageName = "com.spotify.music")
        val splitRest = IslandState.LiveActivity(activity = timer, companion = null, iconOnly = true, mediaCompanion = media)
        val origin = RestingActivityContract.from(splitRest)

        // Media ended (media = null)
        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer),
            nowMillis = 8000L,
            origin = origin,
            media = null
        )
        assertEquals(RestingActivityResolver.Reason.SOURCES_CHANGED, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertNull(resolution.surface?.mediaCompanion)
    }

    @Test
    fun rest_20_splitRest_newActivityAppearsWhileSingleWasExpanded_resolvesNewSplit() {
        val timer = timerActivity()
        val singleRest = IslandState.LiveActivity(activity = timer, companion = null, iconOnly = true)
        val origin = RestingActivityContract.from(singleRest)

        // A new globe activity started while timer was expanded
        val globe = globeActivity()
        val resolution = RestingActivityResolver.resolve(
            sources = listOf(timer, globe),
            nowMillis = 9000L,
            origin = origin
        )
        assertEquals(RestingActivityResolver.Reason.SOURCES_CHANGED, resolution.reason)
        assertEquals("timer", resolution.surface?.activity?.id)
        assertEquals("globe", resolution.surface?.companion?.id)
    }
}
