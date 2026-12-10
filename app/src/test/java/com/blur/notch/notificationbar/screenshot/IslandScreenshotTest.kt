package com.blur.notch.notificationbar.screenshot

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.DummyData
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillIslandSpec
import com.blur.notch.notificationbar.ui.components.isCompactPresentation
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.screens.previewMusicTrack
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
class IslandScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    @Config(qualifiers = PHONE_393)
    fun islands393() = record(393)

    @Test
    @Config(qualifiers = PHONE_443)
    fun islands443() = record(443)

    private fun record(widthDp: Int) {
        var state by mutableStateOf(STATES.first())
        compose.setContent { key(state) { IslandCanvas(state) } }
        STATES.forEach { s ->
            state = s
            compose.settle()
            compose.onNodeWithTag(CANVAS).captureRoboImage("$SHOTS/island/w${widthDp}_${s.name}.png")
        }
    }

    private companion object {
        val STATES = listOf(
            IslandDemoState.MusicCompact,
            IslandDemoState.NotificationCompact,
            IslandDemoState.NotificationStacked,
            IslandDemoState.CallCompact,
            IslandDemoState.TimerCompact,
            IslandDemoState.ChargingCompact,
            IslandDemoState.NotificationExpanded,
            IslandDemoState.MusicExpanded,
            IslandDemoState.ActionControlExpanded,
            // D-92: system indicators keep their measured capsule, content pinned to the ends.
            IslandDemoState.SilentModeCompact,
            IslandDemoState.VibrateModeCompact,
            IslandDemoState.NormalModeCompact,
            IslandDemoState.LowBatteryCompact,
            IslandDemoState.BluetoothConnected,
            IslandDemoState.HotspotCompact,
            IslandDemoState.FaceCheckPill,
            IslandDemoState.FlashlightCompact,
            IslandDemoState.SystemEventAlert,
        )
    }
}

private val CAMERA = 30.dp

// 1 px ring where a 30 dp punch hole sits, so content in the camera gap shows.
private fun Modifier.cameraGuide(centreY: Dp, size: Dp): Modifier = drawWithContent {
    drawContent()
    drawCircle(Color(0xFF00E5FF), size.toPx() / 2, Offset(this.size.width / 2, centreY.toPx()), style = Stroke(1f))
}

// Same fixture values as StyleIslandPreview, with the full notification list so stacked shows a count.
@Composable
private fun IslandCanvas(state: IslandDemoState) {
    val topInset = PillIslandSpec.defaultTopInset.dp
    val compact = state.isCompactPresentation()
    AppTheme(darkTheme = true) {
        CompositionLocalProvider(LocalReducedMotion provides true) {
            val context = LocalContext.current
            val track = remember(context) { previewMusicTrack(context) }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (compact) 120.dp else 520.dp)
                    .background(Color(0xFF243044))
                    .insetGuides(topInset)
                    .then(if (compact) Modifier.cameraGuide(topInset + PillIslandSpec.pillHeight.dp / 2, CAMERA) else Modifier)
                    .testTag(CANVAS),
                contentAlignment = Alignment.TopCenter,
            ) {
                BlurNotchPill(
                    state = state,
                    modifier = Modifier.padding(top = topInset),
                    islandTopInset = topInset,
                    musicTrack = track,
                    notifications = DummyData.sampleNotifications,
                    callContact = DummyData.sampleContacts.first(),
                    callDurationSeconds = 252L,
                    timerLabel = "04:32",
                    timerProgress = 0.6f,
                    batteryPercent = 82,
                    bluetoothDeviceName = "WH-1000XM5",
                    bluetoothBatteryPercent = 80,
                    cutoutSizePx = with(LocalDensity.current) { CAMERA.roundToPx() },
                    liveActivityInfo = if (state == IslandDemoState.SystemEventAlert) LiveActivityInfo(
                        "wifi", LiveActivityKind.SYSTEM_EVENT, "Wi-Fi", "Home", sourceStyle = "WIFI") else null,
                )
            }
        }
    }
}
