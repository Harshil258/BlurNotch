package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.ui.components.IslandDemoState.*

// Exhaustive on purpose: a new IslandDemoState does not compile until it belongs to a style family.
val IslandDemoState.styleFamily: StyleFamily
    get() = when (this) {
        Idle, Minimal, IdleWidget, PrivacyDotCompact, StandByClockExpanded -> StyleFamily.IDLE
        MusicCompact, MusicExpanded -> StyleFamily.MUSIC
        CallCompact, CallExpanded, CallSummaryExpanded, VideoCallCallExpanded, SharedMediaCallExpanded,
        OngoingCallBanner, CallAvatars -> StyleFamily.CALLS
        NotificationCompact, NotificationStacked, NotificationWithMusicCompact, NotificationExpanded,
        NotificationImage -> StyleFamily.NOTIFICATIONS
        ChargingCompact, ChargingExpanded, LowBatteryCompact, LowBatteryExpanded -> StyleFamily.POWER
        BluetoothConnected, BluetoothConnecting, EarbudsConnected, HotspotCompact, AirplaneAlert,
        MobileDataAlert, SatelliteConnected, ScreenMirroringAlert, NearbyShareActivity, MovedToPhone -> StyleFamily.CONNECTIVITY
        TimerCompact, TimerExpanded, TimerImage, StopwatchCompact, StopwatchExpanded -> StyleFamily.TIMERS
        DeliveryCompact, DeliveryExpanded, FlightCompact, FlightExpanded, FlightTrackerExpanded, SportsCompact,
        SportsExpanded, BasketballCompact, BasketballExpanded, CricketCompact, CricketExpanded, NavigationCompact,
        NavigationExpanded, TransportActivity, TransitRouteAlert, DownloadCompact, DownloadExpanded, TransferExpanded,
        VoiceMemoCompact, VoiceMemoExpanded, ScreenRecordingCompact, ScreenRecordingExpanded, RecordingSavedExpanded,
        WeatherExpanded -> StyleFamily.LIVE
        SilentModeCompact, SilentModeExpanded, RingerModeExpanded, VibrateModeCompact, SilentModeLarge,
        NormalModeLarge, VibrateModeLarge, NormalModeCompact, RingerVolumeCompact, MediaVolumeCompact,
        FaceUnlockCompact, FaceCheckPill, FingerprintUnlockCompact, FlashlightCompact, FlashlightExpanded,
        FocusModeExpanded, LocatorAlert -> StyleFamily.HUDS
        ActionControlCompact, ActionControlExpanded, PremiumExpiryExpanded, WelcomeExpanded, SubscriptionPricing,
        ShortcutExpanded, SystemEventAlert -> StyleFamily.SYSTEM
    }
