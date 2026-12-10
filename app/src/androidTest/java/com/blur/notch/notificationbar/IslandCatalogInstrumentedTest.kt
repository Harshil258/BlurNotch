package com.blur.notch.notificationbar

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.blur.notch.notificationbar.data.model.*
import com.blur.notch.notificationbar.data.notification.ChildPrivacyPolicy
import com.blur.notch.notificationbar.data.notification.IslandBehaviorEngine
import com.blur.notch.notificationbar.data.notification.IslandBehaviorState
import com.blur.notch.notificationbar.data.notification.IslandEngineEvent
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.IslandDemoState.*
import com.blur.notch.notificationbar.ui.components.IslandFamilyGeometry
import com.blur.notch.notificationbar.ui.components.LayeredMiniIslands
import com.blur.notch.notificationbar.ui.components.isCompactPresentation
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.AppTheme
import java.io.File
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Every island state and variant the requirement docs ask for, rendered with test-only fixtures,
 * saved as PNG plus a per-element property dump (island-qa/properties.csv) for the design audit.
 */
@RunWith(AndroidJUnit4::class)
class IslandCatalogInstrumentedTest {
    @get:Rule val compose = createComposeRule()
    @Before fun isolate() { IslandStateManager.setPaywallActive(true) }
    @After fun restore() { IslandStateManager.setPaywallActive(false) }

    private class Case(val id: String, val doc: String, val state: IslandDemoState?, val width: Int = 393,
                       val font: Float = 1f, val rtl: Boolean = false, val content: @Composable () -> Unit)

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun res(id: Int) = "android.resource://${ctx.packageName}/$id"

    // ---------- fixtures (test-only, never shipped) ----------
    private fun note(i: Int, app: String = listOf("WhatsApp", "Gmail", "Slack", "Telegram", "Instagram")[i % 5],
                     title: String = listOf("Ava Patel", "Design review", "Product team", "Leo Chen", "Mia")[i % 5],
                     text: String = listOf("Running 10 minutes late, can you grab me a flat white?",
                         "Notes from today's island review are attached.", "Standup moved to 10:30.",
                         "Sent you the photos from Saturday.", "Liked your story")[i % 5],
                     picture: String? = null, actions: List<NotificationActionInfo> = emptyList(),
                     contentIntent: Boolean = true, sensitive: Boolean = false, progress: Int = 0) =
        NotificationInfo("n$i", "pkg.${app.lowercase()}", app, title, text, timestamp = System.currentTimeMillis() - i * 60_000L,
            picturePath = picture, actions = actions, hasContentIntent = contentIntent, isSensitive = sensitive,
            progress = progress, progressMax = if (progress > 0) 100 else 0)
    private fun notes(n: Int) = List(n) { note(it) }
    private val reply = NotificationActionInfo("reply", "Reply", isReply = true, kind = NotificationActionKind.REPLY)
    private val markRead = NotificationActionInfo("read", "Mark as read", kind = NotificationActionKind.MARK_READ)
    private val archive = NotificationActionInfo("archive", "Archive", kind = NotificationActionKind.ARCHIVE)
    private val delete = NotificationActionInfo("delete", "Delete", isDestructive = true, kind = NotificationActionKind.DELETE)
    private val track = MusicTrack("Heat Waves", "Glass Animals", durationMs = 241000L, positionMs = 50000L)
    private val ava = ContactInfo("Ava Patel", "+1 555 0100")
    private val group = listOf(ava, ContactInfo("Leo Chen", "+1 555 0101"), ContactInfo("Mia Rossi", "+1 555 0102"))
    private val summary = CallRecord("s", "Ava Patel", "+1 555 0100", startedAtMillis = System.currentTimeMillis() - 165_000L,
        durationSeconds = 165L, direction = CallDirection.INCOMING)

    private fun la(kind: LiveActivityKind, title: String, subtitle: String = "", progress: Float? = null, expanded: Boolean = true,
                   entity: String? = null, secondary: String? = null, badge: String? = null, primary: String? = null,
                   secondaryMetric: String? = null, maneuver: String? = null, chrono: Boolean = false, running: Boolean = true,
                   countDown: Boolean = false) =
        LiveActivityInfo("la-${kind.name}", kind, title, subtitle, progress, showChronometer = chrono,
            chronometerBaseElapsedRealtime = if (chrono) android.os.SystemClock.elapsedRealtime() - 95_000L else 0L,
            chronometerCountDown = countDown, isExpanded = expanded, isRunning = running, entityName = entity,
            secondaryText = secondary, statusBadgeText = badge, primaryMetric = primary, secondaryMetric = secondaryMetric,
            maneuverType = maneuver, isLiveSource = true)

    private fun delivery(badge: String, p: Float, primary: String, expanded: Boolean = true) = la(LiveActivityKind.DELIVERY,
        "Blinkit", primary, p, expanded, entity = "Blinkit", secondary = "Order #4821", badge = badge, primary = primary,
        secondaryMetric = "Rahul · Honda Activa")
    private fun sports(expanded: Boolean = true) = la(LiveActivityKind.SPORTS, "Champions League", "67' · 2nd half", 67 / 90f, expanded,
        entity = "Champions League", secondary = "RMA 2 - 1 MCI", badge = "67' LIVE", primary = "RMA 2", secondaryMetric = "1 MCI")
    private fun flight(expanded: Boolean = true) = la(LiveActivityKind.FLIGHT, "Delta · DL 492", "Lands 6:40 PM", 0.55f, expanded,
        entity = "Delta · DL 492", secondary = "SFO → JFK", badge = "IN FLIGHT", primary = "Gate B14 · Terminal 2", secondaryMetric = "2h 10m left")
    private fun nav(expanded: Boolean = true, now: Boolean = false) = la(LiveActivityKind.NAVIGATION, "Google Maps",
        if (now) "Turn right now" else "Turn right in 200 ft", 0.4f, expanded, entity = "Market St & 4th",
        secondary = "Downtown", badge = if (now) "NOW" else "IN 200 FT", primary = if (now) "Now" else "200 ft",
        secondaryMetric = "ETA 9:41 · 12 min", maneuver = "right")

    private fun mini(children: Int, privacy: Boolean = false): IslandBehaviorState {
        val e = IslandBehaviorEngine(); var s = IslandBehaviorState(); var t = 1000L
        fun ev(x: IslandEngineEvent) { s = e.reduce(s, x, t++).state }
        ev(IslandEngineEvent.IngestNotification(note(0), autoExpand = false)); ev(IslandEngineEvent.TapCompact)
        repeat(children) { ev(IslandEngineEvent.IngestNotification(note(it + 1).copy(id = "child-${it + 1}"))) }
        return if (privacy) s.copy(childPrivacy = ChildPrivacyPolicy(deviceLocked = true, hideSensitiveContent = true)) else s
    }

    @Composable private fun Pill(state: IslandDemoState, notifications: List<NotificationInfo> = notes(1),
                                 info: LiveActivityInfo? = null, companion: LiveActivityKind? = null,
                                 block: @Composable (IslandDemoState, List<NotificationInfo>, LiveActivityInfo?, LiveActivityKind?) -> Unit =
                                     { st, n, i, c -> BlurNotchPill(state = st, notifications = n, liveActivityInfo = i, companionKind = c,
                                         musicTrack = track, callContact = ava, callDurationSeconds = 83L) }) = block(state, notifications, info, companion)

    private fun cases(): List<Case> = buildList {
        fun c(id: String, doc: String, st: IslandDemoState?, w: Int = 393, content: @Composable () -> Unit) = add(Case(id, doc, st, w, content = content))
        fun p(id: String, doc: String, st: IslandDemoState, n: List<NotificationInfo> = notes(1), info: LiveActivityInfo? = null,
              comp: LiveActivityKind? = null) = c(id, doc, st) { Pill(st, n, info, comp) }
        fun d(id: String, doc: String, st: IslandDemoState?, w: Int = 393, body: @Composable () -> Unit) = c(id, doc, st, w, body)

        // 1 Base
        p("01_idle", "C01", Idle); p("01_minimal", "UX12", Minimal)
        p("01_recording_dot", "REC S1", ScreenRecordingCompact)
        // 2 Notification compact
        p("02_note_compact_1", "C02", NotificationCompact)
        p("02_note_stacked_2", "C03", NotificationStacked, notes(2))
        p("02_note_stacked_12", "UX17", NotificationStacked, notes(12))
        p("02_note_stacked_25", "A40", NotificationStacked, notes(25))
        // 3 Notification expanded
        p("03_text_only", "UX4.2", NotificationExpanded)
        p("03_image", "UX4.2", NotificationImage, listOf(note(0, picture = res(R.drawable.figma_reference_message))))
        p("03_progress", "UX16", NotificationExpanded, listOf(note(1, app = "Chrome", title = "report.pdf", text = "Downloading · 42%", progress = 42)))
        p("03_open_only", "PD-034", NotificationExpanded, listOf(note(1)))
        p("03_no_actions", "U13", NotificationExpanded, listOf(note(1, contentIntent = false)))
        p("03_one_action", "PD-034", NotificationExpanded, listOf(note(1, actions = listOf(archive))))
        p("03_two_plus_more", "PD-035", NotificationExpanded, listOf(note(1, actions = listOf(archive, markRead, delete))))
        p("03_reply_chip", "U12", NotificationExpanded, listOf(note(0, actions = listOf(reply, markRead))))
        d("03_reply_open", "E09", NotificationExpanded) {
            BlurNotchPill(state = NotificationExpanded, notifications = listOf(note(0, actions = listOf(reply))),
                replyingNotificationId = "n0", replyAction = reply)
        }
        p("03_sensitive_redacted", "PD-032", NotificationExpanded,
            listOf(LockScreenPrivacyPolicy.notification(note(0, app = "HDFC Bank", title = "OTP", text = "Your OTP is 482913", sensitive = true), false, true)))
        p("03_lockscreen_redacted", "P01", NotificationExpanded,
            listOf(LockScreenPrivacyPolicy.notification(note(0, sensitive = true), true, true)))
        // 4 Pager
        p("04_pager_2", "C03", NotificationExpanded, notes(2))
        p("04_pager_5", "C03", NotificationExpanded, notes(5))
        d("04_pager_12_p5", "A03", NotificationExpanded) { BlurNotchPill(state = NotificationExpanded, notifications = notes(12), notificationActiveIndex = 4) }
        p("04_pager_50", "A04", NotificationExpanded, notes(50))
        p("04_pager_mixed", "UX4.3", NotificationExpanded, listOf(note(0, picture = res(R.drawable.figma_reference_message)),
            note(1, actions = listOf(archive, markRead)), note(2, progress = 60)))
        // 5 Mini-Islands
        for ((id, n, w) in listOf(Triple("1", 1, 393), Triple("2", 2, 393), Triple("3_large", 3, 430), Triple("overflow", 6, 430), Triple("small_overflow", 4, 320)))
            d("05_mini_$id", "C11-C13", null, w) {
                val s = mini(n)
                LayeredMiniIslands(s, onEvent = {}, onPromote = { _, _ -> }) {
                    BlurNotchPill(state = NotificationExpanded, notifications = s.queue.notifications, notificationActiveIndex = s.queue.activeIndex,
                        modifier = Modifier.requiredWidth(w.dp))
                }
            }
        d("05_mini_redacted", "P16", null) {
            val s = mini(2, privacy = true)
            LayeredMiniIslands(s, redacted = true, onEvent = {}, onPromote = { _, _ -> }) {
                BlurNotchPill(state = NotificationExpanded, notifications = s.queue.notifications.map { LockScreenPrivacyPolicy.notification(it, true, true) })
            }
        }
        // 6 Music
        p("06_music_compact", "UX7.1", MusicCompact)
        d("06_music_compact_paused", "UX16", MusicCompact) { BlurNotchPill(state = MusicCompact, musicTrack = track, musicIsPlaying = false) }
        d("06_music_compact_noart", "-", MusicCompact) { BlurNotchPill(state = MusicCompact, musicTrack = track.copy(albumArtUri = null)) }
        p("06_music_expanded", "VID01:20", MusicExpanded)
        d("06_music_expanded_paused", "UX16", MusicExpanded) { BlurNotchPill(state = MusicExpanded, musicTrack = track, musicIsPlaying = false) }
        d("06_music_no_seek", "UX16", MusicExpanded) { BlurNotchPill(state = MusicExpanded, musicTrack = track) }
        p("06_music_plus_note_split", "E07", NotificationWithMusicCompact)
        // 7 Calls
        p("07_incoming_dialer", "UX7.2", CallAvatars)
        d("07_incoming_voip", "PR D", CallAvatars) { BlurNotchPill(state = CallAvatars, callContact = ava, callSourcePackage = "com.whatsapp") }
        d("07_incoming_group", "-", CallAvatars) { BlurNotchPill(state = CallAvatars, callContact = ava, callParticipants = group) }
        d("07_incoming_no_answer", "C04", CallAvatars) { BlurNotchPill(state = CallAvatars, callContact = ava, availableControlActions = setOf(com.blur.notch.notificationbar.ui.components.IslandControlAction.CallDecline)) }
        d("07_dialing_compact", "UX7.2", CallCompact) { BlurNotchPill(state = CallCompact, callContact = ava, callIsDialing = true) }
        p("07_in_call_compact", "VID03:30", CallCompact)
        p("07_call_expanded", "VID03:30", CallExpanded)
        d("07_call_muted_speaker", "-", CallExpanded) { BlurNotchPill(state = CallExpanded, callContact = ava, callDurationSeconds = 83L, callIsMuted = true, callIsSpeaker = true) }
        p("07_call_banner", "-", OngoingCallBanner)
        p("07_facetime", "-", VideoCallCallExpanded); p("07_shared_media", "-", SharedMediaCallExpanded)
        d("07_call_summary", "UX7.2", CallSummaryExpanded) { BlurNotchPill(state = CallSummaryExpanded, callSummary = summary, callContact = ava) }
        // 8 Ringer
        for (m in RingerModeType.entries) d("08_ringer_expanded_${m.name.lowercase()}", "REC T1", RingerModeExpanded) { BlurNotchPill(state = RingerModeExpanded, ringerMode = m) }
        p("08_silent_expanded", "REC T1", SilentModeExpanded)
        p("08_silent_compact", "-", SilentModeCompact); p("08_normal_compact", "-", NormalModeCompact); p("08_vibrate_compact", "PR D", VibrateModeCompact)
        for (st in listOf(SilentModeLarge, NormalModeLarge, VibrateModeLarge)) for (ok in listOf(false, true))
            d("08_${st.name}_${if (ok) "confirmed" else "pending"}", "REC T2", st) { BlurNotchPill(state = st, ringerConfirmed = ok) }
        for (lv in listOf(0f, 0.5f, 1f)) {
            d("08_ringer_volume_${(lv * 100).toInt()}", "UX16", RingerVolumeCompact) { BlurNotchPill(state = RingerVolumeCompact, ringerVolumeLevel = lv) }
            d("08_media_volume_${(lv * 100).toInt()}", "UX16", MediaVolumeCompact) { BlurNotchPill(state = MediaVolumeCompact, mediaVolumeHudLevel = lv) }
        }
        p("08_focus", "UX16", FocusModeExpanded, info = la(LiveActivityKind.FOCUS_MODE, "Do Not Disturb", "Until 7:00 AM"))
        // 9 Power / connectivity / security
        for (b in listOf(20, 85, 100)) {
            d("09_charging_compact_$b", "REC T4", ChargingCompact) { BlurNotchPill(state = ChargingCompact, batteryPercent = b) }
            d("09_charging_expanded_$b", "PR D", ChargingExpanded) { BlurNotchPill(state = ChargingExpanded, batteryPercent = b) }
        }
        d("09_low_battery_compact", "UX16", LowBatteryCompact) { BlurNotchPill(state = LowBatteryCompact, batteryPercent = 15) }
        d("09_low_battery_expanded", "UX16", LowBatteryExpanded) { BlurNotchPill(state = LowBatteryExpanded, batteryPercent = 15) }
        d("09_bt_connecting", "UX16", BluetoothConnecting) { BlurNotchPill(state = BluetoothConnecting, bluetoothDeviceName = "Studio headphones") }
        d("09_bt_connected_battery", "UX16", BluetoothConnected) { BlurNotchPill(state = BluetoothConnected, bluetoothDeviceName = "Studio headphones", bluetoothBatteryPercent = 75) }
        d("09_bt_connected_nobattery", "UX16", BluetoothConnected) { BlurNotchPill(state = BluetoothConnected, bluetoothDeviceName = "Car audio") }
        d("09_earbuds_compact", "VID04:00", BluetoothConnected) { BlurNotchPill(state = BluetoothConnected, bluetoothDeviceName = "Galaxy Buds", bluetoothBatteryPercent = 80) }
        p("09_earbuds_expanded", "VID04:00", EarbudsConnected, info = la(LiveActivityKind.EARBUDS, "Galaxy Buds", "Connected", primary = "L 80% · R 78%", secondaryMetric = "Case 64%"))
        p("09_moved_device", "UX16", MovedToPhone, info = la(LiveActivityKind.MOVED_TO_PHONE, "Moved to Living Room TV", "Tap to undo"))
        p("09_hotspot", "VID04:55", HotspotCompact); p("09_face_unlock", "REC T12", FaceUnlockCompact)
        p("09_torch_card", "REC T9", FlashlightExpanded); p("09_torch_compact", "REC T9", FlashlightCompact)
        p("09_airplane", "UX16", AirplaneAlert); p("09_mobile_data", "UX16", MobileDataAlert)
        p("09_screen_mirroring", "UX16", ScreenMirroringAlert, info = la(LiveActivityKind.SCREEN_MIRRORING_ALERT, "Screen Mirroring", "Living Room TV"))
        p("09_satellite", "UX16", SatelliteConnected); p("09_find_my", "UX16", LocatorAlert, info = la(LiveActivityKind.FIND_MY, "Keys", "Near you · 3 m"))
        p("09_nearbyshare_sending", "UX16", NearbyShareActivity, info = la(LiveActivityKind.AIR_DROP, "Sending 3 photos", "to Leo's Pixel", 0.42f))
        p("09_quick_controls", "C01", ActionControlExpanded); p("09_quick_controls_compact", "-", ActionControlCompact)
        // 10 Timer / stopwatch / alarm
        d("10_timer_compact_running", "VID02:20", TimerCompact) { BlurNotchPill(state = TimerCompact, timerLabel = "03:35", timerRunning = true) }
        d("10_timer_compact_paused", "UX16", TimerCompact) { BlurNotchPill(state = TimerCompact, timerLabel = "03:35", timerRunning = false) }
        d("10_timer_expanded_running", "REC T7", TimerExpanded) { BlurNotchPill(state = TimerExpanded, timerLabel = "03:35", timerRunning = true) }
        d("10_timer_expanded_paused", "REC T7", TimerExpanded) { BlurNotchPill(state = TimerExpanded, timerLabel = "03:35", timerRunning = false) }
        p("10_timer_image", "-", TimerImage)
        p("10_stopwatch_compact", "REC T5", TimerCompact, info = la(LiveActivityKind.STOPWATCH, "Stopwatch", expanded = false, chrono = true))
        p("10_stopwatch_expanded", "REC T5", TimerExpanded, info = la(LiveActivityKind.STOPWATCH, "Stopwatch", chrono = true))
        p("10_alarm_firing", "REC T10", TimerExpanded, info = la(LiveActivityKind.ALARM, "7:00 AM", "Alarm"))
        // 11 Split pairs
        p("11_split_timer_stopwatch", "REC S3", TimerCompact, info = la(LiveActivityKind.TIMER, "Timer", expanded = false, chrono = true, countDown = true), comp = LiveActivityKind.STOPWATCH)
        p("11_split_nav_music", "C08", NavigationCompact, info = nav(expanded = false), comp = null)
        p("11_split_call_timer", "C08", CallCompact, comp = LiveActivityKind.TIMER)
        p("11_split_recording_music", "C09", MusicCompact, comp = LiveActivityKind.SCREEN_RECORDING)
        // 12 Recording
        p("12_screen_rec_expanded", "REC T13", ScreenRecordingExpanded)
        p("12_voice_memo_compact", "REC T14", VoiceMemoCompact, info = la(LiveActivityKind.VOICE_MEMO, "Voice Memos", expanded = false, chrono = true))
        p("12_voice_memo_expanded", "REC T14", VoiceMemoExpanded, info = la(LiveActivityKind.VOICE_MEMO, "Voice Memos", chrono = true))
        // 13 Live activities
        val milestones = listOf("PACKED" to 0.15f, "OUT FOR DELIVERY" to 0.45f, "NEARBY" to 0.75f, "ARRIVING" to 0.9f,
            "DELIVERED" to 1f, "FAILED" to 0.6f, "CANCELED" to 0f)
        for ((b, pr) in milestones) {
            val label = b.lowercase().replace(' ', '_')
            p("13_delivery_${label}_expanded", "C09/C10", DeliveryExpanded, info = delivery(b, pr, b.lowercase().replaceFirstChar { it.uppercase() }))
        }
        p("13_delivery_compact", "C09", DeliveryCompact, info = delivery("OUT FOR DELIVERY", 0.45f, "Arrives in 12 min", expanded = false))
        p("13_flight_compact", "UX16", FlightCompact, info = flight(false)); p("13_flight_expanded", "UX16", FlightExpanded, info = flight())
        p("13_flight_tracker", "-", FlightTrackerExpanded, info = flight())
        p("13_sports_compact", "UX16", SportsCompact, info = sports(false)); p("13_sports_expanded", "UX16", SportsExpanded, info = sports())
        p("13_basketball_compact", "-", BasketballCompact, info = la(LiveActivityKind.SPORTS, "NBA", "Q3 · 4:12", expanded = false, primary = "LAL 88", secondaryMetric = "84 BOS", badge = "Q3 4:12"))
        p("13_basketball_expanded", "-", BasketballExpanded, info = la(LiveActivityKind.SPORTS, "NBA", "Q3 · 4:12", primary = "LAL 88", secondaryMetric = "84 BOS", badge = "Q3 4:12"))
        p("13_cricket_compact", "-", CricketCompact, info = la(LiveActivityKind.SPORTS, "IND v AUS", "IND 182/4 (32.1)", expanded = false, primary = "IND 182/4", secondaryMetric = "AUS 301", badge = "32.1 ov"))
        p("13_cricket_expanded", "-", CricketExpanded, info = la(LiveActivityKind.SPORTS, "IND v AUS", "IND 182/4 (32.1)", primary = "IND 182/4", secondaryMetric = "AUS 301", badge = "32.1 ov"))
        p("13_nav_compact", "UX16", NavigationCompact, info = nav(false)); p("13_nav_expanded", "UX16", NavigationExpanded, info = nav())
        p("13_nav_turn_now", "UX16", NavigationExpanded, info = nav(now = true))
        p("13_transit_alert", "UX16", TransitRouteAlert, info = la(LiveActivityKind.TRANSIT_ROUTE_ALERT, "Line 4 to Central", "Next stop: Market St"))
        p("13_transport", "-", TransportActivity, info = la(LiveActivityKind.TRANSIT_ROUTE_ALERT, "Line 4 to Central", "3 stops · 9 min", 0.3f))
        for (pr in listOf(0f, 0.42f, 1f)) p("13_download_${(pr * 100).toInt()}", "UX16", DownloadExpanded,
            info = la(LiveActivityKind.DOWNLOAD, "report.pdf", "${(pr * 100).toInt()}% · 2.4 MB/s", pr))
        for ((sub, id) in listOf("Running…" to "running", "Done" to "done", "Couldn't finish" to "failed"))
            p("13_shortcut_$id", "UX16", ShortcutExpanded, info = la(LiveActivityKind.SHORTCUT, "Good morning", sub))
        p("13_ask_ai", "-", ShortcutExpanded, info = la(LiveActivityKind.ASK_AI, "Summarise this page"))
        p("13_weather", "D-23", WeatherExpanded, info = la(LiveActivityKind.WEATHER, "29°", "Partly cloudy", entity = "Mumbai", secondary = "H 31° · L 26°"))
        p("13_standby", "D-23", StandByClockExpanded)
        // 14 Premium / promo
        d("14_premium_12h", "D-30", PremiumExpiryExpanded) { BlurNotchPill(state = PremiumExpiryExpanded, premiumHoursRemaining = 12) }
        d("14_premium_ended", "D-30", PremiumExpiryExpanded) { BlurNotchPill(state = PremiumExpiryExpanded, premiumHoursRemaining = 0) }
        p("14_pro_upsell", "D-30", SubscriptionPricing); p("14_welcome", "PR D", WelcomeExpanded)
        // Reference-only states kept until deleted (G13)

    }.let { base ->
        // Environment passes for every expanded case: 320 dp at 200 % font, and 430 dp RTL.
        base + base.filter { it.state != null && !it.state.isCompactPresentation() && it.state != Idle && it.state != Minimal && !it.id.startsWith("05_") && !it.id.startsWith("99_") }
            .flatMap { listOf(Case(it.id + "__320_2x", it.doc, it.state, 320, 2f, false, it.content), Case(it.id + "__430_rtl", it.doc, it.state, 430, 1f, true, it.content)) }
    }

    @Test fun renderCatalog() {
        val all = cases()
        val current = mutableStateOf(all.first())
        compose.setContent {
            val c = current.value
            val config = Configuration(LocalConfiguration.current).apply { screenWidthDp = c.width; screenHeightDp = 900; fontScale = c.font }
            CompositionLocalProvider(LocalConfiguration provides config, LocalDensity provides Density(1f, c.font),
                LocalReducedMotion provides true, LocalLayoutDirection provides if (c.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                AppTheme(darkTheme = true) {
                    Box(Modifier.requiredWidth(c.width.dp).background(Color(0xFF243044)).padding(vertical = 16.dp).testTag("fixture"),
                        contentAlignment = Alignment.TopCenter) { c.content() }
                }
            }
        }
        val folder = File(ctx.filesDir, "island-qa").apply { deleteRecursively(); mkdirs() }
        val failed = mutableListOf<String>()
        val csv = StringBuilder("case,doc,width,font,rtl,kind,label,left,top,right,bottom,shellL,shellT,shellR,shellB,radius,truncated\n")
        // Live tickers and pulses never go idle; drive the clock by hand.
        compose.mainClock.autoAdvance = false
        for (c in all) {
            android.util.Log.i("IslandCatalog", "case ${c.id}")
            compose.runOnUiThread { current.value = c }
            compose.mainClock.advanceTimeBy(1200)
            try {
            val surfaces = compose.onAllNodesWithTag("island_surface", useUnmergedTree = true).fetchSemanticsNodes()
            val shell = surfaces.firstOrNull()?.boundsInRoot
            val radius = if (c.state != null && shell != null) IslandFamilyGeometry.resolve(c.state, c.width.toFloat(), contentHeight = shell.height).radius
                .coerceAtMost(minOf(shell.height, shell.width) / 2f) else -1f
            val root = compose.onNodeWithTag("fixture", useUnmergedTree = true).fetchSemanticsNode()
            fun row(kind: String, label: String, n: SemanticsNode, truncated: Boolean = false) {
                val b = n.boundsInRoot
                if (b.width <= 0f || b.height <= 0f) return
                val s = shell
                csv.append(listOf(c.id, c.doc, c.width, c.font, c.rtl, kind, "\"${label.replace("\"", "'").take(40)}\"",
                    b.left, b.top, b.right, b.bottom, s?.left ?: -1, s?.top ?: -1, s?.right ?: -1, s?.bottom ?: -1, radius, truncated).joinToString(",")).append('\n')
            }
            surfaces.forEachIndexed { i, s -> row("shell", "surface$i", s) }
            descendants(root).forEach { n ->
                val text = n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
                if (text != null) {
                    val layouts = mutableListOf<TextLayoutResult>()
                    n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
                    row("text", text, n, layouts.any { l -> l.hasVisualOverflow || (0 until l.lineCount).any { l.isLineEllipsized(it) } })
                } else if (n.config.contains(SemanticsActions.OnClick)) {
                    row("control", n.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() ?: "control", n)
                }
            }
            File(folder, "case_${c.id}.png").outputStream().use {
                compose.onNodeWithTag("fixture").captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            } catch (t: Throwable) { android.util.Log.e("IslandCatalog", "case ${c.id} failed", t); failed += c.id }
            File(folder, "properties.csv").writeText(csv.toString())
        }
        File(folder, "failed.txt").writeText(failed.joinToString(","))
        android.util.Log.i("IslandCatalog", "rendered ${all.size} cases")
    }

    private fun descendants(node: SemanticsNode): List<SemanticsNode> = node.children.flatMap { listOf(it) + descendants(it) }
}
