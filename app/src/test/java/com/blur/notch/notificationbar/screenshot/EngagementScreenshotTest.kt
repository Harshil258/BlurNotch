package com.blur.notch.notificationbar.screenshot

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.engagement.IslandNudge
import com.blur.notch.notificationbar.ui.island.expanded.WelcomeIslandCard
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.screens.Headline
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE_393)
class EngagementScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sampleNudge = IslandNudge(
        id = "controls",
        title = "Try Quick Controls",
        body = "Pin your favorite toggles, apps, and contacts just one quick tap away from the island bar.",
        button = "Open",
        dest = "quick_control",
        type = "tip"
    )

    @Test
    fun nudgeCardAndTrialHeadlineLightAndDark() {
        var current by mutableStateOf("nudge" to true)
        compose.setContent {
            val (name, dark) = current
            key(name, dark) {
                RenderBox(dark) {
                    when (name) {
                        "nudge" -> Box(
                            Modifier
                                .width(369.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(Color.Black)
                        ) {
                            WelcomeIslandCard(
                                onGo = {},
                                onClose = {},
                                nudge = sampleNudge
                            )
                        }
                        else -> Headline(isPaidPro = false, chip = "7 days left")
                    }
                }
            }
        }
        for (name in listOf("nudge", "trial_paywall_headline")) {
            for (dark in listOf(true, false)) {
                current = name to dark
                compose.settle()
                val suffix = if (dark) "dark" else "light"
                compose.onNodeWithTag(CANVAS).captureRoboImage("$SHOTS/engagement/${name}_${suffix}.png")
            }
        }
    }
}

@Composable
private fun RenderBox(dark: Boolean, content: @Composable () -> Unit) {
    AppTheme(darkTheme = dark) {
        CompositionLocalProvider(LocalReducedMotion provides true) {
            Box(
                Modifier
                    .testTag(CANVAS)
                    .fillMaxWidth()
                    .background(AppTheme.colors.background)
                    .padding(12.dp)
            ) {
                content()
            }
        }
    }
}
