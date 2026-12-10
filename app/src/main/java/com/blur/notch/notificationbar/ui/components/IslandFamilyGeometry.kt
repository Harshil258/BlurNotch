package com.blur.notch.notificationbar.ui.components

/** V4.3 design-equivalent dp targets. No notification policy or timers live here. */
enum class IslandGeometryFamily { OwnerMinimal, Idle, StatusCompact, ContextualAlert, ActivityExpanded }
data class IslandGeometryTarget(val family: IslandGeometryFamily, val width: Float, val height: Float, val radius: Float)
data class IslandSurfaceGeometry(val width: Float, val height: Float, val radius: Float)

/** The only island size tokens. Values are reference pt on the 393 canvas, scaled by [scale]. */
object PillIslandSpec {
    const val baselineWidthDp = 411
    internal fun scaleForWidth(smallestWidthDp: Int): Float =
        smallestWidthDp.takeIf { it > 0 }?.coerceIn(320, baselineWidthDp)?.div(393f) ?: (baselineWidthDp / 393f)

    internal val scale: Float
        get() = scaleForWidth(runCatching {
            android.content.res.Resources.getSystem().configuration.smallestScreenWidthDp
        }.getOrDefault(baselineWidthDp))
    val contentScale: Float get() = scale
    val pillHeight: Float get() = 36.67f * scale
    val idleWidth: Float get() = 125.33f * scale
    val wideAlertWidth: Float get() = 313f * scale // ref 479172 pixels: 313.2
    val expandedWidth: Float get() = 369f * scale // ref photos (voice memo, recording, saved banners): 369
    val expandedRadius: Float get() = 44f * scale
    /** D-89: widest concentric card; covers phones up to ~480 dp (Fold outer is 443) so side inset == top inset. */
    const val expandedMaxWidth = 460f
    /** D-89: default island top inset from the display top (iOS 11 pt); the overlay passes the real one. */
    const val defaultTopInset = 11f
    val recordingBannerHeight: Float get() = 83.3f * scale // ref photos 23-22-52/55
    val sideInset: Float get() = (393f - 369f) / 2f * scale
    /** Empty base pill that content swaps pass through (0.345 of screen, measured). */
    val waistWidth: Float get() = 135.5f * scale
    val silentAlertWidth: Float get() = 247.7f * scale // ref 486215 pixels (expanded ringer alert)
    // D-92: measured system-indicator capsules (pre-D-89 widths); silent and wide alerts reuse the tokens above.
    val ringAlertWidth: Float get() = 211f * scale // ref 486215 pixels: 210.8
    val vibrateAlertWidth: Float get() = 232f * scale
    val bluetoothAlertWidth: Float get() = 230f * scale
    val hotspotAlertWidth: Float get() = 160f * scale
    val faceCheckPillWidth: Float get() = 186.3f * scale // 465525 1.2-2.3 s
    val recordingMinimalWidth: Float get() = 172f * scale // base island + one dot, 0.453 of screen (v7)
    /** D-89: camera clearance on each side of the cutout, and the smallest centre gap of a hugging compact. */
    const val cutoutClearance = 4f
    /** D-92: indicator labels keep a calmer 10 dp from the camera; a capsule grows rather than crowd it. */
    const val indicatorClearance = 10f
    const val minCentreGap = 12f
    val largeRingerHeight: Float get() = 56f * scale
    val silentLargeWidth: Float get() = 285f * scale
    val ringLargeWidth: Float get() = 258f * scale
    val vibrateLargeWidth: Float get() = 272f * scale
    /** Detached activity bubble: a circle exactly [pillHeight], [splitGap] from the main pill. */
    val splitGap: Float get() = 8.2f * scale // settled: stopwatch 9.2 (439310), torch 7.2-8.2 (446894)
    val companionWideWidth: Float get() = 45f * scale // Apple minimal view: 36.67 grows to 45 only when its text needs it
    val splitMainWidth: Float get() = 160f * scale
    val timerExpandedHeight: Float get() = 86f * scale // ref 439310 pixels; scales with width (R-32)
    val faceUnlockWidth: Float get() = 145f * scale // D-34: 145 x 148, R 39, smoothing 0.8
    val faceUnlockHeight: Float get() = 148f * scale
    val faceUnlockRadius: Float get() = 39f * scale
    val flashlightWidth: Float get() = 241f * scale // v3 2.6 s
    val flashlightHeight: Float get() = 348f * scale
    val flashlightRadius: Float get() = 73f * scale
}

internal data class IslandLayoutPolicy(
    val compact: Boolean = false,
    val scaffold: Boolean = false,
    val measured: Boolean = false,
    val ownsInset: Boolean = false,
    val companion: Boolean = false,
    val fixedHeight: Boolean = false,
) {
    val useReferenceScale: Boolean get() = !compact && !measured && !scaffold
}

internal val IslandDemoState.layoutPolicy: IslandLayoutPolicy
    get() = islandLayoutPolicies.getValue(this)

private val islandLayoutPolicies = IslandDemoState.entries.associateWith { state ->
    when (state) {
        IslandDemoState.Idle,
        IslandDemoState.Minimal -> IslandLayoutPolicy(compact = true)

        // Live-value wings sit on CompactPillSlots like every compact, so the shell must not add a second inset.
        IslandDemoState.IdleWidget,
        IslandDemoState.DeliveryCompact,
        IslandDemoState.FlightCompact,
        IslandDemoState.SportsCompact,
        IslandDemoState.BasketballCompact,
        IslandDemoState.CricketCompact,
        IslandDemoState.NavigationCompact,
        IslandDemoState.MusicCompact,
        IslandDemoState.CallCompact,
        IslandDemoState.ChargingCompact,
        IslandDemoState.HotspotCompact,
        IslandDemoState.LowBatteryCompact,
        IslandDemoState.SilentModeCompact,
        IslandDemoState.NotificationCompact,
        IslandDemoState.NotificationStacked,
        IslandDemoState.TimerCompact,
        IslandDemoState.VibrateModeCompact,
        IslandDemoState.NormalModeCompact,
        IslandDemoState.BluetoothConnected,
        IslandDemoState.BluetoothConnecting,
        IslandDemoState.ActionControlCompact,
        IslandDemoState.VoiceMemoCompact,
        IslandDemoState.ScreenRecordingCompact,
        IslandDemoState.FaceCheckPill,
        IslandDemoState.StopwatchCompact,
        IslandDemoState.FlashlightCompact,
        IslandDemoState.SystemEventAlert,
        IslandDemoState.PrivacyDotCompact,
        IslandDemoState.DownloadCompact -> IslandLayoutPolicy(compact = true, ownsInset = true)

        IslandDemoState.NotificationWithMusicCompact -> IslandLayoutPolicy(compact = true, companion = true)

        IslandDemoState.MusicExpanded,
        IslandDemoState.CallExpanded,
        IslandDemoState.VideoCallCallExpanded,
        IslandDemoState.SharedMediaCallExpanded,
        IslandDemoState.VoiceMemoExpanded,
        IslandDemoState.ScreenRecordingExpanded,
        IslandDemoState.AirplaneAlert,
        IslandDemoState.ScreenMirroringAlert,
        IslandDemoState.MobileDataAlert,
        IslandDemoState.TransitRouteAlert,
        IslandDemoState.ShortcutExpanded,
        IslandDemoState.FocusModeExpanded,
        IslandDemoState.SatelliteConnected,
        IslandDemoState.LocatorAlert,
        IslandDemoState.MovedToPhone,
        IslandDemoState.DeliveryExpanded,
        IslandDemoState.DownloadExpanded,
        IslandDemoState.NearbyShareActivity,
        IslandDemoState.FlightExpanded,
        IslandDemoState.NavigationExpanded,
        IslandDemoState.EarbudsConnected,
        IslandDemoState.SportsExpanded,
        IslandDemoState.CricketExpanded,
        IslandDemoState.BasketballExpanded,
        IslandDemoState.NotificationExpanded,
        IslandDemoState.NotificationImage,
        IslandDemoState.PremiumExpiryExpanded,
        IslandDemoState.SubscriptionPricing,
        IslandDemoState.WelcomeExpanded,
        IslandDemoState.CallSummaryExpanded,
        IslandDemoState.CallAvatars,
        IslandDemoState.ActionControlExpanded,
        IslandDemoState.TimerImage,
        IslandDemoState.TransportActivity,
        IslandDemoState.FlightTrackerExpanded,
        IslandDemoState.WeatherExpanded,
        IslandDemoState.StandByClockExpanded,
        IslandDemoState.TransferExpanded -> IslandLayoutPolicy(scaffold = true)

        IslandDemoState.TimerExpanded,
        IslandDemoState.StopwatchExpanded,
        IslandDemoState.FlashlightExpanded,
        IslandDemoState.RecordingSavedExpanded -> IslandLayoutPolicy(measured = true)

        IslandDemoState.FaceUnlockCompact,
        IslandDemoState.FingerprintUnlockCompact -> IslandLayoutPolicy(measured = true, ownsInset = true)

        IslandDemoState.MediaVolumeCompact,
        IslandDemoState.RingerVolumeCompact -> IslandLayoutPolicy(measured = true, fixedHeight = true)

        IslandDemoState.SilentModeLarge,
        IslandDemoState.NormalModeLarge,
        IslandDemoState.VibrateModeLarge -> IslandLayoutPolicy(measured = true, ownsInset = true, fixedHeight = true)
        else -> IslandLayoutPolicy()
    }
}

/** D-92: how a state's width is decided. */
enum class IslandWidthRule { Minimal, LiveHug, IndicatorCapsule, Shaped }

/** D-89 / D-92: live content hugs around the camera; system indicators keep their measured capsule. */
internal val IslandDemoState.hugsContent: Boolean get() = IslandFamilyGeometry.widthRule(this) == IslandWidthRule.LiveHug
internal val IslandDemoState.isIndicatorCapsule: Boolean get() = IslandFamilyGeometry.widthRule(this) == IslandWidthRule.IndicatorCapsule

object IslandFamilyGeometry {
    /** D-92: the category table. Exhaustive so a new state must pick a rule. */
    fun widthRule(state: IslandDemoState): IslandWidthRule = when (state) {
        IslandDemoState.Idle, IslandDemoState.Minimal -> IslandWidthRule.Minimal

        IslandDemoState.MusicCompact, IslandDemoState.NotificationCompact, IslandDemoState.NotificationStacked,
        IslandDemoState.NotificationWithMusicCompact, IslandDemoState.CallCompact, IslandDemoState.TimerCompact,
        IslandDemoState.StopwatchCompact, IslandDemoState.NavigationCompact, IslandDemoState.DownloadCompact,
        IslandDemoState.DeliveryCompact, IslandDemoState.FlightCompact, IslandDemoState.SportsCompact,
        IslandDemoState.CricketCompact, IslandDemoState.BasketballCompact, IslandDemoState.VoiceMemoCompact,
        IslandDemoState.ActionControlCompact, IslandDemoState.IdleWidget -> IslandWidthRule.LiveHug

        IslandDemoState.SilentModeCompact, IslandDemoState.NormalModeCompact, IslandDemoState.VibrateModeCompact,
        IslandDemoState.ChargingCompact, IslandDemoState.LowBatteryCompact, IslandDemoState.BluetoothConnected,
        IslandDemoState.BluetoothConnecting, IslandDemoState.HotspotCompact, IslandDemoState.FaceCheckPill,
        IslandDemoState.FlashlightCompact, IslandDemoState.ScreenRecordingCompact, IslandDemoState.SystemEventAlert,
        IslandDemoState.PrivacyDotCompact -> IslandWidthRule.IndicatorCapsule

        IslandDemoState.MusicExpanded, IslandDemoState.CallExpanded, IslandDemoState.CallSummaryExpanded,
        IslandDemoState.VideoCallCallExpanded, IslandDemoState.SharedMediaCallExpanded, IslandDemoState.OngoingCallBanner,
        IslandDemoState.NotificationExpanded, IslandDemoState.SilentModeExpanded, IslandDemoState.RingerModeExpanded,
        IslandDemoState.SilentModeLarge, IslandDemoState.NormalModeLarge, IslandDemoState.VibrateModeLarge,
        IslandDemoState.FaceUnlockCompact, IslandDemoState.FingerprintUnlockCompact, IslandDemoState.FlashlightExpanded,
        IslandDemoState.RingerVolumeCompact, IslandDemoState.MediaVolumeCompact, IslandDemoState.ActionControlExpanded,
        IslandDemoState.PremiumExpiryExpanded, IslandDemoState.WelcomeExpanded, IslandDemoState.ChargingExpanded,
        IslandDemoState.LowBatteryExpanded, IslandDemoState.TimerExpanded, IslandDemoState.StopwatchExpanded,
        IslandDemoState.DeliveryExpanded, IslandDemoState.FlightExpanded, IslandDemoState.SportsExpanded,
        IslandDemoState.CricketExpanded, IslandDemoState.BasketballExpanded, IslandDemoState.VoiceMemoExpanded,
        IslandDemoState.ScreenRecordingExpanded, IslandDemoState.RecordingSavedExpanded, IslandDemoState.ShortcutExpanded,
        IslandDemoState.FocusModeExpanded, IslandDemoState.EarbudsConnected, IslandDemoState.SatelliteConnected,
        IslandDemoState.LocatorAlert, IslandDemoState.MovedToPhone, IslandDemoState.NearbyShareActivity,
        IslandDemoState.TimerImage, IslandDemoState.NotificationImage, IslandDemoState.CallAvatars,
        IslandDemoState.TransportActivity, IslandDemoState.FlightTrackerExpanded, IslandDemoState.SubscriptionPricing,
        IslandDemoState.AirplaneAlert, IslandDemoState.ScreenMirroringAlert, IslandDemoState.MobileDataAlert,
        IslandDemoState.TransitRouteAlert, IslandDemoState.WeatherExpanded, IslandDemoState.StandByClockExpanded,
        IslandDemoState.NavigationExpanded, IslandDemoState.DownloadExpanded, IslandDemoState.TransferExpanded -> IslandWidthRule.Shaped
    }

    val targets: Map<IslandDemoState, IslandGeometryTarget> get() = IslandDemoState.entries.associateWith(::target)

    private fun pill(width: Float, family: IslandGeometryFamily = IslandGeometryFamily.StatusCompact) =
        PillIslandSpec.pillHeight.let { h -> IslandGeometryTarget(family, width, h, h / 2f) }

    private fun capsule(width: Float, height: Float, family: IslandGeometryFamily = IslandGeometryFamily.ContextualAlert) =
        IslandGeometryTarget(family, width, height, height / 2f)

    // Expanded height is the content-driven minimum, scaled like the width (R-32); measured content may grow it.
    private fun card(height: Float, family: IslandGeometryFamily = IslandGeometryFamily.ActivityExpanded) =
        IslandGeometryTarget(family, PillIslandSpec.expandedWidth, height * PillIslandSpec.scale, PillIslandSpec.expandedRadius)

    /** The single geometry table. Every width goes through [PillIslandSpec]; radius = h/2 unless measured or expanded. */
    fun target(state: IslandDemoState): IslandGeometryTarget = with(PillIslandSpec) {
        val alert = IslandGeometryFamily.ContextualAlert
        when (state) {
            IslandDemoState.Idle -> pill(idleWidth, IslandGeometryFamily.Idle)
            IslandDemoState.Minimal -> pill(idleWidth, IslandGeometryFamily.OwnerMinimal)

            // D-89: the floor of a live hugging compact; the rendered width comes from compactHugWidth.
            IslandDemoState.MusicCompact, IslandDemoState.CallCompact, IslandDemoState.TimerCompact,
            IslandDemoState.NavigationCompact, IslandDemoState.DeliveryCompact, IslandDemoState.FlightCompact,
            IslandDemoState.SportsCompact, IslandDemoState.CricketCompact, IslandDemoState.BasketballCompact,
            IslandDemoState.IdleWidget, IslandDemoState.VoiceMemoCompact, IslandDemoState.StopwatchCompact,
            IslandDemoState.NotificationCompact, IslandDemoState.NotificationStacked, IslandDemoState.DownloadCompact,
            IslandDemoState.NotificationWithMusicCompact, IslandDemoState.ActionControlCompact -> pill(idleWidth)

            // D-92: system indicators keep their measured capsule; indicatorCapsuleWidth only grows it for content.
            IslandDemoState.SilentModeCompact -> pill(silentAlertWidth)
            IslandDemoState.NormalModeCompact -> pill(ringAlertWidth)
            IslandDemoState.VibrateModeCompact -> pill(vibrateAlertWidth)
            IslandDemoState.ChargingCompact, IslandDemoState.LowBatteryCompact,
            IslandDemoState.SystemEventAlert -> pill(wideAlertWidth)
            IslandDemoState.BluetoothConnected, IslandDemoState.BluetoothConnecting -> pill(bluetoothAlertWidth)
            IslandDemoState.HotspotCompact -> pill(hotspotAlertWidth)
            IslandDemoState.FaceCheckPill -> pill(faceCheckPillWidth)
            IslandDemoState.FlashlightCompact, IslandDemoState.ScreenRecordingCompact,
            IslandDemoState.PrivacyDotCompact -> pill(recordingMinimalWidth)

            // D-29: one-row alerts keep their alert width as capsules.
            IslandDemoState.ChargingExpanded, IslandDemoState.LowBatteryExpanded -> pill(wideAlertWidth, alert)
            IslandDemoState.SilentModeExpanded, IslandDemoState.RingerModeExpanded -> pill(silentAlertWidth, alert)
            IslandDemoState.MediaVolumeCompact, IslandDemoState.RingerVolumeCompact -> pill(expandedWidth, alert)
            IslandDemoState.SilentModeLarge -> capsule(silentLargeWidth, largeRingerHeight)
            IslandDemoState.NormalModeLarge -> capsule(ringLargeWidth, largeRingerHeight)
            IslandDemoState.VibrateModeLarge -> capsule(vibrateLargeWidth, largeRingerHeight)
            IslandDemoState.TimerExpanded, IslandDemoState.StopwatchExpanded -> capsule(expandedWidth, timerExpandedHeight)

            IslandDemoState.FaceUnlockCompact, IslandDemoState.FingerprintUnlockCompact -> IslandGeometryTarget(
                IslandGeometryFamily.StatusCompact, faceUnlockWidth, faceUnlockHeight, faceUnlockRadius)
            IslandDemoState.FlashlightExpanded -> IslandGeometryTarget(alert, flashlightWidth, flashlightHeight, flashlightRadius)
            IslandDemoState.RecordingSavedExpanded -> card(recordingBannerHeight, alert)

            IslandDemoState.OngoingCallBanner, IslandDemoState.CallAvatars -> card(61f, alert)
            IslandDemoState.NotificationExpanded, IslandDemoState.FocusModeExpanded, IslandDemoState.SatelliteConnected,
            IslandDemoState.LocatorAlert, IslandDemoState.MovedToPhone, IslandDemoState.TimerImage -> card(86f, alert)
            IslandDemoState.ShortcutExpanded -> card(85.08f, alert)
            IslandDemoState.TransferExpanded -> card(84f, alert)
            IslandDemoState.VoiceMemoExpanded, IslandDemoState.ScreenRecordingExpanded, IslandDemoState.EarbudsConnected,
            IslandDemoState.NearbyShareActivity, IslandDemoState.DownloadExpanded -> card(70f, alert)
            IslandDemoState.NotificationImage -> card(264f, alert)

            IslandDemoState.CallExpanded, IslandDemoState.CallSummaryExpanded,
            IslandDemoState.VideoCallCallExpanded -> card(61f) // big_incoming_*_call: 61sdp
            IslandDemoState.SharedMediaCallExpanded -> card(172.64f)
            IslandDemoState.MusicExpanded, IslandDemoState.StandByClockExpanded -> card(150f)
            IslandDemoState.ActionControlExpanded -> card(333f)
            IslandDemoState.WelcomeExpanded -> card(156f)
            IslandDemoState.PremiumExpiryExpanded -> card(112f)
            IslandDemoState.DeliveryExpanded -> card(210f)
            IslandDemoState.FlightExpanded, IslandDemoState.FlightTrackerExpanded,
            IslandDemoState.ScreenMirroringAlert -> card(144f)
            IslandDemoState.SportsExpanded, IslandDemoState.CricketExpanded -> card(200f)
            IslandDemoState.BasketballExpanded -> card(190f)
            IslandDemoState.TransportActivity, IslandDemoState.AirplaneAlert -> card(148f)
            IslandDemoState.SubscriptionPricing, IslandDemoState.MobileDataAlert -> card(162f)
            IslandDemoState.TransitRouteAlert -> card(142f)
            IslandDemoState.WeatherExpanded -> card(145f)
            IslandDemoState.NavigationExpanded -> card(140f)
        }
    }

    /** Measured corner smoothing; compact radii still clamp to circular capsule ends. */
    fun cornerSmoothing(state: IslandDemoState): Float = when {
        state == IslandDemoState.FlashlightExpanded || state == IslandDemoState.FaceUnlockCompact ||
            state == IslandDemoState.FingerprintUnlockCompact -> .8f
        // D-34: pills, compacts and one-row alerts are true capsules (R = h/2, no smoothing).
        state.contentTier() == 0 -> 0f
        else -> cornerSmoothingCard(state)
    }

    private fun cornerSmoothingCard(state: IslandDemoState): Float = when (state) {
        IslandDemoState.Idle, IslandDemoState.Minimal,
        IslandDemoState.NotificationCompact, IslandDemoState.NotificationStacked,
        IslandDemoState.NotificationExpanded, IslandDemoState.NotificationImage,
        IslandDemoState.MusicExpanded,
        IslandDemoState.WeatherExpanded, IslandDemoState.StandByClockExpanded,
        IslandDemoState.BasketballExpanded, IslandDemoState.NavigationExpanded,
        IslandDemoState.DownloadExpanded -> 0f
        IslandDemoState.SharedMediaCallExpanded -> 1f
        IslandDemoState.MusicCompact, IslandDemoState.NearbyShareActivity,
        IslandDemoState.TimerExpanded, IslandDemoState.EarbudsConnected,
        IslandDemoState.ShortcutExpanded, IslandDemoState.SilentModeExpanded,
        IslandDemoState.RingerModeExpanded, IslandDemoState.MovedToPhone -> .61f
        else -> .6f
    }

    /** D-89: the camera gap between the wings: cutout + clearance each side, never under [PillIslandSpec.minCentreGap]. */
    fun centreGap(cutoutWidth: Float): Float =
        maxOf(cutoutWidth + PillIslandSpec.cutoutClearance * 2, PillIslandSpec.minCentreGap)

    /** D-89: both wing slots take the wider wing so the gap stays on the camera; idle floor, [shellWidth] caps it. */
    fun compactHugWidth(leadingWing: Float, trailingWing: Float, cutoutWidth: Float, widthScale: Float = 1f): Float {
        val content = wingsAroundCamera(leadingWing, trailingWing, cutoutWidth)
        return (maxOf(content, PillIslandSpec.idleWidth) * widthScale).coerceAtLeast(content)
    }

    /** D-92: measured capsule x style scale; grows only when a pinned wing would reach the camera, never truncates. */
    fun indicatorCapsuleWidth(state: IslandDemoState, leadingWing: Float, trailingWing: Float, cutoutWidth: Float, widthScale: Float = 1f): Float =
        maxOf(target(state).width * widthScale,
            maxOf(leadingWing, trailingWing).coerceAtLeast(0f) * 2 + cutoutWidth + 2 * PillIslandSpec.indicatorClearance)

    private fun wingsAroundCamera(leadingWing: Float, trailingWing: Float, cutoutWidth: Float): Float =
        maxOf(leadingWing, trailingWing).coerceAtLeast(0f) * 2 + centreGap(cutoutWidth)

    /** D-89: full-width cards and HUDs; capsule alerts, the large ringer, torch and Face unlock keep their measured shapes. */
    fun isEdgeConcentric(state: IslandDemoState): Boolean =
        !state.isCompactPresentation() && target(state).width == PillIslandSpec.expandedWidth

    /** D-89: a card is concentric with the screen edge: side inset == the island's top inset. */
    fun concentricCardWidth(windowWidth: Float, topInset: Float): Float =
        com.blur.notch.notificationbar.data.model.IslandGeometryConstraints.expandedWidth(
            windowWidth, topInset.coerceAtLeast(0f), PillIslandSpec.expandedMaxWidth)

    /** Rendered shell width: never wider than the window minus both side insets and the companion bubble. */
    fun shellWidth(
        state: IslandDemoState, windowWidth: Float, preferred: Float = resolve(state, windowWidth).width,
        minimum: Float = 0f, companionWidth: Float = 0f, compact: Boolean = state.isCompactPresentation(),
        topInset: Float = PillIslandSpec.defaultTopInset,
    ): Float {
        val concentric = !compact && isEdgeConcentric(state)
        return com.blur.notch.notificationbar.data.model.IslandGeometryConstraints.shellWidth(
            preferred = if (concentric) concentricCardWidth(windowWidth, topInset) else preferred,
            minimum = minimum, windowWidth = windowWidth,
            sideInset = if (concentric) topInset.coerceAtLeast(0f) else PillIslandSpec.sideInset,
            companionWidth = companionWidth,
            profileMaximum = when {
                compact -> PillIslandSpec.wideAlertWidth
                concentric -> PillIslandSpec.expandedMaxWidth
                else -> maxOf(PillIslandSpec.expandedWidth, target(state).width)
            },
        )
    }

    /** Insets are removed exactly once by the caller. Compact content is never canvas-scaled. */
    fun resolve(state: IslandDemoState, availableWidth: Float, fontScale: Float = 1f,
                contentWidth: Float? = null, contentHeight: Float? = null,
                cutoutWidth: Float = 0f, cutoutHeight: Float = 0f): IslandSurfaceGeometry {
        val t = target(state)
        val available = availableWidth.coerceAtLeast(0f)
        val compact = t.family != IslandGeometryFamily.ContextualAlert && t.family != IslandGeometryFamily.ActivityExpanded
        val width = if (compact) maxOf(contentWidth ?: t.width, cutoutWidth).coerceAtMost(available)
            else minOf(t.width, available)
        val height = maxOf(t.height, cutoutHeight, contentHeight ?: 0f,
            if (compact) t.height else t.height + (fontScale.coerceAtLeast(1f) - 1f) * 32f)
        val radius = t.radius
        return IslandSurfaceGeometry(width, height, minOf(radius, width / 2f, height / 2f))
    }
}
