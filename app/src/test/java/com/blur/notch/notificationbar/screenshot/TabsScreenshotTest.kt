package com.blur.notch.notificationbar.screenshot

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.screens.DisplaySettingsScreen
import com.blur.notch.notificationbar.ui.screens.MainContainerScreen
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Tall window so one frame shows a whole scrolling screen.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h1500dp-xhdpi")
class TabsScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val scenes: List<Pair<String, @Composable () -> Unit>> = listOf(
        "home" to { MainContainerScreen(requestedTab = 0) },
        "features" to { MainContainerScreen(requestedTab = 1) },
        "live" to { MainContainerScreen(requestedTab = 2) },
        "settings" to { MainContainerScreen(requestedTab = 3) },
        "notch_alignment" to { DisplaySettingsScreen(onBack = {}, onNavigateToPremium = {}) },
    )

    @Test
    fun tabs() {
        var current by mutableStateOf(scenes.first().first to true)
        compose.setContent {
            val (name, dark) = current
            key(name, dark) {
                AppTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalReducedMotion provides true) {
                        Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) { scenes.first { it.first == name }.second() }
                    }
                }
            }
        }
        for ((name, _) in scenes) for (dark in listOf(true, false)) {
            current = name to dark
            compose.settle()
            captureScreenRoboImage("$SHOTS/tabs/${name}_${if (dark) "dark" else "light"}.png")
        }
        // The Right preset moves the island in the preview.
        compose.onNodeWithText("Right").performClick()
        compose.settle()
        captureScreenRoboImage("$SHOTS/tabs/notch_alignment_right.png")
    }
}
