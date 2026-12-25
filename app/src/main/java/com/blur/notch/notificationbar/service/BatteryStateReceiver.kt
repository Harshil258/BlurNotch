package com.blur.notch.notificationbar.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.LowBatteryThreshold
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * System BroadcastReceiver monitoring device charging events and battery level changes.
 */
class BatteryStateReceiver(private val onBatteryFull: () -> Unit = {}) : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_BATTERY_LOW -> {
                val batteryStatus: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val percent = batteryStatus?.batteryPercent() ?: 80

                val chargePlug = batteryStatus?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
                val isFastCharging = intent.action == Intent.ACTION_POWER_CONNECTED &&
                    chargePlug == BatteryManager.BATTERY_PLUGGED_AC

                scope.launch {
                    val preferences = AuroraPreferences(context)
                    val threshold = preferences.syncLowBatteryThreshold()
                    val enabled = preferences.showBatteryNotifications.first() && if (intent.action == Intent.ACTION_POWER_CONNECTED) {
                        preferences.chargingAnimationEnabled.first()
                    } else {
                        // The system low-battery level is fixed; the user's threshold decides whether it alerts.
                        percent <= threshold && !lowAlerted && preferences.lowBatteryAlertEnabled.first()
                    }
                    if (enabled) {
                        if (intent.action == Intent.ACTION_BATTERY_LOW) lowAlerted = true
                        IslandStateManager.postCharging(
                            batteryPercent = percent,
                            isFastCharging = isFastCharging,
                            pluggedIn = intent.action == Intent.ACTION_POWER_CONNECTED
                        )
                    } else if (intent.action == Intent.ACTION_POWER_CONNECTED) {
                        IslandStateManager.clearChargingState()
                    }
                }
            }
            // Only delivered when registered at runtime; drives thresholds the system broadcast never hits.
            Intent.ACTION_BATTERY_CHANGED -> {
                val percent = intent.batteryPercent() ?: return
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                // D-98: one "Battery full" alert per charge.
                val full = com.blur.notch.notificationbar.data.model.DeviceAlertPolicy.fullLatched(
                    fullAlerted, intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1), percent, plugged
                )
                // The sticky replay on registration only seeds the latch; a phone already full never alerts.
                if (full && !fullAlerted && !isInitialStickyBroadcast) onBatteryFull()
                fullAlerted = full
                scope.launch {
                    val preferences = AuroraPreferences(context)
                    val threshold = preferences.syncLowBatteryThreshold()
                    if (plugged || percent > threshold) {
                        lowAlerted = false
                        return@launch
                    }
                    if (lowAlerted) return@launch
                    lowAlerted = true
                    if (preferences.showBatteryNotifications.first() && preferences.lowBatteryAlertEnabled.first()) {
                        IslandStateManager.postCharging(batteryPercent = percent, isFastCharging = false)
                    }
                }
            }
            Intent.ACTION_POWER_DISCONNECTED,
            Intent.ACTION_BATTERY_OKAY -> IslandStateManager.clearChargingState()
        }
    }

    private companion object {
        @Volatile var lowAlerted = false
        @Volatile var fullAlerted = false

        fun Intent.batteryPercent(): Int? {
            val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            return if (level >= 0 && scale > 0) level * 100 / scale else null
        }

        suspend fun AuroraPreferences.syncLowBatteryThreshold(): Int {
            LowBatteryThreshold.update(batteryLowThreshold.first())
            return LowBatteryThreshold.percent
        }
    }
}
