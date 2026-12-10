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
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.dialogs.ContextualPaywallSheet
import com.blur.notch.notificationbar.ui.dialogs.ExitConfirmationDialog
import com.blur.notch.notificationbar.ui.dialogs.ResetConfirmationDialog
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.screens.CameraAlignmentScreen
import com.blur.notch.notificationbar.ui.screens.style.StyleEditorScreen
import com.blur.notch.notificationbar.ui.screens.style.StyleStudioScreen
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// One test on purpose: the style/billing singletons hold the first test's Application and DataStore files.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE_393)
class ScreensScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val scenes: List<Pair<String, @Composable () -> Unit>> = listOf(
        "style_studio" to { StyleStudioScreen(onBack = {}, onOpenEditor = {}, onNavigateToPremium = {}) },
        "style_editor_global" to { StyleEditorScreen(family = null, onBack = {}, onNavigateToPremium = {}) },
        "style_editor_music" to { StyleEditorScreen(family = StyleFamily.MUSIC, onBack = {}, onNavigateToPremium = {}) },
        "paywall_style_gradient" to {
            ContextualPaywallSheet(
                trigger = "editor_apply",
                feature = Feature.STYLE_GRADIENT,
                previewSheet = IslandStyleSheet.Default,
                previewState = IslandDemoState.MusicCompact,
                onTry = {},
                onUnlockPro = {},
                onDismiss = {},
            )
        },
        "dialog_exit" to { ExitConfirmationDialog(onDismiss = {}, onExit = {}) },
        "dialog_reset_confirm" to { ResetConfirmationDialog(onDismiss = {}, onConfirmReset = {}) },
        "camera_alignment" to { CameraAlignmentScreen(source = "display_settings", onDone = {}) },
    )

    @Test
    fun screens() {
        var current by mutableStateOf(scenes.first().first to true)
        compose.setContent {
            val (name, dark) = current
            key(name, dark) { Themed(dark) { scenes.first { it.first == name }.second() } }
        }
        for ((name, _) in scenes) for (dark in listOf(true, false)) {
            current = name to dark
            compose.settle()
            captureScreenRoboImage("$SHOTS/screens/${name}_${if (dark) "dark" else "light"}.png")
        }
    }
}

@Composable
private fun Themed(dark: Boolean, content: @Composable () -> Unit) {
    AppTheme(darkTheme = dark) {
        CompositionLocalProvider(LocalReducedMotion provides true) {
            Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) { content() }
        }
    }
}
