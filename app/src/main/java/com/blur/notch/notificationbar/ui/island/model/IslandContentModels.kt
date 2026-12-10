package com.blur.notch.notificationbar.ui.island.model

import androidx.compose.runtime.Immutable

@Immutable
data class CompactCallModel(
    val callerName: String = "Call",
    val callerSubtitle: String = "Mobile",
    val appName: String = "Phone",
    val isIncoming: Boolean = true,
    val isVoip: Boolean = false,
    val durationSeconds: Long = 0L,
    val initials: String = "JA"
)

@Immutable
data class CompactMusicModel(
    val title: String = "Anti-Hero",
    val artist: String = "Taylor Swift",
    val isPlaying: Boolean = true,
    val progress: Float = 0.45f,
    val albumArtUri: String? = null
)

@Immutable
data class CompactNotificationModel(
    val appName: String = "Messages",
    val title: String = "Sarah Jenkins",
    val message: String = "Hey! Are we still meeting for lunch today?",
    val count: Int = 1,
    val timeLabel: String = "Now",
    val packageName: String = ""
)

@Immutable
data class CompactSystemModel(
    val batteryPercent: Int = 85,
    val isCharging: Boolean = true,
    val isFastCharging: Boolean = true,
    val isLowBattery: Boolean = false,
    val bluetoothDeviceName: String = "Earbuds",
    val bluetoothBattery: Int = 90,
    val volumeLevel: Float = 0.75f,
    val ringerModeName: String = "Silent", // Silent, Vibrate, Ring
    val isTorchOn: Boolean = true,
    val isHotspotActive: Boolean = true,
    val hotspotClients: Int = 2
)

@Immutable
data class CompactLiveActivityModel(
    val deliveryEtaMinutes: Int = 12,
    val deliveryVendor: String = "Blinkit",
    val navDistance: String = "200 m",
    val downloadPercent: Int = 64
)

@Immutable
data class CompactSportsModel(
    val team1Code: String = "RMA",
    val team1Score: Int = 2,
    val team2Code: String = "MCI",
    val team2Score: Int = 1,
    val matchPeriod: String = "78'",
    val sportName: String = "Football" // Football, Basketball, Baseball, Hockey
)

@Immutable
data class WeatherHourlyItem(
    val time: String,
    val temp: String,
    val condition: String
)

@Immutable
data class CompactWeatherModel(
    val city: String = "Surat",
    val temp: String = "32°",
    val condition: String = "Sunny",
    val highLow: String = "H:36°  L:24°",
    val hourly: List<WeatherHourlyItem> = listOf(
        WeatherHourlyItem("12 PM", "32°", "Sunny"),
        WeatherHourlyItem("1 PM", "33°", "Sunny"),
        WeatherHourlyItem("2 PM", "34°", "Partly Cloudy"),
        WeatherHourlyItem("3 PM", "33°", "Cloudy"),
        WeatherHourlyItem("4 PM", "31°", "Rain"),
        WeatherHourlyItem("5 PM", "29°", "Rain")
    )
)
