package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import android.os.Build
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.blur.notch.notificationbar.ui.kit.AppListCard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.blur.notch.notificationbar.service.AutoStartManager
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme

@Composable
fun BatteryOptimizationScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    // Re-read on every return from Settings.
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val batteryDone = remember(lifecycleState) { PermissionUtils.isBatteryOptimizationIgnored(context) }
    val autoStartAvailable = remember { AutoStartManager.isAutoStartAvailable(context) }
    val autoStartOpened = remember(lifecycleState) { AutoStartManager.isAutoStartDone(context) }

    val deviceBrand = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_battery_and_background),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(text = stringResource(R.string.w4s_keep_running_in_background))
        AppListCard {
            AppNavRow(
                title = stringResource(R.string.w4s_unrestricted_battery),
                subtitle = stringResource(R.string.w4s_find_blur_notch_in_the_list),
                value = if (batteryDone) stringResource(R.string.w4s_done) else stringResource(R.string.w4s_not_done),
                glyph = PillGlyph.Battery,
                onClick = { PermissionUtils.openBatteryOptimizationSettings(context) }
            )
            if (autoStartAvailable) {
                AppRowDivider()
                AppNavRow(
                    title = stringResource(R.string.w4s_allow_auto_start),
                    subtitle = stringResource(R.string.w4s_can_stop_apps_from_starting_by, deviceBrand),
                    value = if (autoStartOpened) stringResource(R.string.w4s_opened) else null,
                    glyph = PillGlyph.Controls,
                    onClick = { AutoStartManager.openAutoStart(context) }
                )
            }
        }
        AppFootnote(
            text = stringResource(R.string.w4s_some_phones_stop_background_apps_when),
            modifier = Modifier.padding(horizontal = AppTheme.spacing.xs, vertical = AppTheme.spacing.sm)
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.xxl))
    }
}
