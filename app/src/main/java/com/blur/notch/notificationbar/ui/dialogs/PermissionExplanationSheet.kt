package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.screens.PermissionItemData
import com.blur.notch.notificationbar.ui.theme.AppTheme

/**
 * Play "prominent disclosure": shown in-app before every system permission prompt, says what is
 * accessed and how it is used, and only continues on an explicit "Agree" (D-75).
 */
@Composable
fun PermissionExplanationSheet(
    permission: PermissionItemData,
    onDismiss: () -> Unit,
    onGrantClick: () -> Unit
) {
    AppSheet(
        onDismiss = onDismiss,
        title = permission.disclosureTitle,
        subtitle = if (permission.isRequired) "Required" else "Optional",
        glyph = permission.glyph,
        actions = {
            AppDialogActions(
                primary = if (permission.isGranted) "Open settings" else "Agree and allow",
                onPrimary = onGrantClick,
                secondary = "Not now",
                onSecondary = onDismiss
            )
        }
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
        ) {
            AppText(permission.why, style = AppTheme.typography.body, color = AppTheme.colors.textPrimary)

            if (permission.accesses.isNotEmpty()) {
                Heading("What Blur Notch can access")
                AppListCard {
                    Column(
                        Modifier.padding(AppTheme.layout.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                    ) {
                        permission.accesses.forEach { Bullet(it) }
                    }
                }
            }

            Heading("How it's used")
            AppText(permission.privacyDetail, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)

            if (permission.id == "accessibility") {
                AppText(
                    "In the next screen, open Installed apps › Blur Notch and turn it on. Leave the accessibility shortcut off.",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textTertiary
                )
            }
            AppText(
                "You can turn this off anytime in your phone's Settings.",
                style = AppTheme.typography.caption,
                color = AppTheme.colors.textTertiary
            )
        }
    }
}

@Composable
private fun Heading(text: String) {
    AppText(text, style = AppTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
}

@Composable
private fun Bullet(text: String) {
    Row {
        PillIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.textSecondary, size = 14.dp, modifier = Modifier.padding(top = 3.dp))
        Spacer(Modifier.width(AppTheme.spacing.sm))
        AppText(text, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
    }
}
