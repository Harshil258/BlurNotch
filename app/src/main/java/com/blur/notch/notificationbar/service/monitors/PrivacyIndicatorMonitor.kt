package com.blur.notch.notificationbar.service.monitors

import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.island.system.SystemEventType
import android.app.KeyguardManager
import android.content.Context
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Build
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Camera / microphone in use by another app (D-38). Public APIs give no package name, so the dot
 * says what, never who. Our own torch makes a camera "unavailable" on some OEMs, so cameras are
 * ignored while the torch is on. Uses shorter than [SHOW_AFTER_MS] (Face unlock, a quick scan) never show.
 * [onChange] gets CAMERA, MICROPHONE, or null when nothing should show.
 */
class PrivacyIndicatorMonitor(
    context: Context,
    private val scope: CoroutineScope,
    private val onChange: (SystemEventType?) -> Unit,
    private val onCameraBusyChange: (Boolean) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val preferences = AuroraPreferences(appContext)
    private val cameraManager = appContext.getSystemService(CameraManager::class.java)
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private val keyguard = appContext.getSystemService(KeyguardManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val busyCameras = mutableSetOf<String>()
    private val faceScanWindow = HashMap<String, Runnable>()
    private val frontCameras = HashMap<String, Boolean>()
    private fun isFront(id: String) = frontCameras.getOrPut(id) {
        runCatching {
            cameraManager?.getCameraCharacteristics(id)?.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING) ==
                android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT
        }.getOrDefault(false)
    }
    private var torchOn = false
    private var micBusy = false
    private var cameraBusyReported = false
    private var shown: SystemEventType? = null
    private var pending: Job? = null
    private var started = false

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraAvailable(cameraId: String) {
            faceScanWindow.remove(cameraId)?.let(main::removeCallbacks)
            busyCameras.remove(cameraId); reconcile()
        }
        override fun onCameraUnavailable(cameraId: String) {
            if (cameraId !in runCatching { cameraManager?.cameraIdList.orEmpty().toSet() }.getOrDefault(emptySet())) return
            // D-133: face unlock (front camera while locked) is not "an app is using your camera" — but only for the
            // face-scan window; a front camera still busy after it is a real user and gets the dot.
            if (FaceScanPolicy.isFaceUnlock(isFront(cameraId), keyguard?.isKeyguardLocked == true)) {
                val late = Runnable { faceScanWindow.remove(cameraId); busyCameras.add(cameraId); reconcile() }
                faceScanWindow.put(cameraId, late)?.let(main::removeCallbacks)
                main.postDelayed(late, FaceScanMonitor.MAX_SCAN_MS)
                return
            }
            busyCameras.add(cameraId)
            reconcile()
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        private var torchCamera: String? = null
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (enabled) torchCamera = cameraId
            torchOn = enabled
            reconcile()
        }
        override fun onTorchModeUnavailable(cameraId: String) { if (torchOn && cameraId == torchCamera) onTorchModeChanged(cameraId, false) }
    }

    private val recordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>) {
            micBusy = configs.any { Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !it.isClientSilenced }
            reconcile()
        }
    }

    fun start() {
        if (started) return
        started = true
        cameraManager?.registerAvailabilityCallback(cameraCallback, main)
        cameraManager?.registerTorchCallback(torchCallback, main)
        audio?.registerAudioRecordingCallback(recordingCallback, main)
        scope.launch {
            preferences.liveAlertPrivacyDot.combine(preferences.liveAlertPrivacyDotLockscreen) { a, b -> a to b }.collect { reconcile() }
        }
    }

    /** Re-evaluate after unlock: locked-screen usage may be hidden by the lock-screen setting. */
    fun refresh() = reconcile()

    fun close() {
        if (!started) return
        started = false
        runCatching { cameraManager?.unregisterAvailabilityCallback(cameraCallback) }
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        runCatching { audio?.unregisterAudioRecordingCallback(recordingCallback) }
        pending?.cancel()
        faceScanWindow.values.forEach(main::removeCallbacks)
        faceScanWindow.clear()
        busyCameras.clear()
        if (cameraBusyReported) { cameraBusyReported = false; onCameraBusyChange(false) }
        if (shown != null) { shown = null; onChange(null) }
    }

    private fun reconcile() {
        val rawCameraBusy = busyCameras.isNotEmpty() && !torchOn
        if (rawCameraBusy != cameraBusyReported) {
            cameraBusyReported = rawCameraBusy
            onCameraBusyChange(rawCameraBusy)
        }
        pending?.cancel()
        pending = scope.launch {
            val enabled = preferences.liveAlertPrivacyDot.first() &&
                (keyguard?.isKeyguardLocked != true || preferences.liveAlertPrivacyDotLockscreen.first())
            val next = when {
                !enabled -> null
                rawCameraBusy -> SystemEventType.CAMERA
                micBusy -> SystemEventType.MICROPHONE
                else -> null
            }
            if (next == shown) return@launch
            delay(if (next != null) SHOW_AFTER_MS else HIDE_AFTER_MS)
            shown = next
            onChange(next)
        }
    }

    private companion object {
        const val SHOW_AFTER_MS = 1000L
        const val HIDE_AFTER_MS = 300L
    }
}
