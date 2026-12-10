package com.blur.notch.notificationbar.playground

import androidx.compose.foundation.horizontalScroll
import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.model.RingerModeType
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.resolveOverlayDemoState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.SystemClock

/** One realistic source payload, exactly as the services would post it. */
private data class Scenario(val label: String, val state: IslandState)

private val caller = ContactInfo(name = "Aga Orlova", phoneNumber = "this phone")
private val track = MusicTrack(title = "Entropy", artist = "Beach Bunny", packageName = "com.spotify.music",
    durationMs = 230_000L, positionMs = 170_000L)
private val message = NotificationInfo(id = "0|com.whatsapp|1|null|10123", packageName = "com.whatsapp",
    appName = "WhatsApp", title = "Pradeep Kumar", text = "Are we still on for the design review at 4?")

private fun live(kind: LiveActivityKind, title: String, subtitle: String = "", expanded: Boolean = false,
                 chronometer: Boolean = false) = IslandState.LiveActivity(
    LiveActivityInfo(id = "scenario_${kind.name}", kind = kind, title = title, subtitle = subtitle,
        isExpanded = expanded, expandedByUser = false, showChronometer = chronometer,
        chronometerBaseElapsedRealtime = SystemClock.elapsedRealtime() - 8_000L)
)

private val scenarios = listOf(
    Scenario("Idle", IslandState.Minimal),
    Scenario("Call · ongoing compact (0:08)", IslandState.OngoingCall(caller, durationSeconds = 8)),
    Scenario("Call · incoming", IslandState.IncomingCall(caller)),
    Scenario("Music · compact", IslandState.Music(track, isExpanded = false)),
    Scenario("Music · expanded", IslandState.Music(track, isExpanded = true)),
    Scenario("Charging 69%", IslandState.Charging(69)),
    Scenario("Earbuds connected 100%", IslandState.BluetoothDevice("Vaibhav's Earbuds", batteryPercent = 100)),
    Scenario("Silent mode", IslandState.RingerMode(RingerModeType.SILENT)),
    Scenario("Timer · compact", live(LiveActivityKind.TIMER, "Timer", chronometer = true)),
    Scenario("Voice memo · compact", live(LiveActivityKind.VOICE_MEMO, "Recording", chronometer = true)),
    Scenario("Hotspot", live(LiveActivityKind.HOTSPOT, "Hotspot")),
    Scenario("Face unlock", live(LiveActivityKind.FACE_UNLOCK, "Unlocked", expanded = true)),
    Scenario("Notification · compact", IslandState.Notification(listOf(message))),
    Scenario("Notification · expanded", IslandState.Notification(listOf(message), isExpanded = true)),
)

/** Debug-only: every scenario through the production mapper + renderer at the device's real density. */
@Composable
fun IslandScenarioSheet() {
    Column(
        Modifier.fillMaxSize().background(Color(0xFF111111)).verticalScroll(rememberScrollState())
    ) {
        MorphLab()
        scenarios.forEach { scenario -> ScenarioRow(scenario) }
    }
}

@Composable
private fun ScenarioRow(scenario: Scenario) {
    val source = scenario.state
    val activity = (source as? IslandState.LiveActivity)?.activity
    val notifications = (source as? IslandState.Notification)?.notifications.orEmpty()
    Text(scenario.label, color = Color(0xFFBBBBBB), fontSize = 11.sp, modifier = Modifier.padding(start = 12.dp, top = 10.dp))
    Box(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFFB98AE0), Color(0xFF6F3FA8))))
            .padding(top = 11.dp, bottom = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        BlurNotchPill(
            state = resolveOverlayDemoState(source, notifications.size),
            notifications = notifications,
            unseenNotificationCount = notifications.size,
            musicTrack = (source as? IslandState.Music)?.track,
            musicIsPlaying = true,
            callContact = (source as? IslandState.IncomingCall)?.contact ?: (source as? IslandState.OngoingCall)?.contact,
            callDurationSeconds = (source as? IslandState.OngoingCall)?.durationSeconds ?: 0L,
            batteryPercent = (source as? IslandState.Charging)?.batteryPercent ?: 85,
            ringerMode = (source as? IslandState.RingerMode)?.mode ?: RingerModeType.NORMAL,
            bluetoothDeviceName = (source as? IslandState.BluetoothDevice)?.deviceName.orEmpty(),
            bluetoothBatteryPercent = (source as? IslandState.BluetoothDevice)?.batteryPercent,
            liveActivityInfo = activity,
            liveActivityTitle = activity?.title.orEmpty(),
            liveActivitySubtitle = activity?.subtitle.orEmpty(),
            liveActivityShowChronometer = activity?.showChronometer ?: false,
            liveActivityChronometerBase = activity?.chronometerBaseElapsedRealtime ?: 0L,
        )
    }
}

/** Replays real trigger sequences so the shape choreography can be screen-recorded and measured. */
private val labSequences = listOf(
    "Silent alert" to listOf(IslandState.RingerMode(RingerModeType.SILENT) to 2400L),
    "Charging" to listOf(IslandState.Charging(53) to 2400L),
    "Silent → Ring" to listOf(IslandState.RingerMode(RingerModeType.SILENT) to 1800L,
        IslandState.RingerMode(RingerModeType.NORMAL) to 2400L),
    "Large Silent" to listOf(IslandState.RingerMode(RingerModeType.SILENT, large = true, confirmed = false) to 350L,
        IslandState.RingerMode(RingerModeType.SILENT, large = true) to 1650L),
    "Large Ring" to listOf(IslandState.RingerMode(RingerModeType.NORMAL, large = true, confirmed = false) to 350L,
        IslandState.RingerMode(RingerModeType.NORMAL, large = true) to 1650L),
)

@Composable
private fun MorphLab() {
    var run by remember { mutableIntStateOf(0) }
    var sequence by remember { mutableIntStateOf(0) }
    var current by remember { mutableStateOf<IslandState>(IslandState.Minimal) }
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        delay(600)
        for ((state, hold) in labSequences[sequence].second) { current = state; delay(hold) }
        current = IslandState.Minimal
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFFB98AE0), Color(0xFF6F3FA8))))
            .padding(top = 11.dp, bottom = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        BlurNotchPill(
            state = resolveOverlayDemoState(current, 0),
            batteryPercent = (current as? IslandState.Charging)?.batteryPercent ?: 85,
            ringerMode = (current as? IslandState.RingerMode)?.mode ?: RingerModeType.NORMAL,
            ringerConfirmed = (current as? IslandState.RingerMode)?.confirmed ?: true,
        )
    }
    androidx.compose.foundation.layout.Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(8.dp)) {
        labSequences.forEachIndexed { i, (label, _) ->
            Text("▶ $label", color = Color.White, fontSize = 13.sp,
                modifier = Modifier.padding(end = 14.dp).clickable { sequence = i; run++ }.padding(6.dp))
        }
    }
}
