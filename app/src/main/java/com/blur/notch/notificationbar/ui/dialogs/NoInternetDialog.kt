package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.theme.AppTheme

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
        title = "You're offline",
        subtitle = "Check your connection and try again. The island keeps working with your last settings.",
        glyph = PillGlyph.Wifi,
        accent = AppTheme.colors.warning,
        actions = {
            AppDialogActions(
                primary = "Try again",
                onPrimary = onRetry,
                primaryLoading = isRetrying,
                secondary = "Network settings",
                onSecondary = onOpenNetworkSettings,
                secondaryEnabled = !isRetrying,
                tertiary = "Continue offline",
                onTertiary = onDismiss
            )
        }
    )
}
