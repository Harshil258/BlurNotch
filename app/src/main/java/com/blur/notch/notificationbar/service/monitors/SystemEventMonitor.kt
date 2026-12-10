package com.blur.notch.notificationbar.service.monitors

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.island.system.SystemEventType
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
                        emit(SystemEventType.USB, string(R.string.island_value_connected)) { it.usb }
                    }
                    usbConnected = connected
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> if (armed) {
                    val on = appContext.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
                    emit(SystemEventType.BATTERY_SAVER, string(if (on) R.string.island_value_on else R.string.island_value_off), on) { it.batterySaver }
                }
            }
        }
    }
    private var usbConnected = false

    fun start() {
        // ponytail: API 26+ only (handler-bound callbacks, USB headset type); 7.x devices get no system alerts.
        if (started || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        started = true
        armedAt = SystemClock.elapsedRealtime() + SETTLE_MS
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
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }, ContextCompat.RECEIVER_EXPORTED)
    }

    fun close() {
        if (!started) return
        started = false
        runCatching { connectivity?.unregisterNetworkCallback(wifiCallback) }
        runCatching { connectivity?.unregisterNetworkCallback(vpnCallback) }
        audio?.unregisterAudioDeviceCallback(audioCallback)
        runCatching { appContext.unregisterReceiver(receiver) }
        wifiNetworks.clear(); vpnNetworks.clear()
    }

    private fun syncWired() {
        val now = audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty().any { it.type in WiredTypes }
        if (now == wiredOut) return
        wiredOut = now
        if (armed) emit(SystemEventType.HEADPHONES,
            string(if (now) R.string.island_value_connected else R.string.island_value_disconnected), now) { it.headphones }
    }

    private fun emit(type: SystemEventType, value: String, on: Boolean = true, enabled: (LiveActivityAlertSettings) -> Boolean) {
        if (enabled(settings.value)) onEvent(SystemEvent(type, string(type.label), value, on))
    }

    private fun string(id: Int) = appContext.getString(id)

    private companion object {
        const val SETTLE_MS = 1500L
        // Hidden UsbManager constants; the broadcast itself is public and sticky.
        const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
        const val EXTRA_USB_CONNECTED = "connected"
        const val WifiUnknownSsid = "<unknown ssid>"
        val WiredTypes = setOf(AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET)
    }
}
