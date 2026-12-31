package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.model.GestureActionCatalog

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.app.KeyguardManager
import android.media.AudioManager
import kotlinx.coroutines.flow.stateIn
import android.app.NotificationManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.MediaStore
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.IslandPresentationMode
import com.blur.notch.notificationbar.data.model.presentationMode
import com.blur.notch.notificationbar.data.model.IslandInteractionAction
import com.blur.notch.notificationbar.data.model.IslandInteractionPolicy
import com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy
import com.blur.notch.notificationbar.data.model.OverlayDisplayPolicy
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.PremiumExpiryPolicy
import com.blur.notch.notificationbar.data.premium.PremiumFeaturePolicy
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.repository.ActionIslandRepository
import com.blur.notch.notificationbar.data.model.ActionSystemTile
import com.blur.notch.notificationbar.data.model.ActionCollapsePolicy
import com.blur.notch.notificationbar.data.model.ActionUtilityAction
import com.blur.notch.notificationbar.MainActivity
import com.blur.notch.notificationbar.ui.NotificationReplyActivity
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.isCompactPresentation
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.data.analytics.AnalyticsEventNames
import com.blur.notch.notificationbar.data.analytics.AnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel

/**
 * System Accessibility Overlay Service that renders the Blur notch notification bar on top of all Android windows.
 */
class IslandOverlayService : AccessibilityService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val analyticsTracker: AnalyticsTracker by lazy { FirebaseAnalyticsTracker(applicationContext) }
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var calibrationYdp = AuroraPreferences.DEFAULT_VERTICAL_OFFSET_DP
    private var calibrationXdp = AuroraPreferences.DEFAULT_HORIZONTAL_OFFSET_DP
    private var followCamera = false
    private var hardwareCutouts = emptyList<com.blur.notch.notificationbar.data.model.IslandCutout>()
    private var statusBarBottomPx = 0
    private val expandedCutoutClearanceDp = MutableStateFlow(0f)
    // D-89: the window's top on the display; expanded cards take the same side inset.
    // Pixels: converted with the overlay's own LocalDensity, which can differ from the service resources on foldables.
    private val islandTopInsetPx = MutableStateFlow(-1f)
    private val islandWindowWidthPx = MutableStateFlow(0f)
    // D-90: offsets are kept per display (folded / unfolded); the crosshair marks the detected camera, in dp from the pill's top centre.
    private val displayKey = MutableStateFlow("")
    private val calibrationCrosshairDp = MutableStateFlow<androidx.compose.ui.geometry.Offset?>(null)
    /*
     * The drawing window is display-wide and never touchable, so its frame never moves and app touches beside
     * the island pass through. This body-sized window takes every island touch (compact, expanded, children)
     * and forwards it; it only moves once the body size has settled.
     */
    private var touchView: android.view.View? = null
    private var touchLayoutParams: WindowManager.LayoutParams? = null
    private var islandBodyWidthPx = 0
    private var islandBodyHeightPx = 0
    private var touchWindowActive = false
    private var compactPlacement = true
    private var islandContentShiftPx by mutableIntStateOf(0)
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val settleTouchWindow = Runnable { syncTouchWindow() }

    /** Island state without the once-a-second playback position while no scrubber shows it. */
    private val renderedIslandState = IslandStateManager.currentState.distinctUntilChanged { old, new ->
        when {
            old is IslandState.Music && new is IslandState.Music ->
                !new.isExpanded && old.copy(track = old.track.copy(positionMs = new.track.positionMs)) == new
            old is IslandState.NotificationWithMusic && new is IslandState.NotificationWithMusic ->
                old.copy(track = old.track.copy(positionMs = new.track.positionMs)) == new
            else -> old == new
        }
    }

    private fun onIslandBodySize(size: androidx.compose.ui.unit.IntSize) {
        if (size.width <= 0 || size.height <= 0) return
        if (size.width == islandBodyWidthPx && size.height == islandBodyHeightPx) return
        islandBodyWidthPx = size.width
        islandBodyHeightPx = size.height
        mainHandler.removeCallbacks(settleTouchWindow)
        mainHandler.postDelayed(settleTouchWindow, TOUCH_SETTLE_MS)
        // While it grows, the touch area follows in a few steps, so an early tap or swipe on the card is not lost.
        val touch = touchLayoutParams
        if (touch != null && (size.width > touch.width * TOUCH_GROW_STEP || size.height > touch.height * TOUCH_GROW_STEP)) syncTouchWindow()
        // A fixed-height window gets no layout callback while the body shrinks, so follow its width here.
        if (compactPlacement && (windowLayoutParams?.height ?: 0) > 0) applyMeasuredWindowPlacement(syncTouch = false)
    }

    private fun syncTouchWindow() {
        val view = touchView?.takeIf { it.parent != null } ?: return
        val params = touchLayoutParams ?: return
        val main = windowLayoutParams ?: return
        val touchable = touchWindowActive && composeView?.visibility == android.view.View.VISIBLE &&
            islandBodyWidthPx > 0 && islandBodyHeightPx > 0
        val watchOutside = touchable && !compactPlacement
        var flags = if (touchable) params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            else params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        flags = if (watchOutside) flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
            else flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
        val width = if (touchable) islandBodyWidthPx else params.width
        val height = if (touchable) islandBodyHeightPx else params.height
        val x = islandContentShiftPx
        if (params.flags != flags || params.width != width || params.height != height || params.x != x || params.y != main.y) {
            params.flags = flags
            params.width = width
            params.height = height
            params.x = x
            params.y = main.y
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun onTouchWindowEvent(event: android.view.MotionEvent): Boolean {
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_OUTSIDE -> {
                onOutsideTouch()
                return true
            }
            android.view.MotionEvent.ACTION_DOWN -> {
                isIdleAutoHideActive.value = false
                IslandStateManager.noteUserTouch()
            }
        }
        return forwardPillTouch(event)
    }

    // Only a user-opened card closes on an outside tap; HUDs, previews and the reply editor ignore app touches.
    private fun onOutsideTouch() {
        // Until the touch window has grown over the island, a tap on the card itself is also reported as outside.
        val touch = touchLayoutParams
        if (touch != null && (touch.width < islandBodyWidthPx || touch.height < islandBodyHeightPx)) return
        if (com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuState.dismiss()) return
        val current = IslandStateManager.currentState.value
        if (replyingNotificationId != null || current.presentationMode != IslandPresentationMode.EXPANDED ||
            !com.blur.notch.notificationbar.data.model.IslandPresentationOwnershipPolicy.closesWhenLeft(current)) return
        IslandStateManager.collapseExpandedState()
    }

    private fun forwardPillTouch(event: android.view.MotionEvent, hover: Boolean = false): Boolean {
        val target = composeView ?: return false
        val to = IntArray(2).also { target.getLocationOnScreen(it) }
        val forwarded = android.view.MotionEvent.obtain(event)
        // Raw position: the touch window may move or resize while the finger is down.
        forwarded.setLocation(event.rawX - to[0], event.rawY - to[1])
        // Hover carries TalkBack explore-by-touch to the island's semantics.
        val handled = if (hover) target.dispatchGenericMotionEvent(forwarded) else target.dispatchTouchEvent(forwarded)
        forwarded.recycle()
        return if (hover) handled else true
    }

    // D-89: the whole display. A service's current metrics can be narrower (app bounds), which shrank cards and shifted the pill.
    private fun displaySizePx(): android.graphics.Point = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        windowManager.maximumWindowMetrics.bounds.let { android.graphics.Point(it.width(), it.height()) }
    } else {
        android.graphics.Point().also {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealSize(it)
        }
    }

    private fun applyMeasuredWindowPlacement(syncTouch: Boolean = true) {
        val view = composeView ?: return
        val params = windowLayoutParams ?: return
        if (view.width <= 0 || view.height <= 0 || params.height == 0) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && (statusBarBottomPx == 0 || hardwareCutouts.isEmpty())) {
            val displayInsets = windowManager.maximumWindowMetrics.windowInsets
            statusBarBottomPx = displayInsets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.statusBars()).top
            hardwareCutouts = displayInsets.displayCutout?.boundingRects.orEmpty().map {
                com.blur.notch.notificationbar.data.model.IslandCutout(it.left, it.top, it.right, it.bottom)
            }
        }
        val metrics = resources.displayMetrics
        val density = metrics.density
        val display = displaySizePx()
        val screenW = display.x
        val screenH = display.y
        val land = landscape.value
        val reqX = if (land) 0 else (calibrationXdp * density).toInt()
        val reqY = (calibrationYdp * density).toInt()
        val edgePx = (com.blur.notch.notificationbar.ui.components.PillIslandSpec.sideInset * density).toInt()
        val anchorX = if (land) null else com.blur.notch.notificationbar.data.model.IslandPlacementPolicy.automaticCenterX(hardwareCutouts, screenW, statusBarBottomPx, followCamera)
        val spec = com.blur.notch.notificationbar.ui.components.PillIslandSpec
        companionFits = com.blur.notch.notificationbar.data.model.IslandPlacementPolicy.companionFits(
            screenW, (anchorX ?: (screenW / 2)) + reqX, ((spec.splitMainWidth + spec.splitGap + spec.pillHeight) * density).toInt()
        )
        val clearancePx = (islandLayoutTokens.cameraClearance.value * density).toInt()
        // Window top stays on the camera pill. Expansion grows downward; it does not drop below the cutout.
        val restingPlacement = com.blur.notch.notificationbar.data.model.IslandPlacementPolicy.resolve(
            screenWidth = screenW,
            screenHeight = screenH,
            bodyWidth = if (islandBodyWidthPx > 0) islandBodyWidthPx else view.width,
            bodyHeight = if (islandBodyHeightPx > 0) islandBodyHeightPx else view.height,
            requestedX = reqX,
            requestedY = reqY,
            expanded = false,
            statusBarBottom = statusBarBottomPx,
            edge = edgePx,
            clearance = clearancePx,
            cutouts = emptyList(),
            anchorCenterX = anchorX
        )
        // The black shape stays on the camera. Height grows downward from this top.
        // Sliding the whole island below the cutout is what made a tap appear in a new place.
        if (expandedCutoutClearanceDp.value != 0f) {
            expandedCutoutClearanceDp.value = 0f
        }
        val topInsetPx = restingPlacement.top.toFloat()
        if (islandTopInsetPx.value != topInsetPx) islandTopInsetPx.value = topInsetPx
        // The display width, not view.width: the overlay view can lay out narrower than the display.
        val windowWidthPx = screenW.toFloat()
        if (islandWindowWidthPx.value != windowWidthPx) islandWindowWidthPx.value = windowWidthPx
        val hole = if (land) null else com.blur.notch.notificationbar.data.model.IslandPlacementPolicy.topCutout(hardwareCutouts, screenW, statusBarBottomPx)
        val crosshair = hole?.let {
            androidx.compose.ui.geometry.Offset(
                ((it.left + it.right) / 2f - (screenW / 2f + restingPlacement.centerOffsetX)) / density,
                ((it.top + it.bottom) / 2f - restingPlacement.top) / density
            )
        }
        if (calibrationCrosshairDp.value != crosshair) calibrationCrosshairDp.value = crosshair
        val key = AuroraPreferences.displayKey(screenW, screenH)
        if (displayKey.value != key) displayKey.value = key
        // The window never moves sideways; the calibration offset shifts the pill inside it.
        val shift = if (compactPlacement) restingPlacement.centerOffsetX else 0
        if (islandContentShiftPx != shift) islandContentShiftPx = shift
        if (params.x != 0 || params.y != restingPlacement.top) {
            params.x = 0
            params.y = restingPlacement.top
            if (view.isAttachedToWindow) runCatching { windowManager.updateViewLayout(view, params) }
        }
        // Runs on every layout pass of a morphing pill: the touch window follows once, after it settles.
        if (syncTouch) syncTouchWindow()
        else {
            mainHandler.removeCallbacks(settleTouchWindow)
            mainHandler.postDelayed(settleTouchWindow, TOUCH_SETTLE_MS)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Reference MyAccesibilityService:9047: the in-app toggle sends this when the overlay can't be removed.
        if (intent?.getIntExtra(EXTRA_OFF_MESSAGE, -1) == 0) { userDisabling = true; disableSelf() }
        return START_STICKY
    }

    // Reference MyAccesibilityService:8585 + pb/v1.java: 500ms after unlock, a secure device shows the
    // face-unlock layout for 3s. Reference limits this to Samsung; we show it on any secure device.
    private fun showUnlockIsland() {
        scope.launch {
            kotlinx.coroutines.delay(500L)
            val keyguard = getSystemService(android.app.KeyguardManager::class.java) ?: return@launch
            if (!keyguard.isDeviceSecure || !preferences.liveAlertFaceUnlockEnabled.first()) {
                // P2-10: no face-unlock island to show, so the lock morph's unlock glyph stands in.
                postLockMorph(locked = false)
                return@launch
            }
            IslandStateManager.clearLiveActivity(LOCK_MORPH_LOCKED_ID)
            IslandStateManager.postLiveActivity(
                com.blur.notch.notificationbar.data.model.LiveActivityInfo(
                    id = FACE_UNLOCK_ACTIVITY_ID,
                    kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.FACE_UNLOCK,
                    title = com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(this@IslandOverlayService).getString(com.blur.notch.notificationbar.R.string.w4i_s_unlocked),
                    isExpanded = true,
                    expandedByUser = false,
                    sourceStyle = com.blur.notch.notificationbar.ui.island.system.FINGERPRINT_UNLOCK_STYLE.takeIf { fingerprintOnlyDevice() }
                )
            )
        }
    }

    // P2-10 lock morph (default off): reuses the one-row system-event island; the other glyph is cleared so they swap.
    private fun postLockMorph(locked: Boolean) {
        if (!::preferences.isInitialized) return
        scope.launch {
            if (!preferences.lockMorph.first()) return@launch
            val type = if (locked) com.blur.notch.notificationbar.ui.island.system.SystemEventType.LOCKED
            else com.blur.notch.notificationbar.ui.island.system.SystemEventType.UNLOCKED
            IslandStateManager.clearLiveActivity(if (locked) LOCK_MORPH_UNLOCKED_ID else LOCK_MORPH_LOCKED_ID)
            postSystemEvent(com.blur.notch.notificationbar.service.monitors.SystemEvent(type, getString(type.label), ""))
        }
    }

    private fun postSystemEvent(event: com.blur.notch.notificationbar.service.monitors.SystemEvent) {
        android.util.Log.d(TAG, "system event ${event.type} ${event.value}")
        IslandStateManager.postLiveActivity(
            com.blur.notch.notificationbar.data.model.LiveActivityInfo(
                id = "system-event-${event.type.name.lowercase()}",
                kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.SYSTEM_EVENT,
                title = event.label,
                subtitle = event.value,
                isRunning = event.on,
                sourceStyle = event.type.name,
                isExpanded = true,
                expandedByUser = false
            )
        )
    }

    private fun postPrivacyIndicator(type: com.blur.notch.notificationbar.ui.island.system.SystemEventType?) {
        if (type == null) {
            IslandStateManager.clearLiveActivity(PRIVACY_ACTIVITY_ID)
            return
        }
        IslandStateManager.postLiveActivity(
            com.blur.notch.notificationbar.data.model.LiveActivityInfo(
                id = PRIVACY_ACTIVITY_ID,
                kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.PRIVACY_INDICATOR,
                title = getString(type.label),
                subtitle = getString(com.blur.notch.notificationbar.R.string.island_value_in_use),
                sourceStyle = type.name
            )
        )
    }

    // No public API says which biometric unlocked; a fingerprint-only device can only have used fingerprint (or PIN).
    private fun fingerprintOnlyDevice(): Boolean = packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT) &&
        !(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && packageManager.hasSystemFeature(PackageManager.FEATURE_FACE))

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        applyLandscapeVisibility(newConfig.orientation)
        hardwareCutouts = emptyList()
        statusBarBottomPx = 0
        val display = displaySizePx()
        displayKey.value = AuroraPreferences.displayKey(display.x, display.y)
        val displayWidth = display.x
        windowLayoutParams?.let { params ->
            val tallHeight = if (params.height > 0) displaySizePx().y else params.height
            if (params.width != displayWidth || params.height != tallHeight) {
                params.width = displayWidth
                params.height = tallHeight
                composeView?.let { view -> if (view.isAttachedToWindow) runCatching { windowManager.updateViewLayout(view, params) } }
            }
        }
        composeView?.requestApplyInsets()
        composeView?.post { applyMeasuredWindowPlacement() }
    }

    private val islandLayoutTokens = com.blur.notch.notificationbar.ui.theme.AppIslandTokens()
    private lateinit var windowManager: WindowManager
    private lateinit var preferences: AuroraPreferences
    private lateinit var actionIslandRepository: ActionIslandRepository
    private lateinit var actionSystemController: ActionSystemController
    private lateinit var callSystemController: CallSystemController
    private lateinit var audioVolumeObserver: AudioVolumeObserver
    private lateinit var systemLiveActivityMonitor: SystemLiveActivityMonitor
    private var appHideIslandPackages: Set<String> = emptySet()
    private lateinit var bluetoothAccessoryMonitor: BluetoothAccessoryMonitor
    private lateinit var mediaRouteActivityMonitor: MediaRouteActivityMonitor
    private lateinit var satelliteActivityMonitor: SatelliteActivityMonitor
    private lateinit var installSessionMonitor: com.blur.notch.notificationbar.service.monitors.InstallSessionMonitor
    private lateinit var systemEventMonitor: com.blur.notch.notificationbar.service.monitors.SystemEventMonitor
    private lateinit var privacyIndicatorMonitor: com.blur.notch.notificationbar.service.monitors.PrivacyIndicatorMonitor
    private lateinit var idleWidgetMonitor: com.blur.notch.notificationbar.service.monitors.IdleWidgetMonitor
    private var composeView: ComposeView? = null
    private var windowLayoutParams: WindowManager.LayoutParams? = null
    private var replyingNotificationId by mutableStateOf<String?>(null)
    private val systemSurfaceSuppressed = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val foregroundFullscreen = MutableStateFlow(false)
    @Volatile private var islandActive = false
    private var lastHeartbeatWriteAt = 0L
    @Volatile private var showOverFullscreen = false
    private val shadeOpen = MutableStateFlow(false)
    private var shadeRestorePending = false
    private val landscape = MutableStateFlow(false)
    private val landscapeHideAll = MutableStateFlow(false)
    private val visibilityRules = MutableStateFlow(com.blur.notch.notificationbar.data.model.IslandVisibilityRules())
    private val foregroundGame = MutableStateFlow(false)
    private val cameraBusy = MutableStateFlow(false)
    private val gamePackageCache = mutableMapOf<String, Boolean>()
    private val lockScreenIslandMode = MutableStateFlow(com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.LOCK_COMPACT)
    private var companionFits by mutableStateOf(true)
    /** AudioManager is not observable: bumped after a toggle so the call buttons are read again. */
    private var callAudioRevision by mutableIntStateOf(0)
    private val isIdleAutoHideActive = kotlinx.coroutines.flow.MutableStateFlow(false)
    private var replyingAction by mutableStateOf<com.blur.notch.notificationbar.data.model.NotificationActionInfo?>(null)

    private fun enableOverlayFocusable(): Boolean {
        return windowLayoutParams?.let { params ->
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            composeView?.let { view ->
                runCatching {
                    windowManager.updateViewLayout(view, params)
                    true
                }.getOrDefault(false)
            } ?: false
        } ?: false
    }

    private fun selectedExpandedNotification(id: String): com.blur.notch.notificationbar.data.model.NotificationInfo? {
        val state = IslandStateManager.currentState.value as? IslandState.Notification ?: return null
        if (!state.isExpanded) return null
        return state.notifications.getOrNull(state.activeIndex)
            ?.takeIf { it.id == id && !LockScreenPrivacyPolicy.hiddenOnLock(it, isKeyguardLocked()) }
    }

    private fun closeInlineReply() {
        replyingNotificationId = null
        replyingAction = null
        restoreOverlayNonFocusable()
    }

    private fun restoreOverlayNonFocusable() {
        windowLayoutParams?.let { params ->
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            composeView?.let { view ->
                runCatching { windowManager.updateViewLayout(view, params) }
            }
        }
    }

    private val overlayServiceBound = MutableStateFlow(false)
    private val deviceLocked = MutableStateFlow(false)
    private val batteryReceiver = BatteryStateReceiver(onBatteryFull = { if (::systemEventMonitor.isInitialized) systemEventMonitor.batteryFull() })
    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (::systemEventMonitor.isInitialized) systemEventMonitor.onPackageChanged(intent)
            if (intent.action == Intent.ACTION_PACKAGE_FULLY_REMOVED) return
            scope.launch(Dispatchers.IO) { actionIslandRepository.pruneMissingApps() }
        }
    }
    @Volatile private var showVolumeHud = true
    @Volatile private var showRingerHud = true
    @Volatile private var volumeProActive = false
    @Volatile private var suppressRingerVolumeBroadcastUntilMs = 0L
    private val volumeChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != VolumeStreamPolicy.ACTION_VOLUME_CHANGED) return
            val stream = intent.getIntExtra(VolumeStreamPolicy.EXTRA_VOLUME_STREAM_TYPE, -1)
            val value = intent.getIntExtra(VolumeStreamPolicy.EXTRA_VOLUME_STREAM_VALUE, -1)
            if (stream < 0 || value < 0) {
                android.util.Log.d(TAG, "volume event ignored: missing stream=$stream value=$value")
                return
            }
            publishVolumeChange(stream, value)
        }
    }
    private var lastBluetoothConnect: Triple<String?, String, Long>? = null
    private val systemIslandReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    com.blur.notch.notificationbar.service.health.IslandPause.endHideForNow(applicationContext)
                    updateDeviceLockState(true)
                    onScreenInteractive(false)
                }
                Intent.ACTION_SCREEN_ON -> {
                    syncDeviceLockState()
                    onScreenInteractive(true)
                    monitorCallSources()
                    // P2-10: waking onto the keyguard briefly morphs the pill to a lock glyph.
                    if (getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked == true) postLockMorph(locked = true)
                }
                Intent.ACTION_USER_PRESENT -> {
                    updateDeviceLockState(false)
                    showUnlockIsland()
                    if (::privacyIndicatorMonitor.isInitialized) privacyIndicatorMonitor.refresh()
                }
                PermissionUtils.ACTION_PERMISSIONS_CHANGED -> {
                    syncFocusModeState()
                    syncDeviceLockState()
                }
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                    val filter = intent.getIntExtra(
                        INTERRUPTION_FILTER_EXTRA,
                        NotificationManager.INTERRUPTION_FILTER_ALL
                    )
                    IslandStateManager.postFocusMode(
                        filter != NotificationManager.INTERRUPTION_FILTER_ALL
                    )
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    // Sticky broadcast: registering replays the current mode, which is not a change.
                    if (isInitialStickyBroadcast) return
                    val mode = when (intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)) {
                        AudioManager.RINGER_MODE_SILENT -> com.blur.notch.notificationbar.data.model.RingerModeType.SILENT
                        AudioManager.RINGER_MODE_VIBRATE -> com.blur.notch.notificationbar.data.model.RingerModeType.VIBRATE
                        else -> com.blur.notch.notificationbar.data.model.RingerModeType.NORMAL
                    }
                    suppressRingerVolumeBroadcastUntilMs = android.os.SystemClock.elapsedRealtime() + 800L
                    if (::audioVolumeObserver.isInitialized) audioVolumeObserver.syncRingerModeChange()
                    android.util.Log.d(TAG, "ringer mode changed=$mode")
                    scope.launch {
                        val preferences = AuroraPreferences(applicationContext)
                        val isProActive = preferences.isProActive.first()
                        val enabled = when (mode) {
                            com.blur.notch.notificationbar.data.model.RingerModeType.SILENT ->
                                PremiumFeaturePolicy.soundSettingEnabled(
                                    isProActive,
                                    preferences.showRingerModeIndicator.first()
                                ) && PremiumFeaturePolicy.soundSettingEnabled(
                                    isProActive,
                                    preferences.muteIndicatorEnabled.first()
                                )
                            com.blur.notch.notificationbar.data.model.RingerModeType.VIBRATE ->
                                PremiumFeaturePolicy.soundSettingEnabled(
                                    isProActive,
                                    preferences.showRingerModeIndicator.first()
                                ) && PremiumFeaturePolicy.soundSettingEnabled(
                                    isProActive,
                                    preferences.vibrateIndicatorEnabled.first()
                                )
                            com.blur.notch.notificationbar.data.model.RingerModeType.NORMAL ->
                                PremiumFeaturePolicy.soundSettingEnabled(
                                    isProActive,
                                    preferences.showRingerModeIndicator.first()
                                )
                        }
                        if (enabled) IslandStateManager.postRingerMode(mode)
                        else IslandStateManager.clearTransientSystemState()
                    }
                }
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val canReadName = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                    val batteryLevel = intent
                        .getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                        .takeIf { it in 0..100 }
                    if (::bluetoothAccessoryMonitor.isInitialized) {
                        bluetoothAccessoryMonitor.onBatteryLevel(device, batteryLevel ?: -1)
                    }
                    val deviceName = if (canReadName) device?.name ?: "Bluetooth device" else "Bluetooth device"
                    lastBluetoothConnect = Triple(device?.address, deviceName, android.os.SystemClock.elapsedRealtime())
                    scope.launch {
                        IslandStateManager.postBluetoothDevice(
                            deviceName = deviceName,
                            batteryPercent = batteryLevel?.takeIf { preferences.liveActivityAlertSettings.first().earbudBattery }
                        )
                    }
                }
                BLUETOOTH_PROFILE_CONNECTION_STATE_CHANGED_ACTION -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val canReadName = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                    val state = intent.getIntExtra(
                        BluetoothProfile.EXTRA_STATE,
                        BluetoothProfile.STATE_DISCONNECTED
                    )
                    if (::bluetoothAccessoryMonitor.isInitialized) {
                        bluetoothAccessoryMonitor.onBluetoothEvent()
                    }
                    when (state) {
                        BluetoothProfile.STATE_CONNECTING -> IslandStateManager.postBluetoothDevice(
                            deviceName = if (canReadName) device?.name ?: "Bluetooth device" else "Bluetooth device",
                            isConnecting = true
                        )
                        BluetoothProfile.STATE_CONNECTED -> IslandStateManager.postBluetoothDevice(
                            deviceName = if (canReadName) device?.name ?: "Bluetooth device" else "Bluetooth device"
                        )
                        BluetoothProfile.STATE_DISCONNECTED -> IslandStateManager.clearBluetoothDevice()
                    }
                }
                BLUETOOTH_BATTERY_LEVEL_CHANGED_ACTION -> {
                    val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    val batteryLevel = intent
                        .getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
                        .takeIf { it in 0..100 }
                    if (::bluetoothAccessoryMonitor.isInitialized) {
                        bluetoothAccessoryMonitor.onBatteryLevel(device, batteryLevel ?: -1)
                    }
                    if (::systemEventMonitor.isInitialized && device != null) {
                        val canName = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                        systemEventMonitor.bluetoothBattery(device.address, if (canName) runCatching { device.name }.getOrNull() else null, batteryLevel ?: -1)
                    }
                    // Earbuds often report battery a few seconds after connecting: reshow the banner with it.
                    // Earbuds are skipped; BluetoothAccessoryMonitor owns their battery card.
                    val (address, name, at) = lastBluetoothConnect ?: return
                    if (batteryLevel != null && address == device?.address && !name.contains("airpod", ignoreCase = true) &&
                        android.os.SystemClock.elapsedRealtime() - at < EARBUD_BATTERY_WINDOW_MS) {
                        lastBluetoothConnect = null
                        scope.launch {
                            if (preferences.liveActivityAlertSettings.first().earbudBattery) {
                                IslandStateManager.postBluetoothDevice(deviceName = name, batteryPercent = batteryLevel)
                            }
                        }
                    }
                }
                WIFI_AP_STATE_CHANGED_ACTION -> {
                    // Reference MyAccesibilityService:837: wifi_state 13 = AP enabled, anything else clears.
                    val enabled = intent.getIntExtra("wifi_state", 0) == WIFI_AP_STATE_ENABLED
                    scope.launch {
                        if (enabled && preferences.liveAlertHotspot.first()) {
                            IslandStateManager.postLiveActivity(
                                com.blur.notch.notificationbar.data.model.LiveActivityInfo(
                                    id = HOTSPOT_ACTIVITY_ID,
                                    kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.HOTSPOT,
                                    title = com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(applicationContext).getString(com.blur.notch.notificationbar.R.string.w4i_s_hotspot)
                                )
                            )
                        } else {
                            IslandStateManager.clearLiveActivity(HOTSPOT_ACTIVITY_ID)
                        }
                    }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val adapterState = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    if (adapterState == BluetoothAdapter.STATE_TURNING_OFF || adapterState == BluetoothAdapter.STATE_OFF) {
                        IslandStateManager.clearBluetoothDevice()
                    }
                    if (::bluetoothAccessoryMonitor.isInitialized) {
                        bluetoothAccessoryMonitor.onBluetoothEvent()
                    }
                    if (::actionSystemController.isInitialized) {
                        actionSystemController.refresh()
                    }
                }
                WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                    if (::actionSystemController.isInitialized) {
                        actionSystemController.refresh()
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    IslandStateManager.clearBluetoothDevice()
                    if (::bluetoothAccessoryMonitor.isInitialized) {
                        bluetoothAccessoryMonitor.onBluetoothEvent()
                    }
                }
            }
        }
    }

    // Lifecycle requirements for Compose in a Service
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var callCheckJob: Job? = null

    private fun monitorCallSources() {
        callCheckJob?.cancel()
        callCheckJob = scope.launch {
            CallSessionCoordinator.reconcilePhoneState(applicationContext, checkPersisted = true)
            IslandNotificationListener.instance?.refreshCallSources()
            IslandStateManager.currentState.map {
                it is IslandState.IncomingCall || it is IslandState.OngoingCall
            }.distinctUntilChanged().collectLatest { visible ->
                if (!visible) return@collectLatest
                while (true) {
                    kotlinx.coroutines.delay(15_000L)
                    CallSessionCoordinator.reconcilePhoneState(applicationContext)
                    IslandNotificationListener.instance?.refreshCallSources()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        monitorCallSources()
        com.blur.notch.notificationbar.service.health.IslandHealthLog.recordConnect(applicationContext)
        cachedCallUiPackages = null
        connectedInstance = this
        overlayServiceBound.value = true
        // onUnbind marks the island locked; without a live re-check it stayed compact-only until the next unlock.
        syncDeviceLockState(force = true)
        analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_ACTIVATED)
        PermissionUtils.sendPermissionsChangedBroadcast(this)

        scope.launch {
            if (PermissionUtils.isNotificationListenerEnabled(applicationContext)) {
                preferences.setIslandEnabled(true)
                preferences.setSetupDone(true)
            }
        }

        scope.launch {
            preferences.appHideIslandPackages.collect {
                appHideIslandPackages = it
            }
        }
        scope.launch { preferences.hideSourceApp.collect(IslandStateManager::setHideForegroundSource) }
        // P1-11: Style Studio › System › "Stays for" sets how long alerts stay; the default style keeps each alert's own time.
        scope.launch {
            com.blur.notch.notificationbar.data.style.IslandStyleRepository.getInstance(applicationContext).effectiveSheet
                .collect { sheet -> IslandStateManager.alertStaysForMs = com.blur.notch.notificationbar.data.style.AlertStaysFor.millis(sheet) }
        }

        if (PermissionUtils.isAwaitingAccessibilityReturn) {
            PermissionUtils.isAwaitingAccessibilityReturn = false
            try {
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra("permission_auto_resumed", true)
                }
                startActivity(intent)
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Failed to launch MainActivity onServiceConnected", e)
            }
        }
    }

    /** Set when our own off switch calls disableSelf(); the unbind that follows is the user's choice. */
    private var userDisabling = false

    override fun onUnbind(intent: Intent?): Boolean {
        callCheckJob?.cancel()
        // Review fix 5: the in-app switch or Settings turning us off is not a stop (the service is gone from the enabled list).
        val userOff = userDisabling || !PermissionUtils.isAccessibilityServiceEnabled(this)
        com.blur.notch.notificationbar.service.health.IslandHealthLog.recordStop(applicationContext,
            if (userOff) com.blur.notch.notificationbar.service.health.IslandHealthLog.REASON_USER_DISABLED else "accessibility_unbound")
        IslandStateManager.setForegroundApp(null, emptySet())
        if (connectedInstance === this) connectedInstance = null
        overlayServiceBound.value = false
        removeWindow()
        com.blur.notch.notificationbar.data.notification.ReplyDraftMemory.store.retainSources(emptySet())
        // The state manager outlives this service: hand back what only this instance can end.
        mainHandler.removeCallbacks(sleepTimerRunnable)
        sleepTimerArmed = false
        IslandStateManager.clearLiveActivity(SLEEP_TIMER_ID)
        IslandStateManager.postFlashlight(false)
        IslandStateManager.setForegroundFullscreen(false)
        IslandStateManager.onDeviceLocked()
        PermissionUtils.sendPermissionsChangedBroadcast(this)
        return super.onUnbind(intent)
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        preferences = AuroraPreferences(applicationContext)
        com.blur.notch.notificationbar.ui.localization.AppLocaleContext.init(applicationContext)
        com.blur.notch.notificationbar.service.engagement.Engagement.registerDismissListener(applicationContext)
        // W4: overlay + monitors follow the in-app language, not the system locale.
        scope.launch { preferences.languageCode.collect { com.blur.notch.notificationbar.ui.localization.AppLocaleContext.code = it } }
        gestureRules // D-138: start reading rules now so the first gesture sees them
        scope.launch { preferences.volumeHud.collect { showVolumeHud = it } }
        scope.launch { preferences.showRingerModeIndicator.collect { showRingerHud = it } }
        scope.launch { preferences.isProActive.collect { volumeProActive = it } }
        actionIslandRepository = ActionIslandRepository(applicationContext)
        scope.launch(Dispatchers.IO) { actionIslandRepository.pruneMissingApps() }
        scope.launch { preferences.weatherEnabled.collect { IslandStateManager.weatherAllowed = it } }
        actionSystemController = ActionSystemController(applicationContext).apply {
            onTorchChanged = { on ->
                scope.launch { if (!on || preferences.liveAlertFlashlight.first()) IslandStateManager.postFlashlight(on) }
            }
        }
        callSystemController = CallSystemController(applicationContext)
        audioVolumeObserver = AudioVolumeObserver(applicationContext)
        audioVolumeObserver.register()
        systemLiveActivityMonitor = SystemLiveActivityMonitor(applicationContext, scope)
        systemLiveActivityMonitor.start()
        bluetoothAccessoryMonitor = BluetoothAccessoryMonitor(applicationContext, scope)
        bluetoothAccessoryMonitor.start()
        mediaRouteActivityMonitor = MediaRouteActivityMonitor(applicationContext)
        mediaRouteActivityMonitor.start()
        satelliteActivityMonitor = SatelliteActivityMonitor(applicationContext)
        satelliteActivityMonitor.start()
        installSessionMonitor = com.blur.notch.notificationbar.service.monitors.InstallSessionMonitor(applicationContext, scope)
        installSessionMonitor.start()
        systemEventMonitor = com.blur.notch.notificationbar.service.monitors.SystemEventMonitor(applicationContext, scope, ::postSystemEvent)
        systemEventMonitor.start()
        privacyIndicatorMonitor = com.blur.notch.notificationbar.service.monitors.PrivacyIndicatorMonitor(
            applicationContext,
            scope,
            ::postPrivacyIndicator,
            onCameraBusyChange = { cameraBusy.value = it }
        )
        privacyIndicatorMonitor.start()
        idleWidgetMonitor = com.blur.notch.notificationbar.service.monitors.IdleWidgetMonitor(applicationContext, scope, IslandStateManager.unseenNotificationCount)
        idleWidgetMonitor.start()

        syncDeviceLockState()
        registerSystemIslandReceiver()
        syncFocusModeState()
        observePreferences()
    }

    // Screen off: stop lifecycle-bound work and the idle widget poll; the island is not visible.
    private fun onScreenInteractive(on: Boolean) {
        if (lifecycleRegistry.currentState == Lifecycle.State.DESTROYED) return
        lifecycleRegistry.currentState = if (on) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
        MediaPlaybackRegistry.setTicking(on)
        if (!::idleWidgetMonitor.isInitialized) return
        if (on) idleWidgetMonitor.start() else idleWidgetMonitor.close()
    }

    private fun syncFocusModeState() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        IslandStateManager.postFocusMode(
            manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        )
    }

    // The live keyguard is the truth: a missed USER_PRESENT left deviceLocked stuck and silently blocked every tap.
    // SHORT_EDGES is deprecated for edge-to-edge on Android 15; ALWAYS (API 30+) keeps the island over the cutout.
    private fun overlayCutoutMode(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES

    private fun isKeyguardLocked(): Boolean {
        // Screen off counts as locked (the keyguard may still be in its lock delay); content stays private.
        val interactive = getSystemService(android.os.PowerManager::class.java)?.isInteractive != false
        val live = !interactive || getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        if (live != deviceLocked.value) updateDeviceLockState(live)
        return live
    }

    private fun syncDeviceLockState(force: Boolean = false) {
        updateDeviceLockState(getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true, force)
    }

    private fun updateDeviceLockState(locked: Boolean, force: Boolean = false) {
        if (!force && deviceLocked.value == locked) return
        deviceLocked.value = locked
        val policy = IslandStateManager.behaviorState.childPrivacy.copy(deviceLocked = locked)
        IslandStateManager.dispatchBehaviorEvent(
            com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PrivacyChanged(policy)
        )
        if (locked) {
            if (replyingNotificationId != null) closeInlineReply()
            IslandStateManager.onDeviceLocked()
        } else {
            IslandStateManager.onDeviceUnlocked()
        }
    }

    companion object {
        private const val TAG = "IslandOverlayService"
        private const val WIFI_AP_STATE_CHANGED_ACTION = "android.net.wifi.WIFI_AP_STATE_CHANGED"
        private const val WIFI_AP_STATE_ENABLED = 13
        private const val HOTSPOT_ACTIVITY_ID = "system_hotspot"
        private const val FACE_UNLOCK_ACTIVITY_ID = "system_face_unlock"
        // Must match postSystemEvent's "system-event-<type>" ids.
        private const val LOCK_MORPH_LOCKED_ID = "system-event-locked"
        private const val LOCK_MORPH_UNLOCKED_ID = "system-event-unlocked"
        private const val EARBUD_BATTERY_WINDOW_MS = 10_000L
        private const val PRIVACY_ACTIVITY_ID = "system-privacy-indicator"
        private const val TOUCH_SETTLE_MS = 80L
        private const val TOUCH_GROW_STEP = 1.3f
        private const val WINDOW_CHECK_INTERVAL_MS = 250L
        private const val SHADE_FADE_MS = 150L
        private const val SHADE_RESTORE_MS = 300L
        private const val HEARTBEAT_WRITE_MS = 15 * 60_000L
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
        /** Reference key_off_message: an intent extra of 0 turns the service off via disableSelf(). */
        const val EXTRA_OFF_MESSAGE = "key_off_message"
        private const val SLEEP_TIMER_ID = "sleep-timer"
        // Reference gb/a.java f29050b: call notifications from these apps use the *_other_call layouts.
        private val IN_CALL_UI_PACKAGES = setOf("com.android.incallui", "com.samsung.android.incallui", "com.google.android.dialer")
        private val VOIP_CALL_PACKAGES = setOf(
            "com.whatsapp", "com.whatsapp.w4b", "com.instagram.android", "com.instagram.lite",
            "org.telegram.messenger", "org.thunderdog.challegram", "com.zing.zalo", "im.thebot.botim",
            "com.facebook.orca", "com.snapchat.android", "com.viber.voip", "jp.naver.line.android",
            "org.thoughtcrime.securesms", "com.imo.android.imoim", "com.google.android.apps.tachyon",
        )
        const val INTERRUPTION_FILTER_EXTRA = "android.app.extra.INTERRUPTION_FILTER"
        const val BLUETOOTH_BATTERY_LEVEL_CHANGED_ACTION =
            "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        const val BLUETOOTH_PROFILE_CONNECTION_STATE_CHANGED_ACTION =
            "android.bluetooth.profile.action.CONNECTION_STATE_CHANGED"

        // A restarted service's old instance can unbind/destroy after the new one connects; only the owner clears it.
        @Volatile
        private var connectedInstance: IslandOverlayService? = null
        val isServiceActuallyConnected: Boolean get() = connectedInstance != null

        fun isServiceReallyConnected(): Boolean = isServiceActuallyConnected
    }

    private fun registerSystemIslandReceiver() {
        val systemFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(WIFI_AP_STATE_CHANGED_ACTION)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BLUETOOTH_PROFILE_CONNECTION_STATE_CHANGED_ACTION)
            addAction(BLUETOOTH_BATTERY_LEVEL_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        // System broadcasts require RECEIVER_EXPORTED on Android 14+.
        ContextCompat.registerReceiver(
            this,
            systemIslandReceiver,
            systemFilter,
            ContextCompat.RECEIVER_EXPORTED
        )
        ContextCompat.registerReceiver(
            this,
            systemIslandReceiver,
            IntentFilter(PermissionUtils.ACTION_PERMISSIONS_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        // System volume broadcasts are implicit, so this receiver has to be exported.
        ContextCompat.registerReceiver(
            this,
            volumeChangedReceiver,
            IntentFilter(VolumeStreamPolicy.ACTION_VOLUME_CHANGED),
            ContextCompat.RECEIVER_EXPORTED
        )
        // Manifest receivers stop getting power broadcasts on API 26+, so register at runtime like the reference.
        ContextCompat.registerReceiver(
            this,
            batteryReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_BATTERY_OKAY)
            },
            ContextCompat.RECEIVER_EXPORTED
        )
        ContextCompat.registerReceiver(
            this,
            packageChangeReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED)
                addDataScheme("package")
            },
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun initializeWindow() {
        if (!overlayServiceBound.value || composeView != null) return

        val initialVerticalOffset = AuroraPreferences.DEFAULT_VERTICAL_OFFSET_DP
        applyLandscapeVisibility(resources.configuration.orientation)
        val layoutParams = WindowManager.LayoutParams().apply {
            width = displaySizePx().x
            height = WindowManager.LayoutParams.WRAP_CONTENT
            type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            format = PixelFormat.TRANSLUCENT
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            windowAnimations = 0
            x = 0
            y = (initialVerticalOffset * resources.displayMetrics.density).toInt()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) layoutInDisplayCutoutMode = overlayCutoutMode()
        }
        windowLayoutParams = layoutParams

        composeView = ComposeView(this).apply {
            // D-94: Back reaches this window only while the reply editor holds focus; no accessibility key filtering.
            androidx.core.view.ViewCompat.addOnUnhandledKeyEventListener(this) { _, e ->
                if (e.keyCode != android.view.KeyEvent.KEYCODE_BACK || replyingNotificationId == null) return@addOnUnhandledKeyEventListener false
                if (e.action == android.view.KeyEvent.ACTION_UP) {
                    closeInlineReply()
                    IslandStateManager.collapseExpanded()
                }
                true
            }
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    // Overlay insets are window-relative and shrink when we move below
                    // the status bar. Use display metrics so placement cannot feed back
                    // into its own inset calculation and oscillate vertically.
                    val displayInsets = windowManager.maximumWindowMetrics.windowInsets
                    statusBarBottomPx = displayInsets.getInsetsIgnoringVisibility(android.view.WindowInsets.Type.statusBars()).top
                    hardwareCutouts = displayInsets.displayCutout?.boundingRects.orEmpty().map {
                        com.blur.notch.notificationbar.data.model.IslandCutout(it.left, it.top, it.right, it.bottom)
                    }
                } else {
                    val location = IntArray(2)
                    view.getLocationOnScreen(location)
                    @Suppress("DEPRECATION")
                    val topInset = insets.systemWindowInsetTop
                    if (topInset > 0) statusBarBottomPx = location[1] + topInset
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val rects = insets.displayCutout?.boundingRects.orEmpty()
                        if (rects.isNotEmpty()) hardwareCutouts = rects.map {
                            com.blur.notch.notificationbar.data.model.IslandCutout(
                                it.left + location[0], it.top + location[1],
                                it.right + location[0], it.bottom + location[1])
                        }
                    }
                }
                post { applyMeasuredWindowPlacement() }
                insets
            }
            addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applyMeasuredWindowPlacement() }
            setViewTreeLifecycleOwner(this@IslandOverlayService)
            setViewTreeViewModelStoreOwner(this@IslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)


            setContent {
                val settings by remember { overlaySettings() }.collectAsState(initial = OverlaySettings())
                // W4: the chosen app language drives stringResource() in the overlay (as MainActivity does).
                val savedLanguage by preferences.languageCode.collectAsState(initial = com.blur.notch.notificationbar.ui.localization.AppLocaleContext.code)
                val appLanguage = com.blur.notch.notificationbar.data.model.AppLanguages.effectiveCode(savedLanguage)
                val systemConfiguration = androidx.compose.ui.platform.LocalConfiguration.current
                val localizedResources = remember(appLanguage, systemConfiguration) {
                    com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(this@IslandOverlayService, appLanguage, systemConfiguration).resources
                }
                val styleSheet by remember {
                    com.blur.notch.notificationbar.data.style.IslandStyleRepository.getInstance(applicationContext).effectiveSheet
                }.collectAsState(initial = com.blur.notch.notificationbar.data.style.IslandStyleSheet.Default)
                val islandState by renderedIslandState.collectAsState(initial = IslandStateManager.currentState.value)
                val childBehavior by IslandStateManager.behaviorPresentation.collectAsState()
                val clearedNotificationIds by IslandStateManager.clearedNotificationIds.collectAsState()
                val mediaCapabilitySnapshot by remember {
                    MediaPlaybackRegistry.snapshot.distinctUntilChanged { old, new ->
                        old?.packageName == new?.packageName && old?.supportedActions == new?.supportedActions
                    }
                }.collectAsState(initial = MediaPlaybackRegistry.snapshot.value)
                val unseenNotificationCount by IslandStateManager.unseenNotificationCount.collectAsState()
                val idleWidget by idleWidgetMonitor.widget.collectAsState()
                // PD-038 / P15: the system "Remove animations" (animator scale 0) also means reduced motion.
                // Live: animator scale 0 or battery saver (PD-038) switch motion off without a restart.
                val systemAnimationsOff by androidx.compose.runtime.produceState(systemReducedMotion()) {
                    val update = { value = systemReducedMotion() }
                    val observer = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
                        override fun onChange(selfChange: Boolean) = update()
                    }
                    val receiver = object : android.content.BroadcastReceiver() {
                        override fun onReceive(context: android.content.Context?, intent: Intent?) = update()
                    }
                    contentResolver.registerContentObserver(
                        android.provider.Settings.Global.getUriFor(android.provider.Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
                    androidx.core.content.ContextCompat.registerReceiver(this@IslandOverlayService, receiver,
                        android.content.IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                        androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
                    awaitDispose {
                        contentResolver.unregisterContentObserver(observer)
                        unregisterReceiver(receiver)
                    }
                }
                val reduceMotion = settings.reduceMotion || systemAnimationsOff
                val isDeviceLocked by deviceLocked.collectAsState()
                val captureActive by IslandNotificationListener.knownScreenCapture.collectAsState()
                val privacyPolicy = com.blur.notch.notificationbar.data.notification.ChildPrivacyPolicy(
                    isDeviceLocked, settings.hideSensitiveContent, captureActive
                )
                LaunchedEffect(privacyPolicy) {
                    IslandStateManager.dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PrivacyChanged(
                        privacyPolicy))
                }
                LaunchedEffect(replyingNotificationId) {
                    if (replyingNotificationId != null) IslandStateManager.dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.StartReply)
                    else if (IslandStateManager.behaviorState.ownership == com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.REPLY_ACTIVE)
                        IslandStateManager.dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.ExitReply)
                }
                val actionConfig by actionIslandRepository.config.collectAsState(
                    initial = com.blur.notch.notificationbar.data.model.ActionIslandConfig()
                )
                val actionSystemSnapshot by actionSystemController.snapshot.collectAsState()
                val observedMediaVolume by IslandStateManager.observedMediaVolume.collectAsState()

                val isIdleAutoHide by isIdleAutoHideActive.collectAsState()
                val calibrating by IslandStateManager.calibrationActive.collectAsState()


                val systemSurfaceActive by systemSurfaceSuppressed.collectAsState()
                val shadeIsOpen by shadeOpen.collectAsState()
                val isLandscape by landscape.collectAsState()
                val hideAllInLandscape by landscapeHideAll.collectAsState()
                val rules by visibilityRules.collectAsState()
                val isGame by foregroundGame.collectAsState()
                val isCameraBusy by cameraBusy.collectAsState()
                val runtimeSignals = com.blur.notch.notificationbar.data.model.IslandRuntimeSignals(isGame, isCameraBusy)
                val lockMode by lockScreenIslandMode.collectAsState()
                val lockCompactOnly = com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.compactOnly(lockMode, isDeviceLocked)
                // Keeping clear of the status icons shifts a wide pill; glide there instead of jumping after it settled.
                val contentShift = androidx.compose.animation.core.animateIntAsState(
                    islandContentShiftPx,
                    if (reduceMotion) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(1f, 400f),
                    label = "island_shift"
                )
                // System controls always win; source state continues independently.
                androidx.compose.animation.AnimatedVisibility(
                    visible = shouldRenderIsland(
                        islandState, settings.islandEnabled, settings.alwaysOnTop || calibrating, settings.showOnLockScreen, isDeviceLocked,
                        isIdleAutoHide && !calibrating, OverlaySurface(systemSurfaceActive, shadeIsOpen, isLandscape, hideAllInLandscape), rules, runtimeSignals
                    ),
                    // The window is display-wide; the island stays centred on the camera inside it.
                    modifier = Modifier.layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                        val fixedWidth = constraints.hasBoundedWidth && constraints.minWidth == constraints.maxWidth
                        val w = if (fixedWidth) constraints.maxWidth else placeable.width
                        layout(w, placeable.height.coerceAtLeast(constraints.minHeight)) {
                            val shift = if (fixedWidth) contentShift.value else 0
                            placeable.place(((w - placeable.width) / 2 + shift).coerceIn(0, (w - placeable.width).coerceAtLeast(0)), 0)
                        }
                    },
                    enter = com.blur.notch.notificationbar.ui.components.islandVisibilityEnter(reduceMotion),
                    exit = com.blur.notch.notificationbar.ui.components.islandVisibilityExit(reduceMotion)
                ) {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.blur.notch.notificationbar.ui.motion.LocalReducedMotion provides reduceMotion,
                        com.blur.notch.notificationbar.ui.components.LocalIslandStyle provides styleSheet,
                        com.blur.notch.notificationbar.ui.localization.LocalAppLanguage provides appLanguage,
                        androidx.compose.ui.platform.LocalConfiguration provides localizedResources.configuration,
                        androidx.compose.ui.platform.LocalResources provides localizedResources
                    ) {
                        AppTheme(darkTheme = true) {
                        var brightnessLevel by remember {
                            mutableFloatStateOf(actionSystemController.readBrightness())
                        }
                        var mediaVolumeLevel by remember {
                            mutableFloatStateOf(actionSystemController.readMediaVolume())
                        }
                        LaunchedEffect(observedMediaVolume) {
                            observedMediaVolume?.let { mediaVolumeLevel = it }
                        }
                        Box(
                            modifier = Modifier.wrapContentSize().onSizeChanged { onIslandBodySize(it) },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val renderedState = islandState
                            val compactMusicControlsEnabled = PremiumFeaturePolicy.compactMusicControlsEnabled(
                                isProActive = settings.isProActive,
                                requested = settings.compactMusicControls
                            )
                            val demoState = if (compactMusicControlsEnabled && renderedState is IslandState.Music) {
                                IslandDemoState.MusicCompact
                            } else {
                                // D-37: an enabled idle widget takes the idle pill; nothing changes when none is on.
                                mapToDemoState(renderedState, unseenNotificationCount).let {
                                    // The resting state is Minimal (manager default) or Idle; both are the empty island.
                                    if ((it == IslandDemoState.Idle || it == IslandDemoState.Minimal) && idleWidget != null && !calibrating) IslandDemoState.IdleWidget else it
                                }
                            }
                            val sourceCallContact = when (renderedState) {
                                is IslandState.IncomingCall -> renderedState.contact
                                is IslandState.OngoingCall -> renderedState.contact
                                else -> null
                            }
                            val callContact = LockScreenPrivacyPolicy.contact(
                                source = sourceCallContact,
                                deviceLocked = isDeviceLocked,
                                hideSensitiveContent = settings.hideSensitiveContent,
                                incoming = renderedState is IslandState.IncomingCall
                            )
                            val callSummary = LockScreenPrivacyPolicy.callRecord(
                                source = (renderedState as? IslandState.CallSummary)?.record,
                                deviceLocked = isDeviceLocked,
                                hideSensitiveContent = settings.hideSensitiveContent
                            )
                            val showCallDuration = (renderedState as? IslandState.OngoingCall)?.showDuration ?: true
                            val callIsDialing = (renderedState as? IslandState.OngoingCall)?.isDialing == true
                            val callCanDecline = (renderedState as? IslandState.IncomingCall)?.let { incoming ->
                                (incoming.sourceNotificationId == null && callSystemController.canEndCalls()) || incoming.declineActionId != null
                            } ?: true
                            val musicState = renderedState as? IslandState.Music
                            val playbackMask = if (musicState?.track?.packageName == mediaCapabilitySnapshot?.packageName)
                                mediaCapabilitySnapshot?.supportedActions ?: 0L else 0L
                            fun supportsMedia(mask: Long) = playbackMask and mask != 0L
                            val availableControls = remember(renderedState, mediaCapabilitySnapshot) {
                                IslandControlAction.entries.toMutableSet().apply {
                                    if (!supportsMedia(android.media.session.PlaybackState.ACTION_SKIP_TO_PREVIOUS)) remove(IslandControlAction.MusicPrevious)
                                    if (!supportsMedia(android.media.session.PlaybackState.ACTION_SKIP_TO_NEXT)) remove(IslandControlAction.MusicNext)
                                    val toggle = android.media.session.PlaybackState.ACTION_PLAY_PAUSE or
                                        if (musicState?.isPlaying == true) android.media.session.PlaybackState.ACTION_PAUSE else android.media.session.PlaybackState.ACTION_PLAY
                                    if (!supportsMedia(toggle)) remove(IslandControlAction.MusicPlayPause)
                                    // No Android source bridge exists for the vendor video/share controls.
                                    removeAll(setOf(IslandControlAction.CallToggleVideo, IslandControlAction.CallToggleSharedSession,
                                        IslandControlAction.VideoSkipBackward, IslandControlAction.VideoPlayPause, IslandControlAction.VideoSkipForward))
                                    val incoming = renderedState as? IslandState.IncomingCall
                                    val ongoing = renderedState as? IslandState.OngoingCall
                                    val liveActivity = (renderedState as? IslandState.LiveActivity)?.activity
                                    if (incoming == null || (incoming.acceptActionId == null && !callSystemController.canControlCalls())) remove(IslandControlAction.CallAccept)
                                    if (incoming == null || (incoming.declineActionId == null && !callSystemController.canEndCalls())) remove(IslandControlAction.CallDecline)
                                    if (ongoing == null || (ongoing.endActionId == null && !callSystemController.canEndCalls())) remove(IslandControlAction.CallEnd)
                                    // The paywall offers "Watch ad" only when this build can actually serve a rewarded pass.
                                    AppReleaseRuntimeConfig.provider(applicationContext,
                                        (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0).config.value.let { cfg ->
                                        if (!cfg.adsEnabled || !cfg.rewardedPassEnabled) remove(IslandControlAction.PremiumWatchAd)
                                    }
                                    for (control in listOf(IslandControlAction.NavigationMute, IslandControlAction.NavigationExit)) {
                                        if (com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy.navigationSourceAction(liveActivity, control) == null) remove(control)
                                    }
                                    removeAll(setOf(IslandControlAction.NavigationLeft, IslandControlAction.NavigationRight, IslandControlAction.NavigationStraight))
                                    if (liveActivity == null || !hasLiveActivityAction(liveActivity, *OPEN_KEYWORDS)) remove(IslandControlAction.LiveActivityOpen)
                                    if (liveActivity != null) {
                                        if (!com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy.supports(
                                                liveActivity, IslandControlAction.SportsRefresh
                                            )) remove(IslandControlAction.SportsRefresh)
                                        if (!com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy.supports(
                                                liveActivity, IslandControlAction.SportsAllMatches
                                            )) remove(IslandControlAction.SportsAllMatches)
                                        if (!com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy.supports(
                                                liveActivity, IslandControlAction.ScreenRecordingStop
                                            )) remove(IslandControlAction.ScreenRecordingStop)
                                        if (!com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy.supports(
                                                liveActivity, IslandControlAction.VoiceMemoStop
                                            )) remove(IslandControlAction.VoiceMemoStop)
                                    }
                                }
                            }
                            val timerActivity = (renderedState as? IslandState.LiveActivity)?.activity?.takeIf {
                                it.kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.TIMER
                            }
                            val liveActivity = (renderedState as? IslandState.LiveActivity)?.activity
                            val actionNotificationCount = (renderedState as? IslandState.ActionControl)?.notificationCount ?: 0
                            val sourceNotificationItems = when (renderedState) {
                                is IslandState.Notification -> renderedState.notifications
                                is IslandState.NotificationWithMusic -> renderedState.notifications
                                else -> emptyList()
                            }
                            // VISIBILITY_SECRET sources show nothing while locked.
                            val notificationItems = remember(sourceNotificationItems, isDeviceLocked, settings.hideSensitiveContent, captureActive) {
                                sourceNotificationItems.filterNot { LockScreenPrivacyPolicy.hiddenOnLock(it, isDeviceLocked) }.map { notification ->
                                    LockScreenPrivacyPolicy.notification(
                                        source = notification,
                                        deviceLocked = isDeviceLocked,
                                        hideSensitiveContent = settings.hideSensitiveContent,
                                        captureActive = captureActive
                                    )
                                }
                            }
                            // Validate against surviving canonical sources while a call temporarily owns the surface.
                            val replyValidationItems = remember(childBehavior.queue.notifications, isDeviceLocked, settings.hideSensitiveContent, captureActive) {
                                childBehavior.queue.notifications.filterNot { LockScreenPrivacyPolicy.hiddenOnLock(it, isDeviceLocked) }.map { source ->
                                    LockScreenPrivacyPolicy.notification(source, isDeviceLocked, settings.hideSensitiveContent, captureActive)
                                }
                            }
                            val editorSourceId = replyingNotificationId
                            val editorAction = replyingAction
                            val editorOwnsMain = (islandState as? IslandState.Notification)?.let { main ->
                                main.isExpanded && main.notifications.getOrNull(main.activeIndex)?.id == editorSourceId
                            } == true
                            val callSuspendsEditor = islandState is IslandState.IncomingCall || islandState is IslandState.OngoingCall
                            LaunchedEffect(callSuspendsEditor, editorOwnsMain, editorSourceId, isDeviceLocked) {
                                if (editorSourceId == null) return@LaunchedEffect
                                when {
                                    isDeviceLocked -> closeInlineReply()
                                    callSuspendsEditor -> restoreOverlayNonFocusable()
                                    editorOwnsMain -> enableOverlayFocusable()
                                    // A call or other takeover ended but the engine still holds the reply: keep the editor
                                    // and its draft until the reply card is back as main, then refocus above.
                                    IslandStateManager.behaviorState.ownership ==
                                        com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.REPLY_ACTIVE ->
                                        restoreOverlayNonFocusable()
                                    else -> closeInlineReply()
                                }
                            }
                            LaunchedEffect(replyValidationItems, replyingNotificationId, replyingAction) {
                                if (replyingNotificationId != null &&
                                    !com.blur.notch.notificationbar.data.notification.NotificationReplyLifecyclePolicy.canKeepEditor(
                                        replyingNotificationId, replyingAction?.id, replyValidationItems
                                    )) {
                                    replyingNotificationId?.let { com.blur.notch.notificationbar.data.notification.ReplyDraftMemory.store.clear(it) }
                                    replyingNotificationId = null
                                    replyingAction = null
                                    restoreOverlayNonFocusable()
                                }
                            }
                            val sourceActiveIndex = when (renderedState) {
                                is IslandState.Notification -> renderedState.activeIndex
                                is IslandState.NotificationWithMusic -> renderedState.activeIndex
                                else -> 0
                            }
                            val notificationActiveIndex = sourceNotificationItems.getOrNull(sourceActiveIndex)?.id
                                ?.let { id -> notificationItems.indexOfFirst { it.id == id } }?.coerceAtLeast(0) ?: 0
                            val ringerVolumeState = renderedState as? IslandState.RingerVolume
                            val mediaVolumeState = renderedState as? IslandState.MediaVolume
                            val bluetoothState = renderedState as? IslandState.BluetoothDevice
                            val batteryState = renderedState as? IslandState.Charging
                            val premiumExpiryState = renderedState as? IslandState.PremiumExpiry
                            val landscapeMode = com.blur.notch.notificationbar.data.model.LandscapeIslandPolicy.mode(isLandscape, renderedState)
                            // D-163: recomputed when the surface or the unread count changes.
                            val waiting = remember(renderedState, unseenNotificationCount, isDeviceLocked) {
                                IslandStateManager.waitingBadge().takeIf {
                                    !isDeviceLocked && renderedState.presentationMode == IslandPresentationMode.COMPACT &&
                                        (renderedState is IslandState.LiveActivity || renderedState is IslandState.Music)
                                }
                            }
                            com.blur.notch.notificationbar.ui.components.LayeredMiniIslands(
                                waiting = waiting,
                                onOpenWaiting = {
                                    performIslandInteraction(IslandInteractionAction.OPEN_NOTIFICATIONS,
                                        IslandStateManager.currentState.value, true, source = "overlay_unread_chip")
                                    // Land on the arrival the chip shows, not on the activity's own card.
                                    (waiting ?: childBehavior.unreadBadge)?.keys?.lastOrNull()?.let(IslandStateManager::selectNotification)
                                },
                                state = childBehavior.copy(childPrivacy = privacyPolicy),
                                redacted = isDeviceLocked && settings.hideSensitiveContent,
                                // D-85: children emerge under any non-idle main; the engine applies the reply, lock and fullscreen rules.
                                enabled = renderedState !is IslandState.Minimal && renderedState !is IslandState.Hidden &&
                                    !lockCompactOnly && !isLandscape,
                                onEvent = { IslandStateManager.dispatchBehaviorEvent(it) },
                                onPromote = IslandStateManager::promoteChild,
                                onRequestUnlock = ::requestUnlockAndOpen,
                                windowWidth = with(androidx.compose.ui.platform.LocalDensity.current) {
                                    islandWindowWidthPx.collectAsState().value.toDp()
                                },
                                topInset = islandTopInsetPx.collectAsState().value.let { px ->
                                    if (px < 0f) AuroraPreferences.DEFAULT_VERTICAL_OFFSET_DP.dp
                                    else with(androidx.compose.ui.platform.LocalDensity.current) { px.toDp() }
                                },
                                contentShiftPx = contentShift.value
                            ) {
                            val quickControlsOn = actionConfig.isEnabled && settings.quickControlsEnabled
                            val gesture: (IslandInteractionAction, String, Boolean, String) -> Unit = { action, customAction, companion, source ->
                                isIdleAutoHideActive.value = false
                                // D-138: a matching rule replaces the gesture's normal action.
                                val ruleAction = if (companion) null else ruleActionFor(source)
                                if (ruleAction != null) executeConfiguredAction(ruleAction, quickControlsOn, source)
                                else performIslandInteraction(action, IslandStateManager.currentState.value, quickControlsOn, customAction, companion, source)
                            }
                            val mainIslandTap: () -> Unit = tap@{
                                val current = IslandStateManager.currentState.value
                                if (current.presentationMode != renderedState.presentationMode) return@tap
                                // D-71: an expanded notification card opens its source; its background keeps the card.
                                if (openTappedNotification()) return@tap
                                if (IslandStateManager.handleExpandedNotificationBackgroundTap(pointerDownNotificationId)) return@tap
                                val action = if (current is IslandState.Minimal && IslandStateManager.hasIdledNotifications()) {
                                    IslandInteractionAction.OPEN_NOTIFICATIONS
                                } else {
                                    IslandInteractionPolicy.mainTap(current, settings.islandTapAction == IslandInteractionPolicy.TAP_EXPAND)
                                }
                                gesture(action, settings.singleTapAction, false, "overlay_tap")
                            }
                            BlurNotchPill(
                                state = demoState,
                                availableControlActions = availableControls,
                                readablePresentationToken = childBehavior.activeToken.takeIf { childBehavior.ownership == com.blur.notch.notificationbar.data.notification.IslandInteractionOwnership.TRANSIENT_PREVIEW },
                                onPresentationReadable = { IslandStateManager.dispatchBehaviorEvent(com.blur.notch.notificationbar.data.notification.IslandEngineEvent.PreviewReadable(it)) },
                                cameraCutoutMode = settings.cameraCutoutMode,
                                cutoutSizePx = settings.cutoutSizePx,
                                onTap = mainIslandTap,
                                onCompanionTap = {
                                    gesture(IslandInteractionPolicy.companionTap(IslandStateManager.currentState.value, settings.islandTapAction == IslandInteractionPolicy.TAP_EXPAND),
                                        settings.singleTapAction, true, "overlay_companion_tap")
                                },
                                onLongPress = {
                                    val current = IslandStateManager.currentState.value
                                    when {
                                        holdSlid -> Unit // the hold became a volume slide
                                        // E17 opt-in partition: leading half opens Quick Controls, trailing half shows the volume HUD.
                                        settings.longPressPartition && current !is IslandState.Minimal &&
                                            current.presentationMode != IslandPresentationMode.EXPANDED ->
                                            if (lastTouchFraction < 0.5f) gesture(IslandInteractionAction.OPEN_QUICK_CONTROLS, settings.longPressAction, false, "overlay_long_press")
                                            else IslandStateManager.postVolumeLevel(actionSystemController.readMediaVolume())
                                        else -> gesture(IslandInteractionPolicy.mainLongPress(current, settings.islandTapAction == IslandInteractionPolicy.TAP_EXPAND),
                                            settings.longPressAction, false, "overlay_long_press")
                                    }
                                },
                                onCompanionLongPress = {
                                    gesture(IslandInteractionPolicy.companionLongPress(IslandStateManager.currentState.value),
                                        settings.longPressAction, true, "overlay_companion_long_press")
                                },
                                onSurfaceTouch = { down ->
                                    if (down) {
                                        holdSlid = false; holdDragAccumPx = 0f; IslandStateManager.pausePreview()
                                        pointerDownNotificationId = IslandStateManager.activeExpandedNotificationId()
                                    }
                                    else IslandStateManager.resumePreview()
                                },
                                onTouchFraction = { lastTouchFraction = it },
                                // E17: hold the music island and slide to step media volume, ±1 per 40 px, at most every 100 ms.
                                onHoldDrag = { dx ->
                                    if (settings.musicLongPressVolume && (islandState is IslandState.Music || islandState is IslandState.NotificationWithMusic)) {
                                        holdSlid = true
                                        holdDragAccumPx += dx
                                        val stepPx = 40f * resources.displayMetrics.density
                                        val now = android.os.SystemClock.uptimeMillis()
                                        if (kotlin.math.abs(holdDragAccumPx) >= stepPx && now - lastVolumeStepAt >= 100L) {
                                            val level = actionSystemController.stepMediaVolume(raise = holdDragAccumPx > 0f)
                                            IslandStateManager.postVolumeLevel(level)
                                            holdDragAccumPx = 0f
                                            lastVolumeStepAt = now
                                        }
                                    }
                                },
                                onSwipeDown = {
                                    gesture(IslandInteractionPolicy.mainExpand(IslandStateManager.currentState.value),
                                        settings.singleTapAction, false, "overlay_swipe_down")
                                },
                                onSwipeLeft = {
                                    if (!holdSlid) executeSwipeAction(settings.swipeLeftAction, quickControlsOn, forward = true)
                                },
                                onSwipeRight = {
                                    if (!holdSlid) executeSwipeAction(settings.swipeRightAction, quickControlsOn, forward = false)
                                },
                                onHorizontalSwipe = { forward ->
                                    if (!holdSlid) executeSwipeAction(
                                        if (forward) settings.swipeLeftAction else settings.swipeRightAction, quickControlsOn, forward
                                    )
                                },
                                onTorchStrengthDrag = {
                                    actionSystemController.adjustTorchStrength(it)
                                },
                                mainContentDescription = islandMainContentDescription(
                                    renderedState, unseenNotificationCount, settings
                                ),
                                companionContentDescription = islandCompanionContentDescription(
                                    renderedState, unseenNotificationCount, settings
                                ),
                                onSwipeDismiss = {
                                    analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_SWIPE_DISMISS)
                                    swipeUp(settings.notifSwipeToDismiss)
                                },
                                onControlAction = { if (it in availableControls) handleIslandControlAction(it) },
                                onOpenNotifications = { IslandStateManager.openNotifications() },
                                actionApps = if (settings.quickControlsEnabled) actionConfig.apps.filter { it.isEnabled } else emptyList(),
                                actionSystemTiles = if (settings.quickControlsEnabled) actionConfig.systemTiles else emptyList(),
                                actionSystemStates = actionSystemSnapshot.values,
                                actionContacts = if (settings.quickControlsEnabled) actionConfig.contacts.filter { it.isEnabled } else emptyList(),
                                actionCustomActions = if (settings.quickControlsEnabled) actionConfig.customActions else emptyList(),
                                onActionAppClick = { packageName ->
                                    if (ActionCollapsePolicy.shouldCollapse(actionIslandRepository.launchApp(packageName))) IslandStateManager.collapseExpanded()
                                },
                                onActionContactClick = { phoneNumber ->
                                    if (ActionCollapsePolicy.shouldCollapse(PhoneActionLauncher.openCall(this@IslandOverlayService, phoneNumber))) IslandStateManager.collapseExpanded()
                                },
                                onCustomActionClick = { actionId ->
                                    if (actionId == com.blur.notch.notificationbar.data.model.ActionCustomPreset.OPEN_NOTIFICATIONS.actionId) {
                                        performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
                                    } else {
                                        actionSystemController.executeCustomAction(actionId)
                                    }
                                    IslandStateManager.collapseExpanded()
                                },
                                onSystemTileClick = { tile ->
                                    analyticsTracker.logEvent(AnalyticsEventNames.QUICK_CONTROL_TAPPED, mapOf("tile" to tile.name.lowercase()))
                                    if (tile == ActionSystemTile.SCREENSHOT && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                        performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                                    } else {
                                        val torchWasOn = actionSystemController.snapshot.value.values[ActionSystemTile.TORCH] == true
                                        val leftScreen = actionSystemController.execute(tile)
                                        if (ActionCollapsePolicy.shouldCollapse(leftScreen, tile, torchWasOn)) IslandStateManager.collapseExpanded()
                                    }
                                },
                                notifications = notificationItems,
                                notificationActiveIndex = notificationActiveIndex,
                                clearedNotificationIds = clearedNotificationIds,
                                notificationUserExpanded = (renderedState as? IslandState.Notification)?.let { it.isExpanded && it.expandedByUser } == true,
                                onBackgroundActionDone = { IslandStateManager.hideFromIsland(it.id) },
                                landscapeDot = landscapeMode == com.blur.notch.notificationbar.data.model.LandscapeIslandPolicy.Mode.DOT,
                                onHideItem = IslandStateManager::hideFromIsland,
                                onMuteApp = ::muteApp,
                                onOpenIslandSettings = {
                                    IslandStateManager.collapseExpandedState()
                                    openMainActivity(MainActivity.EXTRA_OPEN_NOTCH_SETTINGS)
                                },
                                companionActivity = (renderedState as? IslandState.LiveActivity)?.companion,
                                companionFits = companionFits,
                                tapEnabled = IslandInteractionPolicy.mainTap(
                                    renderedState, settings.islandTapAction == IslandInteractionPolicy.TAP_EXPAND
                                ) != IslandInteractionAction.NONE,
                                onCollapse = { IslandStateManager.collapseExpanded() },
                                onCycle = { forward ->
                                    executeSwipeAction(if (forward) "NEXT_NOTIFICATION" else "PREV_NOTIFICATION", quickControlsOn, forward)
                                },
                                onHide = { swipeUp(settings.notifSwipeToDismiss) },
                                unseenNotificationCount = unseenNotificationCount,
                                replyingNotificationId = editorSourceId,
                                replyAction = editorAction,
                                onSendReply = send@{ replyText ->
                                    val sourceId = editorSourceId ?: return@send
                                    val action = editorAction ?: return@send
                                    val source = selectedExpandedNotification(sourceId) ?: return@send
                                    if (replyingNotificationId != sourceId || replyingAction?.id != action.id || isKeyguardLocked()) {
                                        return@send
                                    }
                                    val safeSource = LockScreenPrivacyPolicy.notification(
                                        source, false, settings.hideSensitiveContent, IslandNotificationListener.knownScreenCapture.value
                                    )
                                    if (action !in safeSource.actions) return@send
                                    val dispatched = NotificationActionRegistry.sendReply(
                                        this@IslandOverlayService, sourceId, action.id, replyText
                                    )
                                    if (dispatched) {
                                        com.blur.notch.notificationbar.data.notification.ReplyDraftMemory.store.clear(sourceId)
                                        closeInlineReply()
                                    }
                                    // A failed send keeps the editor open; the card itself says "Couldn't send".
                                    if (dispatched) android.widget.Toast.makeText(this@IslandOverlayService,
                                        "Reply handed to the app", android.widget.Toast.LENGTH_SHORT).show()
                                },
                                onCancelReply = ::closeInlineReply,
                                onLiveActivitySourceAction = { sourceId, actionId ->
                                    val active = currentLiveActivity()
                                    val action = active?.takeIf { it.sourceNotificationId == sourceId }
                                        ?.sourceActions?.firstOrNull { it.id == actionId }
                                    if (action != null && !(action.requiresUnlock && isKeyguardLocked())) {
                                        NotificationActionRegistry.send(sourceId, actionId)
                                    }
                                },
                                onNotificationAction = dispatch@{ notification, action ->
                                    val source = selectedExpandedNotification(notification.id) ?: return@dispatch
                                    val permitted = LockScreenPrivacyPolicy.notification(source, deviceLocked.value, settings.hideSensitiveContent, IslandNotificationListener.knownScreenCapture.value)
                                    if (action !in permitted.actions) return@dispatch
                                    if (action.requiresUnlock && isKeyguardLocked()) {
                                        android.widget.Toast.makeText(
                                            this@IslandOverlayService, com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(this@IslandOverlayService).getString(com.blur.notch.notificationbar.R.string.unlock_to_use_action), android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                        return@dispatch
                                    }
                                    IslandStateManager.claimNotificationInteraction()
                                    if (action.isReply && NotificationActionRegistry.hasReplyTarget(notification.id, action.id)) {
                                        val focusGranted = enableOverlayFocusable()
                                        if (focusGranted) {
                                            replyingNotificationId = notification.id
                                            replyingAction = action
                                        } else {
                                            com.blur.notch.notificationbar.ui.NotificationReplyActivity.launch(
                                                context = this@IslandOverlayService,
                                                notificationId = notification.id,
                                                actionId = action.id,
                                                appName = notification.appName,
                                                sender = notification.title,
                                                message = notification.text
                                            )
                                        }
                                    } else {
                                        if (!NotificationActionRegistry.send(notification.id, action.id)) {
                                            android.widget.Toast.makeText(this@IslandOverlayService,
                                                "This action is no longer available. Open the source app.",
                                                android.widget.Toast.LENGTH_SHORT).show()
                                        } else if (action.kind in LEAVING_ACTION_KINDS) {
                                            IslandStateManager.collapseExpandedState()
                                        }
                                    }
                                },
                                onNotificationSelect = { notificationId ->
                                    if (replyingNotificationId != null && replyingNotificationId != notificationId) {
                                        replyingNotificationId = null
                                        replyingAction = null
                                        restoreOverlayNonFocusable()
                                    }
                                    IslandStateManager.selectNotification(notificationId)
                                },
                                onNotificationClearAll = { ids ->
                                    closeInlineReply()
                                    val cleared = IslandStateManager.clearFromIsland(ids)
                                    if (settings.notifSwipeToDismiss) IslandNotificationListener.instance?.let { listener ->
                                        cleared.forEach { id -> runCatching { listener.cancelNotification(id) } }
                                    }
                                },
                                onNotificationDismiss = dismiss@{ notificationId ->
                                    val notification = selectedExpandedNotification(notificationId) ?: return@dismiss
                                    if (replyingNotificationId == notificationId) closeInlineReply()
                                    val shouldCancelOs = settings.notifSwipeToDismiss && notification.isClearable
                                    // UX-C06 / PD-019: Default is remove from Island queue only; optional OS cancellation
                                    val osDismissRequested = IslandStateManager.onUserDismissNotification(
                                        notificationId,
                                        requestOsDismiss = shouldCancelOs
                                    )
                                    if (settings.notifSwipeToDismiss && !notification.isClearable) {
                                        android.widget.Toast.makeText(
                                            this@IslandOverlayService,
                                            "Removed from the Island. Android keeps this ongoing notification.",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                    if (osDismissRequested) {
                                        // A18/A19: cancel once and say so if it did not work; never claim success.
                                        val listener = IslandNotificationListener.instance
                                        val cancelled = listener != null && runCatching { listener.cancelNotification(notificationId) }.isSuccess
                                        if (!cancelled) {
                                            android.widget.Toast.makeText(this@IslandOverlayService,
                                                "Removed from the island only. Android didn't allow clearing it from the notification shade.",
                                                android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                callContact = callContact,
                                // StatusBarNotification key is "userId|package|id|tag|uid".
                                callSourcePackage = when (renderedState) {
                                    is IslandState.IncomingCall -> renderedState.sourceNotificationId
                                    is IslandState.OngoingCall -> renderedState.sourceNotificationId
                                    else -> null
                                }?.split('|')?.getOrNull(1)?.takeIf { it in VOIP_CALL_PACKAGES },
                                callSummary = callSummary,
                                showCallDuration = showCallDuration,
                                callIsDialing = callIsDialing,
                                callCanDecline = callCanDecline,
                                callIsMuted = com.blur.notch.notificationbar.data.notification.CallNotificationPolicy.shownMicMuted(
                                    (renderedState as? IslandState.OngoingCall)?.sourceNotificationId,
                                    (renderedState as? IslandState.OngoingCall)?.muteActionId,
                                    runCatching { callSystemController.isMicrophoneMute }.getOrNull()
                                ),
                                callIsSpeaker = callAudioRevision.let { runCatching { callSystemController.isSpeakerphoneOn }.getOrNull() },
                                musicTrack = musicState?.track,
                                musicIsPlaying = musicState?.isPlaying ?: true,
                                // The style's haptic switch (migrated from haptic_feedback) is ANDed inside the pill.
                                hapticEnabled = settings.gestureHapticEnabled,
                                onMusicSeek = { progress ->
                                    musicState?.track?.let { track ->
                                        if (track.durationMs > 0L) {
                                            MediaPlaybackRegistry.seekTo(
                                                (track.durationMs * progress.coerceIn(0f, 1f)).toLong()
                                            )
                                        }
                                    }
                                },
                                timerLabel = timerActivity?.subtitle ?: "03:35",
                                timerProgress = timerActivity?.progress ?: 0f,
                                timerRunning = timerActivity?.isRunning ?: true,
                                premiumHoursRemaining = premiumExpiryState?.hoursRemaining ?: 12,
                                liveActivityTitle = liveActivity?.title.orEmpty(),
                                liveActivitySubtitle = liveActivity?.subtitle.orEmpty(),
                                liveActivityProgress = liveActivity?.progress,
                                liveActivityShowChronometer = liveActivity?.showChronometer == true,
                                liveActivityChronometerBase = liveActivity?.chronometerBaseElapsedRealtime ?: 0L,
                                liveActivityChronometerCountDown = liveActivity?.chronometerCountDown == true,
                                liveActivityInfo = liveActivity,
                                idleWidget = idleWidget,
                                ringerConfirmed = (renderedState as? IslandState.RingerMode)?.confirmed ?: true,
                                companionKind = (renderedState as? IslandState.LiveActivity)?.companion?.kind,
                                iconOnlyActivity = (renderedState as? IslandState.LiveActivity)?.iconOnly == true,
                                mediaActivityCompanion = (renderedState as? IslandState.LiveActivity)?.mediaCompanion != null,
                                ringerMode = (renderedState as? IslandState.RingerMode)?.mode
                                    ?: com.blur.notch.notificationbar.data.model.RingerModeType.SILENT,
                                ringerVolumeLevel = ringerVolumeState?.volumeLevel ?: 0.5f,
                                brightnessLevel = brightnessLevel,
                                mediaVolumeLevel = mediaVolumeLevel,
                                mediaVolumeHudLevel = mediaVolumeState?.volumeLevel ?: mediaVolumeLevel,
                                bluetoothDeviceName = bluetoothState?.deviceName ?: "Bluetooth device",
                                bluetoothBatteryPercent = bluetoothState?.batteryPercent,
                                bluetoothIsConnecting = bluetoothState?.isConnecting == true,
                                batteryPercent = batteryState?.batteryPercent ?: 85,
                                onBrightnessChange = { value ->
                                    brightnessLevel = value
                                    actionSystemController.setBrightness(value)
                                },
                                onMediaVolumeChange = { value ->
                                    mediaVolumeLevel = value
                                    actionSystemController.setMediaVolume(value)
                                },
                                actionNotificationCount = actionNotificationCount,
                                onUtilityAction = { utility ->
                                    when (utility) {
                                        ActionUtilityAction.LOCK -> {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                                performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                                            } else {
                                                actionSystemController.openSettings()
                                            }
                                        }
                                        ActionUtilityAction.SETTINGS -> startActivity(
                                            Intent(applicationContext, MainActivity::class.java)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                        ActionUtilityAction.VOLUME_DOWN,
                                        ActionUtilityAction.VOLUME_UP -> {
                                            mediaVolumeLevel = actionSystemController.stepMediaVolume(
                                                raise = utility == ActionUtilityAction.VOLUME_UP
                                            )
                                        }
                                        ActionUtilityAction.BRIGHTNESS_DOWN,
                                        ActionUtilityAction.BRIGHTNESS_UP -> {
                                            brightnessLevel = actionSystemController.stepBrightness(
                                                raise = utility == ActionUtilityAction.BRIGHTNESS_UP
                                            )
                                        }
                                        ActionUtilityAction.STANDBY -> {
                                            actionSystemController.openSettings()
                                        }
                                        ActionUtilityAction.CAMERA -> startActivity(
                                            Intent(MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                        ActionUtilityAction.EDIT -> startActivity(
                                            Intent(applicationContext, MainActivity::class.java)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                .putExtra(MainActivity.EXTRA_OPEN_ACTION_ISLAND_EDITOR, true)
                                        )
                                        ActionUtilityAction.BACK -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                                        ActionUtilityAction.RECENTS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
                                        ActionUtilityAction.NOTIFICATIONS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
                                        ActionUtilityAction.QUICK_SETTINGS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
                                        ActionUtilityAction.POWER_DIALOG -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
                                        ActionUtilityAction.CALL_HISTORY -> {
                                            scope.launch {
                                                val active = CallSessionCoordinator.activeCallSummary.value
                                                val lastRecord = active ?: runCatching {
                                                    com.blur.notch.notificationbar.data.repository.CallHistoryRepository(applicationContext).records.first().firstOrNull()
                                                }.getOrNull()
                                                if (lastRecord != null && lastRecord.contactName.isNotBlank()) {
                                                    IslandStateManager.postCallSummary(lastRecord)
                                                } else {
                                                    startActivity(
                                                        Intent(applicationContext, MainActivity::class.java)
                                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            .putExtra(MainActivity.EXTRA_OPEN_CALL_HISTORY, true)
                                                    )
                                                }
                                            }
                                        }
                                        // D-78: hand off to the phone's own assistant instead of a mock prompt card.
                                        ActionUtilityAction.ASK_AI -> {
                                            if (actionSystemController.openAssistant()) IslandStateManager.collapseExpanded()
                                        }
                                    }
                                },
                                expandedTopOffsetDp = expandedCutoutClearanceDp.collectAsState().value.dp,
                                islandTopInset = islandTopInsetPx.collectAsState().value.let { px ->
                                    if (px < 0f) AuroraPreferences.DEFAULT_VERTICAL_OFFSET_DP.dp
                                    else with(androidx.compose.ui.platform.LocalDensity.current) { px.toDp() }
                                },
                                islandWindowWidth = with(androidx.compose.ui.platform.LocalDensity.current) {
                                    islandWindowWidthPx.collectAsState().value.toDp()
                                },
                                calibration = calibrating,
                                calibrationCrosshair = calibrationCrosshairDp.collectAsState().value
                            )
                            }
                        }
                        }
                    }
                }
            }
        }

        try {
            windowManager.addView(composeView, layoutParams)
            composeView?.requestApplyInsets()
        } catch (e: RuntimeException) {
            android.util.Log.w(TAG, "Unable to attach island window", e)
            removeWindow()
            return
        }

        val touchParams = WindowManager.LayoutParams().apply {
            width = 1
            height = 1
            type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            format = PixelFormat.TRANSPARENT
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            windowAnimations = 0
            y = layoutParams.y
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) layoutInDisplayCutoutMode = overlayCutoutMode()
        }
        touchLayoutParams = touchParams
        touchView = android.view.View(this).apply {
            setOnTouchListener { _, event -> onTouchWindowEvent(event) }
            setOnHoverListener { _, event -> forwardPillTouch(event, hover = true) }
            // TalkBack reads the island's own nodes through the forwarded hover; this proxy has none.
            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        touchWindowActive = true
        try {
            windowManager.addView(touchView, touchParams)
        } catch (e: RuntimeException) {
            android.util.Log.w(TAG, "Unable to attach island touch window", e)
            removeWindow()
            return
        }
        syncTouchWindow()
    }

    // B3 / H2: welcome island waits until Home is reached AND camera alignment is finished (pending=false, calibrating=false).
    private var welcomePendingJob: kotlinx.coroutines.Job? = null
    private fun showWelcomeOnce() {
        welcomePendingJob?.cancel()
        welcomePendingJob = scope.launch {
            val firstActivation = !preferences.welcomeShown.first()
            preferences.noteIslandShown(firstActivation, System.currentTimeMillis())
            if (!firstActivation) return@launch
            WelcomeGate.awaitAndPostWelcome(
                welcomeShown = preferences.welcomeShown,
                homeReached = kotlinx.coroutines.flow.combine(
                    preferences.homeReached,
                    IslandStateManager.homeReachedFlow
                ) { persisted, live -> persisted || live },
                alignmentPending = preferences.cameraAlignmentPending,
                calibrationActive = IslandStateManager.calibrationActive,
                currentState = IslandStateManager.currentState,
                isWindowAttached = { composeView != null },
                markShown = { preferences.setWelcomeShown(true) },
                postWelcome = { IslandStateManager.postWelcome() }
            )
        }
    }

    // #8: landscape feeds the hidden decision; notchGameModeHide (reference pb/re.java:509) still hides everything there.
    private fun applyLandscapeVisibility(orientation: Int) {
        landscape.value = orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    }

    // One hidden decision for the window and the composition: the shade joins the system-surface rule.
    private fun shouldRenderIsland(
        state: IslandState, enabled: Boolean, alwaysOnTop: Boolean, showOnLock: Boolean, locked: Boolean,
        idleHidden: Boolean, surface: OverlaySurface,
        rules: com.blur.notch.notificationbar.data.model.IslandVisibilityRules = com.blur.notch.notificationbar.data.model.IslandVisibilityRules(),
        signals: com.blur.notch.notificationbar.data.model.IslandRuntimeSignals = com.blur.notch.notificationbar.data.model.IslandRuntimeSignals()
    ): Boolean {
        val hiddenByRules = com.blur.notch.notificationbar.data.model.IslandRules.shouldHideForRules(
            state = state,
            locked = locked,
            signals = signals,
            landscape = surface.landscape,
            landscapeHideAll = surface.landscapeHideAll,
            rules = rules
        )
        val hiddenByLandscapePolicy = surface.landscape && !rules.keepInLandscape &&
            com.blur.notch.notificationbar.data.model.LandscapeIslandPolicy.mode(surface.landscape, state) ==
            com.blur.notch.notificationbar.data.model.LandscapeIslandPolicy.Mode.HIDDEN
        return OverlayDisplayPolicy(enabled, alwaysOnTop, showOnLock, locked, surface.systemSurface || surface.shadeOpen).shouldRender(
            isHiddenState = state is IslandState.Hidden || idleHidden || hiddenByRules || hiddenByLandscapePolicy,
            isIdleState = state is IslandState.Minimal || state is IslandState.Hidden || idleHidden,
            keepVisibleOverSystemSurface = !surface.shadeOpen && (state is IslandState.MediaVolume || state is IslandState.RingerVolume)
        )
    }

    // #10 "Don't show <App>": the existing blocked-apps list stops new items; what is already queued leaves now.
    // R-12: a locked child opens through the bouncer; the trampoline sends its content intent after unlock.
    private fun requestUnlockAndOpen(notificationId: String) {
        if (!isKeyguardLocked()) {
            NotificationActionRegistry.send(notificationId, "open")
            return
        }
        runCatching { startActivity(UnlockTrampolineActivity.intent(this, notificationId)) }
            .onFailure { NotificationActionRegistry.send(notificationId, "open") }
    }

    private fun muteApp(packageName: String) {
        scope.launch { preferences.setNotificationPackageBlocked(packageName, true) }
        val state = IslandStateManager.currentState.value
        val shown = when (state) {
            is IslandState.Notification -> state.notifications
            is IslandState.NotificationWithMusic -> state.notifications
            else -> emptyList()
        }
        (shown + IslandStateManager.behaviorPresentation.value.queue.notifications)
            .filter { it.packageName == packageName }.map { it.id }.distinct()
            .forEach(IslandStateManager::hideFromIsland)
        (state as? IslandState.LiveActivity)?.activity
            ?.takeIf { it.sourceNotificationId?.split('|')?.getOrNull(1) == packageName }
            ?.let { IslandStateManager.hideFromIsland(it.id) }
    }

    private fun removeWindow() {
        if (replyingNotificationId != null) closeInlineReply()
        touchView?.let { touch ->
            touch.setOnTouchListener(null)
            runCatching { windowManager.removeViewImmediate(touch) }
        }
        touchView = null
        touchLayoutParams = null
        touchWindowActive = false
        islandBodyWidthPx = 0
        islandBodyHeightPx = 0
        mainHandler.removeCallbacks(settleTouchWindow)
        val view = composeView ?: return
        composeView = null
        windowLayoutParams = null
        view.setOnTouchListener(null)
        try {
            windowManager.removeViewImmediate(view) // also before the first layout, when it is not attached yet
        } catch (_: Exception) {
            android.util.Log.w(NotificationDiagnostics.TAG, "event=window_remove outcome=failed")
        } finally {
            view.disposeComposition()
        }
    }

    private fun systemReducedMotion(): Boolean =
        android.provider.Settings.Global.getFloat(contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f ||
            getSystemService(android.os.PowerManager::class.java)?.isPowerSaveMode == true

    private fun mapToDemoState(state: IslandState, unseenCount: Int): IslandDemoState =
        com.blur.notch.notificationbar.ui.components.resolveOverlayDemoState(state, unseenCount)

    private fun handleIslandControlAction(action: IslandControlAction) {
        analyticsTracker.logEvent(AnalyticsEventNames.MEDIA_CONTROL_USED, mapOf("action" to action.name.lowercase()))
        when (action) {
            IslandControlAction.MusicPlayPause -> MediaPlaybackRegistry.playPause()
            IslandControlAction.MusicNext -> MediaPlaybackRegistry.skipNext()
            IslandControlAction.MusicPrevious -> MediaPlaybackRegistry.skipPrevious()
            IslandControlAction.MusicAudioRoute -> actionSystemController.openAudioOutputSettings()
            IslandControlAction.VideoSkipBackward -> MediaPlaybackRegistry.seekBy(-15_000L)
            IslandControlAction.VideoPlayPause -> MediaPlaybackRegistry.playPause()
            IslandControlAction.VideoSkipForward -> MediaPlaybackRegistry.seekBy(15_000L)
            IslandControlAction.OpenSettings -> {
                actionSystemController.openSettings()
                currentLiveActivity()?.let { IslandStateManager.clearLiveActivity(it.id) } ?: IslandStateManager.collapseExpanded()
            }
            IslandControlAction.MobileDataSettings -> {
                actionSystemController.execute(ActionSystemTile.MOBILE_DATA)
                currentLiveActivity()?.let { IslandStateManager.clearLiveActivity(it.id) }
            }
            IslandControlAction.CallAccept -> {
                val incoming = IslandStateManager.currentState.value as? IslandState.IncomingCall
                if (incoming?.sourceNotificationId != null && incoming.acceptActionId != null) {
                    if (NotificationActionRegistry.send(incoming.sourceNotificationId, incoming.acceptActionId)) {
                        IslandStateManager.resolveNotificationIncomingCall(restoreInterrupted = false)
                    }
                } else if (callSystemController.acceptIncomingCall()) {
                    IslandStateManager.acceptIncomingCall()
                }
            }
            IslandControlAction.CallDecline,
            IslandControlAction.CallEnd -> {
                val incoming = IslandStateManager.currentState.value as? IslandState.IncomingCall
                val ongoing = IslandStateManager.currentState.value as? IslandState.OngoingCall
                if (incoming?.sourceNotificationId != null) {
                    val sent = incoming.declineActionId?.let { actionId ->
                        NotificationActionRegistry.send(incoming.sourceNotificationId, actionId)
                    } ?: false
                    if (sent) {
                        IslandStateManager.resolveNotificationIncomingCall()
                    }
                } else if (ongoing?.sourceNotificationId != null && ongoing.endActionId != null) {
                    if (NotificationActionRegistry.send(ongoing.sourceNotificationId, ongoing.endActionId)) {
                        IslandStateManager.resolveNotificationOngoingCall()
                    }
                } else if (callSystemController.endActiveCall()) {
                    if (incoming != null) IslandStateManager.declineIncomingCall()
                    else IslandStateManager.endCall()
                }
            }
            IslandControlAction.CallSummaryRedial -> {
                (IslandStateManager.currentState.value as? IslandState.CallSummary)?.record?.phoneNumber?.let { number ->
                    CallActionLauncher.openCall(this, number)
                }
                IslandStateManager.clearCallSummary()
            }
            IslandControlAction.CallSummaryMessage -> {
                (IslandStateManager.currentState.value as? IslandState.CallSummary)?.record?.phoneNumber?.let { number ->
                    CallActionLauncher.openSms(this, number)
                }
                IslandStateManager.clearCallSummary()
            }
            IslandControlAction.CallSummaryWhatsApp -> {
                (IslandStateManager.currentState.value as? IslandState.CallSummary)?.record?.phoneNumber?.let { number ->
                    CallActionLauncher.openWhatsApp(this, number)
                }
                IslandStateManager.clearCallSummary()
            }
            IslandControlAction.CallSummaryDismiss -> IslandStateManager.clearCallSummary()
            IslandControlAction.CallToggleMute -> {
                val ongoing = IslandStateManager.currentState.value as? IslandState.OngoingCall
                val sentToApp = ongoing?.sourceNotificationId != null && ongoing.muteActionId != null &&
                    NotificationActionRegistry.send(ongoing.sourceNotificationId, ongoing.muteActionId)
                if (!sentToApp) {
                    callSystemController.toggleMute()
                    callAudioRevision++
                }
            }
            IslandControlAction.CallToggleSpeaker -> {
                callSystemController.toggleSpeaker()
                callAudioRevision++
            }
            IslandControlAction.SilentToggle -> {
                val dndGranted = runCatching {
                    (getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager).isNotificationPolicyAccessGranted
                }.getOrDefault(false)
                if (!dndGranted) {
                    PermissionUtils.openSpecialAccess(this, android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, withPackage = false)
                    IslandStateManager.collapseExpanded()
                    return
                }
                val audio = getSystemService(AUDIO_SERVICE) as AudioManager
                val toSilent = audio.ringerMode != AudioManager.RINGER_MODE_SILENT
                IslandStateManager.postRingerPending(
                    if (toSilent) com.blur.notch.notificationbar.data.model.RingerModeType.SILENT
                    else com.blur.notch.notificationbar.data.model.RingerModeType.NORMAL
                )
                runCatching {
                    audio.ringerMode = if (toSilent) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
                }
            }
            IslandControlAction.TimerToggle -> handleTimerToggle()
            IslandControlAction.TimerCancel -> handleLiveActivityCompletion("cancel", "stop", "end")
            IslandControlAction.TimerAddMinute -> handleTimerAddMinute()
            IslandControlAction.TimerLap -> handleTimerLap()
            IslandControlAction.AlarmSnooze -> handleLiveActivityCompletion("snooze")
            IslandControlAction.ScreenMirroringStop,
            IslandControlAction.TransitEndRoute,
            IslandControlAction.VoiceMemoStop,
            IslandControlAction.ScreenRecordingStop -> {
                handleLiveActivityCompletion("stop", "end", "cancel")
            }
            IslandControlAction.NearbySharePause -> handleTransferToggle()
            IslandControlAction.MovedUndo -> handleLiveActivityCompletion("undo", "revert")
            IslandControlAction.MobileDataOk -> {
                val activity = currentLiveActivity() ?: return
                IslandStateManager.clearLiveActivity(activity.id)
            }
            IslandControlAction.IslandClose -> currentLiveActivity()?.let { IslandStateManager.clearLiveActivity(it.id) }
                ?: IslandStateManager.collapseExpanded()
            IslandControlAction.SportsDismiss -> {
                currentLiveActivity()?.let { IslandStateManager.clearLiveActivity(it.id) }
            }
            IslandControlAction.SportsRefresh -> {
                currentLiveActivity()?.let { sendLiveActivityAction(it, "refresh", "reload", "update") }
            }
            IslandControlAction.SportsAllMatches -> {
                currentLiveActivity()?.let { sendLiveActivityAction(it, "all matches", "matches", "view", "open") }
            }
            IslandControlAction.NavigationMute, IslandControlAction.NavigationExit -> {
                val activity = currentLiveActivity() ?: return
                val sourceId = activity.sourceNotificationId ?: return
                val sourceAction = com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy.navigationSourceAction(activity, action) ?: return
                NotificationActionRegistry.send(sourceId, sourceAction.id)
            }
            IslandControlAction.LiveActivityOpen -> {
                val activity = currentLiveActivity() ?: return
                sendLiveActivityAction(activity, *OPEN_KEYWORDS)
            }
            IslandControlAction.LiveActivityPrimary -> {
                val activity = currentLiveActivity() ?: return
                val sourceId = activity.sourceNotificationId ?: return
                // The Call button must press the source's own call action, never its first "cancel" / "view" one.
                val actionId = activity.actionPhoneNumber ?: activity.sourceActionId ?: return
                NotificationActionRegistry.send(sourceId, actionId)
            }
            IslandControlAction.EarbudsOpen -> {
                actionSystemController.openAudioOutputSettings()
                currentLiveActivity()?.let { IslandStateManager.clearLiveActivity(it.id) }
            }
            IslandControlAction.SatelliteMessage -> {
                actionSystemController.openSettings()
                currentLiveActivity()?.let { IslandStateManager.clearLiveActivity(it.id) }
            }
            IslandControlAction.ShortcutOpen -> openMainActivity(MainActivity.EXTRA_OPEN_LIVE_ACTIVITY)
            IslandControlAction.PremiumWatchAd -> openMainActivity(MainActivity.EXTRA_OPEN_REWARDED_PASS)
            IslandControlAction.PremiumBuy -> openMainActivity(MainActivity.EXTRA_OPEN_PREMIUM)
            IslandControlAction.PremiumDismiss -> IslandStateManager.clearPremiumExpiry()
            IslandControlAction.WelcomeClose -> {
                val dismissed = IslandStateManager.clearWelcome()
                if (dismissed != null) {
                    com.blur.notch.notificationbar.service.engagement.Engagement.dismissed(this, dismissed.id)
                }
            }
            IslandControlAction.WelcomeGo -> {
                val nudge = IslandStateManager.clearWelcome()
                if (nudge != null) {
                    runCatching { startActivity(com.blur.notch.notificationbar.service.engagement.Engagement.openIntent(this, nudge)) }
                } else {
                    openMainActivity(MainActivity.EXTRA_OPEN_ACTION_ISLAND_EDITOR)
                }
            }
            IslandControlAction.CallToggleVideo, IslandControlAction.CallToggleSharedSession,
            IslandControlAction.NavigationLeft, IslandControlAction.NavigationRight,
            IslandControlAction.NavigationStraight -> Unit
        }
    }

    private fun currentLiveActivity() =
        (IslandStateManager.currentState.value as? IslandState.LiveActivity)?.activity

    private fun handleTimerToggle() {
        val activity = currentLiveActivity() ?: return
        if (activity.sourceNotificationId == null) {
            IslandStateManager.toggleTimer()
            return
        }
        val keywords = if (activity.isRunning) arrayOf("pause") else arrayOf("resume", "start")
        sendLiveActivityAction(activity, *keywords)
    }

    private fun handleTimerAddMinute() {
        val activity = currentLiveActivity() ?: return
        sendLiveActivityAction(activity, "add", "+1", "minute")
    }

    private fun handleTimerLap() {
        val activity = currentLiveActivity() ?: return
        sendLiveActivityAction(activity, "lap", "reset", "split")
    }

    private fun handleTransferToggle() {
        val activity = currentLiveActivity() ?: return
        if (activity.sourceNotificationId == null) {
            IslandStateManager.toggleLiveActivityRunning(activity.id)
            return
        }
        val keywords = if (activity.isRunning) arrayOf("pause") else arrayOf("resume", "continue")
        if (sendLiveActivityAction(activity, *keywords)) {
            IslandStateManager.toggleLiveActivityRunning(activity.id)
        }
    }

    private fun handleLiveActivityCompletion(vararg keywords: String) {
        val activity = currentLiveActivity() ?: return
        val canClear = if (activity.sourceNotificationId == null) {
            true
        } else {
            sendLiveActivityAction(activity, *keywords)
        }
        if (canClear) IslandStateManager.clearLiveActivity(activity.id)
    }

    // D-71: tapping an expanded notification opens it, like the system shade (overrides UX-C02).
    private fun openTappedNotification(): Boolean {
        val id = IslandStateManager.activeExpandedNotificationId() ?: return false
        if (id != pointerDownNotificationId || isKeyguardLocked()) return false
        if (!NotificationActionRegistry.send(id, "open")) return false
        IslandStateManager.collapseExpandedState()
        return true
    }

    // D-85: a tap opens what the island shows (compact or expanded), like a notification tap in the shade.
    private fun openSource(current: IslandState, companion: Boolean): Boolean {
        if (isKeyguardLocked()) return false
        fun openNotification(items: List<com.blur.notch.notificationbar.data.model.NotificationInfo>, index: Int) =
            items.getOrNull(index)?.let { NotificationActionRegistry.send(it.id, "open") } == true
        val opened = when (current) {
            is IslandState.Notification -> openNotification(current.notifications, current.activeIndex)
            is IslandState.NotificationWithMusic -> if (current.isPlaying != companion) {
                MediaPlaybackRegistry.openPlayer(applicationContext)
            } else {
                openNotification(current.notifications, current.activeIndex)
            }
            is IslandState.Music -> MediaPlaybackRegistry.openPlayer(applicationContext)
            is IslandState.IncomingCall ->
                current.sourceNotificationId?.let { NotificationActionRegistry.send(it, "open") } == true ||
                    callSystemController.showInCallScreen()
            is IslandState.OngoingCall ->
                current.sourceNotificationId?.let { NotificationActionRegistry.send(it, "open") } == true ||
                    callSystemController.showInCallScreen()
            is IslandState.LiveActivity -> when {
                !companion -> sendLiveActivityAction(current.activity, "open")
                current.mediaCompanion != null -> MediaPlaybackRegistry.openPlayer(applicationContext)
                else -> current.companion?.let { sendLiveActivityAction(it, "open") } == true
            }
            else -> false
        }
        if (opened) IslandStateManager.collapseExpandedState()
        return opened
    }

    // D-85: swipe up hides a compact notification (island only, optionally the shade too) and collapses anything expanded.
    private fun swipeUp(alsoClearShade: Boolean) {
        val current = IslandStateManager.currentState.value
        val compact = (current as? IslandState.Notification)?.takeIf { !it.isExpanded }
        val notification = compact?.notifications?.getOrNull(compact.activeIndex)
        if (notification == null) {
            IslandStateManager.collapseExpanded()
            return
        }
        IslandStateManager.hideFromIsland(notification.id)
        if (alsoClearShade && notification.isClearable) {
            IslandNotificationListener.instance?.let { listener -> runCatching { listener.cancelNotification(notification.id) } }
        }
    }

    private fun matchingLiveActivityAction(
        activity: com.blur.notch.notificationbar.data.model.LiveActivityInfo,
        keywords: Array<out String>
    ) = activity.sourceActions.firstOrNull { action ->
        keywords.any { keyword -> action.label.contains(keyword, ignoreCase = true) }
    }

    private fun hasLiveActivityAction(
        activity: com.blur.notch.notificationbar.data.model.LiveActivityInfo,
        vararg keywords: String
    ): Boolean = activity.sourceNotificationId != null &&
        (matchingLiveActivityAction(activity, keywords) != null || (activity.sourceHasContentIntent && "open" in keywords))

    private fun sendLiveActivityAction(
        activity: com.blur.notch.notificationbar.data.model.LiveActivityInfo,
        vararg keywords: String
    ): Boolean {
        val sourceId = activity.sourceNotificationId ?: return false
        val matchingAction = matchingLiveActivityAction(activity, keywords)
        if (matchingAction?.requiresUnlock == true && isKeyguardLocked()) return false
        val actionId = matchingAction?.id ?: "open".takeIf {
            activity.sourceHasContentIntent && keywords.any { keyword -> keyword == "open" }
        } ?: return false
        return NotificationActionRegistry.send(sourceId, actionId).also { sent ->
            if (sent && actionId == "open") IslandStateManager.collapseExpandedState()
        }
    }

    private var lastTouchFraction = 0.5f
    private var pointerDownNotificationId: String? = null
    private var holdSlid = false
    private var holdDragAccumPx = 0f
    private var lastVolumeStepAt = 0L

    /** The single gesture dispatch path (tap, long press, swipe down, companion). */
    private fun performIslandInteraction(
        action: IslandInteractionAction,
        state: IslandState,
        quickControlsEnabled: Boolean,
        customAction: String = IslandInteractionPolicy.QUICK_CONTROLS,
        companion: Boolean = false,
        source: String = "overlay"
    ) {
        // #8 / #12: landscape and the locked compact-only level never expand.
        if (action in EXPANDING_ACTIONS && expansionBlocked(state)) return
        if (action in EXPANDING_ACTIONS) {
            analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_EXPAND, mapOf("source" to source, "action" to action.name.lowercase()))
        }
        when (action) {
            IslandInteractionAction.NONE -> Unit
            IslandInteractionAction.OPEN_QUICK_CONTROLS -> openQuickControls(quickControlsEnabled)
            IslandInteractionAction.OPEN_NOTIFICATIONS -> IslandStateManager.openNotifications()
            IslandInteractionAction.OPEN_NEXT_NOTIFICATION -> {
                IslandStateManager.openNotifications(selectNext = true)
            }
            IslandInteractionAction.OPEN_MUSIC -> IslandStateManager.openMusic()
            IslandInteractionAction.TOGGLE_EXPANSION -> IslandStateManager.toggleExpansion()
            IslandInteractionAction.TORCH_OFF -> actionSystemController.setTorch(false)
            IslandInteractionAction.PIN_PREVIEW -> IslandStateManager.pinPreview()
            IslandInteractionAction.OPEN_SETTINGS -> openMainActivity(MainActivity.EXTRA_OPEN_NOTCH_SETTINGS)
            IslandInteractionAction.OPEN_COMPANION -> IslandStateManager.openCompanion()
            IslandInteractionAction.SHOW_CARD_MENU -> cardMenuTarget(state)?.let(com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuState::open)
            // D-76: the user's Gestures action runs only on the idle island.
            IslandInteractionAction.CUSTOM_ACTION ->
                if (state is IslandState.Minimal) executeConfiguredAction(IslandInteractionPolicy.idleGestureAction(customAction), quickControlsEnabled, source)
            // No openable source (locked, no intent, system activity): expand instead.
            IslandInteractionAction.OPEN_SOURCE -> if (!openSource(state, companion)) {
                val fallback = if (companion) IslandInteractionPolicy.companionLongPress(state) else IslandInteractionPolicy.mainExpand(state)
                performIslandInteraction(fallback, state, quickControlsEnabled, customAction, companion, source)
            }
        }
    }

    private fun cardMenuTarget(state: IslandState): com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuTarget? = when (state) {
        is IslandState.Notification -> state.notifications.getOrNull(state.activeIndex)
            ?.takeUnless { LockScreenPrivacyPolicy.hiddenOnLock(it, isKeyguardLocked()) }
            ?.let { com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuTarget(it.id, it.packageName, it.appName) }
        // StatusBarNotification key is "userId|package|id|tag|uid".
        is IslandState.LiveActivity -> com.blur.notch.notificationbar.ui.island.kit.IslandCardMenuTarget(
            state.activity.id, state.activity.sourceNotificationId?.split('|')?.getOrNull(1), null
        )
        else -> null
    }

    private fun openQuickControls(enabled: Boolean) {
        if (expansionBlocked(IslandStateManager.currentState.value)) return
        if (enabled) IslandStateManager.openActionControl()
        else if (IslandStateManager.hasQueuedNotifications()) IslandStateManager.openNotifications()
    }

    private val swipedActivityIds = mutableSetOf<String>()
    private var lastCycleTarget: String? = null

    // #7: a swipe moves to the next concurrent activity; past the last one it hides them until the next event.
    // R-06: with fewer than two activities the configured swipe action runs instead (returns false).
    private fun swipeActivity(state: IslandState.LiveActivity, forward: Boolean): Boolean {
        val mainId = state.activity.id
        val cycling = mainId == lastCycleTarget
        if (!cycling) swipedActivityIds.clear()
        val next = state.companion?.id
        if (next == null && !cycling) return false
        swipedActivityIds += mainId
        if (IslandInteractionPolicy.cyclesActivity(next, swipedActivityIds)) {
            lastCycleTarget = next
            IslandStateManager.cycleLiveActivity(forward)
        } else {
            swipedActivityIds.clear()
            lastCycleTarget = null
            IslandStateManager.hideActivitiesUntilNextEvent()
        }
        return true
    }

    // R-26: rides events the service already gets; no alarm or wakelock.
    private fun noteHeartbeat() {
        IslandNotificationListener.heartbeat(applicationContext, islandActive)
        val now = System.currentTimeMillis()
        if (now - lastHeartbeatWriteAt < HEARTBEAT_WRITE_MS) return
        lastHeartbeatWriteAt = now
        scope.launch { preferences.setIslandHeartbeatAt(now) }
    }

    private fun expansionBlocked(state: IslandState): Boolean =
        com.blur.notch.notificationbar.data.model.LandscapeIslandPolicy.mode(landscape.value, state) !=
            com.blur.notch.notificationbar.data.model.LandscapeIslandPolicy.Mode.NORMAL ||
            com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy.compactOnly(lockScreenIslandMode.value, isKeyguardLocked())

    // Notification paging only means something while notifications own the island.
    private fun executeSwipeAction(action: String, quickControlsEnabled: Boolean, forward: Boolean) {
        val source = if (forward) "overlay_swipe_left" else "overlay_swipe_right"
        ruleActionFor(source)?.let { executeConfiguredAction(it, quickControlsEnabled, source); return }
        val state = IslandStateManager.currentState.value
        (state as? IslandState.LiveActivity)?.takeIf(IslandInteractionPolicy::swipeCyclesActivity)?.let {
            if (swipeActivity(it, forward)) return
        }
        val paging = action == "PREV_NOTIFICATION" || action == "NEXT_NOTIFICATION"
        if (paging && state !is IslandState.Notification && state !is IslandState.NotificationWithMusic) return
        executeConfiguredAction(action, quickControlsEnabled, source)
    }

    // [source] is the overlay gesture ("overlay_tap", "overlay_swipe_left", …) that triggered [action].
    private fun executeConfiguredAction(action: String, quickControlsEnabled: Boolean, source: String) {
        when (action) {
            "EXPAND_COLLAPSE" -> IslandStateManager.toggleExpansion()
            IslandInteractionPolicy.QUICK_CONTROLS -> openQuickControls(quickControlsEnabled)
            "LOCK_SCREEN" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                } else {
                    actionSystemController.openSettings()
                }
            }
            "TAKE_SCREENSHOT" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            }
            "BACK" -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            "RECENTS" -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            "NOTIFICATIONS" -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            "QUICK_SETTINGS" -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            "VOLUME_HUD" -> {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
                audioManager?.adjustSuggestedStreamVolume(
                    android.media.AudioManager.ADJUST_SAME,
                    android.media.AudioManager.USE_DEFAULT_STREAM_TYPE,
                    android.media.AudioManager.FLAG_SHOW_UI
                )
            }
            "FLASHLIGHT" -> actionSystemController.execute(ActionSystemTile.TORCH)
            "CAMERA" -> {
                runCatching {
                    val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                }
            }
            "PREV_NOTIFICATION" -> IslandStateManager.selectPreviousNotification()
            "NEXT_NOTIFICATION" -> IslandStateManager.selectNextNotification()
            // D-99: Home and Power menu are user-started global actions, declared in D-109 / D-94.
            GestureActionCatalog.HOME -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            GestureActionCatalog.POWER_MENU -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            GestureActionCatalog.ASSISTANT -> actionSystemController.openAssistant()
            GestureActionCatalog.PLAY_PAUSE -> MediaPlaybackRegistry.playPause()
            GestureActionCatalog.NEXT_TRACK -> MediaPlaybackRegistry.skipNext()
            GestureActionCatalog.PREVIOUS_TRACK -> MediaPlaybackRegistry.skipPrevious()
            GestureActionCatalog.QUICK_TIMER -> startQuickTimer()
            GestureActionCatalog.SLEEP_TIMER -> toggleSleepTimer()
            GestureActionCatalog.HIDE_FOR_NOW -> {
                IslandStateManager.collapseExpanded()
                com.blur.notch.notificationbar.service.health.IslandPause.hideForNow(applicationContext)
            }
            GestureActionCatalog.MUTE -> {
                val audio = getSystemService(AUDIO_SERVICE) as AudioManager
                runCatching { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, 0) }
                IslandStateManager.postVolumeLevel(
                    if (audio.isStreamMute(AudioManager.STREAM_MUSIC)) 0f else actionSystemController.readMediaVolume()
                )
            }
            GestureActionCatalog.TASKER -> sendBroadcast(
                Intent(GestureActionCatalog.TASKER_INTENT).putExtra(GestureActionCatalog.TASKER_EXTRA_GESTURE, source.removePrefix("overlay_"))
            )
            else -> GestureActionCatalog.openAppPackage(action)?.let { pkg ->
                packageManager.getLaunchIntentForPackage(pkg)?.let { intent ->
                    runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            }
        }
    }

    // D-138: rules are read hot; empty (the default) means every gesture keeps its normal action.
    private val gestureRules by lazy {
        preferences.gestureRules.stateIn(scope, kotlinx.coroutines.flow.SharingStarted.Eagerly, emptyList())
    }

    private fun ruleActionFor(source: String): String? {
        val gestureName = com.blur.notch.notificationbar.data.model.GestureRuleEngine.gestureForSource(source) ?: return null
        val rules = com.blur.notch.notificationbar.data.model.GestureRuleEngine.usable(
            gestureRules.value,
            com.blur.notch.notificationbar.data.premium.Entitlements.getInstance(this)
                .canUse(com.blur.notch.notificationbar.data.premium.Feature.GESTURE_RULES)
        )
        if (rules.isEmpty()) return null
        val audio = getSystemService(AudioManager::class.java)
        val ctx = com.blur.notch.notificationbar.data.model.RuleContext(
            musicPlaying = MediaPlaybackRegistry.snapshot.value?.isPlaying == true,
            charging = runCatching { getSystemService(android.os.BatteryManager::class.java)?.isCharging == true }.getOrDefault(false),
            locked = deviceLocked.value,
            headphones = audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty().any {
                it.type in setOf(android.media.AudioDeviceInfo.TYPE_WIRED_HEADSET, android.media.AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, android.media.AudioDeviceInfo.TYPE_USB_HEADSET)
            },
            dnd = runCatching {
                (getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager).currentInterruptionFilter >
                    android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            }.getOrDefault(false),
            landscape = landscape.value,
            minuteOfDay = java.util.Calendar.getInstance().let { it.get(java.util.Calendar.HOUR_OF_DAY) * 60 + it.get(java.util.Calendar.MINUTE) }
        )
        return com.blur.notch.notificationbar.data.model.GestureRuleEngine.resolve(rules, gestureName, ctx, "").takeIf { it.isNotEmpty() }
    }

    /** P1-6: the clock app runs the timer (SKIP_UI); its notification becomes the timer island. No clock app → nothing. */
    private fun startQuickTimer() {
        val intent = Intent(android.provider.AlarmClock.ACTION_SET_TIMER)
            .putExtra(android.provider.AlarmClock.EXTRA_LENGTH, GestureActionCatalog.QUICK_TIMER_SECONDS)
            .putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent) }
    }

    /** P2-4: pause media after 30 min, shown as a countdown activity; using it again cancels. ponytail: lost if the service dies. */
    private var sleepTimerArmed = false
    private val sleepTimerRunnable = Runnable {
        sleepTimerArmed = false
        MediaPlaybackRegistry.pause()
        IslandStateManager.clearLiveActivity(SLEEP_TIMER_ID)
    }

    private fun toggleSleepTimer() {
        if (sleepTimerArmed) {
            sleepTimerArmed = false
            mainHandler.removeCallbacks(sleepTimerRunnable)
            IslandStateManager.clearLiveActivity(SLEEP_TIMER_ID)
            return
        }
        val ms = GestureActionCatalog.SLEEP_TIMER_MINUTES * 60_000L
        sleepTimerArmed = true
        mainHandler.postDelayed(sleepTimerRunnable, ms)
        IslandStateManager.postLiveActivity(
            com.blur.notch.notificationbar.data.model.LiveActivityInfo(
                id = SLEEP_TIMER_ID,
                kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.TIMER,
                title = getString(com.blur.notch.notificationbar.R.string.sleep_timer_title),
                subtitle = getString(com.blur.notch.notificationbar.R.string.sleep_timer_subtitle),
                showChronometer = true,
                chronometerBaseElapsedRealtime = android.os.SystemClock.elapsedRealtime() + ms,
                chronometerCountDown = true,
                expiresAtMillis = System.currentTimeMillis() + ms + 500L
            )
        )
    }

    // R-09: TalkBack names what the island shows, then what a tap does.
    private fun islandMainContentDescription(state: IslandState, unseenCount: Int, settings: OverlaySettings): String {
        val action = IslandInteractionPolicy.mainTap(state, settings.islandTapAction == IslandInteractionPolicy.TAP_EXPAND)
        return describe(islandStateLabel(state, unseenCount), tapResultLabel(action, state, settings.singleTapAction))
    }

    private fun islandCompanionContentDescription(state: IslandState, unseenCount: Int, settings: OverlaySettings): String {
        val label = when (state) {
            is IslandState.Notification -> {
                val nextIndex = if (state.notifications.isEmpty()) 0
                    else (state.activeIndex.coerceIn(0, state.notifications.lastIndex) + 1) % state.notifications.size
                "Next notification${state.notifications.getOrNull(nextIndex)?.appName?.let { " from $it" }.orEmpty()}"
            }
            is IslandState.NotificationWithMusic ->
                if (state.isPlaying) (if (unseenCount > 0) "$unseenCount unseen notifications" else "Notifications") else state.track.title
            is IslandState.LiveActivity -> state.mediaCompanion?.title ?: state.companion?.let { activityLabel(it) }
            else -> islandStateLabel(state, unseenCount)
        }
        return describe(label, tapResultLabel(IslandInteractionPolicy.companionTap(state, settings.islandTapAction == IslandInteractionPolicy.TAP_EXPAND), state, settings.singleTapAction, companion = true))
    }

    private fun describe(label: String?, tap: String?): String =
        listOfNotNull(label, tap).joinToString(". ")

    private fun activityLabel(activity: com.blur.notch.notificationbar.data.model.LiveActivityInfo): String =
        listOf(activity.title, activity.subtitle).filter { it.isNotBlank() }.joinToString(", ")

    private fun islandStateLabel(state: IslandState, unseenCount: Int): String? = when (state) {
        is IslandState.Minimal -> null
        is IslandState.Notification -> {
            val notification = state.notifications.getOrNull(state.activeIndex) ?: state.notifications.firstOrNull()
            val position = if (state.notifications.size > 1) {
                ", ${state.activeIndex.coerceIn(0, state.notifications.lastIndex) + 1} of ${state.notifications.size}"
            } else ""
            val unseen = if (unseenCount > 0) ", $unseenCount unseen" else ""
            "Notification from ${notification?.appName ?: "an app"}$position$unseen"
        }
        is IslandState.NotificationWithMusic -> if (state.isPlaying) "Playing ${state.track.title}" else "Notifications"
        is IslandState.Music -> "${if (state.isPlaying) "Playing" else "Paused"} ${state.track.title}"
        is IslandState.OngoingCall -> "Call with ${state.contact.name}"
        is IslandState.LiveActivity -> activityLabel(state.activity)
        is IslandState.RingerMode -> "Ringer mode"
        is IslandState.Charging -> "Battery ${state.batteryPercent} percent"
        is IslandState.RingerVolume -> "Ringer volume ${(state.volumeLevel * 100).toInt()} percent"
        is IslandState.MediaVolume -> "Media volume ${(state.volumeLevel * 100).toInt()} percent"
        is IslandState.BluetoothDevice -> "${state.deviceName} connected"
        else -> null
    }

    private fun tapResultLabel(
        action: IslandInteractionAction,
        state: IslandState,
        singleTapAction: String,
        companion: Boolean = false
    ): String? = when (action) {
        IslandInteractionAction.NONE -> null
        IslandInteractionAction.OPEN_SOURCE -> {
            val app = (state as? IslandState.Notification)?.let { it.notifications.getOrNull(it.activeIndex)?.appName }
                ?: (state as? IslandState.NotificationWithMusic)?.let { it.notifications.firstOrNull()?.appName }
            if (app != null && !companion) "Opens $app" else "Opens the app"
        }
        IslandInteractionAction.OPEN_NOTIFICATIONS -> "Shows notifications"
        IslandInteractionAction.OPEN_NEXT_NOTIFICATION -> "Shows the next notification"
        IslandInteractionAction.OPEN_MUSIC -> "Shows media controls"
        IslandInteractionAction.TOGGLE_EXPANSION -> "Expands"
        IslandInteractionAction.TORCH_OFF -> "Turns the torch off"
        IslandInteractionAction.PIN_PREVIEW -> "Keeps the preview open"
        IslandInteractionAction.OPEN_QUICK_CONTROLS -> "Opens Quick Controls"
        IslandInteractionAction.OPEN_SETTINGS -> "Opens island settings"
        IslandInteractionAction.OPEN_COMPANION -> "Expands"
        IslandInteractionAction.SHOW_CARD_MENU -> "Shows options"
        IslandInteractionAction.CUSTOM_ACTION -> when (IslandInteractionPolicy.idleGestureAction(singleTapAction)) {
            IslandInteractionPolicy.QUICK_CONTROLS -> "Opens Quick Controls"
            "LOCK_SCREEN" -> "Locks the screen"
            "TAKE_SCREENSHOT" -> "Takes a screenshot"
            "NOTIFICATIONS" -> "Opens the notification shade"
            "QUICK_SETTINGS" -> "Opens Quick Settings"
            "BACK" -> "Goes back"
            "RECENTS" -> "Opens recent apps"
            "VOLUME_HUD" -> "Shows the volume"
            "FLASHLIGHT" -> "Toggles the torch"
            "CAMERA" -> "Opens the camera"
            else -> null
        }
    }

    private fun openMainActivity(extra: String) {
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra(extra, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        }
    }

    // One collector for every overlay preference; a preference change recomposes once, not per flow.
    private fun overlaySettings(): kotlinx.coroutines.flow.Flow<OverlaySettings> = combine(
        listOf<kotlinx.coroutines.flow.Flow<Any>>(
            preferences.islandEnabled, preferences.alwaysOnTop, preferences.showOnLockScreen,
            preferences.hideSensitiveContent, preferences.reduceMotion, preferences.compactMusicControls,
            preferences.isProActive, preferences.notifSwipeToDismiss,
            preferences.gestureHapticEnabled, preferences.gesturePartitioningEnabled,
            preferences.musicLongPressVolume, preferences.cameraCutoutMode, preferences.cutoutSizePx,
            preferences.quickControlsEnabled, preferences.gestureSingleTapAction, preferences.gestureLongPressAction,
            preferences.gestureSwipeLeftAction, preferences.gestureSwipeRightAction, preferences.islandTapAction
        )
    ) { v ->
        OverlaySettings(
            islandEnabled = v[0] as Boolean, alwaysOnTop = v[1] as Boolean, showOnLockScreen = v[2] as Boolean,
            hideSensitiveContent = v[3] as Boolean, reduceMotion = v[4] as Boolean, compactMusicControls = v[5] as Boolean,
            isProActive = v[6] as Boolean, notifSwipeToDismiss = v[7] as Boolean,
            gestureHapticEnabled = v[8] as Boolean, longPressPartition = v[9] as Boolean, musicLongPressVolume = v[10] as Boolean,
            cameraCutoutMode = v[11] as Boolean, cutoutSizePx = v[12] as Int, quickControlsEnabled = v[13] as Boolean,
            singleTapAction = v[14] as String, longPressAction = v[15] as String, swipeLeftAction = v[16] as String,
            swipeRightAction = v[17] as String, islandTapAction = v[18] as String
        )
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun observePreferences() {
        scope.launch { preferences.iconOnlyActivities.collectLatest(IslandStateManager::setIconOnlyTimer) }
        scope.launch { preferences.notchGameModeHide.collectLatest { landscapeHideAll.value = it } }
        scope.launch {
            kotlinx.coroutines.flow.combine(
                preferences.ruleCallsOnLock,
                preferences.ruleHideInGames,
                preferences.ruleCallsInGames,
                preferences.ruleCameraAside,
                preferences.ruleKeepLandscape
            ) { callsLock, hideGames, callsGames, cameraAside, keepLand ->
                com.blur.notch.notificationbar.data.model.IslandVisibilityRules(
                    callsOnLock = callsLock,
                    hideInGames = hideGames,
                    callsInGames = callsGames,
                    cameraAside = cameraAside,
                    keepInLandscape = keepLand
                )
            }.collectLatest { visibilityRules.value = it }
        }
        scope.launch {
            combine(preferences.setupDone, preferences.islandEnabled) { setup, enabled -> setup && enabled }
                .collectLatest { islandActive = it }
        }
        scope.launch { preferences.notifCompactDisappearSeconds.collectLatest { IslandStateManager.setCompactDelayMs(it * 1_000L) } }
        scope.launch {
            combine(
                preferences.callSummarySeconds,
                com.blur.notch.notificationbar.data.premium.Entitlements.getInstance(applicationContext)
                    .canUseFlow(com.blur.notch.notificationbar.data.premium.Feature.CALL_END_CUSTOMIZATION)
            ) { seconds, canCustomize -> PremiumFeaturePolicy.callSummarySeconds(canCustomize, seconds) }
                .collectLatest { IslandStateManager.setCallSummaryMs(it * 1_000L) }
        }
        scope.launch { preferences.closeAfterSeconds.distinctUntilChanged().collectLatest { IslandStateManager.setUserIdleCloseMs(it * 1_000L) } }
        scope.launch {
            preferences.notifGameModeAllow.collectLatest {
                showOverFullscreen = it
                if (it && foregroundFullscreen.value) {
                    foregroundFullscreen.value = false
                    IslandStateManager.setForegroundFullscreen(false)
                }
            }
        }
        scope.launch {
            preferences.lockScreenIsland.collectLatest {
                lockScreenIslandMode.value = it
                IslandStateManager.setLockScreenIsland(it)
            }
        }
        // Lifecycle dynamic window attach/detach
        scope.launch {
            combine(
                preferences.islandEnabled,
                preferences.alwaysOnTop,
                preferences.showOnLockScreen,
                deviceLocked,
                overlayServiceBound
            ) { enabled, alwaysOnTop, showOnLock, locked, bound ->
                OverlayDisplayPolicy(
                    islandEnabled = enabled && bound,
                    alwaysOnTop = alwaysOnTop,
                    showOnLockScreen = showOnLock,
                    deviceLocked = locked
                )
            }.collectLatest { policy ->
                val shouldAttach = policy.islandEnabled && (!policy.deviceLocked || policy.showOnLockScreen)
                if (shouldAttach) {
                    if (composeView == null) {
                        initializeWindow()
                        if (composeView != null) showWelcomeOnce()
                    }
                } else {
                    if (composeView != null) {
                        removeWindow()
                    }
                }
            }
        }

        // Live vertical offset
        if (displayKey.value.isEmpty()) displaySizePx().let { displayKey.value = AuroraPreferences.displayKey(it.x, it.y) }
        scope.launch {
            displayKey.filter { it.isNotEmpty() }.flatMapLatest { preferences.verticalOffsetFor(it) }.collectLatest { offset ->
                calibrationYdp = offset
                applyMeasuredWindowPlacement()
            }
        }

        // The dot over the camera is the one look that follows a side camera on its own (D-143).
        scope.launch {
            preferences.cameraCutoutMode.distinctUntilChanged().collectLatest {
                followCamera = it
                applyMeasuredWindowPlacement()
            }
        }

        // Live horizontal offset
        scope.launch {
            displayKey.filter { it.isNotEmpty() }.flatMapLatest { preferences.horizontalOffsetFor(it) }
                .combine(preferences.isProActive) { offset, isProActive ->
                    if (PremiumFeaturePolicy.horizontalOffsetEnabled(isProActive)) {
                        offset
                    } else {
                        AuroraPreferences.DEFAULT_HORIZONTAL_OFFSET_DP
                    }
                }
                .collectLatest { offset ->
                    calibrationXdp = offset
                    applyMeasuredWindowPlacement()
                }
        }

        // Idle auto-hide timer
        scope.launch {
            kotlinx.coroutines.flow.combine(
                preferences.idleAutoHideEnabled,
                preferences.idleAutoHideTimeoutSeconds,
                IslandStateManager.currentState,
                IslandStateManager.calibrationActive
            ) { enabled, timeoutSeconds, state, calibrating ->
                Triple(enabled && !calibrating, timeoutSeconds, state)
            }.collectLatest { (enabled, timeoutSeconds, state) ->
                if (!enabled || !AppReleaseRuntimeConfig.current().islandIdleAutoHideEnabled || state !is IslandState.Minimal) {
                    isIdleAutoHideActive.value = false
                } else {
                    kotlinx.coroutines.delay(timeoutSeconds * 1000L)
                    isIdleAutoHideActive.value = true
                }
            }
        }

        // Dynamic window width and touch bounds for expanded vs compact vs hidden states
        scope.launch {
            kotlinx.coroutines.flow.combine(
                kotlinx.coroutines.flow.combine(
                    renderedIslandState,
                    kotlinx.coroutines.flow.combine(systemSurfaceSuppressed, shadeOpen, landscape, landscapeHideAll) { a, b, c, d -> OverlaySurface(a, b, c, d) },
                    kotlinx.coroutines.flow.combine(
                        IslandStateManager.isPaywallActive,
                        com.blur.notch.notificationbar.service.health.IslandPause.paused(applicationContext),
                        IslandStateManager.calibrationActive
                    ) { paywall, userPaused, calibrating -> paywall || (userPaused && !calibrating) }
                ) { state, surface, forceHidden -> Triple(state, surface, forceHidden) },
                kotlinx.coroutines.flow.combine(
                    preferences.islandEnabled,
                    preferences.alwaysOnTop,
                    preferences.showOnLockScreen,
                    IslandStateManager.calibrationActive
                ) { enabled, alwaysOnTop, showOnLock, calibrating -> Triple(enabled, alwaysOnTop || calibrating, showOnLock) },
                kotlinx.coroutines.flow.combine(
                    deviceLocked,
                    isIdleAutoHideActive,
                    IslandStateManager.behaviorPresentation.map { it.childNotices.isNotEmpty() }.distinctUntilChanged(),
                    visibilityRules,
                    kotlinx.coroutines.flow.combine(foregroundGame, cameraBusy) { g, c ->
                        com.blur.notch.notificationbar.data.model.IslandRuntimeSignals(g, c)
                    }
                ) { locked, idleHidden, children, rules, signals -> Triple(Triple(locked, idleHidden, children), rules, signals) }
            ) { (state, surface, forceHidden), (enabled, alwaysOnTop, showOnLock), (lockedIdleChildren, rules, signals) ->
                val (locked, idleHidden, children) = lockedIdleChildren
                val isHidden = !shouldRenderIsland(state, enabled, alwaysOnTop, showOnLock, locked, idleHidden, surface, rules, signals) || forceHidden
                val nudgeBlocked = isHidden || surface.shadeOpen || surface.systemSurface || forceHidden ||
                    (surface.landscape && !rules.keepInLandscape && surface.landscapeHideAll) ||
                    (signals.inGame && rules.hideInGames) ||
                    (signals.cameraBusy && rules.cameraAside)
                IslandStateManager.setOverlayNudgeBlocked(nudgeBlocked)
                val expanded = !com.blur.notch.notificationbar.ui.components.resolveOverlayDemoState(state).isCompactPresentation()
                if (expandedCutoutClearanceDp.value != 0f) {
                    expandedCutoutClearanceDp.value = 0f
                }
                OverlayWindowState(isHidden, expanded, expanded || (children && !surface.landscape), isHidden && surface.shadeOpen)
            }.collectLatest { (isHidden, expanded, tall, shadeFade) ->
                windowLayoutParams?.let { params ->
                    // Some OEM compositors retain the last buffer of a zero-sized window.
                    // Hide the actual view as well: protected surfaces must never wait for
                    // a Compose exit animation or retain a stale visible overlay buffer.
                    composeView?.let { view ->
                        if (shadeFade && view.visibility == android.view.View.VISIBLE) {
                            view.animate().alpha(0f).setDuration(SHADE_FADE_MS).start()
                            kotlinx.coroutines.delay(SHADE_FADE_MS)
                        }
                        view.animate().cancel()
                        view.alpha = 1f
                        view.visibility = if (isHidden) android.view.View.INVISIBLE else android.view.View.VISIBLE
                    }

                    // Relayout mid-spring hitches the collapse; shrink only once the T3 shrink has settled.
                    // Placement follows the state at once, so a sideways shift is part of the collapse; only the relayout waits.
                    touchWindowActive = !isHidden
                    compactPlacement = !expanded
                    if (!isHidden && !tall && params.height > 0) {
                        kotlinx.coroutines.delay(
                            com.blur.notch.notificationbar.ui.components.IslandMorphSpec.springTimeToProgressMs(
                                com.blur.notch.notificationbar.ui.components.IslandMorphSpec.SHRINK_STIFFNESS, 1f, 0.995f
                            ).toLong() + 32L
                        )
                    }

                    // Width never changes: a moving left edge makes the system slide the old frame. Expanded cards
                    // and children get a fixed display-tall window so the morph never resizes it per frame.
                    val targetWidthPx = displaySizePx().x
                    val targetHeightPx = when {
                        isHidden -> 0
                        tall -> displaySizePx().y
                        else -> WindowManager.LayoutParams.WRAP_CONTENT
                    }
                    syncTouchWindow()

                    if (params.width != targetWidthPx || params.height != targetHeightPx) {
                        params.width = targetWidthPx
                        params.height = targetHeightPx
                        composeView?.let { view ->
                            runCatching { windowManager.updateViewLayout(view, params) }
                            view.post { applyMeasuredWindowPlacement() }
                        }
                    } else if (!isHidden) {
                        composeView?.post { applyMeasuredWindowPlacement() }
                    }
                }
            }
        }

        scope.launch {
            EntitlementManager.getInstance(applicationContext).entitlement
                .collectLatest { snapshot ->
                    if (snapshot.isActive && snapshot.expiresAtMillis != null) {
                        val hoursRemaining = PremiumExpiryPolicy.remainingWarningHours(
                            expiresAtMillis = snapshot.expiresAtMillis,
                            nowMillis = System.currentTimeMillis()
                        )
                        if (hoursRemaining != null) {
                            IslandStateManager.postPremiumExpiry(hoursRemaining)
                        }
                    }
                }
        }
    }

    private fun publishVolumeChange(stream: Int, value: Int) {
        val kind = VolumeStreamPolicy.kind(stream)
        if (kind == null) {
            android.util.Log.d(TAG, "volume stream=$stream ignored: left to the system panel")
            return
        }
        if (::audioVolumeObserver.isInitialized) {
            audioVolumeObserver.syncFromBroadcast(stream, value)
        }
        if (kind == VolumeStreamPolicy.Kind.RINGER &&
            android.os.SystemClock.elapsedRealtime() < suppressRingerVolumeBroadcastUntilMs
        ) {
            android.util.Log.d(TAG, "volume stream=$stream ignored during ringer mode transition")
            return
        }
        val audio = getSystemService(AudioManager::class.java) ?: return
        val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        val level = value.coerceIn(0, max).toFloat() / max.toFloat()
        // One switch, every volume; "Ringer mode" is only about silent / vibrate / ring.
        val allowed = com.blur.notch.notificationbar.data.premium.PremiumFeaturePolicy.soundSettingEnabled(volumeProActive, showVolumeHud)
        android.util.Log.d(TAG, "volume stream=$stream value=$value/$max level=$level kind=$kind shown=$allowed")
        if (allowed) IslandStateManager.postVolumeLevel(
            level, isRinger = kind == VolumeStreamPolicy.Kind.RINGER, tracksSlider = kind == VolumeStreamPolicy.Kind.MEDIA || kind == VolumeStreamPolicy.Kind.RINGER
        )
    }

    private var windowCheckPending = false
    private var lastWindowCheckAt = 0L
    private var pendingEventPackage: String? = null
    private val windowCheck = Runnable { evaluateForegroundWindows() }

    // Window events arrive in bursts; read the window list at most once per interval, never for our own windows.
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val currentEvent = event ?: return
        if (currentEvent.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            currentEvent.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return
        noteHeartbeat()
        val eventPackage = currentEvent.packageName?.toString()
        // Our overlay's own window events are skipped; our settings activity coming to front is a real app switch (D-109).
        if (eventPackage == packageName && currentEvent.className?.toString() != MainActivity::class.java.name) return
        if (eventPackage != null) pendingEventPackage = eventPackage
        if (windowCheckPending) return
        windowCheckPending = true
        val wait = (lastWindowCheckAt + WINDOW_CHECK_INTERVAL_MS - android.os.SystemClock.uptimeMillis()).coerceAtLeast(0L)
        mainHandler.postDelayed(windowCheck, wait)
    }

    private fun evaluateForegroundWindows() {
        windowCheckPending = false
        lastWindowCheckAt = android.os.SystemClock.uptimeMillis()
        val eventPackage = pendingEventPackage
        pendingEventPackage = null
        val activeRootPackage = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
        val currentPackage = com.blur.notch.notificationbar.data.model.AccessibilityForegroundPackagePolicy
            .resolve(eventPackage, activeRootPackage)
        val windowList = runCatching { windows.orEmpty() }.getOrNull()
        val suppress = runCatching {
            windowList!!.any { window ->
                if (!window.isFocused && !window.isActive) return@any false
                val ownOverlay = window.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY
                com.blur.notch.notificationbar.data.model.OverlaySystemSurfacePolicy.shouldSuppress(
                    window.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM,
                    currentPackage,
                    ownOverlay,
                    appHideIslandPackages,
                    appHidePackage = activeRootPackage
                )
            }
        }.getOrDefault(
            currentPackage == "com.android.systemui" ||
                currentPackage?.endsWith(".permissioncontroller") == true ||
                (activeRootPackage != null && activeRootPackage in appHideIslandPackages)
        )
        if (systemSurfaceSuppressed.value != suppress) {
            systemSurfaceSuppressed.value = suppress
            NotificationDiagnostics.surface(suppress)
            if (suppress) restoreOverlayNonFocusable()
        }
        windowList?.let(::updateForegroundFullscreen)
        windowList?.let(::updateShade)
        updateForegroundSource(currentPackage, windowList)
    }

    // D-109: same package and window type the hide rules already read; no new event types or window fields.
    private var foregroundSourcePackage: String? = null
    private fun updateForegroundSource(candidate: String?, windowList: List<android.view.accessibility.AccessibilityWindowInfo>?) {
        val activeAppWindow = windowList?.firstOrNull {
            (it.isActive || it.isFocused) && it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION
        }
        val appWindow = windowList == null || activeAppWindow != null
        // Only read the window's package when it can change the answer (our own activity, SystemUI recents).
        val appWindowPackage = if (candidate == packageName || candidate == "com.android.systemui")
            runCatching { activeAppWindow?.root?.packageName?.toString() }.getOrNull() else candidate
        foregroundSourcePackage = com.blur.notch.notificationbar.data.model.ForegroundSourcePolicy
            .nextForeground(foregroundSourcePackage, candidate, packageName, appWindow, appWindowPackage)
        foregroundGame.value = isGamePackage(foregroundSourcePackage)
        IslandStateManager.setForegroundApp(foregroundSourcePackage, callUiPackages())
    }

    private fun isGamePackage(pkg: String?): Boolean {
        if (pkg.isNullOrBlank() || pkg == packageName || pkg == "com.android.systemui") return false
        return gamePackageCache.getOrPut(pkg) {
            runCatching {
                val info = packageManager.getApplicationInfo(pkg, 0)
                com.blur.notch.notificationbar.data.model.IslandRules.isGameCategory(
                    category = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) info.category else android.content.pm.ApplicationInfo.CATEGORY_UNDEFINED,
                    flags = info.flags,
                    sdkInt = Build.VERSION.SDK_INT
                )
            }.getOrDefault(false)
        }
    }

    private var cachedCallUiPackages: Set<String>? = null
    private fun callUiPackages(): Set<String> = cachedCallUiPackages ?: (IN_CALL_UI_PACKAGES + listOfNotNull(
        runCatching { getSystemService(android.telecom.TelecomManager::class.java)?.defaultDialerPackage }.getOrNull()
    )).also { cachedCallUiPackages = it }

    private val shadeRestore = Runnable {
        shadeRestorePending = false
        shadeOpen.value = false
        IslandStateManager.resumePreview()
    }

    // #2: hide while the shade or Quick Settings is down (the lock screen shares its window, so not while locked).
    private fun updateShade(windowList: List<android.view.accessibility.AccessibilityWindowInfo>) {
        val displayHeight = displaySizePx().y
        val rect = android.graphics.Rect()
        val open = !isKeyguardLocked() && windowList.any { window ->
            if (window.type != android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM) return@any false
            window.getBoundsInScreen(rect)
            com.blur.notch.notificationbar.data.model.ForegroundFullscreenPolicy.coversShade(
                displayHeight, com.blur.notch.notificationbar.data.model.IslandCutout(rect.left, rect.top, rect.right, rect.bottom)
            ) && (com.blur.notch.notificationbar.data.model.ForegroundFullscreenPolicy.isShadeTitle(window.title) ||
                runCatching { window.root?.packageName?.toString() }.getOrNull() == SYSTEM_UI_PACKAGE)
        }
        if (open) {
            mainHandler.removeCallbacks(shadeRestore)
            shadeRestorePending = false
            if (!shadeOpen.value) {
                shadeOpen.value = true
                IslandStateManager.pausePreview()
            }
        } else if (shadeOpen.value && !shadeRestorePending) {
            shadeRestorePending = true
            mainHandler.postDelayed(shadeRestore, SHADE_RESTORE_MS)
        }
    }

    private fun updateForegroundFullscreen(windowList: List<android.view.accessibility.AccessibilityWindowInfo>) {
        val display = displaySizePx()
        val rect = android.graphics.Rect()
        fun boundsOf(window: android.view.accessibility.AccessibilityWindowInfo): com.blur.notch.notificationbar.data.model.IslandCutout {
            window.getBoundsInScreen(rect)
            return com.blur.notch.notificationbar.data.model.IslandCutout(rect.left, rect.top, rect.right, rect.bottom)
        }
        val app = windowList.firstOrNull {
            it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION && (it.isActive || it.isFocused)
        }?.let(::boundsOf)
        val statusBarShown = windowList.any {
            it.type == android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM &&
                com.blur.notch.notificationbar.data.model.ForegroundFullscreenPolicy.isStatusBar(display.x, display.y, boundsOf(it))
        }
        val fullscreen = com.blur.notch.notificationbar.data.model.ForegroundFullscreenPolicy
            .isFullscreen(display.x, display.y, app, statusBarShown) && !showOverFullscreen
        if (foregroundFullscreen.value == fullscreen) return
        foregroundFullscreen.value = fullscreen
        IslandStateManager.setForegroundFullscreen(fullscreen)
    }

    override fun onInterrupt() {
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(sleepTimerRunnable)
        overlayServiceBound.value = false
        super.onDestroy()
        if (connectedInstance === this) connectedInstance = null
        PermissionUtils.sendPermissionsChangedBroadcast(this)
        scope.cancel()
        runCatching { unregisterReceiver(systemIslandReceiver) }
        runCatching { unregisterReceiver(volumeChangedReceiver) }
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching { unregisterReceiver(packageChangeReceiver) }
        if (::audioVolumeObserver.isInitialized) audioVolumeObserver.unregister()
        if (::actionSystemController.isInitialized) actionSystemController.close()
        if (::systemLiveActivityMonitor.isInitialized) systemLiveActivityMonitor.close()
        if (::bluetoothAccessoryMonitor.isInitialized) bluetoothAccessoryMonitor.close()
        if (::mediaRouteActivityMonitor.isInitialized) mediaRouteActivityMonitor.close()
        if (::satelliteActivityMonitor.isInitialized) satelliteActivityMonitor.close()
        if (::installSessionMonitor.isInitialized) installSessionMonitor.close()
        if (::systemEventMonitor.isInitialized) systemEventMonitor.close()
        if (::privacyIndicatorMonitor.isInitialized) privacyIndicatorMonitor.close()
        if (::idleWidgetMonitor.isInitialized) idleWidgetMonitor.close()
        welcomePendingJob?.cancel()
        welcomePendingJob = null
        IslandStateManager.setOverlayNudgeBlocked(true)
        mainHandler.removeCallbacksAndMessages(null)
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()

        removeWindow()
    }
}

private val OPEN_KEYWORDS = arrayOf("open", "view", "details", "continue")

// Actions that hand off to another screen; background actions stay in place and retract via the action row.
private val LEAVING_ACTION_KINDS = setOf(
    com.blur.notch.notificationbar.data.model.NotificationActionKind.OPEN,
    com.blur.notch.notificationbar.data.model.NotificationActionKind.CALL,
    com.blur.notch.notificationbar.data.model.NotificationActionKind.GENERIC
)

private val EXPANDING_ACTIONS = setOf(
    IslandInteractionAction.OPEN_QUICK_CONTROLS, IslandInteractionAction.OPEN_NOTIFICATIONS,
    IslandInteractionAction.OPEN_NEXT_NOTIFICATION, IslandInteractionAction.OPEN_MUSIC,
    IslandInteractionAction.TOGGLE_EXPANSION, IslandInteractionAction.OPEN_COMPANION
)

private data class OverlaySettings(
    val islandEnabled: Boolean = true,
    val alwaysOnTop: Boolean = true,
    val showOnLockScreen: Boolean = true,
    val hideSensitiveContent: Boolean = true,
    val reduceMotion: Boolean = false,
    val compactMusicControls: Boolean = false,
    val isProActive: Boolean = false,
    val notifSwipeToDismiss: Boolean = false,
    val gestureHapticEnabled: Boolean = true,
    val longPressPartition: Boolean = false,
    val musicLongPressVolume: Boolean = false,
    val cameraCutoutMode: Boolean = false,
    val cutoutSizePx: Int = 80,
    val quickControlsEnabled: Boolean = true,
    val singleTapAction: String = IslandInteractionPolicy.QUICK_CONTROLS,
    val longPressAction: String = IslandInteractionPolicy.QUICK_CONTROLS,
    val swipeLeftAction: String = "PREV_NOTIFICATION",
    val swipeRightAction: String = "NEXT_NOTIFICATION",
    val islandTapAction: String = IslandInteractionPolicy.TAP_OPEN_APP
)

private data class OverlaySurface(val systemSurface: Boolean, val shadeOpen: Boolean, val landscape: Boolean, val landscapeHideAll: Boolean)

private data class OverlayWindowState(val hidden: Boolean, val expanded: Boolean, val tall: Boolean, val shadeFade: Boolean)
