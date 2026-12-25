package com.blur.notch.notificationbar.screenshot

import android.Manifest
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.FeatureTrials
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.screens.CallSettingsScreen
import com.blur.notch.notificationbar.ui.screens.LiveActivitiesScreen
import com.blur.notch.notificationbar.ui.screens.MusicSettingsScreen
import com.blur.notch.notificationbar.ui.screens.OnboardingScreen
import com.blur.notch.notificationbar.ui.screens.PermissionScreen
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// Live, music, calls and onboarding: a whole-screen tall frame, a 360x800 phone, and a phone set to 200% text.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FlowScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // Granted, so the calls screen shows itself and not its permission sheet.
    @Before fun grantPhone() {
        // Pictures only: in a plain test run Robolectric's native graphics can abort when an icon thread loads it first.
        org.junit.Assume.assumeTrue(System.getProperty("roborazzi.test.record") == "true")
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
            Manifest.permission.READ_PHONE_STATE, Manifest.permission.CALL_PHONE,
            Manifest.permission.ANSWER_PHONE_CALLS, Manifest.permission.READ_CONTACTS,
        )
    }

    private val screens: List<Pair<String, @Composable () -> Unit>> = listOf(
        "music" to { MusicSettingsScreen(onBack = {}, onNavigateToPremium = {}) },
        "calls" to { CallSettingsScreen(onBack = {}, onNavigateToPremium = {}) },
        "live" to { LiveActivitiesScreen() },
        "permissions" to { PermissionScreen() },
        "onboarding" to { OnboardingScreen() },
    )

    private fun shoot(folder: String, names: List<String>, themes: List<Boolean>, fontScale: Float = 1f) {
        var current by mutableStateOf(names.first() to themes.first())
        compose.setContent {
            val (name, dark) = current
            key(name, dark) {
                CompositionLocalProvider(
                    LocalReducedMotion provides true,
                    LocalDensity provides Density(LocalDensity.current.density, fontScale),
                ) {
                    AppTheme(darkTheme = dark) {
                        Box(Modifier.fillMaxSize().background(AppTheme.colors.background)) { screens.first { it.first == name }.second() }
                    }
                }
            }
        }
        for (name in names) for (dark in themes) {
            current = name to dark
            compose.settle()
            val file = "$SHOTS/$folder/${name}_${if (dark) "dark" else "light"}"
            captureScreenRoboImage("$file.png")
            if (name == "onboarding") for (page in 2..3) {
                compose.onNodeWithText("Continue").performClick()
                compose.settle()
                captureScreenRoboImage("${file}_$page.png")
            }
        }
    }

    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun tall() = shoot("flow_tall", listOf("music", "calls", "live", "permissions"), listOf(true, false))

    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun callsWithoutAccess() {
        shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CONTACTS)
        shoot("flow_no_access", listOf("calls"), listOf(false))
        compose.onNodeWithText("Contacts").performClick()
        compose.settle()
        captureScreenRoboImage("$SHOTS/flow_no_access/calls_contacts_sheet.png")
    }

    @Test @Config(qualifiers = "w393dp-h1500dp-xhdpi")
    fun callsWithPro() {
        val app = RuntimeEnvironment.getApplication()
        FeatureTrials.init(app)
        FeatureTrials.grant(Feature.CALL_END_CUSTOMIZATION.id, hours = 24, free = false)
        shoot("flow_pro", listOf("calls"), listOf(true, false))
        compose.onNodeWithText("20 s").performClick()
        compose.settle()
        captureScreenRoboImage("$SHOTS/flow_pro/calls_20s.png")
        assertEquals(20, runBlocking { AuroraPreferences(app).callSummarySeconds.first() })
    }

    @Test @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun smallPhone() = shoot("flow_small", listOf("onboarding", "music", "calls", "live", "permissions"), listOf(true, false))

    @Test @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun largeText() = shoot("flow_large_text", listOf("onboarding", "music", "calls", "live", "permissions"), listOf(false), fontScale = 2f)
}
