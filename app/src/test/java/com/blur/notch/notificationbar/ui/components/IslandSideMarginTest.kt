package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertTrue
import org.junit.Test

class IslandSideMarginTest {
    @Test
    fun everyIslandStateFitsInsideCommonPhoneWidths() {
        val widths = listOf(360f, 393f, 443f)
        for (width in widths) {
            for (state in IslandDemoState.entries) {
                val resolved = IslandFamilyGeometry.resolve(state, width)
                assertTrue("$state at ${width}dp exceeded width (${resolved.width})", resolved.width <= width)
                assertTrue("$state at ${width}dp has non-positive height (${resolved.height})", resolved.height > 0f)
                assertTrue("$state at ${width}dp radius exceeds half min dim", resolved.radius <= minOf(resolved.width, resolved.height) / 2f + 0.01f)
            }
        }
    }
}
