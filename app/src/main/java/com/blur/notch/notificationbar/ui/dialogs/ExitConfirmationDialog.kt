package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blur.notch.notificationbar.data.premium.AdPlacements
import com.blur.notch.notificationbar.data.premium.NativeAdConfiguration
import com.blur.notch.notificationbar.ui.components.NativeAdCard
import com.blur.notch.notificationbar.ui.components.NativeAdSize
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

/** Leaving the root surface. The exit native sits under the actions so it never displaces them (D-91). */
@Composable
fun ExitConfirmationDialog(
    onDismiss: () -> Unit,
    onExit: () -> Unit,
    nativeAdConfiguration: NativeAdConfiguration? = null,
    canRequestAds: Boolean = false,
    isExitNativeEnabled: Boolean = false
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_exit_title),
        subtitle = stringResource(R.string.w4m_exit_subtitle),
        glyph = PillGlyph.Notch,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4m_exit_stay),
                onPrimary = onDismiss,
                secondary = stringResource(R.string.w4m_exit_close),
                onSecondary = onExit
            )
        },
        footer = if (isExitNativeEnabled && nativeAdConfiguration != null) {
            {
                NativeAdCard(
                    configuration = nativeAdConfiguration,
                    canRequestAds = canRequestAds,
                    placement = AdPlacements.EXIT_NATIVE,
                    size = NativeAdSize.Medium,
                    modifier = Modifier.padding(top = AppTheme.spacing.lg)
                )
            }
        } else null
    )
}
