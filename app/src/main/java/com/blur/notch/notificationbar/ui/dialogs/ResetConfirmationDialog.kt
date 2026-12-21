package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

@Composable
fun ResetConfirmationDialog(
    title: String = stringResource(R.string.w4m_reset_title),
    message: String = stringResource(R.string.w4m_reset_message),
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
                primary = stringResource(R.string.style_reset),
                primaryStyle = AppButtonStyle.Destructive,
                onPrimary = {
                    onConfirmReset()
                    onDismiss()
                },
                secondary = stringResource(R.string.backup_cancel),
                onSecondary = onDismiss
            )
        }
    )
}
