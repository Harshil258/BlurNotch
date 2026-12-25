package com.blur.notch.notificationbar.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandSwipeCloseTest {
    private var up = 0
    private var down = 0
    private var lift = 0f
    private var follow = true
    private val swipe = IslandSwipeClose(42f, 63f, 1575f, { follow }, { lift = it }, { lift = 0f }, {}, { up++ }, { down++ })
    private val finger = NestedScrollSource.UserInput

    @Test fun quickFlickAndSlowPullBothClose() {
        swipe.finish(-20f, -3000f)
        swipe.finish(-60f, 0f)
        assertEquals(2, up)
    }

    @Test fun aTinyMoveDoesNothing() {
        swipe.finish(-20f, -200f)
        swipe.finish(20f, 200f)
        assertEquals(0, up + down)
    }

    @Test fun flickingBackCancels() {
        swipe.finish(-100f, 3000f)
        assertEquals(0, up)
    }

    @Test fun scrollableContentThatCannotScrollStillCloses() = runBlocking {
        // A scroll range of one pixel used to swallow the whole swipe.
        swipe.onPostScroll(Offset(0f, -1f), Offset(0f, -29f), finger)
        swipe.onPostScroll(Offset.Zero, Offset(0f, -40f), finger)
        assertEquals(69f, lift, 0.01f)
        swipe.onPreFling(Velocity(0f, -900f))
        assertEquals(1, up)
        assertEquals(0f, lift, 0f)
    }

    @Test fun readingToTheEndOnlyScrolls() = runBlocking {
        swipe.onPostScroll(Offset(0f, -200f), Offset(0f, -30f), finger)
        swipe.onPostScroll(Offset.Zero, Offset(0f, -80f), finger)
        swipe.onPreFling(Velocity(0f, -3000f))
        assertEquals(0, up)
        assertEquals(0f, lift, 0f)
    }
}
