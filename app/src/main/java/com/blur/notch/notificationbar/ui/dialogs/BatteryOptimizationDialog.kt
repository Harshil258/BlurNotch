package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppStepList
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

@Composable
fun BatteryOptimizationDialog(
    onDismiss: () -> Unit,
    onOpenBatterySettings: () -> Unit = {},
    onOpenAutoStartSettings: () -> Unit = {}
) {
    val steps = listOf(
        stringResource(R.string.w4m_battery_step1),
        stringResource(R.string.w4m_battery_step2),
        stringResource(R.string.w4m_battery_step3)
    )

    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_battery_title),
        subtitle = stringResource(R.string.w4m_battery_subtitle),
        glyph = PillGlyph.Battery,
        accent = AppTheme.colors.success,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4m_battery_settings),
                onPrimary = {
                    onOpenBatterySettings()
                    onDismiss()
                },
                secondary = stringResource(R.string.w4m_battery_autostart),
                onSecondary = {
                    onOpenAutoStartSettings()
                    onDismiss()
                },
                tertiary = stringResource(R.string.w4m_dlg_later),
                onTertiary = onDismiss
            )
        }
    ) {
        AppStepList(steps)
    }
}
