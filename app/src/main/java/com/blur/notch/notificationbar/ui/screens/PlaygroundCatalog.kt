package com.blur.notch.notificationbar.ui.screens

import androidx.annotation.StringRes
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.IslandDemoState

/** [label] and [category] are stable ids (state keys, comparisons); [title]/[headline]/[detail] are what the user sees. */
data class PlaygroundStateItem(
    val label: String,
    @StringRes val title: Int,
    @StringRes val headline: Int,
    @StringRes val detail: Int,
    val supportsExpand: Boolean,
    val compactState: IslandDemoState,
    val expandedState: IslandDemoState,
    val category: String = "System",
    val referenceLayout: String = ""
)

fun PlaygroundStateItem.experienceCategory(): String = category

/** Display name for a catalog category id (see [PlaygroundStateItem.category]). */
@StringRes
fun categoryLabelRes(category: String): Int = when (category) {
    "Media" -> R.string.w4h_cat_media
    "Calls" -> R.string.w4h_cat_calls
    "Alerts" -> R.string.w4h_cat_alerts
    "Live" -> R.string.w4h_cat_live
    "Capture" -> R.string.w4h_cat_capture
    "Controls" -> R.string.w4h_cat_controls
    "Standby" -> R.string.w4h_cat_standby
    "Sports" -> R.string.w4h_cat_sports
    else -> R.string.w4h_cat_system
}

val defaultPlaygroundCatalog: List<PlaygroundStateItem> = listOf(
    // ==========================================
    // 1. MEDIA (relSmallMusicLayout & layout_notch_big_music)
    // ==========================================
    PlaygroundStateItem(
        label = "Music",
        title = R.string.w4h_scn_music,
        headline = R.string.w4h_scn_music_headline,
        detail = R.string.w4h_scn_music_detail,
        supportsExpand = true,
        compactState = IslandDemoState.MusicCompact,
        expandedState = IslandDemoState.MusicExpanded,
        category = "Media",
        referenceLayout = "layout_notch_big_music"
    ),
    PlaygroundStateItem(
        label = "Music (Paused)",
        title = R.string.w4h_scn_music_paused,
        headline = R.string.w4h_scn_music_paused_headline,
        detail = R.string.w4h_scn_music_paused_detail,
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
        title = R.string.w4h_scn_incoming_call_system,
        headline = R.string.w4h_scn_incoming_call_system_headline,
        detail = R.string.w4h_scn_incoming_call_system_detail,
        supportsExpand = true,
        compactState = IslandDemoState.CallCompact,
        expandedState = IslandDemoState.CallExpanded,
        category = "Calls",
        referenceLayout = "layout_notch_big_incoming_system_call"
    ),
    PlaygroundStateItem(
        label = "Incoming Call (WhatsApp)",
        title = R.string.w4h_scn_incoming_call_whatsapp,
        headline = R.string.w4h_scn_incoming_call_whatsapp_headline,
        detail = R.string.w4h_scn_incoming_call_whatsapp_detail,
        supportsExpand = true,
        compactState = IslandDemoState.CallAvatars,
        expandedState = IslandDemoState.CallExpanded,
        category = "Calls",
        referenceLayout = "layout_notch_big_incoming_other_call"
    ),
    PlaygroundStateItem(
        label = "Active Call (System)",
        title = R.string.w4h_scn_active_call_system,
        headline = R.string.w4h_scn_active_call_system_headline,
        detail = R.string.w4h_scn_active_call_system_detail,
        supportsExpand = true,
        compactState = IslandDemoState.OngoingCallBanner,
        expandedState = IslandDemoState.VideoCallCallExpanded,
        category = "Calls",
        referenceLayout = "layout_notch_big_ongoing_system_call"
    ),
    PlaygroundStateItem(
        label = "Call Summary",
        title = R.string.w4h_scn_call_summary,
        headline = R.string.w4h_scn_call_summary_headline,
        detail = R.string.w4h_scn_call_summary_detail,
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
        title = R.string.w4h_scn_single_notification,
        headline = R.string.w4h_scn_single_notification_headline,
        detail = R.string.w4h_scn_single_notification_detail,
        supportsExpand = true,
        compactState = IslandDemoState.NotificationCompact,
        expandedState = IslandDemoState.NotificationExpanded,
        category = "Alerts",
        referenceLayout = "layout_notch_big_single_notification"
    ),
    PlaygroundStateItem(
        label = "Stacked Notifications",
        title = R.string.w4h_scn_stacked_notifications,
        headline = R.string.w4h_scn_stacked_notifications_headline,
        detail = R.string.w4h_scn_stacked_notifications_detail,
        supportsExpand = true,
        compactState = IslandDemoState.NotificationStacked,
        expandedState = IslandDemoState.NotificationExpanded,
        category = "Alerts",
        referenceLayout = "relSmallDummyNotifLayout"
    ),
    PlaygroundStateItem(
        label = "Multi-Notification Carousel",
        title = R.string.w4h_scn_multi_notification_carousel,
        headline = R.string.w4h_scn_multi_notification_carousel_headline,
        detail = R.string.w4h_scn_multi_notification_carousel_detail,
        supportsExpand = true,
        compactState = IslandDemoState.NotificationStacked,
        expandedState = IslandDemoState.NotificationImage,
        category = "Alerts",
        referenceLayout = "layout_notch_big_multi_notification"
    ),
    PlaygroundStateItem(
        label = "Alerts + Music Coexistence",
        title = R.string.w4h_scn_alerts_music_coexistence,
        headline = R.string.w4h_scn_alerts_music_coexistence_headline,
        detail = R.string.w4h_scn_alerts_music_coexistence_detail,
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
        title = R.string.w4h_scn_battery_charging,
        headline = R.string.w4h_scn_battery_charging_headline,
        detail = R.string.w4h_scn_battery_charging_detail,
        supportsExpand = true,
        compactState = IslandDemoState.ChargingCompact,
        expandedState = IslandDemoState.ChargingExpanded,
        category = "System",
        referenceLayout = "layout_notch_big_charging"
    ),
    PlaygroundStateItem(
        label = "Low Battery Alert",
        title = R.string.w4h_scn_low_battery_alert,
        headline = R.string.w4h_scn_low_battery_alert_headline,
        detail = R.string.w4h_scn_low_battery_alert_detail,
        supportsExpand = true,
        compactState = IslandDemoState.LowBatteryCompact,
        expandedState = IslandDemoState.LowBatteryExpanded,
        category = "System",
        referenceLayout = "relSmallBatteryLowLayout"
    ),
    PlaygroundStateItem(
        label = "Bluetooth Connected",
        title = R.string.w4h_scn_bluetooth_connected,
        headline = R.string.w4h_scn_bluetooth_connected_headline,
        detail = R.string.w4h_scn_bluetooth_connected_detail,
        supportsExpand = true,
        compactState = IslandDemoState.BluetoothConnected,
        expandedState = IslandDemoState.EarbudsConnected,
        category = "System",
        referenceLayout = "layout_notch_big_bluetooth"
    ),
    PlaygroundStateItem(
        label = "Ringer Mode Alert",
        title = R.string.w4h_scn_ringer_mode_alert,
        headline = R.string.w4h_scn_ringer_mode_alert_headline,
        detail = R.string.w4h_scn_ringer_mode_alert_detail,
        supportsExpand = true,
        compactState = IslandDemoState.SilentModeCompact,
        expandedState = IslandDemoState.RingerModeExpanded,
        category = "System",
        referenceLayout = "layout_notch_big_volume_alert"
    ),
    PlaygroundStateItem(
        label = "Pro Expiry Alert",
        title = R.string.w4h_scn_pro_expiry_alert,
        headline = R.string.w4h_scn_pro_expiry_alert_headline,
        detail = R.string.w4h_scn_pro_expiry_alert_detail,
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
        title = R.string.w4h_scn_countdown_timer,
        headline = R.string.w4h_scn_countdown_timer_headline,
        detail = R.string.w4h_scn_countdown_timer_detail,
        supportsExpand = true,
        compactState = IslandDemoState.TimerCompact,
        expandedState = IslandDemoState.TimerExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_timer"
    ),
    PlaygroundStateItem(
        label = "Active Stopwatch",
        title = R.string.w4h_scn_active_stopwatch,
        headline = R.string.w4h_scn_active_stopwatch_headline,
        detail = R.string.w4h_scn_active_stopwatch_detail,
        supportsExpand = true,
        compactState = IslandDemoState.StopwatchCompact,
        expandedState = IslandDemoState.StopwatchExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_stopwatch"
    ),
    PlaygroundStateItem(
        label = "Alarm",
        title = R.string.w4h_scn_alarm,
        headline = R.string.w4h_scn_alarm_headline,
        detail = R.string.w4h_scn_alarm_detail,
        supportsExpand = true,
        compactState = IslandDemoState.TimerCompact,
        expandedState = IslandDemoState.TimerExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_alarm"
    ),
    PlaygroundStateItem(
        label = "Live Delivery (Blinkit)",
        title = R.string.w4h_scn_live_delivery_blinkit,
        headline = R.string.w4h_scn_live_delivery_blinkit_headline,
        detail = R.string.w4h_scn_live_delivery_blinkit_detail,
        supportsExpand = true,
        compactState = IslandDemoState.DeliveryCompact,
        expandedState = IslandDemoState.DeliveryExpanded,
        category = "Live",
        referenceLayout = "layout_notch_big_blink_it_delivery"
    ),
    PlaygroundStateItem(
        label = "Turn-by-Turn Navigation",
        title = R.string.w4h_scn_turn_by_turn_navigation,
        headline = R.string.w4h_scn_turn_by_turn_navigation_headline,
        detail = R.string.w4h_scn_turn_by_turn_navigation_detail,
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
        title = R.string.w4h_scn_voice_recording,
        headline = R.string.w4h_scn_voice_recording_headline,
        detail = R.string.w4h_scn_voice_recording_detail,
        supportsExpand = true,
        compactState = IslandDemoState.VoiceMemoCompact,
        expandedState = IslandDemoState.VoiceMemoExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_voice_recording"
    ),
    PlaygroundStateItem(
        label = "Screen Recording",
        title = R.string.w4h_scn_screen_recording,
        headline = R.string.w4h_scn_screen_recording_headline,
        detail = R.string.w4h_scn_screen_recording_detail,
        supportsExpand = true,
        compactState = IslandDemoState.ScreenRecordingCompact,
        expandedState = IslandDemoState.ScreenRecordingExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_screen_recording"
    ),
    PlaygroundStateItem(
        label = "Download Progress",
        title = R.string.w4h_scn_download_progress,
        headline = R.string.w4h_scn_download_progress_headline,
        detail = R.string.w4h_scn_download_progress_detail,
        supportsExpand = true,
        compactState = IslandDemoState.DownloadCompact,
        expandedState = IslandDemoState.DownloadExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_download"
    ),
    PlaygroundStateItem(
        label = "Quick Controls",
        title = R.string.w4h_scn_quick_controls,
        headline = R.string.w4h_scn_quick_controls_headline,
        detail = R.string.w4h_scn_quick_controls_detail,
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.ActionControlExpanded,
        category = "Controls",
        referenceLayout = "layout_notch_big_expanded"
    ),
    PlaygroundStateItem(
        label = "Ask AI",
        title = R.string.w4h_scn_ask_ai,
        headline = R.string.w4h_scn_ask_ai_headline,
        detail = R.string.w4h_scn_ask_ai_detail,
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.ShortcutExpanded,
        category = "Controls",
        referenceLayout = "layout_notch_big_ask_ai"
    ),
    PlaygroundStateItem(
        label = "Flashlight HUD",
        title = R.string.w4h_scn_flashlight_hud,
        headline = R.string.w4h_scn_flashlight_hud_headline,
        detail = R.string.w4h_scn_flashlight_hud_detail,
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.FocusModeExpanded,
        category = "Capture",
        referenceLayout = "layout_notch_big_flash"
    ),
    PlaygroundStateItem(
        label = "NearbyShare Activity",
        title = R.string.w4h_scn_nearbyshare_activity,
        headline = R.string.w4h_scn_nearbyshare_activity_headline,
        detail = R.string.w4h_scn_nearbyshare_activity_detail,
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
        title = R.string.w4h_scn_live_weather,
        headline = R.string.w4h_scn_live_weather_headline,
        detail = R.string.w4h_scn_live_weather_detail,
        supportsExpand = true,
        compactState = IslandDemoState.Idle,
        expandedState = IslandDemoState.WeatherExpanded,
        category = "Standby",
        referenceLayout = "layout_notch_big_weather"
    ),
    PlaygroundStateItem(
        label = "Standby Digital Clock",
        title = R.string.w4h_scn_standby_digital_clock,
        headline = R.string.w4h_scn_standby_digital_clock_headline,
        detail = R.string.w4h_scn_standby_digital_clock_detail,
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
        title = R.string.w4h_scn_football_match,
        headline = R.string.w4h_scn_football_match_headline,
        detail = R.string.w4h_scn_football_match_detail,
        supportsExpand = true,
        compactState = IslandDemoState.SportsCompact,
        expandedState = IslandDemoState.SportsExpanded,
        category = "Sports",
        referenceLayout = "layout_notch_big_foot_ball"
    ),
    PlaygroundStateItem(
        label = "Basketball Game",
        title = R.string.w4h_scn_basketball_game,
        headline = R.string.w4h_scn_basketball_game_headline,
        detail = R.string.w4h_scn_basketball_game_detail,
        supportsExpand = true,
        compactState = IslandDemoState.BasketballCompact,
        expandedState = IslandDemoState.BasketballExpanded,
        category = "Sports",
        referenceLayout = "layout_notch_big_basket_ball"
    ),
    PlaygroundStateItem(
        label = "Cricket Match",
        title = R.string.w4h_scn_cricket_match,
        headline = R.string.w4h_scn_cricket_match_headline,
        detail = R.string.w4h_scn_cricket_match_detail,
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
        title = R.string.w4h_scn_minimal_idle_cutout,
        headline = R.string.w4h_scn_minimal_idle_cutout_headline,
        detail = R.string.w4h_scn_minimal_idle_cutout_detail,
        supportsExpand = false,
        compactState = IslandDemoState.Minimal,
        expandedState = IslandDemoState.Minimal,
        category = "System",
        referenceLayout = "layout_floating_small_empty"
    )
)
