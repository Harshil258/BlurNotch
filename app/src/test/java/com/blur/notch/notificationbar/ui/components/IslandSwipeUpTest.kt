package com.blur.notch.notificationbar.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.blur.notch.notificationbar.data.model.DummyData
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.screens.previewMusicTrack
import com.blur.notch.notificationbar.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// iOS: swiping the expanded island up collapses it. Card content (scroll, pager, sliders) must not swallow the gesture.
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class IslandSwipeUpTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(IslandDemoState.MusicExpanded)
    private var collapses = 0

    private fun show() = compose.setContent {
        AppTheme(darkTheme = true) {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                val context = LocalContext.current
                val track = remember(context) { previewMusicTrack(context) }
                key(state) {
                    BlurNotchPill(
                        state = state,
                        musicTrack = track,
                        notifications = DummyData.sampleNotifications.take(1),
                        callContact = DummyData.sampleContacts.first(),
                        onSwipeDismiss = { collapses++ },
                    )
                }
            }
        }
    }

    private fun swipe(target: IslandDemoState, distance: Float): Int {
        collapses = 0
        state = target
        compose.waitForIdle()
        compose.onNodeWithTag("island_surface", useUnmergedTree = true).performTouchInput {
            val startY = height * 0.9f
            swipeUp(startY = startY, endY = startY - height * distance, durationMillis = 250)
        }
        compose.waitForIdle()
        return collapses
    }

    @Test
    fun swipeUpCollapsesExpandedCards() {
        show()
        listOf(
            IslandDemoState.MusicExpanded,
            IslandDemoState.NotificationExpanded,
            IslandDemoState.ActionControlExpanded,
            IslandDemoState.CallExpanded,
        ).forEach { assertEquals("$it", 1, swipe(it, distance = 0.9f)) }
    }

    @Test
    fun smallNudgeDoesNotCollapse() {
        show()
        assertEquals(0, swipe(IslandDemoState.MusicExpanded, distance = 0.04f))
    }
}
