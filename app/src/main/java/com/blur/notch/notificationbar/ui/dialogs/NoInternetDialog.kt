package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

/** Network recovery; the island keeps the last working release settings meanwhile. */
@Composable
fun NoInternetDialog(
    isRetrying: Boolean,
    onRetry: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_offline_title),
        subtitle = stringResource(R.string.w4m_offline_subtitle),
        glyph = PillGlyph.Wifi,
        accent = AppTheme.colors.warning,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4m_offline_retry),
                onPrimary = onRetry,
                primaryLoading = isRetrying,
                secondary = stringResource(R.string.w4m_offline_network),
                onSecondary = onOpenNetworkSettings,
                secondaryEnabled = !isRetrying,
                tertiary = stringResource(R.string.w4m_offline_continue),
                onTertiary = onDismiss
            )
        }
    )
}
