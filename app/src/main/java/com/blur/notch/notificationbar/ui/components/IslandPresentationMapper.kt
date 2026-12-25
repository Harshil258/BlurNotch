package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.IslandState

/** User "Low battery threshold"; the battery receiver keeps it in sync with preferences. */
object LowBatteryThreshold {
    const val DEFAULT = 20
    @Volatile var percent = DEFAULT
        private set

    fun update(value: Int) { percent = value.coerceIn(5, 50) }
}

/** Shared presentation mapping used by the real service and debug fixtures. */
fun resolveOverlayDemoState(state: IslandState, unseenCount: Int = 0): IslandDemoState {
        return when (state) {
            is IslandState.Hidden -> IslandDemoState.Idle
            is IslandState.Minimal -> IslandDemoState.Minimal
            is IslandState.Music -> if (state.isExpanded) IslandDemoState.MusicExpanded else IslandDemoState.MusicCompact
            is IslandState.OngoingCall -> if (state.isExpanded) IslandDemoState.CallExpanded else IslandDemoState.CallCompact
            is IslandState.CallSummary -> IslandDemoState.CallSummaryExpanded
            is IslandState.IncomingCall -> IslandDemoState.CallAvatars
            is IslandState.Notification -> when {
                state.isExpanded -> IslandDemoState.NotificationExpanded
                state.notifications.size > 1 -> IslandDemoState.NotificationStacked
                state.notifications.isNotEmpty() -> IslandDemoState.NotificationCompact
                else -> IslandDemoState.Idle
            }
            is IslandState.NotificationWithMusic -> IslandDemoState.NotificationWithMusicCompact
            is IslandState.Charging -> if (!state.pluggedIn && state.batteryPercent <= LowBatteryThreshold.percent) IslandDemoState.LowBatteryCompact else IslandDemoState.ChargingCompact
            // System ringer change = system normal-size alert pill; user toggle (isExpanded) = large alert.
            is IslandState.RingerMode -> if (state.isExpanded) IslandDemoState.RingerModeExpanded else if (state.large) when (state.mode) {
                com.blur.notch.notificationbar.data.model.RingerModeType.SILENT -> IslandDemoState.SilentModeLarge
                com.blur.notch.notificationbar.data.model.RingerModeType.VIBRATE -> IslandDemoState.VibrateModeLarge
                com.blur.notch.notificationbar.data.model.RingerModeType.NORMAL -> IslandDemoState.NormalModeLarge
            } else when (state.mode) {
                com.blur.notch.notificationbar.data.model.RingerModeType.SILENT -> IslandDemoState.SilentModeCompact
                com.blur.notch.notificationbar.data.model.RingerModeType.VIBRATE -> IslandDemoState.VibrateModeCompact
                com.blur.notch.notificationbar.data.model.RingerModeType.NORMAL -> IslandDemoState.NormalModeCompact
            }
            is IslandState.RingerVolume -> IslandDemoState.RingerVolumeCompact
            is IslandState.MediaVolume -> IslandDemoState.MediaVolumeCompact
            is IslandState.BluetoothDevice -> if (state.isConnecting) {
                IslandDemoState.BluetoothConnecting
            } else {
                IslandDemoState.BluetoothConnected
            }
            is IslandState.ActionControl -> IslandDemoState.ActionControlExpanded
            is IslandState.PremiumExpiry -> IslandDemoState.PremiumExpiryExpanded
            is IslandState.Welcome -> IslandDemoState.WelcomeExpanded
            is IslandState.LiveActivity -> state.activity.toDemoState()
        }
    }

private fun com.blur.notch.notificationbar.data.model.LiveActivityInfo.toDemoState(): IslandDemoState {
        return when (kind) {
            com.blur.notch.notificationbar.data.model.LiveActivityKind.TIMER -> if (isExpanded) IslandDemoState.TimerExpanded else IslandDemoState.TimerCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.DELIVERY,
            com.blur.notch.notificationbar.data.model.LiveActivityKind.RIDE -> if (isExpanded) IslandDemoState.DeliveryExpanded else IslandDemoState.DeliveryCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.FLIGHT -> if (isExpanded) IslandDemoState.FlightExpanded else IslandDemoState.FlightCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.SPORTS -> when {
                sourceStyle == "cricket" && isExpanded -> IslandDemoState.CricketExpanded
                sourceStyle == "cricket" -> IslandDemoState.CricketCompact
                sourceStyle == "basketball" && isExpanded -> IslandDemoState.BasketballExpanded
                sourceStyle == "basketball" -> IslandDemoState.BasketballCompact
                isExpanded -> IslandDemoState.SportsExpanded
                else -> IslandDemoState.SportsCompact
            }
            com.blur.notch.notificationbar.data.model.LiveActivityKind.NAVIGATION -> if (isExpanded) IslandDemoState.NavigationExpanded else IslandDemoState.NavigationCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.VOICE_MEMO -> if (isExpanded) IslandDemoState.VoiceMemoExpanded else IslandDemoState.VoiceMemoCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.SCREEN_RECORDING ->
                if (sourceStyle == com.blur.notch.notificationbar.data.liveactivity.NotificationLiveActivityMapper.RECORDING_SAVED_STYLE) IslandDemoState.RecordingSavedExpanded
                else if (isExpanded) IslandDemoState.ScreenRecordingExpanded else IslandDemoState.ScreenRecordingCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.SHORTCUT -> if (isExpanded) IslandDemoState.ShortcutExpanded else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.FOCUS_MODE -> if (isExpanded) IslandDemoState.FocusModeExpanded else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.AIR_DROP -> if (isExpanded) IslandDemoState.NearbyShareActivity else IslandDemoState.DownloadCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.EARBUDS -> if (isExpanded) IslandDemoState.EarbudsConnected else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.SATELLITE -> if (isExpanded) IslandDemoState.SatelliteConnected else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.FIND_MY -> if (isExpanded) IslandDemoState.LocatorAlert else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.MOVED_TO_PHONE -> if (isExpanded) IslandDemoState.MovedToPhone else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.AIRPLANE_ALERT -> if (isExpanded) IslandDemoState.AirplaneAlert else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.SCREEN_MIRRORING_ALERT -> if (isExpanded) IslandDemoState.ScreenMirroringAlert else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.MOBILE_DATA_ALERT -> if (isExpanded) IslandDemoState.MobileDataAlert else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.TRANSIT_ROUTE_ALERT -> if (isExpanded) IslandDemoState.TransitRouteAlert else IslandDemoState.NavigationCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.DOWNLOAD -> if (!isExpanded) IslandDemoState.DownloadCompact
                else if (com.blur.notch.notificationbar.ui.island.system.isTransferStyle(sourceStyle)) IslandDemoState.TransferExpanded
                else IslandDemoState.DownloadExpanded
            com.blur.notch.notificationbar.data.model.LiveActivityKind.ALARM -> if (isExpanded) IslandDemoState.TimerExpanded else IslandDemoState.TimerCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.STOPWATCH -> if (isExpanded) IslandDemoState.StopwatchExpanded else IslandDemoState.StopwatchCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.WEATHER -> if (isExpanded) IslandDemoState.WeatherExpanded else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.HOTSPOT -> IslandDemoState.HotspotCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.FLASHLIGHT -> if (isExpanded) IslandDemoState.FlashlightExpanded else IslandDemoState.FlashlightCompact
            // system unlock is a compact confirmation, never an expanded card (v5 0.5 s).
            com.blur.notch.notificationbar.data.model.LiveActivityKind.FACE_UNLOCK ->
                if (sourceStyle == com.blur.notch.notificationbar.ui.island.system.FINGERPRINT_UNLOCK_STYLE) IslandDemoState.FingerprintUnlockCompact
                else IslandDemoState.FaceUnlockCompact
            com.blur.notch.notificationbar.data.model.LiveActivityKind.ASK_AI -> if (isExpanded) IslandDemoState.ShortcutExpanded else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.VOLUME_ALERT -> if (isExpanded) IslandDemoState.RingerModeExpanded else IslandDemoState.Idle
            com.blur.notch.notificationbar.data.model.LiveActivityKind.SYSTEM_EVENT -> if (isExpanded) IslandDemoState.SystemEventAlert else IslandDemoState.Idle
            // Tap on the dot opens "Camera / Microphone  In use" on the same one-row alert.
            com.blur.notch.notificationbar.data.model.LiveActivityKind.PRIVACY_INDICATOR -> if (isExpanded) IslandDemoState.SystemEventAlert else IslandDemoState.PrivacyDotCompact
            // Generic Live Update rides the download recipe; BlurNotchPill swaps in the app icon + shortCriticalText.
            com.blur.notch.notificationbar.data.model.LiveActivityKind.LIVE_UPDATE -> if (isExpanded) IslandDemoState.DownloadExpanded else IslandDemoState.DownloadCompact
        }
    }

