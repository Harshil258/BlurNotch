package com.blur.notch.notificationbar.service

import android.annotation.SuppressLint
import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import androidx.core.content.ContextCompat
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Observes connected Android audio profiles and promotes only known Earbuds
 * devices to the reference-style accessory activity. Other Bluetooth devices
 * stay on the generic connection banner owned by the ACL receiver.
 */
class BluetoothAccessoryMonitor(
    context: Context,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext
    private var lastSnapshot: EarbudsSnapshot? = null
    private val batteryByAddress = mutableMapOf<String, Int>()

    fun onBatteryLevel(device: BluetoothDevice?, level: Int) {
        if (device == null || level !in 0..100) return
        batteryByAddress[device.address] = level
        scope.launch { sync() }
    }

    fun onBluetoothEvent() {
        scope.launch { sync() }
    }

    fun start() {
        // Initial state read on startup without continuous polling
        scope.launch { sync() }
    }

    fun close() {
        batteryByAddress.clear()
        lastSnapshot = null
        IslandStateManager.clearLiveActivity(EARBUDS_ACTIVITY_ID)
    }

    private suspend fun sync() {
        val snapshot = withContext(Dispatchers.IO) {
            readSnapshot()
        }
        val previous = lastSnapshot
        if (snapshot == previous) return
        lastSnapshot = snapshot
        // A new level on earbuds already announced with their battery is not a new connection.
        if (snapshot != null && previous?.batteryPercent != null && previous.deviceAddress == snapshot.deviceAddress) return

        if (snapshot == null) {
            IslandStateManager.clearLiveActivity(EARBUDS_ACTIVITY_ID)
            return
        }

        val batteryText = snapshot.batteryPercent?.let { "Connected · $it%" } ?: "Connected"
        IslandStateManager.postLiveActivity(
            LiveActivityInfo(
                id = EARBUDS_ACTIVITY_ID,
                kind = LiveActivityKind.EARBUDS,
                title = snapshot.deviceName,
                subtitle = batteryText,
                progress = snapshot.batteryPercent?.div(100f),
                isExpanded = true,
                expandedByUser = false,
                expiresAtMillis = System.currentTimeMillis() + 3000L
            )
        )
    }

    private fun readSnapshot(): EarbudsSnapshot? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return null

        val manager = appContext.getSystemService(BluetoothManager::class.java) ?: return null
        val profiles = buildList {
            add(BluetoothProfile.A2DP)
            add(BluetoothProfile.HEADSET)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(BluetoothProfile.LE_AUDIO)
        }
        val devices = profiles
            .flatMap { profile -> runCatching { manager.getConnectedDevices(profile) }.getOrDefault(emptyList()) }
            .distinctBy { it.address }
        val device = devices.firstOrNull { isEarbuds(it) } ?: return null
        return EarbudsSnapshot(
            deviceAddress = device.address,
            deviceName = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "Earbuds" },
            batteryPercent = readBatteryPercent(device)
        )
    }

    @SuppressLint("MissingPermission")
    private fun isEarbuds(device: BluetoothDevice): Boolean =
        runCatching { device.name.orEmpty().lowercase() }.getOrDefault("").contains("airpod")

    private fun readBatteryPercent(device: BluetoothDevice): Int? {
        return batteryByAddress[device.address]
    }

    private data class EarbudsSnapshot(
        val deviceAddress: String,
        val deviceName: String,
        val batteryPercent: Int?
    )

    private companion object {
        const val EARBUDS_ACTIVITY_ID = "bluetooth-earbuds"
    }
}
