package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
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
                title = stringResource(R.string.w4s_battery_charging),
                subtitle = stringResource(R.string.w4s_status_charging_animation_and_alerts),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(stringResource(R.string.w4s_battery_status))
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
            AppInfoRow(title = stringResource(R.string.home_health_section), value = metrics.healthText)
            AppRowDivider()
            AppInfoRow(title = stringResource(R.string.w4s_temperature), value = "%.1f °C".format(metrics.temperatureC))
            AppRowDivider()
            AppInfoRow(title = stringResource(R.string.w4s_voltage), value = "%.2f V".format(metrics.voltageVolts))
            AppRowDivider()
            AppInfoRow(title = stringResource(R.string.w4s_technology), value = metrics.technology)
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_charging_preview))
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = if (isExpandedCharging) stringResource(R.string.w4s_expanded_tap_to_toggle) else stringResource(R.string.w4s_compact_tap_to_toggle),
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

        AppSectionTitle(stringResource(R.string.notif_section_alerts))
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_battery_notifications),
                subtitle = stringResource(R.string.w4s_charging_and_power_events),
                glyph = PillGlyph.Battery,
                checked = showBatteryNotifications,
                onCheckedChange = { scope.launch { preferences.setShowBatteryNotifications(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_plug_in_charging_animation),
                subtitle = stringResource(R.string.w4s_animation_and_level_when_plugged_in),
                glyph = PillGlyph.Battery,
                checked = isChargingAnimationEnabled,
                onCheckedChange = { scope.launch { preferences.setChargingAnimationEnabled(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_low_battery_warning),
                subtitle = stringResource(R.string.w4s_alert_when_the_battery_runs_low),
                glyph = PillGlyph.Info,
                checked = isLowBatteryAlertEnabled,
                onCheckedChange = { scope.launch { preferences.setLowBatteryAlertEnabled(it) } }
            )
            if (isLowBatteryAlertEnabled) {
                AppRowDivider()
                Column(modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)) {
                    AppSlider(
                        title = stringResource(R.string.w4s_low_battery_threshold),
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

        AppSectionTitle(stringResource(R.string.w4s_keep_the_island_alive))
        AppListCard(modifier = Modifier.appReveal(4)) {
            AppNavRow(
                title = stringResource(R.string.w4s_background_protection),
                subtitle = stringResource(R.string.w4s_stop_battery_savers_from_closing_the),
                glyph = PillGlyph.Shield,
                onClick = { showOptimizationDialog = true }
            )
        }
        AppFootnote(stringResource(R.string.w4s_samsung_xiaomi_vivo_and_oneplus_devices))

        AppSectionSpacer()

        AppButton(
            text = stringResource(R.string.w4s_test_charging_animation),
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
            parseBatteryIntent(context, context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))
        )
    }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                state.value = parseBatteryIntent(context, intent)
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

private fun parseBatteryIntent(context: Context, intent: Intent?): BatteryLiveMetrics {
    if (intent == null) return BatteryLiveMetrics(statusText = context.getString(R.string.style_active), healthText = context.getString(R.string.w4s_good))
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val pct = if (scale > 0) (level * 100) / scale else level
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    val statusText = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> context.getString(R.string.rule_cond_charging)
        BatteryManager.BATTERY_STATUS_DISCHARGING -> context.getString(R.string.w4s_discharging)
        BatteryManager.BATTERY_STATUS_FULL -> context.getString(R.string.w4s_full_100)
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> context.getString(R.string.w4s_not_charging)
        else -> context.getString(R.string.style_active)
    }
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
    val powerSource = when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> context.getString(R.string.w4s_ac_charger)
        BatteryManager.BATTERY_PLUGGED_USB -> context.getString(R.string.w4s_usb_cable)
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> context.getString(R.string.w4s_wireless_dock)
        else -> context.getString(R.string.w4s_battery_power)
    }
    val health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)
    val healthText = when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> context.getString(R.string.w4s_good)
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> context.getString(R.string.w4s_overheat)
        BatteryManager.BATTERY_HEALTH_DEAD -> context.getString(R.string.w4s_dead)
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> context.getString(R.string.w4s_over_voltage)
        BatteryManager.BATTERY_HEALTH_COLD -> context.getString(R.string.w4s_cold)
        else -> context.getString(R.string.w4s_normal)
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
