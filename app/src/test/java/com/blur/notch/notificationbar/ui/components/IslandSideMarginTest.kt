package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertTrue
import org.junit.Test

class IslandSideMarginTest {
    private fun requiredSideInset(state: IslandDemoState, topInset: Float): Float =
        if (IslandFamilyGeometry.isEdgeConcentric(state)) topInset.coerceAtLeast(0f)
        else PillIslandSpec.sideInset

    private fun checkMargin(state: IslandDemoState, windowWidth: Float, resolvedWidth: Float, topInset: Float) {
        val minMargin = requiredSideInset(state, topInset)
        val actualMargin = (windowWidth - resolvedWidth) / 2f
        assertTrue(
            "$state at ${windowWidth}dp has side margin ${actualMargin}dp < required ${minMargin}dp (width=${resolvedWidth}dp)",
            actualMargin >= minMargin - 0.01f
        )
    }

    @Test
    fun everyIslandStateKeepsRequiredSideMarginAtCommonWidths() {
        val widths = listOf(360f, 393f, 443f)
        val topInset = PillIslandSpec.defaultTopInset
        for (width in widths) {
            for (state in IslandDemoState.entries) {
                val renderedWidth = IslandFamilyGeometry.shellWidth(state, width, topInset = topInset)
                val resolved = IslandFamilyGeometry.resolve(state, width)
                checkMargin(state, width, renderedWidth, topInset)
                assertTrue("$state at ${width}dp has non-positive height (${resolved.height})", resolved.height > 0f)
                assertTrue("$state at ${width}dp radius exceeds half min dim", resolved.radius <= minOf(renderedWidth, resolved.height) / 2f + 0.01f)
            }
        }
    }

    @Test(expected = AssertionError::class)
    fun guardRejectsIslandWithLessThanRequiredSideMargin() {
        val width = 393f
        val topInset = PillIslandSpec.defaultTopInset
        // Deliberately violate D-156 side margin (width leaves only 2dp per side < 11dp required).
        checkMargin(IslandDemoState.NotificationExpanded, width, width - 4f, topInset)
    }
}
