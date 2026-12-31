package com.blur.notch.notificationbar.ui.components

import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource

import com.blur.notch.notificationbar.R

import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import com.blur.notch.notificationbar.ui.theme.LocalAppTypography
import com.blur.notch.notificationbar.ui.theme.LocalAppFonts
import com.blur.notch.notificationbar.ui.theme.withIslandReferenceFonts
import com.blur.notch.notificationbar.ui.theme.textFamily
import com.blur.notch.notificationbar.ui.theme.displayFamily
import androidx.compose.material3.LocalTextStyle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import kotlinx.coroutines.launch
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.blur.notch.notificationbar.ui.motion.AppMotion
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Image
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.ui.layout.layout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import com.blur.notch.notificationbar.ui.island.kit.islandRim
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.motion.rememberBreathing
import com.blur.notch.notificationbar.ui.theme.AppIslandTokens
import com.blur.notch.notificationbar.ui.theme.IslandColors
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.model.*
import com.blur.notch.notificationbar.ui.island.compact.*
import com.blur.notch.notificationbar.ui.island.expanded.*
import com.blur.notch.notificationbar.data.model.ActionAppShortcut
import com.blur.notch.notificationbar.data.model.ActionCustomShortcut
import com.blur.notch.notificationbar.data.model.ActionSystemTile
import com.blur.notch.notificationbar.data.model.ActionUtilityAction
import com.blur.notch.notificationbar.data.model.ActionContactShortcut
import com.blur.notch.notificationbar.data.model.defaultActionSystemTiles
import com.blur.notch.notificationbar.data.model.RingerModeType
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.notification.NotificationLayoutPolicy
import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import kotlin.math.roundToInt

enum class IslandDemoState {
    Idle,
    Minimal,
    MusicCompact,
    MusicExpanded,
    CallCompact,
    CallExpanded,
    CallSummaryExpanded,
    VideoCallCallExpanded,
    SharedMediaCallExpanded,
    OngoingCallBanner,    // Custom ongoing-call banner with waveform bubble
    NotificationCompact,
    NotificationStacked,
    NotificationWithMusicCompact,
    NotificationExpanded,
    SilentModeCompact,
    SilentModeExpanded,
    RingerModeExpanded,
    VibrateModeCompact,
    SilentModeLarge,
    NormalModeLarge,
    VibrateModeLarge,
    FaceUnlockCompact,
    FlashlightCompact,
    FlashlightExpanded,
    NormalModeCompact,
    RingerVolumeCompact,
    MediaVolumeCompact,
    BluetoothConnected,
    BluetoothConnecting,
    ActionControlCompact,
    ActionControlExpanded,
    PremiumExpiryExpanded,
    WelcomeExpanded,
    ChargingCompact,
    HotspotCompact,
    ChargingExpanded,
    LowBatteryCompact,
    LowBatteryExpanded,
    TimerCompact,
    TimerExpanded,
    DeliveryCompact,
    DeliveryExpanded,
    FlightCompact,
    FlightExpanded,
    SportsCompact,
    SportsExpanded,
    BasketballCompact,
    CricketCompact,
    CricketExpanded,
    NavigationCompact,
    VoiceMemoCompact,
    VoiceMemoExpanded,    // BlurNotch-3.svg: Red waveform + Stop button
    ScreenRecordingCompact,
    ScreenRecordingExpanded, // BlurNotch-4.svg: Red dot + timer + Stop button
    ShortcutExpanded,     // BlurNotch-5.svg: Shortcuts spinner / checkmark
    FocusModeExpanded,    // Custom Focus / Do Not Disturb banner
    EarbudsConnected,     // BlurNotch-2.svg: Earbuds connected banner with 75% battery ring
    SatelliteConnected,   // BlurNotch-7.svg: Satellite connection radar + "CONNECTED Keep pointing at Satellite"
    LocatorAlert,          // BlurNotch-8.svg: Locator this phone Alert glowing pulse
    MovedToPhone,        // BlurNotch-10.svg: Earbuds Moved to this phone alert with undo button
    NearbyShareActivity,      // Blur notch notification bar.svg: NearbyShare transfer / receiving
    // Audited Figma prototypes
    TimerImage,           // Timer with cyan-blue progress ring
    NotificationImage,    // Notification card with thumbnail
    CallAvatars,          // Incoming call with avatars
    TransportActivity,    // Transport activity
    FlightTrackerExpanded,// Flight route tracker
    SubscriptionPricing,  // Pricing / mobile options
    AirplaneAlert,        // BlurNotch-17.svg: Turn Off Airplane Mode
    ScreenMirroringAlert, // BlurNotch-18.svg: Screen Mirroring a laptop
    MobileDataAlert,      // BlurNotch-19.svg: Mobile Data to use Wi-Fi
    TransitRouteAlert,    // BlurNotch-20.svg: Prague Main Train Station
    WeatherExpanded,      // layout_notch_big_weather.xml (145sdp)
    StandByClockExpanded, // layout_notch_big_stand_by_digital_clock.xml (150sdp)
    BasketballExpanded,   // layout_notch_big_basket_ball.xml (190sdp)
    NavigationExpanded,   // layout_notch_big_map.xml variant A (140sdp)
    DownloadExpanded,     // layout_notch_big_download.xml (70sdp)
    FaceCheckPill,           // 465525: Face unlock wide pill, face leading, check trailing
    StopwatchCompact,     // photo 23-03-12: lone stopwatch, glyph + orange time with hundredths
    RecordingSavedExpanded, // photo 23-22-55: "Recording Saved to Photos" + thumbnail
    // Phase 3 (SmartIsland groups, re-implemented on the kit)
    SystemEventAlert,         // one-row alert: Wi-Fi, VPN, USB, headphones, battery saver, camera/mic in use
    PrivacyDotCompact,        // idle pill + trailing green/orange privacy dot (D-38)
    IdleWidget,               // opt-in idle rotation: clock, date/event, alarm, net speed, unread, DND (D-37)
    FingerprintUnlockCompact, // Face unlock card geometry, fingerprint trace -> check
    TransferExpanded,         // upload / backup / app-install progress
    DownloadCompact,
    StopwatchExpanded,
}

/** Actions exposed by the reference islands' tappable controls. */
enum class IslandControlAction {
    TimerToggle,
    TimerCancel,
    TimerAddMinute,
    TimerLap,
    AlarmSnooze,
    MusicPrevious,
    MusicPlayPause,
    MusicNext,
    MusicAudioRoute,
    VideoSkipBackward,
    VideoPlayPause,
    VideoSkipForward,
    CallAccept,
    CallDecline,
    CallToggleSpeaker,
    CallToggleMute,
    CallToggleVideo,
    CallToggleSharedSession,
    CallEnd,
    CallSummaryRedial,
    CallSummaryMessage,
    CallSummaryWhatsApp,
    CallSummaryDismiss,
    SilentToggle,
    OpenSettings,
    ScreenMirroringStop,
    MobileDataOk,
    MobileDataSettings,
    TransitEndRoute,
    VoiceMemoStop,
    ScreenRecordingStop,
    ShortcutOpen,
    NearbySharePause,
    EarbudsOpen,
    SatelliteMessage,
    LiveActivityOpen,
    LiveActivityPrimary,
    MovedUndo,
    NavigationLeft,
    NavigationRight,
    NavigationStraight,
    PremiumWatchAd,
    PremiumBuy,
    PremiumDismiss,
    WelcomeGo,
    WelcomeClose,
    SportsDismiss,
    SportsRefresh,
    SportsAllMatches,
    NavigationExit,
    NavigationMute,
    IslandClose
}

/** States that share the single canonical compact-island height. */
internal fun IslandDemoState.isCompactPresentation(): Boolean = layoutPolicy.compact

/** Status HUDs: informational pills whose tap does nothing under D-85. */
internal fun IslandDemoState.isHudPresentation(): Boolean = when (this) {
    IslandDemoState.ChargingCompact, IslandDemoState.LowBatteryCompact, IslandDemoState.RingerVolumeCompact,
    IslandDemoState.MediaVolumeCompact, IslandDemoState.SilentModeCompact, IslandDemoState.VibrateModeCompact,
    IslandDemoState.NormalModeCompact, IslandDemoState.BluetoothConnected, IslandDemoState.BluetoothConnecting,
    IslandDemoState.HotspotCompact, IslandDemoState.FaceUnlockCompact, IslandDemoState.FingerprintUnlockCompact,
    IslandDemoState.FaceCheckPill -> true
    else -> false
}

/** States whose compact presentation owns a detached companion bubble. */
internal fun IslandDemoState.usesCompanionBubble(): Boolean =
    layoutPolicy.companion

/** One geometry resolver keeps state heights identical across every surface. */
internal fun IslandDemoState.resolvedHeight(tokens: AppIslandTokens): Dp =
    when (this) {
        // vendor pill height (36.67pt, screen-scaled) for idle, minimal and every compact state.
        IslandDemoState.Minimal, IslandDemoState.Idle -> PillIslandSpec.pillHeight.dp
        else -> if (isCompactPresentation()) PillIslandSpec.pillHeight.dp else IslandFamilyGeometry.target(this).height.dp
    }

/**
 * Authentic vendor system Blur notch notification bar Components
 * Reconstructed 1:1 from official system reference screenshots:
 *
 * 1. Music Expanded (media_1788458385303.png):
 *    - 52dp Album Art Squircle (Heat Waves) + [E] Explicit Badge + "Grass Animals"
 *    - Reference 6-bar equalizer on the right
 *    - Middle Scrubber Row: "0:50" | [==== progress ====] | "-3:11" all on ONE horizontal line!
 *    - Bottom Row: Solid white [ << ] [ ▶ ] [ >> ] [ AudioRoute ] directly on black (NO container circles!)
 *    - Height: 177dp, Radius: 42dp squircle
 *
 * 2. Incoming Call Expanded (media_1788458397515.png):
 *    - 52dp Circular Avatar + "Mobile" (gray) & "Tamia Castillo" (bold white)
 *    - Red Decline Button (#FF3B30, 50dp circle) + Green Accept Button (#34C759, 50dp circle)
 *    - Height: 86dp capsule
 *
 * 3. Silent Mode Expanded (media_1788458403251.png):
 *    - White BellSlash glyph + "SilentMode" & "On"
 *    - vendor Charcoal Pill [ Unmute ] (#2C2C2E)
 *    - Height: 86dp capsule
 *
 * 4. Timer Expanded (media_1788458407179.png):
 *    - Left: Orange Pause button (50dp, #5C2B00) + Charcoal Cancel "X" button (50dp, #3A3A3C)
 *    - Right: "Timer" (orange) + "3:35" (large bold orange 32sp)
 *    - Height: 86dp capsule
 */
// D-90: the camera hole shows through the idle pill while the user lines it up.
/** How much narrower a wing may get before the pill follows. */
private const val WING_SLACK_DP = 6f

private const val CALIBRATION_FILL_ALPHA = 0.55f

/**
 * Defers animated size reads to the layout phase, eliminating 60-120fps recomposition churn
 * of BlurNotchPill and all child content during dimension springs (AUR-P1-014).
 */
private fun Modifier.animatedIslandDimensions(
    widthProvider: () -> androidx.compose.ui.unit.Dp,
    heightProvider: () -> androidx.compose.ui.unit.Dp
): Modifier = layout { measurable, constraints ->
    val wPx = widthProvider().roundToPx().coerceAtLeast(0)
    val hPx = heightProvider().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(
        androidx.compose.ui.unit.Constraints.fixed(wPx, hPx)
    )
    // A stage narrower than the island scales it down whole instead of squeezing (and clipping) its content.
    val fit = minOf(
        if (wPx > constraints.maxWidth) constraints.maxWidth.toFloat() / wPx else 1f,
        if (hPx > constraints.maxHeight) constraints.maxHeight.toFloat() / hPx else 1f
    )
    if (fit >= 1f) {
        layout(wPx, hPx) { placeable.place(0, 0) }
    } else {
        layout((wPx * fit).toInt(), (hPx * fit).toInt()) {
            placeable.placeWithLayer(0, 0) {
                scaleX = fit
                scaleY = fit
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
            }
        }
    }
}

/**
 * Sizes Quick Controls to its rendered rows: one tile row is the base, and
 * each additional populated row contributes only its content height and gap.
 */
fun actionControlExpandedHeight(
    systemTilesCount: Int,
    hasCustomActions: Boolean,
    hasApps: Boolean,
    hasContacts: Boolean
): Dp {
    var base = 261.dp
    if (systemTilesCount > 0) base += 72.dp
    if (hasCustomActions) base += 64.dp
    if (hasApps) base += 64.dp
    if (hasContacts) base += 64.dp
    return base
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BlurNotchPill(
    state: IslandDemoState,
    modifier: Modifier = Modifier,
    /** In-app previews: tap or swipe down opens, swipe up closes. The overlay passes its own gesture lambdas. */
    onExpandedChange: (Boolean) -> Unit = {},
    onTap: () -> Unit = { onExpandedChange(true) },
    onCompanionTap: () -> Unit = onTap,
    onLongPress: () -> Unit = {},
    onCompanionLongPress: () -> Unit = onLongPress,
    /** State summary; TalkBack reads "Dynamic island, <summary>". */
    mainContentDescription: String = "",
    companionContentDescription: String = stringResource(R.string.w4i_c_open_companion),
    onSwipeDismiss: () -> Unit = { onExpandedChange(false) },
    onControlAction: (IslandControlAction) -> Unit = {},
    onTorchStrengthDrag: (Float) -> Unit = {},
    actionApps: List<ActionAppShortcut> = emptyList(),
    actionSystemTiles: List<ActionSystemTile> = defaultActionSystemTiles,
    actionSystemStates: Map<ActionSystemTile, Boolean?> = emptyMap(),
    actionContacts: List<ActionContactShortcut> = emptyList(),
    actionCustomActions: List<ActionCustomShortcut> = emptyList(),
    onActionAppClick: (String) -> Unit = {},
    onActionContactClick: (String) -> Unit = {},
    onCustomActionClick: (String) -> Unit = {},
    onSystemTileClick: (ActionSystemTile) -> Unit = {},
    notifications: List<NotificationInfo> = emptyList(),
    notificationActiveIndex: Int = 0,
    unseenNotificationCount: Int = notifications.size,
    replyingNotificationId: String? = null,
    replyAction: NotificationActionInfo? = null,
    onSendReply: (String) -> Unit = {},
    onCancelReply: () -> Unit = {},
    onNotificationAction: (NotificationInfo, NotificationActionInfo) -> Unit = { _, _ -> },
    onLiveActivitySourceAction: ((String, String) -> Unit)? = null,
    onNotificationSelect: (String) -> Unit = {},
    onNotificationDismiss: (String) -> Unit = {},
    onNotificationClearAll: (List<String>) -> Unit = {},
    callContact: ContactInfo? = null,
    /** Package of a non-dialer (VoIP) call source; null for system telephony calls. */
    callSourcePackage: String? = null,
    callParticipants: List<ContactInfo> = emptyList(),
    callSummary: CallRecord? = null,
    callDurationSeconds: Long = 0L,
    showCallDuration: Boolean = true,
    callIsDialing: Boolean = false,
    callCanDecline: Boolean = true,
    callIsMuted: Boolean? = null,
    callIsSpeaker: Boolean? = null,
    musicTrack: MusicTrack? = null,
    musicIsPlaying: Boolean = true,
    hapticEnabled: Boolean = true,
    onMusicSeek: (Float) -> Unit = {},
    timerLabel: String = "03:35",
    timerProgress: Float = 0f,
    timerRunning: Boolean = true,
    premiumHoursRemaining: Int = 12,
    liveActivityTitle: String = "",
    liveActivitySubtitle: String = "",
    liveActivityProgress: Float? = null,
    liveActivityShowChronometer: Boolean = false,
    liveActivityChronometerBase: Long = 0L,
    liveActivityChronometerCountDown: Boolean = false,
    liveActivityInfo: com.blur.notch.notificationbar.data.model.LiveActivityInfo? = null,
    /** D-37: the idle widget taking its turn; rendered only for [IslandDemoState.IdleWidget]. */
    idleWidget: com.blur.notch.notificationbar.ui.island.system.IdleWidgetInfo? = null,
    ringerMode: RingerModeType = RingerModeType.SILENT,
    ringerConfirmed: Boolean = true,
    /** T5: kind of the second live activity shown in the detached bubble. */
    companionKind: com.blur.notch.notificationbar.data.model.LiveActivityKind? = null,
    iconOnlyActivity: Boolean = false,
    mediaActivityCompanion: Boolean = false,
    ringerVolumeLevel: Float = 0.5f,
    brightnessLevel: Float = 0.5f,
    mediaVolumeLevel: Float = 0.5f,
    mediaVolumeHudLevel: Float = 0.5f,
    bluetoothDeviceName: String = stringResource(R.string.w4i_c_bluetooth_device),
    bluetoothBatteryPercent: Int? = null,
    bluetoothIsConnecting: Boolean = false,
    batteryPercent: Int = 85,
    onBrightnessChange: (Float) -> Unit = {},
    onMediaVolumeChange: (Float) -> Unit = {},
    actionNotificationCount: Int = 0,
    onUtilityAction: (ActionUtilityAction) -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    cameraCutoutMode: Boolean = false,
    cutoutSizePx: Int = 80,
    readablePresentationToken: Long? = null,
    onPresentationReadable: (Long) -> Unit = {},
    availableControlActions: Set<IslandControlAction>? = null,
    notificationUserExpanded: Boolean = false,
    clearedNotificationIds: Set<String> = emptySet(),
    onBackgroundActionDone: (NotificationInfo) -> Unit = {},
    onSwipeDown: () -> Unit = { onExpandedChange(true) },
    onSurfaceTouch: (Boolean) -> Unit = {},
    /** Horizontal position of the finger, 0 = leading edge, 1 = trailing (partitions). */
    onTouchFraction: (Float) -> Unit = {},
    /** Horizontal drag (px) after the long-press timeout, for hold-and-slide volume. */
    onHoldDrag: (Float) -> Unit = {},
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    expandedTopOffsetDp: Dp = 0.dp,
    /** D-89: distance from the display top to the island; expanded cards use the same side inset. */
    islandTopInset: Dp = PillIslandSpec.defaultTopInset.dp,
    islandWindowWidth: Dp = 0.dp,
    /** #9: the second live activity, shown live (clock / ring) in the detached circle. */
    companionActivity: com.blur.notch.notificationbar.data.model.LiveActivityInfo? = null,
    /** Landscape: a 28 dp dot with one status glyph (call, nav, recording) replaces the pill. */
    landscapeDot: Boolean = false,
    onHideItem: (String) -> Unit = {},
    onMuteApp: (String) -> Unit = {},
    onOpenIslandSettings: () -> Unit = {},
    /** Horizontal swipe on a compact pill, already mirrored for RTL; null keeps [onSwipeLeft] / [onSwipeRight]. */
    onHorizontalSwipe: ((forward: Boolean) -> Unit)? = null,
    /** False when a tap does nothing (HUDs, mid-transition): no haptic, no press role (R-09 / R-35). */
    tapEnabled: Boolean = true,
    /** False when pill + circle would not fit: the second activity shows as a small corner badge instead. */
    companionFits: Boolean = true,
    onCollapse: () -> Unit = { onExpandedChange(false) },
    onCycle: (forward: Boolean) -> Unit = {},
    onHide: () -> Unit = {},
    /** D-90: camera alignment screen is open; the empty pill turns see-through with an outline. */
    calibration: Boolean = false,
    /** Detected camera centre in dp from the pill's top centre; null when no cutout is reported. */
    calibrationCrosshair: Offset? = null,
) {
    if (landscapeDot) {
        IslandLandscapeDot(state, liveActivityInfo, mainContentDescription, onTap, onLongPress, modifier)
        return
    }
    val renderSettings = LocalIslandRenderSettings.current
    val motionOverride = renderSettings.motion
    val reduceMotion = motionOverride?.enabled == false || com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    val islandStyle = rememberIslandStyle(state)
    val styleVisuals = rememberIslandStyleVisuals(islandStyle)
    @Suppress("NAME_SHADOWING")
    val hapticEnabled = hapticEnabled && islandStyle.haptic
    val interactionSource = remember { MutableInteractionSource() }
    val companionInteractionSource = remember { MutableInteractionSource() }
    val islandView = androidx.compose.ui.platform.LocalView.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val isCompanionPressed by companionInteractionSource.collectIsPressedAsState()
    var isSurfacePressed by remember { mutableStateOf(false) }
    // One restrained press response is shared by compact and expanded surfaces.
    val pressSwell by animateFloatAsState(
        targetValue = if ((isPressed || isCompanionPressed || isSurfacePressed) && !reduceMotion) 1f else 0f,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
            else motionOverride?.spec() ?: com.blur.notch.notificationbar.ui.motion.AppMotion.pressSpring(),
        label = "island_press"
    )
    val companionPressScale by animateFloatAsState(
        targetValue = if (isCompanionPressed && !reduceMotion) 1.035f else 1f,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
            else motionOverride?.spec() ?: com.blur.notch.notificationbar.ui.motion.AppMotion.pressSpring(),
        label = "companion_press"
    )
    val contentDuration = if (reduceMotion) IslandMorphSpec.REDUCED_FADE_MS else 200
    val chronometerShow = liveActivityShowChronometer || liveActivityInfo?.showChronometer == true
    val chronometerBase = if (liveActivityChronometerBase > 0L) liveActivityChronometerBase
        else liveActivityInfo?.chronometerBaseElapsedRealtime ?: 0L
    val chronometerCountDown = liveActivityChronometerCountDown || liveActivityInfo?.chronometerCountDown == true

    val latestSwipeLeft by androidx.compose.runtime.rememberUpdatedState(onSwipeLeft)
    val latestSwipeDown by androidx.compose.runtime.rememberUpdatedState(onSwipeDown)
    val latestSwipeDismiss by androidx.compose.runtime.rememberUpdatedState(onSwipeDismiss)
    val latestState by androidx.compose.runtime.rememberUpdatedState(state)
    val latestActivityId by androidx.compose.runtime.rememberUpdatedState(liveActivityInfo?.id)
    val latestSurfaceTouch by androidx.compose.runtime.rememberUpdatedState(onSurfaceTouch)
    val latestTouchFraction by androidx.compose.runtime.rememberUpdatedState(onTouchFraction)
    val latestHoldDrag by androidx.compose.runtime.rememberUpdatedState(onHoldDrag)
    val latestSwipeRight by androidx.compose.runtime.rememberUpdatedState(onSwipeRight)
    val latestTap by androidx.compose.runtime.rememberUpdatedState(onTap)
    val latestIsTorch by androidx.compose.runtime.rememberUpdatedState(state == IslandDemoState.FlashlightExpanded)
    val latestLongPress by androidx.compose.runtime.rememberUpdatedState(onLongPress)
    val latestHorizontalSwipe by androidx.compose.runtime.rememberUpdatedState(onHorizontalSwipe)
    // R-09 / R-35: a HUD (charging, volume, ringer...) or a disabled tap is not a button and gives no haptic.
    val tapActs = tapEnabled && !state.isHudPresentation()
    val latestTapEnabled by androidx.compose.runtime.rememberUpdatedState(tapActs)
    val latestCollapse by androidx.compose.runtime.rememberUpdatedState(onCollapse)
    val latestCycle by androidx.compose.runtime.rememberUpdatedState(onCycle)
    val latestHide by androidx.compose.runtime.rememberUpdatedState(onHide)
    val islandLabel = stringResource(R.string.w4i_c_dynamic_island)
    val a11yDescription = if (mainContentDescription.isBlank()) islandLabel else "$islandLabel, $mainContentDescription"
    val openLabel = stringResource(R.string.w4i_c_open)
    val optionsLabel = stringResource(R.string.w4i_c_island_options)
    val expandLabel = stringResource(R.string.w4i_c_expand)
    val collapseLabel = stringResource(R.string.w4i_c_collapse)
    val nextLabel = stringResource(R.string.w4i_c_next)
    val hideLabel = stringResource(R.string.w4i_c_hide)
    val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val reportMainBounds = LocalMainPillBounds.current
    val latestTorchDrag by androidx.compose.runtime.rememberUpdatedState(onTorchStrengthDrag)
    // Drag distance is gesture state only; it must never translate the anchored island.
    // Info first, then the DIP params; renderers omit what both lack.
    val laTitle = liveActivityInfo?.title?.ifBlank { null } ?: liveActivityTitle
    val laSubtitle = liveActivityInfo?.subtitle?.ifBlank { null } ?: liveActivitySubtitle
    val laProgress = liveActivityInfo?.progress ?: liveActivityProgress
    val islandTokens = com.blur.notch.notificationbar.ui.theme.AppTheme.island
    // The overlay's Configuration reports a narrower width than its full-width window; the service passes the real one.
    val screenWidth = if (islandWindowWidth.value > 0f) islandWindowWidth
        else androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp
    val sdpFactor = referenceSdpFactor(androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp
        .coerceAtMost(PillIslandSpec.baselineWidthDp))
    val hasCompanion = (companionKind != null || mediaActivityCompanion) && state.isCompactPresentation() && state != IslandDemoState.Idle && state != IslandDemoState.Minimal
    val splitByActivity = hasCompanion && companionFits
    val companionBadgeKind = companionKind.takeIf { hasCompanion && !companionFits }
    val isSplit = state.usesCompanionBubble() || splitByActivity
    val companionContent = rememberCompanionBubbleContent(
        companionKind.takeIf { splitByActivity && !mediaActivityCompanion }, companionActivity
    )
    val companionWidth = rememberCompanionBubbleWidth(companionContent)
    val glyphOnly = splitByActivity || (iconOnlyActivity && liveActivityInfo != null && state.isCompactPresentation())
    val isCompact = state.isCompactPresentation() || (state == IslandDemoState.Idle && liveActivityInfo?.isExpanded == false)
    val safeHorizontalScale = islandStyle.widthScale.coerceIn(0.8f, 1.2f)

    val familyGeometry = IslandFamilyGeometry.resolve(state, screenWidth.value)
    val isCutoutDot = cameraCutoutMode && (state == IslandDemoState.Minimal || state == IslandDemoState.Idle)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val cutoutDotSizeDp = with(density) { (cutoutSizePx.toFloat() / density.density).dp }

    // The side bubble only sits beside the compact pill; expanded cards keep the concentric width.
    val splitVisible = isSplit && isCompact
    val splitExtras = if (splitVisible) PillIslandSpec.splitGap.dp + companionWidth else 0.dp
    // D-89: compact wings report their natural widths; until the first report a glyph pair stands in.
    val measuredWings = remember { mutableStateMapOf<Pair<IslandDemoState, Boolean>, Pair<Float, Float>>() }
    val defaultWing = (IslandLayout.compactLeadingInset + IslandLayout.compactGlyph).value
    val preferredWidth = renderSettings.width ?: when {
        glyphOnly || state.hugsContent -> {
            val (leadingWing, trailingWing) = measuredWings[state to glyphOnly] ?: (defaultWing to defaultWing)
            val shellInset = if (glyphOnly || state.layoutPolicy.ownsInset) 0f else islandTokens.compactHorizontalInset.value
            IslandFamilyGeometry.compactHugWidth(leadingWing + shellInset, trailingWing + shellInset,
                cutoutDotSizeDp.value, safeHorizontalScale).dp
        }
        // D-92: an indicator keeps its measured capsule; reported wings only grow it.
        state.isIndicatorCapsule -> {
            val (leadingWing, trailingWing) = measuredWings[state to false] ?: (0f to 0f)
            IslandFamilyGeometry.indicatorCapsuleWidth(state, leadingWing, trailingWing,
                cutoutDotSizeDp.value, safeHorizontalScale).dp
        }
        isCutoutDot -> cutoutDotSizeDp.coerceIn(24.dp, 56.dp)
        isCompact -> familyGeometry.width.dp * safeHorizontalScale
        else -> familyGeometry.width.dp
    }
    val targetWidth = IslandFamilyGeometry.shellWidth(
        state, screenWidth.value, preferredWidth.value,
        minimum = renderSettings.minimumWidth?.value ?: 0f,
        companionWidth = splitExtras.value,
        compact = isCompact,
        topInset = (islandTopInset + expandedTopOffsetDp).value,
    ).dp

    // D-80: the outgoing morph layer still draws the notification pill after the queue empties; keep its
    // last real content instead of a blank icon and a "1" badge.
    val lastNotifications = remember { arrayOfNulls<List<NotificationInfo>>(1) }
    if (notifications.isNotEmpty()) lastNotifications[0] = notifications
    @Suppress("NAME_SHADOWING")
    val notifications = notifications.ifEmpty { lastNotifications[0].orEmpty() }
    val activeNotification = notifications.getOrNull(notificationActiveIndex) ?: notifications.firstOrNull()
    var isNotificationCardExpanded by remember { mutableStateOf(false) }
    val isReplyingNotification = state == IslandDemoState.NotificationExpanded &&
        replyingNotificationId != null &&
        (activeNotification?.id == replyingNotificationId || notifications.any { it.id == replyingNotificationId })
    val hasLargePicture = state == IslandDemoState.NotificationExpanded &&
        activeNotification?.picturePath != null
    val isNotificationExpanded = isNotificationCardExpanded || isReplyingNotification || hasLargePicture
    val liveAppName = com.blur.notch.notificationbar.ui.island.kit.rememberAppLabel(liveActivityInfo?.sourcePackage)
    val cardMenuTarget = when {
        isCompact || isReplyingNotification -> null
        (state == IslandDemoState.NotificationExpanded || state == IslandDemoState.NotificationImage) && activeNotification != null ->
            com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuTarget(activeNotification.id, activeNotification.packageName, activeNotification.appName)
        liveActivityInfo != null && liveActivityInfo.isExpanded ->
            com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuTarget(liveActivityInfo.id, liveActivityInfo.sourcePackage, liveAppName)
        else -> null
    }
    val latestCardMenuTarget by androidx.compose.runtime.rememberUpdatedState(cardMenuTarget)
    val openCardMenu by com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuState.target.collectAsState()
    // The service may open the menu with its own target (SHOW_CARD_MENU); any open menu shows on an expanded card.
    val shownMenu = openCardMenu?.takeIf { !isCompact }
    LaunchedEffect(isCompact, activeNotification?.id, liveActivityInfo?.id) {
        com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuState.dismiss()
    }
    // R-10: every gesture has a TalkBack route; the service decides what each one does.
    val a11yActions = listOf(
        androidx.compose.ui.semantics.CustomAccessibilityAction(expandLabel) { latestSwipeDown(); true }
            .takeIf { isCompact && state != IslandDemoState.Idle && state != IslandDemoState.Minimal },
        androidx.compose.ui.semantics.CustomAccessibilityAction(collapseLabel) { latestCollapse(); true }.takeIf { !isCompact },
        androidx.compose.ui.semantics.CustomAccessibilityAction(nextLabel) { latestCycle(true); true },
        androidx.compose.ui.semantics.CustomAccessibilityAction(hideLabel) { latestHide(); true }
            .takeIf { state != IslandDemoState.Idle && state != IslandDemoState.Minimal },
    ).filterNotNull()
    val rimAccent = activeNotification?.accentColor?.takeIf { state == IslandDemoState.NotificationExpanded }?.let { Color(it) }
        ?: islandStyle.accentArgb?.let { Color(it) }
    val showRim = !isCompact && !state.isFixedHeightPill() && islandStyle.border == null &&
        androidx.compose.foundation.isSystemInDarkTheme()
    val islandContentColor = styleVisuals.contentColor

    LaunchedEffect(state, notifications.isEmpty()) {
        if (state != IslandDemoState.NotificationExpanded || notifications.isEmpty()) {
            isNotificationCardExpanded = false
        }
    }

    val measuredHeights = remember { mutableStateMapOf<IslandDemoState, Dp>() }
    // Style pill height applies to plain compact capsules only; the radius follows it so R stays h/2.
    val heightFactor = if (renderSettings.height == null && isCompact && !isCutoutDot && !state.isPillMeasured())
        islandStyle.pillHeightScale else 1f
    val maxContentHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp -
        islandTokens.topInset - islandTokens.expandedContentInset * 2).coerceAtLeast(48.dp)
    val naturalTargetHeight = if (isCutoutDot) {
        cutoutDotSizeDp.coerceIn(24.dp, 56.dp)
    } else if (state.isPillMeasured()) {
        // vendor-measured surfaces: exact height, no reference sdp inflation.
        IslandFamilyGeometry.target(state).height.dp
    } else if (!isCompact) {
        (if (state.usesIslandScaffold() || state in setOf(
                IslandDemoState.NotificationExpanded, IslandDemoState.NotificationImage, IslandDemoState.CallExpanded,
                // These cards have no direct atlas specimen. Their measured content,
                // including recipe-owned padding, determines the surface height.
                IslandDemoState.PremiumExpiryExpanded,
                IslandDemoState.DeliveryExpanded, IslandDemoState.FlightExpanded,
                IslandDemoState.TransportActivity,
                IslandDemoState.FlightTrackerExpanded, IslandDemoState.SubscriptionPricing,
                IslandDemoState.TimerImage,
                IslandDemoState.ActionControlExpanded,
                IslandDemoState.CallSummaryExpanded,
                IslandDemoState.AirplaneAlert, IslandDemoState.ScreenMirroringAlert,
                IslandDemoState.MobileDataAlert, IslandDemoState.TransitRouteAlert
            ))
            measuredHeights[state] ?: state.resolvedHeight(islandTokens) * (if (state.usesIslandScaffold()) 1f else sdpFactor)
        else maxOf(measuredHeights[state] ?: 0.dp, state.resolvedHeight(islandTokens) * sdpFactor))
            .coerceIn(
                if (state in setOf(
                    IslandDemoState.ChargingExpanded,
                    IslandDemoState.LowBatteryExpanded,
                    IslandDemoState.SilentModeExpanded,
                    IslandDemoState.RingerModeExpanded
                )) 30.dp * sdpFactor
                else if (state.usesIslandScaffold()) IslandLayout.minHeight
                else IslandLayout.minHeight,
                maxContentHeight
            )
    } else {
        state.resolvedHeight(islandTokens) * heightFactor
    }
    val targetHeight = (renderSettings.height ?: naturalTargetHeight)
        .coerceAtLeast(1.dp).coerceAtMost(renderSettings.maximumHeight ?: maxContentHeight)

    val targetCornerRadiusDp = if (isCutoutDot) cutoutDotSizeDp.coerceIn(24.dp, 56.dp) / 2
        else IslandFamilyGeometry.resolve(state, screenWidth.value, contentHeight = targetHeight.value / heightFactor).radius.dp * heightFactor

    val effectiveCornerRadiusDp = (renderSettings.corner
        ?: if (isCutoutDot) targetCornerRadiusDp else targetCornerRadiusDp * islandStyle.cornerScale).value
    val targetSmoothing = IslandFamilyGeometry.cornerSmoothing(state)
    val hasFlatTop = islandStyle.flatTop && !isCutoutDot

    // vendor shape choreography (width, height, corner radius, smoothing, cutout glide — zero recomposition per frame).
    val morph = remember {
        IslandMorphController(
            initialState = state,
            initialWidth = targetWidth.value,
            initialHeight = targetHeight.value,
            initialCornerRadius = effectiveCornerRadiusDp,
            initialCornerSmoothing = targetSmoothing,
            initialTopOffset = expandedTopOffsetDp.value
        )
    }
    val renderDims = remember { mutableStateMapOf<IslandDemoState, Pair<Dp, Dp>>() }
    renderDims[state] = targetWidth to targetHeight

    val cornerRadius = remember(hasFlatTop) {
        object : androidx.compose.ui.graphics.Shape {
            override fun createOutline(
                size: androidx.compose.ui.geometry.Size,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                density: androidx.compose.ui.unit.Density
            ): androidx.compose.ui.graphics.Outline {
                if (size.width <= 0f || size.height <= 0f) {
                    return androidx.compose.ui.graphics.Outline.Rectangle(androidx.compose.ui.geometry.Rect.Zero)
                }
                val rPx = morph.cornerRadius.value * density.density
                val s = morph.cornerSmoothing.value
                return androidx.compose.ui.graphics.Outline.Generic(
                    islandContinuousPath(size, rPx, hasFlatTop, s)
                )
            }
        }
    }

    val shapeMeasured = when {
        isCutoutDot || renderSettings.width != null -> true
        glyphOnly || state.hugsContent -> (state to glyphOnly) in measuredWings
        state.isIndicatorCapsule -> (state to false) in measuredWings
        isCompact || state.isPillMeasured() || renderSettings.height != null -> true
        else -> state in measuredHeights
    }
    val latestShape by androidx.compose.runtime.rememberUpdatedState(IslandShape(
        state, targetWidth.value, targetHeight.value, effectiveCornerRadiusDp, targetSmoothing, shapeMeasured
    ))
    val latestMotion by androidx.compose.runtime.rememberUpdatedState(styleVisuals.motion)
    LaunchedEffect(expandedTopOffsetDp) {
        val target = expandedTopOffsetDp.value
        when {
            reduceMotion -> morph.topOffset.snapTo(target)
            target > morph.topOffset.value -> morph.topOffset.animateTo(target, IslandMorphSpec.growHeight)
            else -> morph.topOffset.animateTo(target, IslandMorphSpec.collapseHeight)
        }
    }

    // One owner for the shell: state changes and late measurements re-aim the same springs (D-150).
    LaunchedEffect(morph, reduceMotion) {
        androidx.compose.runtime.snapshotFlow { latestShape }.collect { shape ->
            launch { morph.shapeTo(shape, latestMotion, reduceMotion) }
        }
    }
    LaunchedEffect(state) { morph.showContent(state, latestMotion, reduceMotion) }

    // Acknowledge real settled frames; lifetime scheduling remains exclusively in the engine.
    LaunchedEffect(readablePresentationToken, targetWidth, targetHeight) {
        val token = readablePresentationToken ?: return@LaunchedEffect
        androidx.compose.runtime.snapshotFlow {
            kotlin.math.abs(morph.width.value.dp.value - targetWidth.value) < 0.5f &&
                kotlin.math.abs(morph.height.value.dp.value - targetHeight.value) < 0.5f &&
                morph.renderState == state && morph.content.value > 0.99f
        }.collect { settled ->
            if (settled) {
                androidx.compose.runtime.withFrameNanos { }
                androidx.compose.runtime.withFrameNanos { }
                onPresentationReadable(token)
            }
        }
    }

    // Blur notch notification bar Split Companion Bubble Springs (Blob separation & liquid merge)
    val targetGap = if (splitVisible) PillIslandSpec.splitGap.dp else 0.dp
    val bubbleSize = PillIslandSpec.pillHeight.dp
    val targetSideSize = if (splitVisible) bubbleSize else 0.dp

    val animatedGap = animateDpAsState(
        targetValue = targetGap,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
            else motionOverride?.spec() ?: if (splitVisible) AppMotion.bubbleSplitSpring() else AppMotion.bubbleMergeSpring(),
        label = "bubble_gap"
    )

    val animatedSideSize = animateDpAsState(
        targetValue = targetSideSize,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
            else motionOverride?.spec() ?: if (splitVisible) AppMotion.bubbleSplitSpring() else AppMotion.bubbleMergeSpring(),
        label = "bubble_side_size"
    )
    val animatedBubbleWidth = animateDpAsState(
        targetValue = if (splitVisible) companionWidth else 0.dp,
        animationSpec = if (reduceMotion) androidx.compose.animation.core.snap()
            else motionOverride?.spec() ?: if (splitVisible) AppMotion.bubbleSplitSpring() else AppMotion.bubbleMergeSpring(),
        label = "bubble_width"
    )
    // Split springs are read in layout/draw only; composition sees just the show/hide edges.
    val showBudNeck by remember(reduceMotion) { androidx.compose.runtime.derivedStateOf { !reduceMotion && animatedGap.value > 0.5.dp } }
    val showBubble by remember { androidx.compose.runtime.derivedStateOf { animatedSideSize.value > 0.5.dp } }
    val bubbleProgressOf = { (animatedSideSize.value / bubbleSize).coerceIn(0f, 1f) }

    val auraColor = when (state) {
        IslandDemoState.Idle -> IslandColors.Blue
        IslandDemoState.CallCompact,
        IslandDemoState.CallExpanded,
        IslandDemoState.VideoCallCallExpanded,
        IslandDemoState.SharedMediaCallExpanded,
        IslandDemoState.OngoingCallBanner -> IslandColors.CapsuleGreen
        IslandDemoState.ChargingCompact, IslandDemoState.ChargingExpanded, IslandDemoState.HotspotCompact -> IslandColors.Green
        IslandDemoState.LowBatteryCompact, IslandDemoState.LowBatteryExpanded,
        IslandDemoState.VoiceMemoExpanded, IslandDemoState.ScreenRecordingExpanded -> IslandColors.CapsuleRed
        IslandDemoState.MusicCompact, IslandDemoState.MusicExpanded -> IslandColors.Purple
        IslandDemoState.SilentModeCompact, IslandDemoState.SilentModeExpanded -> IslandColors.Red
        IslandDemoState.NotificationCompact,
        IslandDemoState.NotificationStacked,
        IslandDemoState.NotificationExpanded -> Color(0xFF25D366)
        IslandDemoState.NotificationWithMusicCompact -> IslandColors.Purple
        IslandDemoState.VibrateModeCompact,
        IslandDemoState.NormalModeCompact,
        IslandDemoState.RingerVolumeCompact,
        IslandDemoState.MediaVolumeCompact,
        IslandDemoState.BluetoothConnected,
        IslandDemoState.BluetoothConnecting -> IslandColors.CapsuleCyan
        IslandDemoState.ActionControlExpanded -> IslandColors.Indigo
        IslandDemoState.PremiumExpiryExpanded -> IslandColors.TimerCyan
        IslandDemoState.TimerCompact, IslandDemoState.TimerExpanded -> IslandColors.TimerBlue
        IslandDemoState.DeliveryCompact, IslandDemoState.DeliveryExpanded -> IslandColors.Orange
        IslandDemoState.FlightCompact, IslandDemoState.FlightExpanded,
        IslandDemoState.ShortcutExpanded, IslandDemoState.NearbyShareActivity -> IslandColors.CapsuleCyan
        IslandDemoState.SportsCompact, IslandDemoState.SportsExpanded -> IslandColors.Purple
        IslandDemoState.FocusModeExpanded -> IslandColors.Indigo
        IslandDemoState.TimerImage -> IslandColors.TimerCyan
        IslandDemoState.NotificationImage -> IslandColors.Gray
        IslandDemoState.CallAvatars -> IslandColors.CapsuleGreen
        IslandDemoState.TransportActivity, IslandDemoState.AirplaneAlert -> IslandColors.CapsuleOrange
        IslandDemoState.FlightTrackerExpanded, IslandDemoState.ScreenMirroringAlert -> IslandColors.CapsuleCyan
        IslandDemoState.SubscriptionPricing, IslandDemoState.MobileDataAlert -> IslandColors.CapsuleGreen
        IslandDemoState.TransitRouteAlert -> IslandColors.CapsuleRed
        else -> IslandColors.Indigo
    }

    Box(
        modifier = Modifier.layout { measurable, constraints ->
            val topPx = morph.topOffset.value.dp.roundToPx().coerceAtLeast(0)
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height + topPx) {
                placeable.placeRelative(0, topPx)
            }
        },
        contentAlignment = Alignment.TopCenter
    ) {
        val latestIsCompact by androidx.compose.runtime.rememberUpdatedState(isCompact)
        val latestReplying by androidx.compose.runtime.rememberUpdatedState(isReplyingNotification)
        val latestHaptic by androidx.compose.runtime.rememberUpdatedState(hapticEnabled)
        // iOS-style swipe-up: the card follows the finger (with resistance) and springs back if released early.
        val swipeLift = remember { androidx.compose.animation.core.Animatable(0f) }
        val swipeScope = androidx.compose.runtime.rememberCoroutineScope()
        val swipeClose = remember(swipeLift, swipeScope) {
            IslandSwipeClose(
                closeDistance = with(density) { 16.dp.toPx() },
                openDistance = with(density) { 24.dp.toPx() },
                flingSpeed = with(density) { 400.dp.toPx() },
                canFollow = { !latestIsCompact && !latestReplying && latestState != IslandDemoState.CallAvatars },
                onLift = { lift -> swipeScope.launch { swipeLift.snapTo(lift) } },
                onRelease = { swipeScope.launch { swipeLift.animateTo(0f, spring(dampingRatio = 1f, stiffness = 500f)) } },
                onTick = { if (latestHaptic) islandView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK) },
                onUp = {
                    if (!latestReplying) {
                        if (latestHaptic) islandView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        latestSwipeDismiss()
                    }
                },
                onDown = {
                    val shown = latestState
                    if (latestIsCompact) {
                        if (!shown.isEmptyIsland()) latestSwipeDown()
                    } else if (shown == IslandDemoState.NotificationExpanded && !latestReplying) {
                        if (latestHaptic) islandView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                        latestCardMenuTarget?.let { onNotificationSelect(it.itemId) }
                    }
                }
            )
        }
        Row(
            modifier = modifier
                // PD-003: observe (never consume) a finger on the surface so an auto preview can hold while touched.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
                        val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
                        isSurfacePressed = true
                        latestSurfaceTouch(true)
                        try {
                            if (size.width > 0) latestTouchFraction(down.position.x / size.width)
                            val longPressAt = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis
                            var lastX = down.position.x
                            while (true) {
                                val change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                if (change.uptimeMillis >= longPressAt && change.position.x != lastX) latestHoldDrag(change.position.x - lastX)
                                lastX = change.position.x
                            }
                        } finally {
                            isSurfacePressed = false
                            latestSurfaceTouch(false)
                        }
                    }
                }
                // Horizontal swipe on a compact island runs the configured left/right action (ACCESS_MATRIX 5b).
                .pointerInput(isCompact, isRtl) {
                    if (!isCompact) return@pointerInput
                    // R-06: a deliberate sideways flick: |dx| > 2|dy|, <= 24 dp drift, and 48 dp or 1000 dp/s.
                    var dx = 0f
                    var driftY = 0f
                    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { dx = 0f; driftY = 0f; tracker.resetTracking() },
                        onHorizontalDrag = { change, amount ->
                            dx += amount
                            driftY += change.position.y - change.previousPosition.y
                            change.historical.forEach { tracker.addPosition(it.uptimeMillis, it.position) }
                            tracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                        },
                        onDragEnd = {
                            val dy = kotlin.math.abs(driftY)
                            val vx = tracker.calculateVelocity().x
                            val deliberate = kotlin.math.abs(dx) > 2 * dy && dy <= 24.dp.toPx() &&
                                (kotlin.math.abs(dx) >= 48.dp.toPx() || kotlin.math.abs(vx) >= 1000.dp.toPx())
                            if (deliberate) {
                                val leftward = if (kotlin.math.abs(dx) >= 48.dp.toPx()) dx < 0 else vx < 0
                                val forward = if (isRtl) !leftward else leftward
                                latestHorizontalSwipe?.invoke(forward) ?: if (leftward) latestSwipeLeft() else latestSwipeRight()
                            }
                        }
                    )
                }
                .nestedScroll(swipeClose)
                // One detector for the island's whole life: a state change must not cut a finger that is already moving.
                .pointerInput(Unit) {
                    // Sum the moves: a fast flick can arrive as one batched event, and onDragStart reports where that event ended.
                    var dx = 0f
                    var dy = 0f
                    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { dx = 0f; dy = 0f; tracker.resetTracking() },
                        onVerticalDrag = { change, amount ->
                            dx += change.position.x - change.previousPosition.x
                            dy += amount
                            change.historical.forEach { tracker.addPosition(it.uptimeMillis, it.position) }
                            tracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                            swipeClose.follow(-dy)
                        },
                        onDragCancel = { swipeClose.release() },
                        onDragEnd = {
                            val mostlyVertical = kotlin.math.abs(dy) > kotlin.math.abs(dx)
                            swipeClose.release()
                            // The detector swallows the first touch slop; a short flick needs it back to count.
                            val travelled = if (dy == 0f) 0f else dy + kotlin.math.sign(dy) * viewConfiguration.touchSlop
                            if (mostlyVertical) swipeClose.finish(travelled, tracker.calculateVelocity().y)
                        }
                    )
                },
            verticalAlignment = Alignment.Top
        ) {
            // Main Island Pill Body. Fill colour and glow angle are read in draw only.
            val fillColorState = androidx.compose.animation.animateColorAsState(
                styleVisuals.fillColor,
                animationSpec = if (reduceMotion) androidx.compose.animation.core.snap() else tween(200),
                label = "island_fill"
            )
            val fillColorOf = { fillColorState.value }
            val surfaceColorOf = { fillColorState.value.let { it.copy(alpha = it.alpha * styleVisuals.fillAlpha) } }
            val borderAngle = rememberIslandBorderAngle(
                islandStyle.border, active = !reduceMotion && !state.isEmptyIsland()
            )
            val borderModifier = Modifier.islandStyleBorder(islandStyle.border, cornerRadius, borderAngle)
            val calibrating = calibration && state.isEmptyIsland()
            val fillVisuals = remember(styleVisuals, calibrating) {
                if (calibrating) IslandStyleVisuals(islandStyle.copy(opacity = islandStyle.opacity * CALIBRATION_FILL_ALPHA)) else styleVisuals
            }
            val calibrationColor = islandStyle.accentArgb?.let { Color(it) } ?: com.blur.notch.notificationbar.ui.theme.AppTheme.colors.pro
            val calibrationModifier = if (!calibrating) Modifier else Modifier
                .border(1.5.dp, calibrationColor, cornerRadius)
                .drawWithContent {
                    drawContent()
                    val c = calibrationCrosshair ?: return@drawWithContent
                    val centre = Offset(size.width / 2f + c.x.dp.toPx(), c.y.dp.toPx())
                    val arm = 6.dp.toPx()
                    val stroke = 1.5.dp.toPx()
                    drawLine(calibrationColor, centre - Offset(arm, 0f), centre + Offset(arm, 0f), stroke)
                    drawLine(calibrationColor, centre - Offset(0f, arm), centre + Offset(0f, arm), stroke)
                }

            Box(
                modifier = Modifier
                    .islandInspectableRegion("Shell")
                    .pointerInput(Unit) {
                        val pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
                            val sourceAtDown = latestActivityId
                            val stateAtDown = latestState
                            val startedDuringMorph = morph.renderState != stateAtDown || morph.content.value < 0.99f
                            while (true) {
                                val event = awaitPointerEvent(pass)
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    // Content moved under the finger: drop a tap, it could hit the wrong button.
                                    // A swipe is meant for the whole island, so a flick on a card still opening counts.
                                    val swiped = (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                                    if (!swiped && (startedDuringMorph || latestState != stateAtDown || latestActivityId != sourceAtDown) ||
                                        event.changes.any { it.id != down.id && it.pressed }
                                    ) change.consume()
                                    break
                                }
                            }
                        }
                    }
                    .then(Modifier.semantics { testTag = "island_surface" })
                    .animatedIslandDimensions({ morph.width.value.dp }, { morph.height.value.dp })
                    .onGloballyPositioned { reportMainBounds(it.boundsInRoot()) }
                    .graphicsLayer {
                        // Rubber-band: up to ~4% smaller and a resisted lift while the finger pulls the card up.
                        val lift = swipeLift.value
                        val pull = (lift / 96.dp.toPx()).coerceIn(0f, 1f)
                        scaleX = (1f + 0.015f * pressSwell) * (1f - 0.04f * pull)
                        scaleY = (1f + 0.02f * pressSwell) * (1f - 0.04f * pull)
                        translationY = -lift.coerceAtMost(96.dp.toPx()) * 0.25f
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                    }
                    // R-41: strokes sit before the clip so their outer half is not cut off.
                    .then(borderModifier)
                    .then(calibrationModifier)
                    .then(if (showRim) Modifier.islandRim(cornerRadius, rimAccent) else Modifier)
                    .clip(cornerRadius)
                    .semantics {
                        contentDescription = a11yDescription
                        // R-09: a HUD that does nothing on tap is not announced as a button.
                        if (isCompact && tapActs) role = Role.Button
                        customActions = a11yActions
                    }
                    .then(if (isCompact) Modifier.combinedClickable(
                        enabled = true,
                        interactionSource = interactionSource,
                        indication = null,
                        onClickLabel = openLabel,
                        onLongClickLabel = optionsLabel,
                        onClick = {
                            if (hapticEnabled && tapActs) {
                                islandView.performHapticFeedback(
                                    android.view.HapticFeedbackConstants.KEYBOARD_TAP
                                )
                            }
                            onTap()
                        },
                        onLongClick = {
                            if (hapticEnabled) {
                                islandView.performHapticFeedback(
                                    android.view.HapticFeedbackConstants.LONG_PRESS
                                )
                            }
                            onLongPress()
                        }
                    ) else Modifier.pointerInput(Unit) {
                        // D-33: expanded long press. Initial pass because the card's own clickables consume the down.
                        awaitEachGesture {
                            val pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
                            val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
                            val released = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                var moved = false
                                var lifted = false
                                while (!moved && !lifted) {
                                    val c = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id }
                                    moved = c == null || (c.pressed && (c.position - down.position).getDistance() > viewConfiguration.touchSlop)
                                    if (c != null && !c.pressed) {
                                        // Same up in the Final pass: a child button consumed it in Main, so it isn't an island tap.
                                        lifted = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Final)
                                            .changes.firstOrNull { it.id == down.id }?.isConsumed != true
                                        moved = !lifted
                                    }
                                }
                                lifted
                            }
                            // Expanded taps: only the flashlight card maps to an action (TORCH_OFF); others resolve to NONE.
                            if (released == true) {
                                if (hapticEnabled && latestIsTorch && latestTapEnabled) islandView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                                latestTap()
                            }
                            if (released == null) {
                                if (hapticEnabled) islandView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                                // #10: a long press on a card with an item opens its menu; other cards keep Quick Controls (D-33).
                                latestCardMenuTarget?.let { com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuState.open(it) }
                                latestLongPress()
                                do {
                                    val event = awaitPointerEvent(pass)
                                    event.changes.forEach { it.consume() }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                    })
                    .islandFill(fillVisuals, fillColorOf, cornerRadius),
                contentAlignment = if (isCompact || state.isFixedHeightPill()) Alignment.Center else Alignment.TopCenter
            ) {
                CompositionLocalProvider(LocalContentColor provides islandContentColor, LocalIslandAvailableControls provides availableControlActions,
                    LocalAppTypography provides com.blur.notch.notificationbar.ui.theme.AppTheme.typography.withIslandReferenceFonts(islandStyle.textWeight, islandStyle.font),
                    LocalAppFonts provides com.blur.notch.notificationbar.ui.theme.AppTheme.fonts.copy(body = islandStyle.font.textFamily(), display = islandStyle.font.displayFamily(), mono = islandStyle.font.textFamily()),
                    LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = islandStyle.font.textFamily(),
                        fontWeight = islandStyle.textWeight.applyTo(LocalTextStyle.current.fontWeight),
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false))) {
                    @Composable
                    fun MorphLayer(layerState: IslandDemoState, alphaOf: () -> Float, reveal: Boolean) {
                    val renderTarget = layerState
                    val renderIsCompact = renderTarget.isCompactPresentation()
                    val renderShellHorizontalInset = if (renderIsCompact && !renderTarget.layoutPolicy.ownsInset)
                        islandTokens.compactHorizontalInset else 0.dp
                    val (viewportWidth, viewportHeight) = renderDims[renderTarget] ?: (targetWidth to targetHeight)
                    val wingKey = renderTarget to (glyphOnly && renderIsCompact)
                    val reportWings = remember(wingKey, density) {
                        { leadingPx: Float, trailingPx: Float ->
                            // D-92: compact content draws at a scaled density; convert with the shell's.
                            val leading = leadingPx / density.density
                            val trailing = trailingPx / density.density
                            val old = measuredWings[wingKey]
                            // Grow at once, shrink only for a real change: "1:11" after "1:00" must not move the island every second.
                            fun steady(before: Float?, now: Float) = if (before != null && now <= before + 0.5f && before - now < WING_SLACK_DP) before else now
                            val next = steady(old?.first, leading) to steady(old?.second, trailing)
                            if (next != old) measuredWings[wingKey] = next
                        }
                    }
                    CompositionLocalProvider(com.blur.notch.notificationbar.ui.island.compact.LocalCompactWingsReporter provides
                        reportWings.takeIf { renderIsCompact }) {
                    IslandContentViewport(
                        targetWidth = (viewportWidth - renderShellHorizontalInset * 2).coerceAtLeast(1.dp),
                        // Fixed-height pills stay vertically centered inside their exact capsule height.
                        compact = renderIsCompact || renderTarget.isFixedHeightPill(),
                        compactHeight = viewportHeight,
                        maxExpandedHeight = minOf(maxContentHeight, renderSettings.maximumHeight ?: maxContentHeight,
                            renderSettings.height?.takeIf { !renderIsCompact } ?: maxContentHeight),
                        onContentHeight = { height ->
                            if (measuredHeights[renderTarget] != height) measuredHeights[renderTarget] = height
                        }
                    ) {
                    // `state` and its data change together, one frame before this layer starts to leave.
                    val isCurrent = renderTarget == state
                    val picture = androidx.compose.ui.graphics.rememberGraphicsLayer()
                    Box(Modifier.graphicsLayer {
                        val c = alphaOf()
                        alpha = c
                        // T5: content crossfades through a 10 dp blur (API 31+; BlurEffect is a no-op below).
                        renderEffect = if (!reduceMotion && c < 0.99f) {
                            val r = (1f - c) * 10f * this.density
                            if (r > 0.5f) androidx.compose.ui.graphics.BlurEffect(r, r) else null
                        } else null
                        val s = if (reveal) {
                            IslandMorphSpec.CONTENT_START_SCALE + (1f - IslandMorphSpec.CONTENT_START_SCALE) * c
                        } else 1f
                        // The content grows and shrinks with the shell, so its edges are never cut off on the way.
                        val full = viewportWidth.value
                        val fit = if (reduceMotion || full <= 0f) 1f else (morph.width.value / full).coerceIn(0.5f, 1f)
                        scaleX = s * fit
                        scaleY = s * fit
                        translationY = if (reveal) (1f - c) * IslandMorphSpec.CONTENT_START_SLIDE_DP * this.density else 0f
                        transformOrigin = if (renderIsCompact) androidx.compose.ui.graphics.TransformOrigin.Center else AppMotion.TopCenterTransform
                    }.drawWithContent {
                        // Content on its way out keeps its last picture: its data already belongs to the next state
                        // ("Call ended" without a name, "Charging 10%").
                        if (isCurrent || picture.size == androidx.compose.ui.unit.IntSize.Zero) picture.record { this@drawWithContent.drawContent() }
                        drawLayer(picture)
                    }) {
                    val targetState = renderTarget
                    IslandStyledTextScale(renderIsCompact || targetState.isFixedHeightPill(), islandStyle.textScale) {
                    // Reference sizes expanded content in sdp; scale content only so the container keeps real-dp geometry.
                    ReferenceSdpScale(enabled = targetState.layoutPolicy.useReferenceScale) {
                    val menu = shownMenu
                    if (menu != null && !renderIsCompact && targetState == state) {
                        com.blur.notch.notificationbar.ui.island.kit.IslandCardMenu(
                            menu, onHideItem = onHideItem, onMuteApp = onMuteApp, onOpenIslandSettings = onOpenIslandSettings
                        )
                    } else if (glyphOnly && targetState.isCompactPresentation()) {
                        // S3: with a companion bubble the main pill keeps only its leading glyph.
                        // Same size as the app icon it replaces: many glyphs fill their whole box, so no oversizing.
                        com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(startInset = CompactIconPair.leadingInset, endInset = 0.dp, leading = {
                            // A Live Update is known by its app, not by a generic bell.
                            if (liveActivityInfo?.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.LIVE_UPDATE)
                                PackageIcon(liveActivityInfo.sourcePackage, Modifier.size(CompactIconPair.leadingSize).clip(CircleShape), contentDescription = null)
                            else com.blur.notch.notificationbar.ui.island.compact.ActivityGlyph(liveActivityInfo?.kind, state = targetState,
                                size = CompactIconPair.leadingSize)
                        }, trailing = {})
                    } else when (targetState) {
                        IslandDemoState.Idle -> IdleCutoutContent()
                        IslandDemoState.Minimal -> MinimalPillContent()
                        IslandDemoState.MusicCompact -> com.blur.notch.notificationbar.ui.island.compact.PillMusicCompact(
                            albumArtUri = musicTrack?.albumArtUri,
                            isPlaying = musicIsPlaying
                        )
                        IslandDemoState.MusicExpanded -> ExpandedMusicCard(
                            track = musicTrack,
                            isPlaying = musicIsPlaying,
                            onPlayPause = { onControlAction(IslandControlAction.MusicPlayPause) },
                            onNext = { onControlAction(IslandControlAction.MusicNext) },
                            onPrevious = { onControlAction(IslandControlAction.MusicPrevious) },
                            onSeek = onMusicSeek
                        )
                        IslandDemoState.CallCompact -> if (!callIsDialing) {
                            com.blur.notch.notificationbar.ui.island.compact.PillCallCompact(durationSeconds = callDurationSeconds, showDuration = showCallDuration)
                        } else CompactDialingCallPill(
                            onEndCall = { onControlAction(IslandControlAction.CallEnd) }
                        )
                        // Expanded ongoing call = layout_notch_big_ongoing_system_call / _other_call.
                        IslandDemoState.CallExpanded -> ExpandedOngoingCallCard(
                            isDialing = callIsDialing,
                            showDuration = showCallDuration,
                            contact = callContact,
                            durationSeconds = callDurationSeconds,
                            sourcePackage = callSourcePackage,
                            isSpeakerOn = callIsSpeaker == true,
                            isMuted = callIsMuted == true,
                            onToggleSpeaker = { onControlAction(IslandControlAction.CallToggleSpeaker) },
                            onToggleMute = { onControlAction(IslandControlAction.CallToggleMute) },
                            onEndCall = { onControlAction(IslandControlAction.CallEnd) }
                        )
                        IslandDemoState.CallSummaryExpanded -> CallSummaryExpandedContent(
                            record = callSummary,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.VideoCallCallExpanded,
                        IslandDemoState.SharedMediaCallExpanded -> ExpandedOngoingCallCard(
                            contact = callContact,
                            durationSeconds = callDurationSeconds,
                            isSpeakerOn = callIsSpeaker == true,
                            isMuted = callIsMuted == true,
                            onToggleSpeaker = { onControlAction(IslandControlAction.CallToggleSpeaker) },
                            onToggleMute = { onControlAction(IslandControlAction.CallToggleMute) },
                            onEndCall = { onControlAction(IslandControlAction.CallEnd) }
                        )
                        // 61 banner on the kit: 36 red end control (48 touch), name, live duration.
                        IslandDemoState.OngoingCallBanner -> Row(
                            Modifier.fillMaxWidth().height(61.dp).padding(start = 8.dp, end = IslandLayout.textInset),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)
                        ) {
                            com.blur.notch.notificationbar.ui.island.expanded.IslandRoundControl(
                                glyph = PillGlyph.EndCall, onClick = { onControlAction(IslandControlAction.CallEnd) },
                                contentDescription = stringResource(R.string.w4i_c_end_call), size = 36.dp, fill = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red
                            )
                            com.blur.notch.notificationbar.ui.island.expanded.IslandLine(
                                callContact?.name ?: callContact?.phoneNumber ?: stringResource(R.string.w4i_c_call),
                                com.blur.notch.notificationbar.ui.island.tokens.IslandType.compactValue, Modifier.weight(1f)
                            )
                            OngoingCallBannerDuration(callDurationSeconds)
                        }
                        IslandDemoState.NotificationCompact -> CompactNotificationPill(
                            model = CompactNotificationModel(
                                appName = activeNotification?.appName.orEmpty(),
                                title = activeNotification?.title.orEmpty(),
                                message = activeNotification?.text.orEmpty(),
                                packageName = activeNotification?.packageName.orEmpty()
                            ),
                            isStacked = false
                        )
                        IslandDemoState.NotificationStacked -> CompactNotificationPill(
                            model = CompactNotificationModel(
                                appName = activeNotification?.appName.orEmpty(),
                                title = activeNotification?.title.orEmpty(),
                                message = activeNotification?.text.orEmpty(),
                                count = notifications.size,
                                packageName = activeNotification?.packageName.orEmpty()
                            ),
                            isStacked = true
                        )
                        IslandDemoState.NotificationWithMusicCompact -> NotificationWithMusicCompactContent(
                            notifications = notifications,
                            activeIndex = notificationActiveIndex,
                            track = musicTrack,
                            isPlaying = musicIsPlaying,
                            unseenCount = unseenNotificationCount
                        )
                        // C02/C03: one item = its detail, 2+ = newest-first pager; real actions, reply only with RemoteInput.
                        IslandDemoState.NotificationExpanded -> NotificationExpandedContent(
                            notifications = notifications,
                            activeIndex = notificationActiveIndex,
                            replyingNotificationId = replyingNotificationId,
                            replyAction = replyAction,
                            onSendReply = onSendReply,
                            onCancelReply = onCancelReply,
                            onNotificationAction = onNotificationAction,
                            onNotificationSelect = onNotificationSelect,
                            onNotificationDismiss = onNotificationDismiss,
                            onNotificationClearAll = onNotificationClearAll,
                            isCardExpanded = notificationUserExpanded,
                            clearedNotificationIds = clearedNotificationIds,
                            onBackgroundActionDone = onBackgroundActionDone
                        )
                        IslandDemoState.SilentModeCompact -> com.blur.notch.notificationbar.ui.island.compact.PillRingerCompact(RingerModeType.SILENT)
                        IslandDemoState.SilentModeExpanded -> ReferenceRingerBanner(
                            mode = ReferenceRingerMode.Silent
                        )
                        IslandDemoState.RingerModeExpanded -> ReferenceRingerBanner(
                            mode = when (ringerMode) {
                                RingerModeType.SILENT -> ReferenceRingerMode.Silent
                                RingerModeType.VIBRATE -> ReferenceRingerMode.Vibrate
                                RingerModeType.NORMAL -> ReferenceRingerMode.Ring
                            }
                        )
                        IslandDemoState.VibrateModeCompact -> com.blur.notch.notificationbar.ui.island.compact.PillRingerCompact(RingerModeType.VIBRATE)
                        IslandDemoState.NormalModeCompact -> com.blur.notch.notificationbar.ui.island.compact.PillRingerCompact(RingerModeType.NORMAL)
                        IslandDemoState.SilentModeLarge -> com.blur.notch.notificationbar.ui.island.compact.PillRingerLarge(RingerModeType.SILENT, ringerConfirmed)
                        IslandDemoState.NormalModeLarge -> com.blur.notch.notificationbar.ui.island.compact.PillRingerLarge(RingerModeType.NORMAL, ringerConfirmed)
                        IslandDemoState.VibrateModeLarge -> com.blur.notch.notificationbar.ui.island.compact.PillRingerLarge(RingerModeType.VIBRATE, ringerConfirmed)
                        IslandDemoState.FaceUnlockCompact ->
                            if (liveActivityInfo?.sourceStyle == com.blur.notch.notificationbar.ui.island.system.FACE_SCAN_STYLE)
                                com.blur.notch.notificationbar.ui.island.system.FaceScanCard(style = liveActivityInfo?.subtitle)
                            else com.blur.notch.notificationbar.ui.island.expanded.PillFaceUnlockCompact()
                        IslandDemoState.FingerprintUnlockCompact -> com.blur.notch.notificationbar.ui.island.system.FingerprintUnlockCard()
                        IslandDemoState.SystemEventAlert -> com.blur.notch.notificationbar.ui.island.system.SystemEventAlert(liveActivityInfo)
                        IslandDemoState.PrivacyDotCompact -> com.blur.notch.notificationbar.ui.island.system.PrivacyDotPill(liveActivityInfo)
                        IslandDemoState.IdleWidget -> com.blur.notch.notificationbar.ui.island.system.IdleWidgetPill(idleWidget)
                        IslandDemoState.TransferExpanded -> com.blur.notch.notificationbar.ui.island.system.TransferProgressExpanded(liveActivityInfo, onSourceAction = onLiveActivitySourceAction)
                        IslandDemoState.FaceCheckPill -> com.blur.notch.notificationbar.ui.island.expanded.PillFaceCheckPill()
                        IslandDemoState.RecordingSavedExpanded -> com.blur.notch.notificationbar.ui.island.system.RecordingSavedFromInfo(liveActivityInfo)
                        IslandDemoState.FlashlightCompact -> com.blur.notch.notificationbar.ui.island.expanded.PillFlashlightCompact()
                        IslandDemoState.FlashlightExpanded -> com.blur.notch.notificationbar.ui.island.expanded.PillFlashlightCard(
                            Modifier.pointerInput(Unit) {
                                detectVerticalDragGestures { change, dy -> change.consume(); latestTorchDrag(-dy / size.height) }
                            }
                        )
                        IslandDemoState.RingerVolumeCompact -> RingerVolumeCompactContent(level = ringerVolumeLevel)
                        IslandDemoState.MediaVolumeCompact -> MediaVolumeCompactContent(level = mediaVolumeHudLevel)
                        // Earbuds get the system Earbuds pill (glyph + battery ring); other devices keep the generic pill.
                        IslandDemoState.BluetoothConnected,
                        IslandDemoState.BluetoothConnecting -> if (targetState == IslandDemoState.BluetoothConnected &&
                            (bluetoothDeviceName.contains("pods", true) || bluetoothDeviceName.contains("buds", true))
                        ) com.blur.notch.notificationbar.ui.island.compact.PillEarbudsCompact(batteryPercent = bluetoothBatteryPercent)
                        else com.blur.notch.notificationbar.ui.island.expanded.ExpandedBluetoothCard(
                            deviceName = bluetoothDeviceName,
                            batteryPercent = bluetoothBatteryPercent,
                            connecting = targetState == IslandDemoState.BluetoothConnecting
                        )
                        IslandDemoState.ActionControlExpanded -> {
                            val effectiveStates = if (actionSystemStates.isEmpty()) {
                                mapOf(
                                    ActionSystemTile.WIFI to true,
                                    ActionSystemTile.BLUETOOTH to true,
                                    ActionSystemTile.MOBILE_DATA to false,
                                    ActionSystemTile.TORCH to true,
                                    ActionSystemTile.LOCATION to true,
                                    ActionSystemTile.DO_NOT_DISTURB to false
                                )
                            } else {
                                actionSystemStates
                            }
                            ActionControlExpandedContent(
                                systemTiles = actionSystemTiles,
                                systemStates = effectiveStates,
                                apps = actionApps,
                                contacts = actionContacts,
                                customActions = actionCustomActions,
                                onAppClick = onActionAppClick,
                                onContactClick = onActionContactClick,
                                onCustomActionClick = onCustomActionClick,
                                onSystemTileClick = onSystemTileClick,
                                brightnessLevel = brightnessLevel,
                                mediaVolumeLevel = mediaVolumeLevel,
                                onBrightnessChange = onBrightnessChange,
                                onMediaVolumeChange = onMediaVolumeChange,
                                notificationCount = actionNotificationCount,
                                onUtilityAction = onUtilityAction,
                                onOpenNotifications = onOpenNotifications
                            )
                        }
                        IslandDemoState.WelcomeExpanded -> {
                            val activeNudge by com.blur.notch.notificationbar.service.IslandStateManager.activeNudge.collectAsState()
                            com.blur.notch.notificationbar.ui.island.expanded.WelcomeIslandCard(
                                onGo = { onControlAction(IslandControlAction.WelcomeGo) },
                                onClose = { onControlAction(IslandControlAction.WelcomeClose) },
                                nudge = activeNudge
                            )
                        }
                        IslandDemoState.PremiumExpiryExpanded -> ExpandedExpiryAlertCard(
                            hoursRemaining = premiumHoursRemaining,
                            onRenew = { onControlAction(IslandControlAction.PremiumBuy) },
                            onDismiss = { onControlAction(IslandControlAction.PremiumDismiss) },
                            onWatchAd = if (canRenderIslandControl(IslandControlAction.PremiumWatchAd))
                                ({ onControlAction(IslandControlAction.PremiumWatchAd) }) else null
                        )
                        IslandDemoState.HotspotCompact -> com.blur.notch.notificationbar.ui.island.compact.CompactHotspotPill()
                        IslandDemoState.ChargingCompact -> com.blur.notch.notificationbar.ui.island.compact.PillChargingCompact(
                            batteryPercent = batteryPercent
                        )
                        IslandDemoState.ChargingExpanded -> ExpandedChargingCard(
                            batteryPercent = batteryPercent
                        )
                        IslandDemoState.LowBatteryCompact -> CompactBatteryPill(
                            model = CompactSystemModel(batteryPercent = batteryPercent, isCharging = false, isLowBattery = true)
                        )
                        IslandDemoState.LowBatteryExpanded -> ExpandedLowBatteryCard(
                            batteryPercent = batteryPercent
                        )
                        IslandDemoState.TimerCompact, IslandDemoState.TimerExpanded,
                        IslandDemoState.StopwatchCompact, IslandDemoState.StopwatchExpanded -> ClockIslandPresentation(
                            state = targetState,
                            activity = liveActivityInfo,
                            timerLabel = timerLabel,
                            timerRunning = timerRunning,
                            chronometerBase = chronometerBase.takeIf { chronometerShow } ?: 0L,
                            countDown = chronometerCountDown,
                            onControlAction = onControlAction,
                            onSourceAction = onLiveActivitySourceAction,
                        )
                        IslandDemoState.ActionControlCompact -> QuickControlIslandCompact()
                        IslandDemoState.VoiceMemoCompact -> VoiceRecordingIslandCompact(
                            durationText = com.blur.notch.notificationbar.data.notification.NotificationChronometerPolicy.format(
                                if (chronometerBase > 0L) com.blur.notch.notificationbar.ui.island.compact.rememberChronometerSeconds(chronometerBase, false) else 0L
                            )
                        )
                        IslandDemoState.VoiceMemoExpanded -> ExpandedRecordingCard(
                            isScreen = false,
                            durationSeconds = if (chronometerBase > 0L) com.blur.notch.notificationbar.ui.island.compact.rememberChronometerSeconds(chronometerBase, false) else 0L,
                            onStop = { onControlAction(IslandControlAction.VoiceMemoStop) }
                        )
                        // S1: system shows screen recording as the base island plus one breathing red dot; time lives in expanded.
                        IslandDemoState.ScreenRecordingCompact -> com.blur.notch.notificationbar.ui.island.compact.PillRecordingDot(reduceMotion)
                        IslandDemoState.ScreenRecordingExpanded -> ExpandedRecordingCard(
                            isScreen = true,
                            durationSeconds = if (chronometerBase > 0L) com.blur.notch.notificationbar.ui.island.compact.rememberChronometerSeconds(chronometerBase, false) else 0L,
                            onStop = { onControlAction(IslandControlAction.ScreenRecordingStop) }
                        )
                        IslandDemoState.ShortcutExpanded -> {
                            if (liveActivityInfo != null && liveActivityInfo.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.ASK_AI) {
                                AskAIIslandExpanded(
                                    promptText = laTitle.ifBlank { stringResource(R.string.w4i_c_ask_anything) },
                                    onClose = { onControlAction(IslandControlAction.IslandClose) }
                                )
                            } else {
                                ShortcutExpandedContent(onControlAction, laTitle, laSubtitle.ifBlank { null }, laProgress)
                            }
                        }
                        IslandDemoState.FocusModeExpanded -> {
                            if (liveActivityInfo != null && liveActivityInfo.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.FLASHLIGHT) {
                                FlashlightIslandExpanded(
                                    isOn = true,
                                    onToggle = { onControlAction(IslandControlAction.LiveActivityPrimary) }
                                )
                            } else {
                                FocusModeExpandedContent(laTitle, laSubtitle.ifBlank { null })
                            }
                        }
                        IslandDemoState.NearbyShareActivity -> NearbyShareTransferContent(laTitle, laSubtitle.ifBlank { null }, laProgress, onControlAction)
                        IslandDemoState.EarbudsConnected -> com.blur.notch.notificationbar.ui.island.expanded.ExpandedEarbudsCard(
                            name = laTitle.ifBlank { bluetoothDeviceName },
                            subtitle = laSubtitle.ifBlank { null },
                            batteries = com.blur.notch.notificationbar.ui.island.expanded.earbudBatteries(
                                liveActivityInfo?.primaryMetric, liveActivityInfo?.secondaryMetric, fallbackPercent = bluetoothBatteryPercent
                            )
                        )
                        IslandDemoState.SatelliteConnected -> SatelliteConnectionContent(
                            title = laTitle,
                            subtitle = laSubtitle,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.LocatorAlert -> LocatorAlertContent(laTitle, laSubtitle.ifBlank { null }, onControlAction)
                        IslandDemoState.MovedToPhone -> MovedToPhoneContent(laTitle, laSubtitle.ifBlank { null }, onControlAction)
                        IslandDemoState.DeliveryCompact -> com.blur.notch.notificationbar.ui.components.live.DeliveryIslandCompact(liveActivityInfo, laTitle)
                        IslandDemoState.DeliveryExpanded -> com.blur.notch.notificationbar.ui.components.live.DeliveryIslandExpanded(
                            info = liveActivityInfo,
                            title = laTitle,
                            subtitle = laSubtitle,
                            progressOverride = laProgress,
                            onCallAction = { onControlAction(IslandControlAction.LiveActivityPrimary) }
                        )
                        IslandDemoState.FlightCompact -> com.blur.notch.notificationbar.ui.components.live.FlightIslandCompact(liveActivityInfo, laTitle)
                        IslandDemoState.FlightExpanded -> com.blur.notch.notificationbar.ui.components.live.FlightIslandExpanded(
                            info = liveActivityInfo,
                            progressOverride = laProgress,
                            title = laTitle,
                            subtitle = laSubtitle
                        )
                        IslandDemoState.BasketballCompact -> com.blur.notch.notificationbar.ui.components.live.BasketballIslandCompact(liveActivityInfo, laTitle)
                        IslandDemoState.CricketCompact -> com.blur.notch.notificationbar.ui.components.live.CricketIslandCompact(liveActivityInfo, laTitle)
                        IslandDemoState.SportsCompact -> com.blur.notch.notificationbar.ui.components.live.SportsIslandCompact(liveActivityInfo, laTitle)
                        IslandDemoState.SportsExpanded -> com.blur.notch.notificationbar.ui.components.live.SportsIslandExpanded(
                            info = liveActivityInfo,
                            title = laTitle,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.NavigationCompact -> com.blur.notch.notificationbar.ui.components.live.NavigationIslandCompact(liveActivityInfo, laTitle)
                        IslandDemoState.TimerImage -> TimerImageReferenceContent(timerLabel)
                        // Same real pager as NotificationExpanded; the big picture comes from the notification itself.
                        IslandDemoState.NotificationImage -> NotificationExpandedContent(
                            notifications = notifications,
                            activeIndex = notificationActiveIndex,
                            replyingNotificationId = replyingNotificationId,
                            replyAction = replyAction,
                            onSendReply = onSendReply,
                            onCancelReply = onCancelReply,
                            onNotificationAction = onNotificationAction,
                            onNotificationSelect = onNotificationSelect,
                            onNotificationDismiss = onNotificationDismiss,
                            onNotificationClearAll = onNotificationClearAll,
                            isCardExpanded = notificationUserExpanded,
                            clearedNotificationIds = clearedNotificationIds,
                            onBackgroundActionDone = onBackgroundActionDone
                        )
                        // Incoming call = layout_notch_big_incoming_system_call / _other_call.
                        IslandDemoState.CallAvatars -> if (callParticipants.size > 1) GroupCallReferenceContent(
                            callParticipants,
                            onAccept = { onControlAction(IslandControlAction.CallAccept) },
                            onDecline = { onControlAction(IslandControlAction.CallDecline) },
                            canDecline = callCanDecline
                        ) else ExpandedIncomingCallCard(
                            contact = callContact,
                            sourcePackage = callSourcePackage,
                            canDecline = callCanDecline,
                            onAccept = { onControlAction(IslandControlAction.CallAccept) },
                            onDecline = { onControlAction(IslandControlAction.CallDecline) }
                        )
                        IslandDemoState.TransportActivity -> if (liveActivityInfo != null && liveActivityInfo.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.NAVIGATION) {
                            com.blur.notch.notificationbar.ui.components.live.NavigationIslandExpanded(
                                info = liveActivityInfo,
                                onControlAction = onControlAction
                            )
                        } else {
                            TransportReferenceContent(liveActivityInfo, onControlAction, laTitle, laSubtitle, laProgress)
                        }
                        IslandDemoState.AirplaneAlert -> AirplaneAlertContent(onControlAction)
                        IslandDemoState.FlightTrackerExpanded -> FlightTrackerReferenceContent(liveActivityInfo, laProgress, laTitle, laSubtitle)
                        IslandDemoState.ScreenMirroringAlert -> ScreenMirroringContent(
                            title = laTitle,
                            subtitle = laSubtitle,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.SubscriptionPricing -> {
                            if (liveActivityInfo != null && liveActivityInfo.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.WEATHER) {
                                WeatherIslandExpanded(
                                    cityName = laTitle,
                                    conditionText = laSubtitle,
                                    onWeatherClick = { onControlAction(IslandControlAction.LiveActivityOpen) }
                                )
                            } else {
                                com.blur.notch.notificationbar.ui.island.kit.IslandPaywallCard(
                                    hoursRemaining = null,
                                    onUnlock = { onControlAction(IslandControlAction.PremiumBuy) },
                                    onDismiss = { onControlAction(IslandControlAction.PremiumDismiss) },
                                    onWatchAd = if (canRenderIslandControl(IslandControlAction.PremiumWatchAd))
                                        ({ onControlAction(IslandControlAction.PremiumWatchAd) }) else null
                                )
                            }
                        }
                        IslandDemoState.MobileDataAlert -> MobileDataContent(onControlAction)
                        IslandDemoState.TransitRouteAlert -> TransitRouteContent(
                            title = laTitle,
                            subtitle = laSubtitle,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.WeatherExpanded -> WeatherIslandExpanded(
                            cityName = laTitle,
                            conditionText = laSubtitle,
                            onWeatherClick = { onControlAction(IslandControlAction.LiveActivityOpen) },
                            onRefresh = { onControlAction(IslandControlAction.SportsRefresh) },
                            onClose = { onControlAction(IslandControlAction.IslandClose) }
                        )
                        IslandDemoState.StandByClockExpanded -> StandByDigitalClockExpanded(
                            onClose = { onControlAction(IslandControlAction.IslandClose) }
                        )
                        IslandDemoState.BasketballExpanded -> com.blur.notch.notificationbar.ui.components.live.BasketballIslandExpanded(
                            info = liveActivityInfo,
                            title = laTitle,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.CricketExpanded -> com.blur.notch.notificationbar.ui.components.live.CricketIslandExpanded(
                            info = liveActivityInfo,
                            title = laTitle,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.NavigationExpanded -> com.blur.notch.notificationbar.ui.components.live.NavigationIslandExpanded(
                            info = liveActivityInfo,
                            title = laTitle,
                            onControlAction = onControlAction
                        )
                        IslandDemoState.DownloadCompact -> {
                            val done = liveActivityInfo != null && !liveActivityInfo.isRunning && liveActivityInfo.progress == 1f
                            if (liveActivityInfo?.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.LIVE_UPDATE)
                                CompactLiveUpdatePill(liveActivityInfo, laTitle)
                            else DownloadProgressCompactContent(progress = laProgress,
                                isPaused = liveActivityInfo?.isRunning == false && !done, done = done)
                        }
                        IslandDemoState.DownloadExpanded -> DownloadProgressExpandedContent(
                            title = laTitle,
                            subtitle = laSubtitle,
                            progress = laProgress,
                            activity = liveActivityInfo,
                            onSourceAction = onLiveActivitySourceAction
                        )
                    }
                    }
                    }
                    } // morph content layer
                    }
                    }
                    }
                    // Keyed, so content that starts to leave keeps its loaded picture and running animation.
                    listOfNotNull(morph.underState?.takeIf { it != morph.renderState }, morph.renderState).forEach { layer ->
                        androidx.compose.runtime.key(layer) {
                            MorphLayer(layer, { if (layer == morph.renderState) morph.content.value else morph.underAlpha.value },
                                reveal = layer == morph.renderState)
                        }
                    }
            }
        }

            if (companionBadgeKind != null) CompanionCornerBadge(companionBadgeKind)
            // Companion split bubble with authentic vendor liquid separation and merge springs
            // S2 bud: the bubble grows out of the pill's trailing edge joined by a metaball neck that thins and snaps free.
            if (showBudNeck) {
                Box(
                    Modifier
                        .animatedIslandDimensions({ animatedGap.value }, { bubbleSize })
                        .drawBehind { drawIslandBudNeck(bubbleProgressOf(), surfaceColorOf()) }
                )
            }
            if (showBubble) {
                Box(
                    modifier = Modifier
                        .animatedIslandDimensions({ animatedBubbleWidth.value }, { animatedSideSize.value })
                        .graphicsLayer {
                            val bubbleProgress = bubbleProgressOf()
                            val bud = 0.55f + 0.45f * bubbleProgress
                            scaleX = companionPressScale * bud
                            scaleY = companionPressScale * bud
                            alpha = (bubbleProgress * 2f).coerceAtMost(1f)
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .shadow(
                            elevation = 0.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black,
                            spotColor = auraColor.copy(alpha = 0.5f) // elevation 0: colour never drawn
                        )
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = companionContentDescription
                            role = Role.Button
                        }
                        .combinedClickable(
                            interactionSource = companionInteractionSource,
                            indication = null,
                            onClick = {
                                if (hapticEnabled) {
                                    islandView.performHapticFeedback(
                                        android.view.HapticFeedbackConstants.KEYBOARD_TAP
                                    )
                                }
                                onCompanionTap()
                            },
                            onLongClick = {
                                if (hapticEnabled) {
                                    islandView.performHapticFeedback(
                                        android.view.HapticFeedbackConstants.LONG_PRESS
                                    )
                                }
                                onCompanionLongPress()
                            }
                        )
                        // R-41: the circle is a compact surface, so it carries no rim.
                        .islandFill(styleVisuals, fillColorOf, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalContentColor provides islandContentColor, LocalIslandAvailableControls provides availableControlActions,
                    androidx.compose.ui.platform.LocalDensity provides com.blur.notch.notificationbar.ui.island.kit.compactClampedDensity(),
                    LocalAppTypography provides com.blur.notch.notificationbar.ui.theme.AppTheme.typography.withIslandReferenceFonts(islandStyle.textWeight, islandStyle.font),
                    LocalAppFonts provides com.blur.notch.notificationbar.ui.theme.AppTheme.fonts.copy(body = islandStyle.font.textFamily(), display = islandStyle.font.displayFamily(), mono = islandStyle.font.textFamily()),
                    LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = islandStyle.font.textFamily(),
                        fontWeight = islandStyle.textWeight.applyTo(LocalTextStyle.current.fontWeight),
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false))) {
                        AnimatedContent(
                        targetState = state,
                        contentKey = { it.morphDomain() },
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(contentDuration)) togetherWith fadeOut(tween(contentDuration))
                            } else {
                                AppMotion.bubbleContentEnter() togetherWith AppMotion.bubbleContentExit()
                            }
                        },
                        label = "bubble_content_morph"
                    ) { bubbleState ->
                        if (splitByActivity && mediaActivityCompanion) {
                            PillIcon(glyph = PillGlyph.Music, tint = IslandColors.CapsuleCyan, size = IslandLayout.bubbleGlyph)
                        } else if (splitByActivity) {
                            CompanionLiveBubble(companionContent, companionKind, companionWidth,
                                glyphSize = if (companionKind == com.blur.notch.notificationbar.data.model.LiveActivityKind.STOPWATCH)
                                    IslandLayout.compactGlyph else IslandLayout.bubbleGlyph)
                        } else
                        when (bubbleState) {
                            IslandDemoState.CallCompact -> {
                                OngoingCallIslandSide()
                            }
                            IslandDemoState.TimerCompact -> {
                                TimerProgressRing(progress = timerProgress, size = 21.dp, strokeWidth = 2.5.dp)
                            }
                            IslandDemoState.Minimal -> {
                                PillIcon(
                                    glyph = PillGlyph.Controls,
                                    tint = IslandColors.CapsuleCyan,
                                    size = 17.dp
                                )
                            }
                            IslandDemoState.NotificationStacked -> {
                                NotificationStackedSideContent(
                                    notifications = notifications,
                                    activeIndex = notificationActiveIndex
                                )
                            }
                            IslandDemoState.NotificationWithMusicCompact -> {
                                NotificationWithMusicSideContent(
                                    notifications = notifications,
                                    activeIndex = notificationActiveIndex,
                                    track = musicTrack,
                                    isPlaying = musicIsPlaying,
                                    unseenCount = unseenNotificationCount
                                )
                            }
                            IslandDemoState.ChargingCompact,
                            IslandDemoState.LowBatteryCompact -> {
                                ChargingIslandSide(percentage = batteryPercent)
                            }
                            IslandDemoState.SilentModeCompact,
                            IslandDemoState.VibrateModeCompact,
                            IslandDemoState.NormalModeCompact -> {
                                RingerModeSideContent(ringerMode)
                            }
                            IslandDemoState.MusicCompact -> {
                                MusicCompactSideContent(
                                    track = musicTrack,
                                    isPlaying = musicIsPlaying
                                )
                            }
                            // R-16: an unknown bubble state draws nothing rather than a misleading timer.
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
    }
}

/** Android Clock's firing timer: an alarm-kind source whose real actions are Stop / Add 1 min. */
internal fun isFiringClockTimer(info: com.blur.notch.notificationbar.data.model.LiveActivityInfo?): Boolean =
    info?.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.ALARM &&
        (info.title == "Timer" || info.sourceActions.any { it.label.contains("min", ignoreCase = true) })

@Composable
internal fun CompactIslandLayout(
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(
        modifier = modifier,
        startInset = 0.dp,
        endInset = 0.dp,
        leading = { leading() },
        trailing = { trailing() },
    )
}

// =============================================================================
// AUTHENTIC EXPANDED & COMPACT ISLAND IMPLEMENTATIONS
// =============================================================================

@Composable
private fun IdleCutoutContent() {
    // Pure vendor hardware cutout: 126pt OLED black, completely clean.
    Box(modifier = Modifier.fillMaxSize())
}

@Composable
private fun MinimalPillContent() {
    // Reference app floating small empty pill (110×35dp, solid black, cornerRadius 50dp).
    Box(modifier = Modifier.fillMaxSize())
}

@Composable
private fun MusicCompactSideContent(track: MusicTrack?, isPlaying: Boolean) {
    // Trailing half of relSmallMusicLayout: og_main_02_music_wave 25x20sdp,
    // padding 1sdp, lightblue #36c8f5 colorFilter.
    val composition by com.airbnb.lottie.compose.rememberLottieComposition(
        com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(com.blur.notch.notificationbar.R.raw.notch_music_wave)
    )
    com.airbnb.lottie.compose.LottieAnimation(
        composition = composition,
        iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
        isPlaying = isPlaying,
        modifier = Modifier
            .width(25.dp)
            .height(20.dp)
            .padding(1.dp)
            .graphicsLayer {
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF36C8F5))
            }
    )
}

@Composable
private fun MusicExpandedContent(
    track: MusicTrack?,
    isPlaying: Boolean,
    onControlAction: (IslandControlAction) -> Unit = {},
    onSeek: (Float) -> Unit = {},
    showScrubber: Boolean = true
) {
    // The supplied export is the paused/player-ready state; the play target
    // becomes a pause target only after the user activates it.
    MusicPlayerIsland(
        title = track?.title ?: stringResource(R.string.w4i_c_now_playing),
        artist = track?.artist ?: "",
        albumArtUri = track?.albumArtUri,
        isPlaying = isPlaying,
        currentTime = formatTrackTime(track?.positionMs ?: 0L),
        remainingTime = "-${formatTrackTime(((track?.durationMs ?: 0L) - (track?.positionMs ?: 0L)).coerceAtLeast(0L))}",
        initialProgress = if ((track?.durationMs ?: 0L) > 0L) {
            ((track?.positionMs ?: 0L).toFloat() / (track?.durationMs ?: 1L).toFloat()).coerceIn(0f, 1f)
        } else 0f,
        onPlayPause = { onControlAction(IslandControlAction.MusicPlayPause) },
        onPrevious = { onControlAction(IslandControlAction.MusicPrevious) },
        onNext = { onControlAction(IslandControlAction.MusicNext) },
        onAudioRoute = { onControlAction(IslandControlAction.MusicAudioRoute) },
        onSeek = onSeek,
        showScrubber = showScrubber
    )
}

private fun formatTrackTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

// -----------------------------------------------------------------------------
// 2. INCOMING CALL - MATCHING BlurNotch-6.svg EXACTLY!
// -----------------------------------------------------------------------------
// Own restart scope: the per-second tick recomposes only this text.
@Composable
private fun OngoingCallBannerDuration(startSeconds: Long) {
    val seconds = maxOf(startSeconds, rememberCallDurationSeconds())
    Text(if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
        else "%02d:%02d".format(seconds / 60, seconds % 60),
        style = com.blur.notch.notificationbar.ui.island.tokens.IslandType.status.copy(color = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green), maxLines = 1)
}

@Composable
private fun CallCompactContent(
    durationSeconds: Long,
    showDuration: Boolean,
    isDialing: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Leading: Phone handset glyph + Call Duration matching Figma Call Time.png
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PillIcon(
                glyph = PillGlyph.Phone,
                tint = IslandColors.CapsuleGreen,
                size = 13.dp
            )
            val durationText = when {
                isDialing -> stringResource(R.string.w4i_c_calling)
                showDuration -> {
                    val m = (durationSeconds / 60L).coerceAtLeast(0L)
                    val s = (durationSeconds % 60L).coerceAtLeast(0L)
                    "%d:%02d".format(m, s)
                }
                else -> "0:00"
            }
            Text(
                text = durationText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = IslandColors.CapsuleGreen,
                fontFamily = IslandReferenceFonts.Text,
                maxLines = 1,
                softWrap = false
            )
        }

        // Trailing: Live audio waveform animation (orange/green/white/orange bars)
        if (!isDialing && showDuration) {
            WaveformAnimation(
                modifier = Modifier.size(width = 22.dp, height = 13.dp),
                gradient = listOf(
                    com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange,
                    IslandColors.CapsuleGreen,
                    Color.White,
                    com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
                ),
                animated = true
            )
        }
    }
}

@Composable
private fun CallExpandedContent(
    onControlAction: (IslandControlAction) -> Unit = {},
    contact: ContactInfo? = null,
    canDecline: Boolean = true
) {
    IncomingCallIsland(
        name = contact?.name ?: contact?.phoneNumber ?: stringResource(R.string.w4i_c_call),
        label = stringResource(R.string.w4i_c_mobile),
        avatarUri = contact?.avatarUri,
        onAccept = { onControlAction(IslandControlAction.CallAccept) },
        onDecline = { onControlAction(IslandControlAction.CallDecline) },
        canDecline = canDecline
    )
}

// -----------------------------------------------------------------------------
// 3. NOTIFICATION ALERT (WHATSAPP / MESSAGES)
// -----------------------------------------------------------------------------
internal fun compactNotificationLabel(notification: NotificationInfo?, unseenCount: Int): String {
    val percent = notification?.let(NotificationLayoutPolicy::progressPercent)
    return when {
        percent != null -> "$percent%"
        unseenCount > 99 -> "99+"
        else -> unseenCount.coerceAtLeast(0).toString()
    }
}

@Composable
private fun NotificationCompactContent(notification: NotificationInfo?, unseenCount: Int) {
    val tokens = com.blur.notch.notificationbar.ui.theme.AppTheme.island
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PackageIcon(
            packageName = notification?.packageName,
            modifier = Modifier.size(tokens.compactIconSize).clip(CircleShape).islandInspectableRegion("Icon"),
            contentDescription = stringResource(R.string.w4i_c_app_icon, notification?.appName ?: stringResource(R.string.w4i_c_notification))
        )
        if (notification != null && NotificationLayoutPolicy.progressPercent(notification) != null)
            Text(compactNotificationLabel(notification, unseenCount), style = com.blur.notch.notificationbar.ui.theme.AppTheme.typography.caption,
                color = Color.White, maxLines = 1)
        else NotificationCountSymbol(unseenCount)
    }
}

@Composable
private fun NotificationStackedMainContent(
    notifications: List<NotificationInfo>, activeIndex: Int, unseenCount: Int
) = NotificationCompactContent(notifications.getOrNull(activeIndex) ?: notifications.firstOrNull(), unseenCount)

@Composable
private fun NotificationStackedSideContent(
    notifications: List<NotificationInfo>,
    activeIndex: Int
) {
    val secondary = if (notifications.size > 1) {
        notifications[(activeIndex.coerceIn(0, notifications.lastIndex) + 1) % notifications.size]
    } else {
        null
    }
    if (secondary != null) {
        PackageIcon(
            packageName = secondary.packageName,
            modifier = Modifier
                .size(21.dp)
                .clip(CircleShape),
            contentDescription = stringResource(R.string.w4i_c_app_icon, secondary.appName)
        )
    } else {
        com.blur.notch.notificationbar.ui.island.kit.IslandBadge(
            com.blur.notch.notificationbar.ui.island.compact.stackCountLabel(notifications.size), Color.White
        )
    }
}

@Composable
private fun NotificationWithMusicCompactContent(
    notifications: List<NotificationInfo>,
    activeIndex: Int,
    track: MusicTrack?,
    isPlaying: Boolean,
    unseenCount: Int
) {
    val notification = notifications.getOrNull(activeIndex) ?: notifications.firstOrNull()
    if (isPlaying) {
        CompactIslandLayout(
            leading = {
                Box(
                    modifier = Modifier
                        .size(IslandLayout.compactGlyph)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(IslandColors.Purple, IslandColors.Indigo, IslandColors.CapsuleCyan)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (track?.albumArtUri != null) {
                        UriArtwork(
                            uri = track.albumArtUri,
                            fallbackRes = com.blur.notch.notificationbar.R.drawable.music_album_art,
                            contentDescription = track.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        PillIcon(glyph = PillGlyph.Music, tint = Color.White, size = 14.dp)
                    }
                }
            },
            trailing = {
                LiveEqualizerMini(width = 17.dp, height = 19.dp, animated = isPlaying)
            }
        )
    } else {
        CompactIslandLayout(
            leading = {
                if (notification != null) {
                    PackageIcon(
                        packageName = notification.packageName,
                        modifier = Modifier
                            .size(IslandLayout.compactGlyph)
                            .clip(CircleShape),
                        contentDescription = stringResource(R.string.w4i_c_app_icon, notification.appName)
                    )
                }
            },
            trailing = {
                if (unseenCount > 0) com.blur.notch.notificationbar.ui.island.kit.IslandBadge(
                    compactNotificationLabel(null, unseenCount), Color.White,
                    filled = androidx.compose.ui.graphics.SolidColor(IslandLayout.surfaceRaised)
                )
            }
        )
    }
}

@Composable
private fun NotificationWithMusicSideContent(
    notifications: List<NotificationInfo>,
    activeIndex: Int,
    track: MusicTrack?,
    isPlaying: Boolean,
    unseenCount: Int
) {
    if (isPlaying) {
        val notification = notifications.getOrNull(activeIndex) ?: notifications.firstOrNull()
        Box(modifier = Modifier.size(IslandLayout.compactGlyph)) {
            PackageIcon(
                packageName = notification?.packageName,
                modifier = Modifier
                    .size(IslandLayout.compactGlyph)
                    .clip(CircleShape),
                contentDescription = stringResource(R.string.w4i_c_app_icon, notification?.appName ?: stringResource(R.string.w4i_c_notification))
            )
            if (unseenCount > 0) com.blur.notch.notificationbar.ui.island.kit.IslandBadge(
                compactNotificationLabel(null, unseenCount), Color.White, Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp),
                filled = androidx.compose.ui.graphics.SolidColor(IslandLayout.surfaceRaised)
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(IslandColors.Purple, IslandColors.CapsuleCyan)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (track?.albumArtUri != null) {
                UriArtwork(
                    uri = track.albumArtUri,
                    fallbackRes = com.blur.notch.notificationbar.R.drawable.music_album_art,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                PillIcon(glyph = PillGlyph.Music, tint = Color.White, size = 15.dp)
            }
        }
    }
}

@Composable
private fun NotificationExpandedContent(
    notifications: List<NotificationInfo>,
    activeIndex: Int,
    isCardExpanded: Boolean = false,
    onToggleExpand: (() -> Unit)? = null,
    replyingNotificationId: String? = null,
    replyAction: NotificationActionInfo? = null,
    onSendReply: (String) -> Unit = {},
    onCancelReply: () -> Unit = {},
    onNotificationAction: (NotificationInfo, NotificationActionInfo) -> Unit,
    onNotificationSelect: (String) -> Unit,
    onNotificationDismiss: (String) -> Unit,
    onNotificationClearAll: (List<String>) -> Unit,
    onHeightChange: ((androidx.compose.ui.unit.Dp) -> Unit)? = null,
    clearedNotificationIds: Set<String> = emptySet(),
    onBackgroundActionDone: (NotificationInfo) -> Unit = {},
) {
    val displayList = remember(notifications) { notifications }
    if (displayList.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IslandLayout.minHeight)
                .padding(horizontal = IslandLayout.textInset),
            contentAlignment = Alignment.Center
        ) {
            com.blur.notch.notificationbar.ui.island.expanded.IslandLine(stringResource(R.string.w4i_c_no_notifications), com.blur.notch.notificationbar.ui.island.tokens.IslandType.subtitle)
        }
        return
    }

    NotificationIslandExpandedPager(
        notifications = displayList,
        activeIndex = activeIndex,
        isCardExpanded = isCardExpanded,
        onToggleExpand = onToggleExpand?.let { toggle ->
            {
                displayList.getOrNull(activeIndex)?.let { onNotificationSelect(it.id) }
                toggle()
            }
        },
        replyingNotificationId = replyingNotificationId,
        replyAction = replyAction,
        onSendReply = onSendReply,
        onCancelReply = onCancelReply,
        onUserInteraction = {
            displayList.getOrNull(activeIndex)?.let { onNotificationSelect(it.id) }
        },
        onPageChanged = { newIdx ->
            // Pager emits its initial/programmatic page as well as user changes.
            // Do not turn an automatic peek into a sticky interaction on mount.
            if (newIdx in 0..displayList.lastIndex && newIdx != activeIndex) {
                onNotificationSelect(displayList[newIdx].id)
            }
        },
        onActionSelected = { notif, action ->
            onNotificationAction(notif, action)
        },
        onClearAll = { onNotificationClearAll(displayList.map { it.id }) },
        onDismiss = { notif ->
            onNotificationDismiss(notif.id)
        },
        onHeightChange = onHeightChange,
        clearedNotificationIds = clearedNotificationIds,
        onBackgroundActionDone = onBackgroundActionDone
    )
}

// -----------------------------------------------------------------------------
// 3B. SILENT MODE ALERT - MATCHING BlurNotch-9.svg EXACTLY!
// -----------------------------------------------------------------------------
@Composable
private fun SilentModeCompactContent() {
    RingerModeCompactContent(RingerModeType.SILENT)
}

@Composable
private fun SilentModeExpandedContent(onControlAction: (IslandControlAction) -> Unit = {}) {
    RingerModeIslandExpanded(
        mode = RingerModeType.SILENT,
        onToggle = { onControlAction(IslandControlAction.SilentToggle) }
    )
}

@Composable
private fun RingerModeExpandedContent(
    mode: RingerModeType,
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    RingerModeIslandExpanded(
        mode = mode,
        onToggle = { onControlAction(IslandControlAction.SilentToggle) }
    )
}

// -----------------------------------------------------------------------------
// REFERENCE SYSTEM INDICATORS
// -----------------------------------------------------------------------------

@Composable
private fun VibrateModeCompactContent() {
    RingerModeCompactContent(RingerModeType.VIBRATE)
}

@Composable
private fun NormalModeCompactContent() {
    RingerModeCompactContent(RingerModeType.NORMAL)
}

@Composable
private fun RingerModeCompactContent(mode: RingerModeType) {
    val tint = when (mode) {
        RingerModeType.SILENT -> IslandColors.CapsuleRed
        RingerModeType.VIBRATE -> IslandColors.Orange
        RingerModeType.NORMAL -> Color.White
    }
    val label = when (mode) {
        RingerModeType.SILENT -> stringResource(R.string.w4i_c_silent)
        RingerModeType.VIBRATE -> stringResource(R.string.w4i_c_vibrate)
        RingerModeType.NORMAL -> stringResource(R.string.w4i_c_ringer_on)
    }

    CompactIslandLayout(
        leading = { RingerModeGlyph(mode = mode, tint = tint, glyphSize = 16.dp) },
        trailing = {
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint
            )
        }
    )
}

/**
 * Detached companion for the compact ringer HUD. The reference treats the
 * mode glyph as a second island, while the main capsule retains the readable
 * mode label. Keep the mapping state-driven so a live AudioManager update
 * cannot leave the companion on a stale mode.
 */
@Composable
private fun RingerModeSideContent(mode: RingerModeType) {
    val tint = when (mode) {
        RingerModeType.SILENT -> IslandColors.Red
        RingerModeType.VIBRATE -> IslandColors.Orange
        RingerModeType.NORMAL -> Color.White
    }

    RingerModeGlyph(mode = mode, tint = tint, glyphSize = 19.dp)
}

@Composable
private fun RingerVolumeCompactContent(level: Float) {
    VolumeIndicatorContent(
        glyph = if (level <= 0f) PillGlyph.BellSlash else PillGlyph.Bell,
        label = stringResource(R.string.w4i_c_ringer),
        tint = Color.White,
        level = level
    )
}

@Composable
private fun MediaVolumeCompactContent(level: Float) {
    VolumeIndicatorContent(
        glyph = if (level <= 0f) PillGlyph.Mute else PillGlyph.Speaker,
        label = stringResource(R.string.w4i_c_volume),
        tint = Color.White,
        level = level
    )
}

@Composable
private fun SystemIndicatorContent(
    glyph: PillGlyph,
    label: String,
    tint: Color
) {
    CompactIslandLayout(
        leading = { PillIcon(glyph = glyph, tint = tint, size = 16.dp) },
        trailing = {
            Text(
                text = label,
                color = tint,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    )
}

@Composable
private fun VolumeIndicatorContent(
    glyph: PillGlyph,
    label: String,
    tint: Color,
    level: Float
) {
    val shownLevel by androidx.compose.animation.core.animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = if (LocalReducedMotion.current) androidx.compose.animation.core.snap()
            else tween(durationMillis = 90, easing = FastOutSlowInEasing),
        label = "volume_level"
    )
    val percent = (level.coerceIn(0f, 1f) * 100).toInt()
    // Full-width capsule: glyph, bar, live percent. The number tracks the stream immediately.
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$label $percent%" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)
    ) {
        PillIcon(
            glyph = glyph,
            tint = tint,
            size = IslandLayout.compactGlyph
        )
        com.blur.notch.notificationbar.ui.island.kit.IslandProgressBar(shownLevel, tint, Modifier.weight(1f))
        Text(
            text = "$percent",
            color = tint,
            style = com.blur.notch.notificationbar.ui.island.tokens.IslandType.compactValue,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun BluetoothConnectedContent(
    deviceName: String,
    batteryPercent: Int?,
    isConnecting: Boolean
) {
    if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) {
        CompactIslandLayout(
            leading = { PillIcon(PillGlyph.Bluetooth, tint = IslandColors.CapsuleCyan,
                size = com.blur.notch.notificationbar.ui.theme.AppTheme.island.compactIconSize) },
            trailing = { Text(if (isConnecting) stringResource(R.string.w4i_c_connecting) else stringResource(R.string.w4i_c_connected), maxLines = 1,
                color = Color.White, style = com.blur.notch.notificationbar.ui.theme.AppTheme.typography.caption) }
        )
        return
    }
    CompactIslandLayout(
        leading = {
            Box(
                modifier = Modifier
                    .size(IslandLayout.compactGlyph)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(IslandColors.CapsuleCyan, IslandColors.Blue))),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Bluetooth, tint = Color.White, size = 13.dp)
            }
        },
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = deviceName.ifBlank { stringResource(R.string.w4i_c_bluetooth_device) },
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isConnecting -> stringResource(R.string.w4i_c_connecting)
                        batteryPercent != null -> stringResource(R.string.w4i_c_connected_battery, batteryPercent.coerceIn(0, 100))
                        else -> stringResource(R.string.w4i_c_connected)
                    },
                    color = IslandColors.CapsuleCyan,
                    fontSize = 9.5.sp
                )
            }
        }
    )
}

// -----------------------------------------------------------------------------
// 5. BATTERY / FAST CHARGING
// -----------------------------------------------------------------------------
@Composable
private fun ChargingCompactContent(percentage: Int) {
    val value = percentage.coerceIn(0, 100)
    CompactIslandLayout(
        leading = {
            Box(
                modifier = Modifier
                    .size(IslandLayout.compactGlyph)
                    .clip(CircleShape)
                    .background(Color(0xFF30D158).copy(alpha = 0.22f))
                    .border(0.5.dp, Color(0xFF30D158).copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Charging, tint = Color(0xFF30D158), size = 12.dp)
            }
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$value%",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontFamily = IslandReferenceFonts.Text
                )
                MiniBatteryCapsule(
                    percentage = value,
                    tint = Color(0xFF30D158),
                    modifier = Modifier.size(width = 18.dp, height = 9.dp)
                )
            }
        }
    )
}

// -----------------------------------------------------------------------------
// 5B. LOW BATTERY ALERT
// -----------------------------------------------------------------------------
@Composable
private fun LowBatteryCompactContent(percentage: Int) {
    val value = percentage.coerceIn(0, 100)
    CompactIslandLayout(
        leading = {
            Box(
                modifier = Modifier
                    .size(IslandLayout.compactGlyph)
                    .clip(CircleShape)
                    .background(Color(0xFFFF453A).copy(alpha = 0.22f))
                    .border(0.5.dp, Color(0xFFFF453A).copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Battery, tint = Color(0xFFFF453A), size = 13.dp)
            }
        },
        trailing = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$value%",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF453A),
                    fontFamily = IslandReferenceFonts.Text
                )
                MiniBatteryCapsule(
                    percentage = value,
                    tint = Color(0xFFFF453A),
                    modifier = Modifier.size(width = 18.dp, height = 9.dp)
                )
            }
        }
    )
}

// -----------------------------------------------------------------------------
// 7. FLIGHT TRACKER (DELTA AIR LINES)
// -----------------------------------------------------------------------------
@Composable
private fun FlightCompactContent(title: String = "", subtitle: String = "") {
    CompactIslandLayout(
        leading = {
            PillIcon(glyph = PillGlyph.Airplane, tint = IslandColors.CapsuleCyan, size = 16.dp)
        },
        trailing = {
            Text(
                text = subtitle.ifBlank { "2h 15m" },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = IslandColors.CapsuleCyan,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

@Composable
private fun FlightExpandedContent(
    title: String = "",
    subtitle: String = "",
    progress: Float? = null
) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val scale = (maxWidth / 367.dp).coerceIn(0.68f, 1.15f)

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = title.ifBlank { "Delta Air Lines • DL 492" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp * scale)
                    ) {
                        Text(text = subtitle.ifBlank { "San Francisco" }, fontSize = 11.5.sp, color = IslandColors.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        PillIcon(
                            glyph = PillGlyph.NavigationRight,
                            tint = IslandColors.Gray,
                            size = 10.dp * scale
                        )
                        Text(text = "New York", fontSize = 11.5.sp, color = IslandColors.Gray)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(IslandColors.Green.copy(alpha = 0.2f))
                        .border(1.dp, IslandColors.Green.copy(alpha = 0.4f), RoundedCornerShape(percent = 50))
                        .padding(horizontal = 8.dp * scale, vertical = 4.dp * scale)
                ) {
                    Text(text = "ON TIME", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IslandColors.Green)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "SFO", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp * scale)
                        .height(3.dp * scale)
                        .background(IslandColors.Gray4)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((progress ?: 0f).coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .background(IslandColors.CapsuleCyan)
                    )
                }
                Text(text = "JFK", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Gate B14 • Terminal 2", fontSize = 11.sp, color = IslandColors.Gray)
                Text(text = "Alt: 36,000 ft • 2h 15m left", fontSize = 11.sp, color = IslandColors.CapsuleCyan, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// -----------------------------------------------------------------------------
// NAVIGATION (COMPACT)
// -----------------------------------------------------------------------------
@Composable
private fun NavigationCompactContent() {
    CompactIslandLayout(
        leading = {
            PillIcon(glyph = PillGlyph.Maps, tint = IslandColors.Blue, size = 16.dp)
        },
        trailing = {
            Text(text = "200m", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = IslandColors.Blue)
        }
    )
}

// -----------------------------------------------------------------------------
// EQUALIZER
// -----------------------------------------------------------------------------
@Composable
internal fun LiveEqualizerMini(
    modifier: Modifier = Modifier,
    color: Color? = null,
    width: Dp = 20.dp,
    height: Dp = 18.dp,
    animated: Boolean = true,
) {
    if (!animated || LocalReducedMotion.current) {
        androidx.compose.foundation.Canvas(modifier = modifier.size(width, height)) {
            val side = maxOf(size.width, size.height)
            drawIslandVector(
                vector = com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog.Waveform,
                tint = color ?: IslandColors.EqualizerPink, side = side,
                brush = if (color != null) null else Brush.linearGradient(
                    listOf(IslandColors.EqualizerPink, IslandColors.EqualizerBlue),
                    start = androidx.compose.ui.geometry.Offset(12.0056f, 12.0916f),
                    end = androidx.compose.ui.geometry.Offset(25.7094f, 12.0916f)))
        }
    } else WaveformAnimation(modifier = modifier.size(width, height), color = color, animated = true)

}

// =============================================================================
// NEW FIGMA Blur notch notification bar STATES (1-8)
// Extracted from Figma SVGs: design/reference/notch-reference/BlurNotch/*.svg
// =============================================================================

// -----------------------------------------------------------------------------
// AvatarCircle helper — reusable gradient avatar with initials
// Used by IncomingCallTwoAvatars (DI-3)
// -----------------------------------------------------------------------------
@Composable
private fun AvatarCircle(initials: String, gradientColors: List<Color>) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// -----------------------------------------------------------------------------
// DI-1: TIMER WITH IMAGE — BlurNotch-1.svg
// 86dp standard expanded capsule.
// Left: gradient image placeholder (square) + time label.
// Right: Canvas clock-face graphic + Play/Pause toggle buttons.
// Figma shows: image block, "15:30 — 30:00" timer label, circular clock with
// hands, and Play/Pause glyph buttons on dark bases.
// -----------------------------------------------------------------------------
@Composable
private fun TimerWithImageCompactContent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // LEFT COLUMN: image placeholder + timer label
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.weight(1f)
        ) {
            // Gradient image square (replaces PillIcon photo glyph)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(IslandColors.Gray, IslandColors.Gray)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(
                    glyph = PillGlyph.Camera,
                    tint = Color.White.copy(alpha = 0.7f),
                    size = 16.dp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "15:30",
                    color = IslandColors.Orange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = IslandReferenceFonts.Text
                )
                Text(
                    text = " — 30:00",
                    color = IslandColors.Gray,
                    fontSize = 10.sp,
                    fontFamily = IslandReferenceFonts.Text
                )
            }
        }

        // RIGHT COLUMN: Canvas clock + Play/Pause buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Canvas-drawn analog clock face
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2
                    val cy = size.height / 2
                    val r = (size.minDimension / 2) - 4

                    // Clock outline
                    drawCircle(
                        Color.White.copy(alpha = 0.15f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2f)
                    )
                    // Hour markers (12 dots)
                    for (i in 0 until 12) {
                        val angle = Math.toRadians(i * 30.0)
                        val dx = Math.cos(angle).toFloat() * (r - 4)
                        val dy = Math.sin(angle).toFloat() * (r - 4)
                        drawCircle(
                            Color.White.copy(alpha = 0.5f),
                            radius = 1.5f,
                            center = Offset(cx + dx, cy + dy)
                        )
                    }
                    // Clock hands — ~15:30 position
                    // Hour hand (~52.5 degrees from 12)
                    val hourAngle = Math.toRadians(90.0 + 15.0 * 2.5)
                    drawLine(
                        Color.White,
                        Offset(cx, cy),
                        Offset(
                            cx + Math.cos(hourAngle).toFloat() * r * 0.5f,
                            cy + Math.sin(hourAngle).toFloat() * r * 0.5f
                        ),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    // Minute hand (~180 degrees)
                    val minAngle = Math.toRadians(90.0 + 30.0 * 6.0)
                    drawLine(
                        Color.White,
                        Offset(cx, cy),
                        Offset(
                            cx + Math.cos(minAngle).toFloat() * r * 0.75f,
                            cy + Math.sin(minAngle).toFloat() * r * 0.75f
                        ),
                        strokeWidth = 2f,
                        cap = StrokeCap.Round
                    )
                    // Center dot
                    drawCircle(Color.White, radius = 2.5f, center = Offset(cx, cy))
                }
            }

            // Play/Pause toggle row on dark bases
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(IslandColors.Gray4),
                    contentAlignment = Alignment.Center
                ) {
                    PillIcon(
                        glyph = PillGlyph.Pause,
                        tint = IslandColors.Orange,
                        size = 12.dp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(IslandColors.Gray4),
                    contentAlignment = Alignment.Center
                ) {
                    PillIcon(
                        glyph = PillGlyph.Forward,
                        tint = Color.White,
                        size = 12.dp
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// DI-2: NOTIFICATION WITH IMAGE — BlurNotch-2.svg
// 86dp standard expanded capsule with image thumbnail,
// sender/labels, and message preview.
// -----------------------------------------------------------------------------
@Composable
private fun NotificationImageCompactContent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Image thumbnail (16:9 aspect, rounded)
        Box(
            modifier = Modifier
                .size(36.dp, 20.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Brush.linearGradient(listOf(IslandColors.Blue, IslandColors.Blue))),
            contentAlignment = Alignment.Center
        ) {
            PillIcon(
                glyph = PillGlyph.Chat,
                tint = Color.White,
                size = 12.dp
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Messages",
                    color = IslandColors.Gray,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(6.dp))
                PillIcon(
                    glyph = PillGlyph.Check,
                    tint = IslandColors.Green,
                    size = 8.dp
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "Dad",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "Almost there! Don't forget to bring...",
                color = IslandColors.Gray,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// -----------------------------------------------------------------------------
// DI-3: INCOMING CALL WITH TWO AVATARS — BlurNotch-3.svg
// 86dp standard expanded capsule showing two gradient avatar circles (TM/OC) and
// an "Incoming Call" label.
// Figma shows: two 24dp circular gradient avatars + "Incoming Call" text.
// -----------------------------------------------------------------------------
@Composable
private fun IncomingCallTwoAvatarsContent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarCircle(
                initials = "TM",
                gradientColors = listOf(IslandColors.Orange, IslandColors.Yellow)
            )
            Spacer(modifier = Modifier.width(8.dp))
            AvatarCircle(
                initials = "OC",
                gradientColors = listOf(IslandColors.Green, IslandColors.Mint)
            )
        }

        Text(
            text = "Incoming Call",
            color = IslandColors.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// -----------------------------------------------------------------------------
// DI-4: TRANSPORT LIVE ACTIVITY — BlurNotch-4.svg
// 148dp activity sheet: airplane icon + "2h 15m" + route label.
// Figma shows airplane glyph, duration, and "San Francisco → New York" route.
// -----------------------------------------------------------------------------
@Composable
private fun TransportLiveActivityCompactContent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PillIcon(
                glyph = PillGlyph.Airplane,
                tint = IslandColors.CapsuleCyan,
                size = 14.dp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "2h 15m",
                color = IslandColors.CapsuleCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = IslandReferenceFonts.Text
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "San Francisco",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            PillIcon(
                glyph = PillGlyph.NavigationRight,
                tint = Color.White,
                size = 9.dp
            )
            Text(
                text = "New York",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// -----------------------------------------------------------------------------
// DI-5: FLIGHT TRACKER DETAIL — BlurNotch-5.svg
// 144dp activity sheet: Delta flight info with ON TIME badge, SFO→JFK progress bar,
// gate/altitude details.
// Figma shows: airline label, ON TIME pill, route progress bar, gate +
// altitude row, plus an airplane icon.
// -----------------------------------------------------------------------------
@Composable
private fun FlightTrackerDetailCompactContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding)
    ) {
        // TOP ROW: airline label + ON TIME badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PillIcon(
                    glyph = PillGlyph.Airplane,
                    tint = Color.White,
                    size = 13.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Delta • DL 492",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(IslandColors.Green.copy(alpha = 0.2f))
                    .border(
                        1.dp,
                        IslandColors.Green.copy(alpha = 0.4f),
                        RoundedCornerShape(percent = 50)
                    )
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "ON TIME",
                    color = IslandColors.Green,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // ROUTE PROGRESS BAR: SFO → JFK with teal fill at 60%
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "SFO",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .padding(horizontal = 6.dp)
                    .background(IslandColors.Gray4)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .fillMaxHeight()
                        .background(IslandColors.CapsuleCyan)
                )
            }
            Text(
                text = "JFK",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // BOTTOM ROW: Gate + Altitude
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Gate B14 • Terminal 2",
                color = IslandColors.Gray,
                fontSize = 9.5.sp
            )
            Text(
                text = "Alt: 36,000 ft",
                color = IslandColors.CapsuleCyan,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// -----------------------------------------------------------------------------
// DI-6: DELIVERY ORDER — BlurNotch-6.svg
// 144dp activity sheet: Chipotle-style order card with 70% progress bar, driver info,
// and phone button.
// Figma shows: torch/logo icon, "Order #..." text, progress bar, "Picked up"
// status, driver name + star rating + phone button.
// -----------------------------------------------------------------------------
@Composable
private fun DeliveryOrderCompactContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding)
    ) {
        // HEADER: logo + order id
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(IslandColors.Orange),
                    contentAlignment = Alignment.Center
                ) {
                    PillIcon(
                        glyph = PillGlyph.Torch,
                        tint = Color.Black,
                        size = 13.dp
                    )
                }
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Order #8492",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            // Status pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(IslandColors.Orange.copy(alpha = 0.2f))
                    .border(
                        1.dp,
                        IslandColors.Orange.copy(alpha = 0.4f),
                        RoundedCornerShape(percent = 50)
                    )
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "PICKED UP",
                    color = IslandColors.Orange,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // PROGRESS BAR at 70%
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(IslandColors.Gray4)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .fillMaxHeight()
                    .background(IslandColors.Orange)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // DRIVER INFO + PHONE BUTTON
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Marco • Vespa Sprint • 4.9",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(3.dp))
                PillIcon(glyph = PillGlyph.Star, tint = IslandColors.Yellow, size = 9.dp)
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(IslandColors.Green),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(
                    glyph = PillGlyph.Phone,
                    tint = Color.White,
                    size = 12.dp
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// DI-7: SPORTS SCORE — BlurNotch-7.svg
// 144dp activity sheet: "UEFA Champions League" live match card with LIVE dot,
// Real Madrid 2-1 Man City, match details.
// Figma shows: league title, LIVE indicator, score, team names + scorers,
// and "Quarter-Final • 2nd Leg" footer.
// -----------------------------------------------------------------------------
@Composable
private fun SportsScoreCompactContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding)
    ) {
        // HEADER: league + LIVE
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "UEFA Champions League",
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(5.dp).clip(CircleShape).background(IslandColors.Green)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "78'",
                    color = IslandColors.Green,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // SCORE ROW with teams
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(0.4f), horizontalAlignment = Alignment.Start) {
                Text(
                    text = "Real Madrid",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Vini Jr 34', Jude 67'",
                    color = IslandColors.Gray,
                    fontSize = 8.5.sp
                )
            }
            Text(
                text = "2 - 1",
                color = IslandColors.Yellow,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = IslandReferenceFonts.Text
            )
            Column(modifier = Modifier.weight(0.4f), horizontalAlignment = Alignment.End) {
                Text(
                    text = "Man City",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "De Bruyne 51'",
                    color = IslandColors.Gray,
                    fontSize = 8.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // FOOTER
        Text(
            text = "Quarter-Final • 2nd Leg (Agg: 4 - 4)",
            color = IslandColors.Gray,
            fontSize = 9.sp
        )
    }
}

// -----------------------------------------------------------------------------
// DI-8: NAVIGATION ROUTE — BlurNotch-8.svg
// Shared 36.67dp compact height: location arrow, "200m" distance,
// chevron, and route dots.
// Figma shows: LocationArrow glyph, "200m" label, ChevronRight, and three
// route-dot indicators.
// -----------------------------------------------------------------------------
@Composable
private fun NavigationRouteCompactContent() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(IslandLayout.legacyCardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PillIcon(
                glyph = PillGlyph.Location,
                tint = IslandColors.Blue,
                size = 16.dp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "200m",
                color = IslandColors.Blue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = IslandReferenceFonts.Text
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            PillIcon(
                glyph = PillGlyph.ChevronRight,
                tint = IslandColors.Blue,
                size = 14.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            // Three route dots
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(IslandColors.Blue.copy(alpha = 0.4f))
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(IslandColors.Blue.copy(alpha = 0.25f))
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(IslandColors.Blue.copy(alpha = 0.15f))
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// AUDITED FIGMA PROTOTYPE COMPOSABLES
// -----------------------------------------------------------------------------

@Composable
private fun VideoCallAudioExpandedContent(
    variant: OngoingCallVariant,
    onControlAction: (IslandControlAction) -> Unit = {},
    name: String = stringResource(R.string.w4i_c_call),
    duration: String = "02:45",
    avatarUri: String? = null,
    isDialing: Boolean = false,
    isMutedState: Boolean? = null,
    isSpeakerState: Boolean? = null
) {
    OngoingCallIslandExpanded(
        name = if (variant == OngoingCallVariant.SharedMedia) "Asia Wild Nature" else name,
        avatarUri = if (variant == OngoingCallVariant.SharedMedia) null else avatarUri,
        label = when {
            variant == OngoingCallVariant.SharedMedia -> "For me 〉"
            isDialing -> stringResource(R.string.w4i_c_calling)
            variant == OngoingCallVariant.VideoCall -> stringResource(R.string.w4i_c_video_call_audio)
            else -> stringResource(R.string.w4i_c_mobile_call)
        },
        duration = if (isDialing) stringResource(R.string.w4i_c_calling) else duration,
        variant = variant,
        isMutedState = isMutedState,
        isSpeakerState = isSpeakerState,
        onControlAction = onControlAction
    )
}
