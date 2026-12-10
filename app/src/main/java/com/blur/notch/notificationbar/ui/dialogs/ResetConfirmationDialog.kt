package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.theme.AppTheme

@Composable
fun ResetConfirmationDialog(
    title: String = "Reset to defaults?",
    message: String = "Every setting in this section goes back to its default.",
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = title,
        subtitle = message,
        glyph = PillGlyph.Reset,
        accent = AppTheme.colors.error,
        actions = {
            AppDialogActions(
                primary = "Reset",
                primaryStyle = AppButtonStyle.Destructive,
                onPrimary = {
                    onConfirmReset()
                    onDismiss()
                },
                secondary = "Cancel",
                onSecondary = onDismiss
            )
        }
    )
}
