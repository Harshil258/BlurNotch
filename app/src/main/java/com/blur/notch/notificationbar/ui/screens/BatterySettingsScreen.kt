package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.service.AutoStartSettings
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.dialogs.BatteryOptimizationDialog
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppProgressBar
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.blur.notch.notificationbar.ui.kit.AppInfoRow

data class BatteryLiveMetrics(
    val level: Int = 100,
    val isCharging: Boolean = false,
    val statusText: String = "Active",
    val healthText: String = "Good",
    val temperatureC: Float = 28.0f,
    val voltageVolts: Float = 4.1f,
    val technology: String = "Li-ion",
    val powerSource: String = "Battery"
)

@Composable
fun BatterySettingsScreen(
    onBack: () -> Unit,
    onStyleIsland: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }

    // Core preferences
    val showBatteryNotifications by preferences.showBatteryNotifications.collectAsState(initial = true)
    val isChargingAnimationEnabled by preferences.chargingAnimationEnabled.collectAsState(initial = true)
    val isLowBatteryAlertEnabled by preferences.lowBatteryAlertEnabled.collectAsState(initial = true)
    val batteryLowThreshold by preferences.batteryLowThreshold.collectAsState(initial = 20)

    var isExpandedCharging by remember { mutableStateOf(true) }
    var showOptimizationDialog by remember { mutableStateOf(false) }

    // Live battery metrics from system
    val metrics = rememberBatteryMetrics(context)

    val stageTargetHeight = if (isExpandedCharging) 156.dp else 116.dp

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Battery & charging",
                subtitle = "Status, charging animation and alerts",
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle("Battery status")
        AppListCard(modifier = Modifier.appReveal(0)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    AppText(
                        text = "${metrics.level}%",
                        style = AppTheme.typography.h1,
                        fontWeight = FontWeight.Bold,
                        color = if (metrics.level <= batteryLowThreshold) AppTheme.colors.warning
                        else if (metrics.isCharging) AppTheme.colors.success
                        else AppTheme.colors.textPrimary
                    )
                    AppStatusPill(
                        text = metrics.statusText,
                        color = if (metrics.isCharging) AppTheme.colors.success else AppTheme.colors.accent
                    )
                }
                AppStatusPill(
                    text = metrics.powerSource,
                    color = AppTheme.colors.textSecondary
                )
            }

            AppProgressBar(
                progress = (metrics.level / 100f).coerceIn(0f, 1f),
                modifier = Modifier.padding(
                    start = AppTheme.layout.cardPadding,
                    end = AppTheme.layout.cardPadding,
                    bottom = AppTheme.spacing.md
                )
            )
            AppRowDivider()
            AppInfoRow(title = "Health", value = metrics.healthText)
            AppRowDivider()
            AppInfoRow(title = "Temperature", value = "%.1f °C".format(metrics.temperatureC))
            AppRowDivider()
            AppInfoRow(title = "Voltage", value = "%.2f V".format(metrics.voltageVolts))
            AppRowDivider()
            AppInfoRow(title = "Technology", value = metrics.technology)
        }

        AppSectionSpacer()

        AppSectionTitle("Charging preview")
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = if (isExpandedCharging) "Expanded · tap to toggle" else "Compact · tap to toggle",
            targetHeight = stageTargetHeight
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = if (isExpandedCharging) IslandDemoState.ChargingExpanded
                    else IslandDemoState.ChargingCompact,
                    onTap = { isExpandedCharging = !isExpandedCharging }
                )
            }
        }

        AppSectionSpacer()

        StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))

        AppSectionSpacer()

        AppSectionTitle("Alerts")
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppToggleRow(
                title = "Battery notifications",
                subtitle = "Charging and power events",
                glyph = PillGlyph.Battery,
                checked = showBatteryNotifications,
                onCheckedChange = { scope.launch { preferences.setShowBatteryNotifications(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Plug-in charging animation",
                subtitle = "Animation and level when plugged in",
                glyph = PillGlyph.Battery,
                checked = isChargingAnimationEnabled,
                onCheckedChange = { scope.launch { preferences.setChargingAnimationEnabled(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = "Low battery warning",
                subtitle = "Alert when the battery runs low",
                glyph = PillGlyph.Info,
                checked = isLowBatteryAlertEnabled,
                onCheckedChange = { scope.launch { preferences.setLowBatteryAlertEnabled(it) } }
            )
            if (isLowBatteryAlertEnabled) {
                AppRowDivider()
                Column(modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)) {
                    AppSlider(
                        title = "Low battery threshold",
                        value = batteryLowThreshold.toFloat(),
                        valueRange = 5f..50f,
                        valueFormatter = { "${it.roundToInt()}%" },
                        onValueChange = { value ->
                            scope.launch { preferences.setBatteryLowThreshold(value.roundToInt()) }
                        }
                    )
                }
            }
        }

        AppSectionSpacer()

        AppSectionTitle("Keep the island alive")
        AppListCard(modifier = Modifier.appReveal(4)) {
            AppNavRow(
                title = "Background protection",
                subtitle = "Stop battery savers from closing the island",
                glyph = PillGlyph.Shield,
                onClick = { showOptimizationDialog = true }
            )
        }
        AppFootnote("Samsung, Xiaomi, Vivo and OnePlus devices need this step for reliable behaviour.")

        AppSectionSpacer()

        AppButton(
            text = "Test charging animation",
            glyph = PillGlyph.Battery,
            onClick = { isExpandedCharging = true }
        )
        QuietBannerPlacement(
            placement = AdPlacements.BATTERY_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )
    }

    if (showOptimizationDialog) {
        BatteryOptimizationDialog(
            onDismiss = { showOptimizationDialog = false },
            onOpenBatterySettings = { PermissionUtils.openBatteryOptimizationSettings(context) },
            onOpenAutoStartSettings = { AutoStartSettings.open(context) }
        )
    }
}

@Composable
private fun rememberBatteryMetrics(context: Context): BatteryLiveMetrics {
    val state = remember {
        mutableStateOf(
            parseBatteryIntent(context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        )
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                state.value = parseBatteryIntent(intent)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
        }
    }
    return state.value
}

private fun parseBatteryIntent(intent: Intent?): BatteryLiveMetrics {
    if (intent == null) return BatteryLiveMetrics()
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val pct = if (scale > 0) (level * 100) / scale else level
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    val statusText = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full (100%)"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
        else -> "Active"
    }
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
    val powerSource = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "AC Charger"
        BatteryManager.BATTERY_PLUGGED_USB -> "USB Cable"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Dock"
        else -> "Battery Power"
    }
    val health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
    val healthText = when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        else -> "Normal"
    }
    val tempRaw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
    val tempC = tempRaw / 10.0f
    val voltRaw = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
    val voltV = if (voltRaw > 100) voltRaw / 1000.0f else voltRaw.toFloat()
    val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY) ?: "Li-ion"

    return BatteryLiveMetrics(
        level = pct.coerceIn(0, 100),
        isCharging = isCharging,
        statusText = statusText,
        healthText = healthText,
        temperatureC = tempC,
        voltageVolts = voltV,
        technology = tech,
        powerSource = powerSource
    )
}
