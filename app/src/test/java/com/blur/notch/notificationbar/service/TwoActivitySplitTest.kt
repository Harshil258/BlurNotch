package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** T5 / S2–S7: two ongoing activities = main pill + detached bubble; tapping the bubble opens its controls. */
class TwoActivitySplitTest {
    @Before fun setUp() = IslandStateManager.resetForTesting()
    @After fun tearDown() = IslandStateManager.resetForTesting()

    private fun state() = IslandStateManager.currentState.value as IslandState.LiveActivity

    @Test fun secondActivityOpensExpandedOnTap() {
        IslandStateManager.postLiveActivity(LiveActivityInfo("rec", LiveActivityKind.SCREEN_RECORDING, "Recording"))
        assertNull(state().companion)
        IslandStateManager.postLiveActivity(LiveActivityInfo("sw", LiveActivityKind.STOPWATCH, "Stopwatch"))
        val main = state().activity.id
        val bubble = state().companion?.id
        assertEquals(setOf("rec", "sw"), setOf(main, bubble))

        IslandStateManager.openCompanion()
        assertEquals(bubble, state().activity.id)
        assertTrue(state().activity.isExpanded && state().activity.expandedByUser)
        assertNull(state().companion)

        IslandStateManager.toggleExpansion()
        assertEquals(main, state().activity.id)
        assertEquals(bubble, state().companion?.id)

        IslandStateManager.clearLiveActivity(bubble)
        assertEquals("survivor becomes the only pill (S7)", main, state().activity.id)
        assertNull(state().companion)
    }
}
