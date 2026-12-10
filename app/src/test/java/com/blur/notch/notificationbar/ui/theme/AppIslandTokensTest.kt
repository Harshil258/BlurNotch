package com.blur.notch.notificationbar.ui.theme

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class AppIslandTokensTest {
    private val tokens = AppIslandTokens()

    @Test
    fun expandedWidth_matchesReferencePhoneMargins() {
        assertEquals(369f, tokens.expandedWidth(393.dp).value, 0.001f)
        assertEquals(406f, tokens.expandedWidth(430.dp).value, 0.001f)
    }

    @Test
    fun expandedWidth_shrinksOnNarrowWindowsWithoutOverflow() {
        assertEquals(296f, tokens.expandedWidth(320.dp).value, 0.001f)
        assertEquals(256f, tokens.expandedWidth(280.dp).value, 0.001f)
    }

    @Test
    fun expandedWidth_isCappedOnTabletsAndFoldables() {
        assertEquals(408f, tokens.expandedWidth(600.dp).value, 0.001f)
        assertEquals(408f, tokens.expandedWidth(840.dp).value, 0.001f)
    }
}
