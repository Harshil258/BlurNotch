package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppStepList
import com.blur.notch.notificationbar.ui.theme.AppTheme

@Composable
fun BatteryOptimizationDialog(
    onDismiss: () -> Unit,
    onOpenBatterySettings: () -> Unit = {},
    onOpenAutoStartSettings: () -> Unit = {}
) {
    val steps = listOf(
        "Set battery usage to Unrestricted",
        "Enable Autostart (Xiaomi, Oppo, Vivo)",
        "Exclude the app from memory cleaners"
    )

    AppDialog(
        onDismiss = onDismiss,
        title = "Keep the island alive",
        subtitle = "Some phones close background apps. These steps keep the island on.",
        glyph = PillGlyph.Battery,
        accent = AppTheme.colors.success,
        actions = {
            AppDialogActions(
                primary = "Battery settings",
                onPrimary = {
                    onOpenBatterySettings()
                    onDismiss()
                },
                secondary = "Autostart settings",
                onSecondary = {
                    onOpenAutoStartSettings()
                    onDismiss()
                },
                tertiary = "Later",
                onTertiary = onDismiss
            )
        }
    ) {
        AppStepList(steps)
    }
}
