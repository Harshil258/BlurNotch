package com.blur.notch.notificationbar.data.model

import androidx.compose.runtime.Immutable

/** Reference-backed activity families supported by the island coordinator. */
enum class LiveActivityKind {
    TIMER,
    DELIVERY,
    /** D-109: taxi / ride-hailing trip (Uber, Ola, Lyft...), separate from food and parcel delivery. */
    RIDE,
    FLIGHT,
    SPORTS,
    NAVIGATION,
    VOICE_MEMO,
    SCREEN_RECORDING,
    SHORTCUT,
    FOCUS_MODE,
    AIR_DROP,
    EARBUDS,
    SATELLITE,
    FIND_MY,
    MOVED_TO_PHONE,
    AIRPLANE_ALERT,
    SCREEN_MIRRORING_ALERT,
    MOBILE_DATA_ALERT,
    TRANSIT_ROUTE_ALERT,
    DOWNLOAD,
    ALARM,
    STOPWATCH,
    WEATHER,
    FLASHLIGHT,
    HOTSPOT,
    FACE_UNLOCK,
    ASK_AI,
    VOLUME_ALERT,
    /** Wi-Fi, VPN, USB, wired headphones, battery saver; the SystemEventType name is in sourceStyle. */
    SYSTEM_EVENT,
    /** Camera / mic in use by another app (D-38); CAMERA or MICROPHONE in sourceStyle. */
    PRIVACY_INDICATOR,
    /** Android 16 promoted ongoing notification (Live Update) that no specific family claims. */
    LIVE_UPDATE
}

/** Higher values win when several live sources are active at once. */
internal val LiveActivityKind.displayPriority: Int
    get() = when (this) {
        LiveActivityKind.ALARM -> 105
        LiveActivityKind.NAVIGATION,
        LiveActivityKind.SATELLITE -> 100
        LiveActivityKind.VOICE_MEMO,
        LiveActivityKind.SCREEN_RECORDING,
        LiveActivityKind.SCREEN_MIRRORING_ALERT -> 95
        LiveActivityKind.TIMER,
        LiveActivityKind.STOPWATCH,
        LiveActivityKind.FIND_MY -> 90
        LiveActivityKind.AIR_DROP,
        LiveActivityKind.DOWNLOAD -> 85
        LiveActivityKind.LIVE_UPDATE -> 84
        LiveActivityKind.FACE_UNLOCK,
        LiveActivityKind.VOLUME_ALERT,
        LiveActivityKind.SYSTEM_EVENT,
        LiveActivityKind.FLASHLIGHT -> 82
        LiveActivityKind.TRANSIT_ROUTE_ALERT -> 80
        LiveActivityKind.DELIVERY,
        LiveActivityKind.RIDE -> 75
        LiveActivityKind.FLIGHT -> 70
        LiveActivityKind.SPORTS -> 65
        LiveActivityKind.WEATHER,
        LiveActivityKind.ASK_AI -> 50
        LiveActivityKind.AIRPLANE_ALERT,
        LiveActivityKind.MOBILE_DATA_ALERT -> 40
        LiveActivityKind.FOCUS_MODE,
        LiveActivityKind.HOTSPOT -> 30
        LiveActivityKind.EARBUDS,
        LiveActivityKind.MOVED_TO_PHONE -> 20
        LiveActivityKind.PRIVACY_INDICATOR -> 15
        LiveActivityKind.SHORTCUT -> 10
    }

/** True when the activity is a temporary status announcement rather than an ongoing task. */
val LiveActivityKind.isTransientAlert: Boolean
    get() = when (this) {
        LiveActivityKind.MOBILE_DATA_ALERT,
        LiveActivityKind.AIRPLANE_ALERT,
        LiveActivityKind.EARBUDS,
        LiveActivityKind.FIND_MY,
        LiveActivityKind.MOVED_TO_PHONE,
        LiveActivityKind.FACE_UNLOCK,
        LiveActivityKind.VOLUME_ALERT,
        LiveActivityKind.HOTSPOT,
        LiveActivityKind.SYSTEM_EVENT,
        LiveActivityKind.SHORTCUT -> true
        else -> false
    }

/** Calibrated display durations for transient alert categories. */
val LiveActivityKind.defaultTransientDurationMillis: Long
    get() = when (this) {
        LiveActivityKind.SHORTCUT -> 2500L
        // W3-UNLOCK: 960 ms unlock choreography + 540 ms read time.
        LiveActivityKind.FACE_UNLOCK -> com.blur.notch.notificationbar.data.liveactivity.UnlockAnimationTiming.HOLD_MS
        LiveActivityKind.VOLUME_ALERT -> 2500L
        // Same family as the charging / ringer alerts (D-36: 1700-2100 ms).
        LiveActivityKind.SYSTEM_EVENT -> 2000L
        LiveActivityKind.EARBUDS,
        LiveActivityKind.HOTSPOT,
        LiveActivityKind.MOVED_TO_PHONE -> 3000L
        LiveActivityKind.AIRPLANE_ALERT,
        LiveActivityKind.MOBILE_DATA_ALERT,
        LiveActivityKind.FIND_MY -> 4000L
        else -> 3500L
    }

@Immutable
data class LiveActivityInfo(
    val id: String,
    val kind: LiveActivityKind,
    val title: String,
    val subtitle: String = "",
    val progress: Float? = null,
    val showChronometer: Boolean = false,
    val chronometerBaseElapsedRealtime: Long = 0L,
    val chronometerCountDown: Boolean = false,
    val isExpanded: Boolean = false,
    val isRunning: Boolean = true,
    val startedAtMillis: Long = System.currentTimeMillis(),
    val expiresAtMillis: Long? = null,
    val expandedByUser: Boolean = isExpanded,
    /** Optional notification source retained outside the Compose layer. */
    val sourceNotificationId: String? = null,
    /** Optional source action, such as Open or Undo, for this activity. */
    val sourceActionId: String? = null,
    /** All real actions exposed by the source notification. */
    val sourceActions: List<NotificationActionInfo> = emptyList(),
    /** Whether the notification exposes a separate content destination. */
    val sourceHasContentIntent: Boolean = false,
    /** Source notification artwork for families with a custom RemoteViews renderer. */
    val sourceImagePath: String? = null,
    /** Selects a reference-specific notification family renderer. */
    val sourceStyle: String? = null,
    /** Structured fields for high-fidelity live islands. */
    val entityName: String? = null,
    val secondaryText: String? = null,
    val statusBadgeText: String? = null,
    val primaryMetric: String? = null,
    val secondaryMetric: String? = null,
    val actionPhoneNumber: String? = null,
    val maneuverType: String? = null,
    val isLiveSource: Boolean = false,
    val sourcePackage: String? = null,
    val progressSegments: List<LiveProgressSegment> = emptyList(),
    val progressPoints: List<LiveProgressPoint> = emptyList(),
    val trackerIconPath: String? = null
)

/**
 * Honest capability classification for live experiences.
 */
enum class LiveCapabilityStatus {
    /** Receives genuine platform/system events or broadcasts (e.g. Battery, Media, Calls). */
    FULLY_LIVE,
    /** Functional when supported app notifications are present (e.g. Maps navigation, Swiggy/Zomato delivery). */
    CONDITIONALLY_LIVE,
    /** High-fidelity interactive demonstration without a configured public API. */
    PREVIEW_ONLY,
    /** Not supported on this device/platform without private restricted APIs. */
    UNSUPPORTED
}


/** Spec §8 terminal lingers (D-86 #15): transfer/delivery/live-update done 2 s, failed 5 s, finished timer 5 s; null while still live. */
fun LiveActivityInfo.lingerMillis(): Long? {
    val transfer = kind == LiveActivityKind.DOWNLOAD || kind == LiveActivityKind.AIR_DROP
    val ended = transfer || (!isRunning && (kind == LiveActivityKind.DELIVERY || kind == LiveActivityKind.LIVE_UPDATE))
    val failed = listOfNotNull(subtitle, statusBadgeText).any { it.contains("fail", ignoreCase = true) }
    val done = (progress ?: 0f) >= 1f
    return when {
        ended && failed -> 5_000L
        ended && done -> 2_000L
        kind == LiveActivityKind.TIMER && !isRunning && done -> 5_000L
        else -> null
    }
}
