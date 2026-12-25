package com.blur.notch.notificationbar.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class MusicTrack(
    val title: String,
    val artist: String,
    val packageName: String = "com.spotify.music",
    val durationMs: Long = 240000L,
    val positionMs: Long = 75000L,
    val albumArtUri: String? = null
)

@Immutable
data class ContactInfo(
    val name: String,
    val phoneNumber: String,
    val avatarUri: String? = null
)

/** One MessagingStyle history entry, normalized from the platform source. */
@Immutable
data class NotificationMessageInfo(
    val sender: String?,
    val text: String,
    val timestamp: Long = 0L,
    val imageUri: String? = null
)

/**
 * Typed action capability reported by the source notification
 * (RemoteInput, semantic action, or synthesized content intent).
 * Presentation never infers semantics from localized label text.
 */
enum class NotificationActionKind {
    GENERIC, REPLY, OPEN, CALL, DELETE, ARCHIVE, MARK_READ, MUTE, THUMBS_UP, THUMBS_DOWN, SNOOZE
}

@Immutable
data class NotificationInfo(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val expandedText: String = text,
    val subText: String? = null,
    val inboxLines: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val isPriority: Boolean = false,
    val category: String = "general",
    val groupKey: String = packageName,
    val isGroupSummary: Boolean = false,
    /** Number of sibling children observed for a group summary; 0 when unknown. */
    val groupChildCount: Int = 0,
    val isOngoing: Boolean = false,
    val isClearable: Boolean = true,
    val progress: Int = 0,
    val progressMax: Int = 0,
    val isProgressIndeterminate: Boolean = false,
    val showChronometer: Boolean = false,
    /** Base in SystemClock.elapsedRealtime() units for a live notification timer. */
    val chronometerBaseElapsedRealtime: Long = 0L,
    val chronometerCountDown: Boolean = false,
    val channelId: String = "",
    val sourceShortCriticalText: String? = null,
    val imagePath: String? = null,
    val picturePath: String? = null,
    val template: String = "",
    /** True unless Android explicitly marks this notification public on the lock screen. */
    val isSensitive: Boolean = true,
    /** True when the source notification exposes a tap destination. */
    val hasContentIntent: Boolean = false,
    val actions: List<NotificationActionInfo> = emptyList(),
    /** Android channel/ranking importance; legacy sources default to DEFAULT. */
    val importance: Int = 3,
    /** True when the source is a MessagingStyle conversation. */
    val isConversation: Boolean = false,
    val conversationTitle: String? = null,
    /** MessagingStyle history, oldest first; empty for non-conversation sources. */
    val messages: List<NotificationMessageInfo> = emptyList(),
    val suppressAutomaticPresentation: Boolean = false,
    val isOtp: Boolean = false,
    val isFinancial: Boolean = false,
    val onlyAlertOnce: Boolean = false,
    val isGroupConversation: Boolean = false,
    val isForegroundService: Boolean = false,
    val conversationKey: String? = null,
    val replyChoices: List<String> = emptyList(),
    val accentColor: Int? = null,
    val hideOnLock: Boolean = false,
    val publicTitle: String? = null,
    val publicText: String? = null,
    val expandedTitle: String? = null,
    val infoText: String? = null,
    val showWhen: Boolean = true,
    /** Android 16 Live Update: FLAG_PROMOTED_ONGOING, or a promotion request on an ongoing source. */
    val isPromotedOngoing: Boolean = false,
    val whenMillis: Long = 0L,
    val progressSegments: List<LiveProgressSegment> = emptyList(),
    val progressPoints: List<LiveProgressPoint> = emptyList(),
    val progressTrackerIconPath: String? = null
)

/** One coloured ProgressStyle segment; [color] is ARGB, 0 = the app accent. */
@Immutable
data class LiveProgressSegment(val length: Int, val color: Int = 0)

@Immutable
data class LiveProgressPoint(val position: Int, val color: Int = 0)

@Immutable
data class NotificationActionInfo(
    val id: String,
    val label: String,
    val isReply: Boolean = false,
    val isDestructive: Boolean = false,
    val kind: NotificationActionKind = NotificationActionKind.GENERIC,
    val requiresUnlock: Boolean = false,
    val opensActivity: Boolean = true
)

enum class RingerModeType {
    NORMAL,
    VIBRATE,
    SILENT
}

/**
 * Universal Sealed Hierarchy representing every Blur notch notification bar State.
 */
@Immutable
sealed class IslandState {
    object Hidden : IslandState()
    object Minimal : IslandState()

    data class Music(
        val track: MusicTrack,
        val isExpanded: Boolean = false,
        val isPlaying: Boolean = true
    ) : IslandState()

    data class OngoingCall(
        val contact: ContactInfo,
        val durationSeconds: Long = 0L,
        val showDuration: Boolean = true,
        val isExpanded: Boolean = false,
        /** True while an outgoing call is still ringing and not connected. */
        val isDialing: Boolean = false,
        /** Optional source notification and hang-up action for VoIP calls. */
        val sourceNotificationId: String? = null,
        val endActionId: String? = null,
        /** D-109: the VoIP app's own mute action (found by keyword); null = toggle the system microphone. */
        val muteActionId: String? = null
    ) : IslandState()

    data class CallSummary(
        val record: CallRecord
    ) : IslandState()

    data class IncomingCall(
        val contact: ContactInfo,
        /** Optional source notification and action ids for VoIP CallStyle calls. */
        val sourceNotificationId: String? = null,
        val acceptActionId: String? = null,
        val declineActionId: String? = null
    ) : IslandState()

    @Immutable
    data class Notification(
        val notifications: List<NotificationInfo>,
        val isExpanded: Boolean = false,
        val activeIndex: Int = 0,
        val expandedByUser: Boolean = isExpanded
    ) : IslandState()

    @Immutable
    data class NotificationWithMusic(
        val notifications: List<NotificationInfo>,
        val track: MusicTrack,
        val isPlaying: Boolean = true,
        val activeIndex: Int = 0
    ) : IslandState()

    data class Charging(
        val batteryPercent: Int,
        val isFastCharging: Boolean = true,
        /** Just plugged in: "Charging" at any level, never "Low Battery". */
        val pluggedIn: Boolean = false
    ) : IslandState()

    data class RingerMode(
        val mode: RingerModeType,
        val isExpanded: Boolean = false,
        /** system large alert: shown when the change came from our own toggle. */
        val large: Boolean = false,
        /** Large alert opens dimmed until the system confirms the new mode. */
        val confirmed: Boolean = true
    ) : IslandState()

    data class RingerVolume(
        val volumeLevel: Float
    ) : IslandState()

    data class MediaVolume(
        val volumeLevel: Float
    ) : IslandState()

    data class BluetoothDevice(
        val deviceName: String,
        val isConnected: Boolean = true,
        val batteryPercent: Int? = null,
        val isConnecting: Boolean = false
    ) : IslandState()

    data class ActionControl(
        val isExpanded: Boolean = true,
        val notificationCount: Int = 0
    ) : IslandState()

    data class PremiumExpiry(
        val hoursRemaining: Int = 12
    ) : IslandState()

    /** Reference layout_notch_big_welcome: shown once after the service first connects. */
    object Welcome : IslandState()

    data class LiveActivity(
        val activity: LiveActivityInfo,
        /** T5 / S2: a second ongoing activity shown as the detached bubble; null when only one is live. */
        val companion: LiveActivityInfo? = null,
        val iconOnly: Boolean = false,
        val mediaCompanion: MusicTrack? = null
    ) : IslandState()
}

/** Explicit Presentation Modes for the system Blur notch notification bar state architecture. */
enum class IslandPresentationMode {
    HIDDEN,
    COMPACT,
    EXPANDED
}

val IslandState.presentationMode: IslandPresentationMode
    get() = when (this) {
        is IslandState.Hidden -> IslandPresentationMode.HIDDEN
        is IslandState.ActionControl,
        is IslandState.IncomingCall,
        is IslandState.CallSummary,
        is IslandState.Welcome,
        is IslandState.PremiumExpiry,
        is IslandState.RingerVolume,
        is IslandState.MediaVolume -> IslandPresentationMode.EXPANDED
        is IslandState.Music -> if (isExpanded) IslandPresentationMode.EXPANDED else IslandPresentationMode.COMPACT
        is IslandState.OngoingCall -> if (isExpanded) IslandPresentationMode.EXPANDED else IslandPresentationMode.COMPACT
        is IslandState.Notification -> if (isExpanded) IslandPresentationMode.EXPANDED else IslandPresentationMode.COMPACT
        is IslandState.RingerMode -> if (isExpanded) IslandPresentationMode.EXPANDED else IslandPresentationMode.COMPACT
        is IslandState.LiveActivity -> if (activity.isExpanded) IslandPresentationMode.EXPANDED else IslandPresentationMode.COMPACT
        else -> IslandPresentationMode.COMPACT
    }

/** True when this state represents a genuinely active background task. */
val IslandState.isOngoing: Boolean
    get() = when (this) {
        is IslandState.Music,
        is IslandState.OngoingCall -> true
        is IslandState.LiveActivity -> !activity.kind.isTransientAlert
        else -> false
    }
