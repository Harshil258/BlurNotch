package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.components.IslandDemoState

data class PlaygroundStateItem(
    val label: String,
    val headline: String,
    val detail: String,
    val supportsExpand: Boolean,
    val compactState: IslandDemoState,
    val expandedState: IslandDemoState,
    val category: String = "System",
    val referenceLayout: String = ""
)

fun PlaygroundStateItem.experienceCategory(): String = category

val defaultPlaygroundCatalog: List<PlaygroundStateItem> = listOf(
    // ==========================================
    // 1. MEDIA (relSmallMusicLayout & layout_notch_big_music)
    // ==========================================
    PlaygroundStateItem(
        label = "Music",
        headline = "Now Playing",
        detail = "Anti-Hero · Taylor Swift · Equalizer & Transport Controls",
        supportsExpand = true,
        compactState = IslandDemoState.MusicCompact,
        expandedState = IslandDemoState.MusicExpanded,
        category = "Media",
        referenceLayout = "layout_notch_big_music"
    ),
    PlaygroundStateItem(
        label = "Music (Paused)",
        headline = "Media Paused",
        detail = "Playback stopped · Compact album art squircle",
        supportsExpand = true,
        compactState = IslandDemoState.MusicCompact,
        expandedState = IslandDemoState.MusicExpanded,
        category = "Media",
        referenceLayout = "relSmallMusicLayout"
    ),

    // ==========================================
    // 2. CALLS (System & VoIP Calls)
    // ==========================================
    PlaygroundStateItem(
        label = "Incoming Call (System)",
        headline = "Incoming Call",
        detail = "Jordan Lee · Mobile · Green accept & red decline",
        supportsExpand = true,
        compactState = IslandDemoState.CallCompact,
        expandedState = IslandDemoState.CallExpanded,
        category = "Calls",
        referenceLayout = "layout_notch_big_incoming_system_call"
    ),
    PlaygroundStateItem(
        label = "Incoming Call (WhatsApp)",
        headline = "WhatsApp Audio Call",
        detail = "Sarah Jenkins · WhatsApp Video/Audio badge",
        supportsExpand = true,
        compactState = IslandDemoState.CallAvatars,
        expandedState = IslandDemoState.CallExpanded,
        category = "Calls",
        referenceLayout = "layout_notch_big_incoming_other_call"
    ),
    PlaygroundStateItem(
        label = "Active Call (System)",
        headline = "Call in Progress",
        detail = "04:12 · Live duration timer & audio waveform",
        supportsExpand = true,
        compactState = IslandDemoState.OngoingCallBanner,
        expandedState = IslandDemoState.VideoCallCallExpanded,
        category = "Calls",
        referenceLayout = "layout_notch_big_ongoing_system_call"
    ),
    PlaygroundStateItem(
        label = "Call Summary",
        headline = "Call Ended",
        detail = "Summary card with Redial and Message shortcuts",
        supportsExpand = false,
        compactState = IslandDemoState.CallSummaryExpanded,
        expandedState = IslandDemoState.CallSummaryExpanded,
        category = "Calls",
        referenceLayout = "layout_notch_big_ongoing_system_call"
    ),

    // ==========================================
    // 3. NOTIFICATIONS (Single, Multi & Stacked)
    // ==========================================
    PlaygroundStateItem(
        label = "Single Notification",
        headline = "Messages · Now",
        detail = "Sarah Jenkins · Hey! Are we still meeting for lunch?",
        supportsExpand = true,
        compactState = IslandDemoState.NotificationCompact,
        expandedState = IslandDemoState.NotificationExpanded,
        category = "Alerts",
        referenceLayout = "layout_notch_big_single_notification"
    ),
    PlaygroundStateItem(
        label = "Stacked Notifications",
        headline = "3 Unread Messages",
        detail = "Queue indicator pill badge (+2) with quick actions",
        supportsExpand = true,
        compactState = IslandDemoState.NotificationStacked,
        expandedState = IslandDemoState.NotificationExpanded,
        category = "Alerts",
        referenceLayout = "relSmallDummyNotifLayout"
    ),
    PlaygroundStateItem(
        label = "Multi-Notification Carousel",
        headline = "Notification Pager",
        detail = "Paged notification cards with swipe and dismiss all",
        supportsExpand = true,
        compactState = IslandDemoState.NotificationStacked,
        expandedState = IslandDemoState.NotificationImage,
        category = "Alerts",
        referenceLayout = "layout_notch_big_multi_notification"
    ),
    PlaygroundStateItem(
        label = "Alerts + Music Coexistence",
        headline = "Split Companion Bubble",
        detail = "Track in main pill · Unread alert count in companion bubble",
        supportsExpand = true,
        compactState = IslandDemoState.NotificationWithMusicCompact,
        expandedState = IslandDemoState.NotificationExpanded,
        category = "Alerts",
        referenceLayout = "relSmallNotifLayout"
    ),

    // ==========================================
    // 4. HARDWARE & SYSTEM
    // ==========================================
    PlaygroundStateItem(
        label = "Battery Charging",
        headline = "Charging",
        detail = "85% · Green battery capsule (compact) / 30dp charging banner (expanded)",
        supportsExpand = true,
        compactState = IslandDemoState.ChargingCompact,
        expandedState = IslandDemoState.ChargingExpanded,
        category = "System",
        referenceLayout = "layout_notch_big_charging"
    ),
    PlaygroundStateItem(
        label = "Low Battery Alert",
        headline = "Low Battery",
        detail = "10% · Red battery banner with low-battery track (expanded)",
        supportsExpand = true,
        compactState = IslandDemoState.LowBatteryCompact,
        expandedState = IslandDemoState.LowBatteryExpanded,
        category = "System",
        referenceLayout = "relSmallBatteryLowLayout"
    ),
    PlaygroundStateItem(
        label = "Bluetooth Connected",
        headline = "Earbuds Connected",
        detail = "Left 85% · Right 90% · Case 100% battery rings",
        supportsExpand = true,
        compactState = IslandDemoState.BluetoothConnected,
        expandedState = IslandDemoState.EarbudsConnected,
        category = "System",
        referenceLayout = "layout_notch_big_bluetooth"
    ),
    PlaygroundStateItem(
        label = "Ringer Mode Alert",
        headline = "Silent / Vibrate / Ring",
        detail = "30dp Lottie banner: Silent (red), Vibrate (orange + shake), Ring (white + shake)",
        supportsExpand = true,
        compactState = IslandDemoState.SilentModeCompact,
        expandedState = IslandDemoState.RingerModeExpanded,
        category = "System",
        referenceLayout = "layout_notch_big_volume_alert"
    ),
    PlaygroundStateItem(
        label = "Pro Expiry Alert",
        headline = "Pro Access Expiring",
        detail = "12 hours remaining · Instant Keep Pro renewal",
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.PremiumExpiryExpanded,
        category = "System",
        referenceLayout = "layout_notch_big_expiry"
    ),

    // ==========================================
    // 5. LIVE ACTIVITIES
    // ==========================================
    PlaygroundStateItem(
        label = "Countdown Timer",
        headline = "Timer Active",
        detail = "04:59 remaining · Circular progress ring & Pause/Cancel",
        supportsExpand = true,
        compactState = IslandDemoState.TimerCompact,
        expandedState = IslandDemoState.TimerExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_timer"
    ),
    PlaygroundStateItem(
        label = "Active Stopwatch",
        headline = "Stopwatch Running",
        detail = "00:14.28 elapsed · Lap times & Start/Stop controls",
        supportsExpand = true,
        compactState = IslandDemoState.StopwatchCompact,
        expandedState = IslandDemoState.StopwatchExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_stopwatch"
    ),
    PlaygroundStateItem(
        label = "Alarm",
        headline = "Alarm Ringing",
        detail = "Wake Up · 7:00 AM · Snooze & dismiss controls",
        supportsExpand = true,
        compactState = IslandDemoState.TimerCompact,
        expandedState = IslandDemoState.TimerExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_alarm"
    ),
    PlaygroundStateItem(
        label = "Live Delivery (Blinkit)",
        headline = "Delivery in Progress",
        detail = "Blinkit · Arriving in 10 mins · Driver contact shortcut",
        supportsExpand = true,
        compactState = IslandDemoState.DeliveryCompact,
        expandedState = IslandDemoState.DeliveryExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_blink_it_delivery"
    ),
    PlaygroundStateItem(
        label = "Turn-by-Turn Navigation",
        headline = "Turn Right on Grand Ave",
        detail = "In 200 m · Cyan navigation arrow & ETA 12:45 PM",
        supportsExpand = true,
        compactState = IslandDemoState.NavigationCompact,
        expandedState = IslandDemoState.NavigationExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_map"
    ),

    // ==========================================
    // 6. CAPTURE & UTILITIES
    // ==========================================
    PlaygroundStateItem(
        label = "Voice Recording",
        headline = "Voice Memo Active",
        detail = "Red recording dot · Live mic waveform & stop button",
        supportsExpand = true,
        compactState = IslandDemoState.VoiceMemoCompact,
        expandedState = IslandDemoState.VoiceMemoExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_voice_recording"
    ),
    PlaygroundStateItem(
        label = "Screen Recording",
        headline = "Screen Recording",
        detail = "Live recording timer & instantaneous stop button",
        supportsExpand = true,
        compactState = IslandDemoState.ScreenRecordingCompact,
        expandedState = IslandDemoState.ScreenRecordingExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_screen_recording"
    ),
    PlaygroundStateItem(
        label = "Download Progress",
        headline = "Firmware Download",
        detail = "64% completed · 2.4 MB/s transfer speed",
        supportsExpand = true,
        compactState = IslandDemoState.DownloadCompact,
        expandedState = IslandDemoState.DownloadExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_download"
    ),
    PlaygroundStateItem(
        label = "Quick Controls",
        headline = "Action Control Center",
        detail = "Wi-Fi, Bluetooth, Torch, Camera & Custom Shortcuts",
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.ActionControlExpanded,
        category = "Controls",
        referenceLayout = "layout_notch_big_expanded"
    ),
    PlaygroundStateItem(
        label = "Ask AI",
        headline = "AI Assistant",
        detail = "Instant prompt assistant in notch · Dictate & Send",
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.ShortcutExpanded,
        category = "Controls",
        referenceLayout = "layout_notch_big_ask_ai"
    ),
    PlaygroundStateItem(
        label = "Flashlight HUD",
        headline = "Torch Active",
        detail = "Quick flashlight toggle in the notch",
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.FocusModeExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_flash"
    ),
    PlaygroundStateItem(
        label = "NearbyShare Activity",
        headline = "NearbyShare Receiving",
        detail = "3 Photos · Receiving transfer in progress",
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.NearbyShareActivity,
        category = "Capture",
        referenceLayout = "layout_notch_big_single_notification"
    ),

    // ==========================================
    // 7. WEATHER & STANDBY
    // ==========================================
    PlaygroundStateItem(
        label = "Live Weather",
        headline = "Surat · 32° Sunny",
        detail = "H:36°  L:24° · 6-Hour hourly forecast strip",
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.WeatherExpanded,
        category = "Standby",
        referenceLayout = "layout_notch_big_weather"
    ),
    PlaygroundStateItem(
        label = "Standby Digital Clock",
        headline = "OLED Night Clock",
        detail = "07:35 · Monday, Nov 14 · Large glowing digits",
        supportsExpand = true,
        compactState = IslandDemoState.Minimal,
        expandedState = IslandDemoState.StandByClockExpanded,
        category = "Standby",
        referenceLayout = "layout_notch_big_stand_by_digital_clock"
    ),

    // ==========================================
    // 8. Reference sports scoreboards
    // ==========================================
    PlaygroundStateItem(
        label = "Football Match",
        headline = "Champions League Live",
        detail = "RMA 2 - 1 MCI · 78' match clock & club badges",
        supportsExpand = true,
        compactState = IslandDemoState.SportsCompact,
        expandedState = IslandDemoState.SportsExpanded,
        category = "Sports",
        referenceLayout = "layout_notch_big_foot_ball"
    ),
    PlaygroundStateItem(
        label = "Basketball Game",
        headline = "NBA Live",
        detail = "LAL 104 - 98 GSW · Q4 live game clock",
        supportsExpand = true,
        compactState = IslandDemoState.BasketballCompact,
        expandedState = IslandDemoState.BasketballExpanded,
        category = "Sports",
        referenceLayout = "layout_notch_big_basket_ball"
    ),
    PlaygroundStateItem(
        label = "Cricket Match",
        headline = "India vs Australia",
        detail = "Live score and overs are populated from the selected source notification",
        supportsExpand = true,
        compactState = IslandDemoState.CricketCompact,
        expandedState = IslandDemoState.CricketExpanded,
        category = "Sports",
        referenceLayout = "layout_notch_big_cric_score"
    ),

    // ==========================================
    // 9. MINIMAL & SILHOUETTE
    // ==========================================
    PlaygroundStateItem(
        label = "Minimal / Idle Cutout",
        headline = "Minimal Silhouette",
        detail = "Pure solid black hardware-hugging island capsule",
        supportsExpand = false,
        compactState = IslandDemoState.Minimal,
        expandedState = IslandDemoState.Minimal,
        category = "System",
        referenceLayout = "layout_floating_small_empty"
    )
)
