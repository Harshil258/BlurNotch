package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** Read-only document: no action to cancel, so the sheet's close X is its one dismiss (D-91). */
@Composable
fun LegalDocumentDialog(
    title: String,
    paragraphs: List<String>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    }

    AppSheet(
        onDismiss = onDismiss,
        title = title,
        subtitle = "Blur notch notification bar" + (versionName?.let { " · v$it" } ?: ""),
        showClose = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
            paragraphs.forEach { paragraph ->
                AppText(
                    text = paragraph,
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary
                )
            }
        }
    }
}
