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
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.ui.callend.CallEndScreen
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.screens.*
import com.blur.notch.notificationbar.ui.screens.notifications.*
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.AppThemeMode
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Every sub-screen as one tall frame. Pictures only, see FlowScreenshotTest.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w393dp-h1500dp-xhdpi")
class AllScreensScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun recordingOnly() = assumeTrue(System.getProperty("roborazzi.test.record") == "true")

    private fun shoot(scenes: List<Pair<String, @Composable () -> Unit>>) {
        var current by mutableStateOf(scenes.first().first)
        compose.setContent {
            key(current) {
                AppTheme(darkTheme = false) {
                    CompositionLocalProvider(LocalReducedMotion provides true) {
                        Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) { scenes.first { it.first == current }.second() }
                    }
                }
            }
        }
        for ((name, _) in scenes) {
            current = name
            compose.settle()
            captureScreenRoboImage("$SHOTS/all/$name.png")
        }
    }

    @Test fun features() = shoot(listOf(
        "battery" to { BatterySettingsScreen(onBack = {}) },
        "sound" to { SoundSettingsScreen(onBack = {}, onNavigateToPremium = {}) },
        "bluetooth" to { BluetoothSettingsScreen(onBack = {}) },
        "weather" to { WeatherSettingsScreen(onBack = {}) },
        "gestures" to { GesturesConfigScreen(onBack = {}) },
        "quick_control" to { QuickControlScreen(onBack = {}) },
        "order_tracking" to { OrderTrackingSettingsScreen(onBack = {}) },
        "other_notch" to { OtherNotchSettingsScreen(onBack = {}) },
    ))

    @Test fun notifications() = shoot(
        listOf<Pair<String, @Composable () -> Unit>>("notifications" to { NotificationSettingsScreen(onBack = {}) }) +
            NotificationGroup.entries.map { g -> "notif_${g.name.lowercase()}" to @Composable { NotificationGroupScreen(group = g, onBack = {}) } }
    )

    @Test fun lists() = shoot(listOf(
        "hide_in_apps" to { HideInAppsScreen(onBack = {}) },
        "muted_apps" to { AppBlacklistScreen(mode = BlacklistMode.NOTIFICATIONS, onBack = {}) },
        "battery_optimization" to { BatteryOptimizationScreen(onBack = {}) },
        "theme" to { ThemeSettingsScreen(AppThemeMode.System, {}, {}, {}) },
        "language" to { LanguageScreen(onBack = {}) },
        "about" to { AboutScreen(onBack = {}) },
        "feedback" to { FeedbackScreen(onBack = {}) },
        "faq" to { FAQScreen(onBack = {}) },
        "help_guide" to { HelpGuideScreen(onBack = {}) },
    ))

    @Test fun premium() = shoot(listOf("premium" to { PremiumScreen(onBack = {}) }))

    @Test fun afterCall() = shoot(listOf("call_end" to {
        CallEndScreen(
            CallRecord("c", "Tamia Castillo", "+1 555-0198", null, 1_766_600_000_000L, 252L, CallDirection.INCOMING),
            onClose = {}, showAd = false
        )
    }))
}
