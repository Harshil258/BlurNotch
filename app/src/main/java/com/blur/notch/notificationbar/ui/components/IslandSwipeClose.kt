package com.blur.notch.notificationbar.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity

/**
 * Swipe up closes the island from anywhere on it, also from content that scrolls: what the content cannot use itself
 * pulls the card up. A gesture that really scrolled the text only scrolls, so reading to the end never closes a card.
 */
internal class IslandSwipeClose(
    private val closeDistance: Float,
    private val openDistance: Float,
    private val flingSpeed: Float,
    private val canFollow: () -> Boolean,
    private val onLift: (Float) -> Unit,
    private val onRelease: () -> Unit,
    private val onTick: () -> Unit,
    private val onUp: () -> Unit,
    private val onDown: () -> Unit,
) : NestedScrollConnection {
    private var pulled = 0f
    private var scrolled = 0f
    private var ticked = false

    /** The finger is [distance] px above where it started (negative = below). */
    fun follow(distance: Float) {
        if (!canFollow()) return
        pulled = distance.coerceAtLeast(0f)
        onLift(pulled)
        if (!ticked && pulled >= closeDistance) {
            ticked = true
            onTick()
        }
    }

    fun release() {
        if (pulled > 0f) onRelease()
        pulled = 0f
        scrolled = 0f
        ticked = false
    }

    /** [dy] and [velocity] are positive downwards. The last movement decides, so a flick back cancels a pull. */
    fun finish(dy: Float, velocity: Float) {
        when {
            velocity < -flingSpeed && dy < 0f -> onUp()
            velocity > flingSpeed && dy > 0f -> onDown()
            dy <= -closeDistance && velocity <= flingSpeed -> onUp()
            dy >= openDistance && velocity >= -flingSpeed -> onDown()
        }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        // The finger comes back down: put the card back first, then let the content scroll.
        if (pulled <= 0f || available.y <= 0f) return Offset.Zero
        val back = minOf(pulled, available.y)
        follow(pulled - back)
        return Offset(0f, back)
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        scrolled += kotlin.math.abs(consumed.y)
        if (available.y >= 0f || scrolled > closeDistance / 2f || !canFollow()) return Offset.Zero
        follow(pulled - available.y)
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        val distance = pulled
        release()
        if (distance <= 0f) return Velocity.Zero
        finish(-distance, available.y)
        return available
    }
}
