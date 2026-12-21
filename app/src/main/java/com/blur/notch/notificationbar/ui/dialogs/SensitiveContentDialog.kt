package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

@Composable
fun SensitiveContentDialog(
    onDismiss: () -> Unit,
    onEnableMasking: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_sensitive_title),
        subtitle = stringResource(R.string.w4m_sensitive_subtitle),
        glyph = PillGlyph.Shield,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4m_sensitive_hide),
                onPrimary = onEnableMasking,
                secondary = stringResource(R.string.upsell_not_now),
                onSecondary = onDismiss
            )
        }
    ) {
        AppCheckList(
            listOf(
                stringResource(R.string.w4m_sensitive_point1),
                stringResource(R.string.w4m_sensitive_point2),
                stringResource(R.string.w4m_sensitive_point3)
            )
        )
    }
}
