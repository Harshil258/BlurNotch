package com.blur.notch.notificationbar.service.monitors

import android.app.KeyguardManager
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.ui.island.system.FACE_SCAN_STYLE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** D-133: pure gate for the face-unlock "scan" phase. Uses camera availability only; no frame is ever opened. */
object FaceScanPolicy {
    fun shouldScan(
        frontCamera: Boolean,
        keyguardLocked: Boolean,
        deviceSecure: Boolean,
        interactive: Boolean,
        unlockAnimationOn: Boolean,
        scanOn: Boolean,
        entitled: Boolean,
    ): Boolean = frontCamera && keyguardLocked && deviceSecure && interactive && unlockAnimationOn && scanOn && entitled

    /** The front camera busy while the keyguard is up is face unlock: never a camera privacy-dot alert. */
    fun isFaceUnlock(frontCamera: Boolean, keyguardLocked: Boolean): Boolean = frontCamera && keyguardLocked
}

/**
 * While the phone is locked and awake, the front camera turning unavailable means the system face-unlock is
 * looking: the island shows a scan ring until the camera is released (unlock or give-up). Any other front-camera
 * user while locked (rare: a lock-screen camera shortcut) shows the same short ring, capped at [MAX_SCAN_MS].
 */
object FaceScanMonitor {
    private const val ACTIVITY_ID = "face-scan"
    /** Also the window in which [PrivacyIndicatorMonitor] treats a locked front camera as face unlock. */
    const val MAX_SCAN_MS = 4_000L
    private var camera: CameraManager? = null
    private var callback: CameraManager.AvailabilityCallback? = null
    private var unlockOn: StateFlow<Boolean>? = null
    private var scanOn: StateFlow<Boolean>? = null
    private var showing = false
    private var job: Job? = null

    fun start(context: Context, scope: CoroutineScope) {
        if (callback != null) return
        val app = context.applicationContext
        val manager = app.getSystemService(CameraManager::class.java) ?: return
        val preferences = AuroraPreferences(app)
        // Child job per start so stop() cancels these collectors instead of leaking one pair per restart.
        job?.cancel()
        val child = Job(scope.coroutineContext[Job]).also { job = it }
        val runScope = CoroutineScope(scope.coroutineContext + child)
        unlockOn = preferences.liveAlertFaceUnlockEnabled.stateIn(runScope, SharingStarted.Eagerly, true)
        scanOn = preferences.unlockScan.stateIn(runScope, SharingStarted.Eagerly, false)
        val scanStyle = preferences.unlockScanStyle.stateIn(runScope, SharingStarted.Eagerly, "sweep")
        val entitlements = Entitlements.getInstance(app)
        val keyguard = app.getSystemService(KeyguardManager::class.java)
        val power = app.getSystemService(PowerManager::class.java)
        val front = HashMap<String, Boolean>()
        fun isFront(id: String) = front.getOrPut(id) {
            runCatching { manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT }
                .getOrDefault(false)
        }
        val cb = object : CameraManager.AvailabilityCallback() {
            override fun onCameraUnavailable(cameraId: String) {
                // Cheap checks first: the entitlement read records trial use, so only ask when everything else holds.
                val gate = FaceScanPolicy.shouldScan(
                    frontCamera = isFront(cameraId),
                    keyguardLocked = keyguard?.isKeyguardLocked == true,
                    deviceSecure = keyguard?.isDeviceSecure == true,
                    interactive = power?.isInteractive == true,
                    unlockAnimationOn = unlockOn?.value == true,
                    scanOn = scanOn?.value == true,
                    entitled = true,
                )
                if (!gate || !entitlements.canUse(Feature.UNLOCK_SCAN)) return
                showing = true
                IslandStateManager.postLiveActivity(
                    LiveActivityInfo(
                        id = ACTIVITY_ID,
                        kind = LiveActivityKind.FACE_UNLOCK,
                        title = com.blur.notch.notificationbar.ui.localization.AppLocaleContext.string(com.blur.notch.notificationbar.R.string.w4i_s_scanning) ?: "Scanning",
                        subtitle = scanStyle.value, // P2-2 look, read by FaceScanCard
                        isExpanded = true,
                        expandedByUser = false,
                        sourceStyle = FACE_SCAN_STYLE,
                        expiresAtMillis = System.currentTimeMillis() + MAX_SCAN_MS,
                    )
                )
            }

            override fun onCameraAvailable(cameraId: String) {
                if (showing && isFront(cameraId)) {
                    showing = false
                    IslandStateManager.clearLiveActivity(ACTIVITY_ID)
                }
            }
        }
        runCatching { manager.registerAvailabilityCallback(cb, Handler(Looper.getMainLooper())) }.onSuccess {
            camera = manager
            callback = cb
        }.onFailure { child.cancel(); job = null }
    }

    fun stop() {
        val cb = callback ?: return
        runCatching { camera?.unregisterAvailabilityCallback(cb) }
        job?.cancel()
        job = null
        callback = null
        camera = null
        if (showing) IslandStateManager.clearLiveActivity(ACTIVITY_ID)
        showing = false
    }
}
