package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** D-142 (M-20): in-app privacy summary shown when no privacy URL is configured, so the link never hides. */
@Composable
fun PrivacySummarySheet(onDismiss: () -> Unit) {
    AppSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.m142_privacy_title),
        glyph = PillGlyph.Shield,
        actions = { AppDialogActions(primary = stringResource(R.string.m142_privacy_done), onPrimary = onDismiss) }
    ) {
        Section(R.string.m142_privacy_read_heading, R.string.m142_privacy_read_body)
        Spacer(Modifier.height(AppTheme.spacing.lg))
        Section(R.string.m142_privacy_leaves_heading, R.string.m142_privacy_leaves_body)
        Spacer(Modifier.height(AppTheme.spacing.lg))
        Section(R.string.m142_privacy_never_heading, R.string.m142_privacy_never_body)
    }
}

@Composable
private fun Section(heading: Int, body: Int) {
    AppText(stringResource(heading), style = AppTheme.typography.bodySmall, color = AppTheme.colors.textPrimary)
    Spacer(Modifier.height(AppTheme.spacing.xs))
    AppText(stringResource(body), style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
}
