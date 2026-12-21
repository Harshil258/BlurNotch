package com.blur.notch.notificationbar.service.monitors

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.island.system.SystemEventType
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.location.LocationManager
import android.provider.Settings
import com.blur.notch.notificationbar.data.model.DeviceAlertPolicy
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

/** A system change worth a one-row alert. [on] = false mutes the value (VPN off, headphones out). */
data class SystemEvent(val type: SystemEventType, val label: String, val value: String, val on: Boolean = true)

/**
 * Wi-Fi connected, VPN on/off, USB to a computer, wired headphones in/out, battery saver on/off.
 * Registration replays current state (network callbacks, audio devices, sticky USB), so nothing alerts
 * during the first [SETTLE_MS]; state is still tracked so the first real change is a true transition.
 */
class SystemEventMonitor(
    context: Context,
    private val scope: CoroutineScope,
    private val onEvent: (SystemEvent) -> Unit,
) {
    private val appContext = context.applicationContext
    // Held hot: a DataStore read per event added ~300 ms on top of the system's ~500 ms broadcast delay.
    private val settings = AuroraPreferences(appContext).liveActivityAlertSettings
        .stateIn(scope, SharingStarted.Eagerly, LiveActivityAlertSettings())
    private val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var armedAt = Long.MAX_VALUE
    private val wifiNetworks = mutableSetOf<Network>()
    private val vpnNetworks = mutableSetOf<Network>()
    private var wiredOut = false
    private var started = false
    private val appLabels = java.util.concurrent.ConcurrentHashMap<String, String>()

    private val armed get() = SystemClock.elapsedRealtime() >= armedAt

    private inner class WifiCallback : ConnectivityManager.NetworkCallback {
        constructor() : super()
        // Without this flag Android 12+ redacts the SSID even when location access is granted.
        @androidx.annotation.RequiresApi(Build.VERSION_CODES.S)
        constructor(flags: Int) : super(flags)

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            val first = wifiNetworks.isEmpty()
            if (!wifiNetworks.add(network) || !first || !armed) return
            val ssid = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) caps.transportInfo as? WifiInfo else null)
                ?.ssid?.removeSurrounding("\"")?.takeIf { it.isNotBlank() && it != WifiUnknownSsid }
            emit(SystemEventType.WIFI, ssid ?: string(R.string.island_value_connected)) { it.wifi }
        }

        override fun onLost(network: Network) { wifiNetworks.remove(network) }
    }

    private val wifiCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        WifiCallback(ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO) else WifiCallback()

    private val vpnCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (vpnNetworks.add(network) && vpnNetworks.size == 1 && armed) emit(SystemEventType.VPN, string(R.string.island_value_on)) { it.vpn }
        }

        override fun onLost(network: Network) {
            if (vpnNetworks.remove(network) && vpnNetworks.isEmpty() && armed) emit(SystemEventType.VPN, string(R.string.island_value_off), on = false) { it.vpn }
        }
    }

    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = syncWired()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = syncWired()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_USB_STATE -> {
                    val connected = intent.getBooleanExtra(EXTRA_USB_CONNECTED, false)
                    if (connected && !isInitialStickyBroadcast && armed && !usbConnected) {
                        // P2-6: say what the cable is doing (file transfer, tethering...), Motu parity.
                        val mode = DeviceAlertPolicy.usbMode(
                            intent.getBooleanExtra("mtp", false), intent.getBooleanExtra("ptp", false),
                            intent.getBooleanExtra("rndis", false), intent.getBooleanExtra("midi", false)
                        )
                        emit(SystemEventType.USB, string(when (mode) {
                            DeviceAlertPolicy.UsbMode.FILE_TRANSFER -> R.string.island_value_usb_files
                            DeviceAlertPolicy.UsbMode.PHOTOS -> R.string.island_value_usb_photos
                            DeviceAlertPolicy.UsbMode.TETHERING -> R.string.island_value_usb_tethering
                            DeviceAlertPolicy.UsbMode.MIDI -> R.string.island_value_usb_midi
                            DeviceAlertPolicy.UsbMode.CHARGING -> R.string.island_value_usb_charging
                        })) { it.usb }
                    }
                    usbConnected = connected
                    syncUsbDevices()
                }
                android.hardware.usb.UsbManager.ACTION_USB_DEVICE_DETACHED -> syncUsbDevices()
                LocationManager.MODE_CHANGED_ACTION -> syncLocation()
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> if (armed) {
                    val on = appContext.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
                    emit(SystemEventType.BATTERY_SAVER, string(if (on) R.string.island_value_on else R.string.island_value_off), on) { it.batterySaver }
                }
            }
        }
    }
    private var usbConnected = false
    private var usbDevices: Map<String, String?>? = null

    // P2-6: diff the host-mode device list (no permission needed to list); ATTACHED is activity-only.
    private fun syncUsbDevices() {
        val current = runCatching {
            appContext.getSystemService(android.hardware.usb.UsbManager::class.java)?.deviceList.orEmpty()
                .mapValues { (_, device) -> runCatching { device.productName }.getOrNull() }
        }.getOrNull() ?: return
        val change = DeviceAlertPolicy.usbDeviceChange(usbDevices, current)
        usbDevices = current
        if (change == null || !armed) return
        emit(SystemEventType.USB_DEVICE, change.name
            ?: string(if (change.attached) R.string.island_value_connected else R.string.island_value_disconnected), change.attached) { it.usbDevice }
    }
    private var locationOn: Boolean? = null
    private var rotationLocked: Boolean? = null
    private val bluetoothLow = mutableMapOf<String, Boolean>()

    // D-98: rotation lock lives in Settings.System; a ContentObserver is the only permissionless signal.
    private val rotationObserver = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) = syncRotation()
    }

    private fun syncRotation() {
        val locked = DeviceAlertPolicy.rotationLocked(
            runCatching { Settings.System.getInt(appContext.contentResolver, Settings.System.ACCELEROMETER_ROTATION) }.getOrDefault(1)
        )
        val changed = rotationLocked != null && rotationLocked != locked
        rotationLocked = locked
        if (changed && armed) emit(SystemEventType.ROTATION_LOCK, string(if (locked) R.string.island_value_on else R.string.island_value_off), locked) { it.rotationLock }
    }

    // MODE_CHANGED can arrive twice per switch; only a real change alerts.
    private fun syncLocation() {
        val on = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            appContext.getSystemService(LocationManager::class.java)?.isLocationEnabled == true
        } else {
            @Suppress("DEPRECATION")
            runCatching { Settings.Secure.getInt(appContext.contentResolver, Settings.Secure.LOCATION_MODE) }.getOrDefault(0) != 0
        }
        val changed = locationOn != null && locationOn != on
        locationOn = on
        if (changed && armed) emit(SystemEventType.LOCATION, string(if (on) R.string.island_value_on else R.string.island_value_off), on) { it.location }
    }

    /** Called by the overlay's existing BATTERY_CHANGED receiver once per charge. */
    fun batteryFull() {
        if (started && armed) emit(SystemEventType.BATTERY_FULL, "100%") { it.batteryFull }
    }

    /** Called by the overlay's existing Bluetooth battery receiver; alerts once at <= 20 %, re-arms above. */
    fun bluetoothBattery(address: String?, name: String?, level: Int) {
        if (!started || address == null) return
        val was = bluetoothLow[address] ?: false
        val low = DeviceAlertPolicy.bluetoothLow(level, was)
        bluetoothLow[address] = low
        if (low && !was && armed) emit(SystemEventType.BLUETOOTH_LOW, listOfNotNull(name?.takeIf { it.isNotBlank() }, "$level%").joinToString(" ")) { it.bluetoothLow }
    }

    /** Called by the overlay's existing package receiver; updates are ignored. */
    fun onPackageChanged(intent: Intent) {
        if (!started || !armed) return
        val change = DeviceAlertPolicy.packageChange(intent.action, intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) ?: return
        val pkg = intent.data?.schemeSpecificPart ?: return
        when (change) {
            DeviceAlertPolicy.PackageChange.INSTALLED -> {
                val label = runCatching {
                    appContext.packageManager.getApplicationLabel(appContext.packageManager.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                appLabels[pkg] = label
                emit(SystemEventType.APP_INSTALLED, label) { it.appInstalled }
            }
            DeviceAlertPolicy.PackageChange.REMOVED -> {
                val label = DeviceAlertPolicy.removedLabel(pkg, appLabels.remove(pkg)) ?: return
                emit(SystemEventType.APP_REMOVED, label, on = false) { it.appRemoved }
            }
        }
    }

    fun start() {
        // ponytail: API 26+ only (handler-bound callbacks, USB headset type); 7.x devices get no system alerts.
        if (started || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        started = true
        armedAt = SystemClock.elapsedRealtime() + SETTLE_MS
        // Labels of launcher apps, read once off the main thread, so "App removed" can name the app (in memory only).
        Thread {
            runCatching {
                val pm = appContext.packageManager
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0).forEach {
                    appLabels.putIfAbsent(it.activityInfo.packageName, it.loadLabel(pm).toString())
                }
            }
        }.start()
        runCatching {
            connectivity?.registerNetworkCallback(
                NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(), wifiCallback, main)
            connectivity?.registerNetworkCallback(
                NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                    .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(), vpnCallback, main)
        }
        audio?.registerAudioDeviceCallback(audioCallback, main)
        ContextCompat.registerReceiver(appContext, receiver, IntentFilter().apply {
            addAction(ACTION_USB_STATE)
            addAction(android.hardware.usb.UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(LocationManager.MODE_CHANGED_ACTION)
        }, ContextCompat.RECEIVER_EXPORTED)
        runCatching {
            appContext.contentResolver.registerContentObserver(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, rotationObserver)
        }
        syncRotation()
        syncLocation()
        syncUsbDevices()
        startSignal()
    }

    fun close() {
        if (!started) return
        started = false
        runCatching { connectivity?.unregisterNetworkCallback(wifiCallback) }
        runCatching { connectivity?.unregisterNetworkCallback(vpnCallback) }
        audio?.unregisterAudioDeviceCallback(audioCallback)
        runCatching { appContext.unregisterReceiver(receiver) }
        runCatching { appContext.contentResolver.unregisterContentObserver(rotationObserver) }
        wifiNetworks.clear(); vpnNetworks.clear(); bluetoothLow.clear()
        locationOn = null; rotationLocked = null; usbDevices = null
        stopSignal()
    }

    private fun syncWired() {
        val now = audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty().any { it.type in WiredTypes }
        if (now == wiredOut) return
        wiredOut = now
        if (armed) emit(SystemEventType.HEADPHONES,
            string(if (now) R.string.island_value_connected else R.string.island_value_disconnected), now) { it.headphones }
    }

    // D-123 / P1-8: device alerts wait out Do Not Disturb unless the user turned "Quiet in Do Not Disturb" off.
    private val quietInDnd = AuroraPreferences(appContext).quietDeviceAlertsInDnd.stateIn(scope, SharingStarted.Eagerly, true)
    private val notificationManager = appContext.getSystemService(android.app.NotificationManager::class.java)
    // W3: per-alert "Only when unlocked".
    private val onlyUnlocked = AuroraPreferences(appContext).deviceAlertsOnlyUnlocked.stateIn(scope, SharingStarted.Eagerly, emptySet())
    private val keyguard = appContext.getSystemService(android.app.KeyguardManager::class.java)

    private fun dndOn(): Boolean = runCatching {
        val filter = notificationManager?.currentInterruptionFilter ?: android.app.NotificationManager.INTERRUPTION_FILTER_ALL
        filter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL && filter != android.app.NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }.getOrDefault(false)

    private fun emit(type: SystemEventType, value: String, on: Boolean = true, enabled: (LiveActivityAlertSettings) -> Boolean) {
        if (!enabled(settings.value)) return
        if (!DeviceAlertPolicy.passesDnd(type.name, dndOn(), quietInDnd.value)) return
        if (!DeviceAlertPolicy.passesLock(type.name, keyguard?.isKeyguardLocked == true, onlyUnlocked.value)) return
        onEvent(SystemEvent(type, string(type.label), value, on))
    }

    // P1-9: no signal / signal back (API 31+ TelephonyCallback; ServiceState needs no permission, location fields stay redacted).
    private var inService: Boolean? = null
    private var signalCallback: Any? = null

    private fun startSignal() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val telephony = appContext.getSystemService(android.telephony.TelephonyManager::class.java) ?: return
        val callback = object : android.telephony.TelephonyCallback(), android.telephony.TelephonyCallback.ServiceStateListener {
            override fun onServiceStateChanged(state: android.telephony.ServiceState) {
                val next = DeviceAlertPolicy.signalInService(state.state)
                val changed = DeviceAlertPolicy.signalChanged(inService, next)
                inService = next
                if (changed && armed && next != null) emit(SystemEventType.SIGNAL,
                    string(if (next) R.string.island_value_signal_back else R.string.island_value_no_signal), on = next) { it.signal }
            }
        }
        runCatching { telephony.registerTelephonyCallback(appContext.mainExecutor, callback); signalCallback = callback }
    }

    private fun stopSignal() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val callback = signalCallback as? android.telephony.TelephonyCallback ?: return
        runCatching { appContext.getSystemService(android.telephony.TelephonyManager::class.java)?.unregisterTelephonyCallback(callback) }
        signalCallback = null
        inService = null
    }

    private fun string(id: Int) = com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(appContext).getString(id)

    private companion object {
        const val SETTLE_MS = 1500L
        // Hidden UsbManager constants; the broadcast itself is public and sticky.
        const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
        const val EXTRA_USB_CONNECTED = "connected"
        const val WifiUnknownSsid = "<unknown ssid>"
        val WiredTypes = setOf(AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET)
    }
}
