package com.blur.notch.notificationbar.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.blur.notch.notificationbar.screenshot.settle
import com.blur.notch.notificationbar.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrecisePixelControlTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun openingNeverSavesAndDragAndButtonsDo() {
        val saved = mutableListOf<Int>()
        var value by mutableIntStateOf(0) // the default, before the stored value loads
        compose.setContent {
            AppTheme(darkTheme = true) {
                PrecisePixelControl(title = "X", value = value, range = -100..100, onChange = { saved += it; value = it })
            }
        }
        compose.settle()
        value = 40
        compose.settle()
        assertEquals("opening must not write", emptyList<Int>(), saved)

        compose.onNodeWithContentDescription("Increase X by one px").performClick()
        compose.settle()
        assertEquals(listOf(41), saved)

        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).performTouchInput { swipe(center, centerLeft, 300) }
        compose.settle()
        assertTrue("drag must save, got $saved", saved.last() <= -90)
        assertEquals(value, saved.last())
    }
}
