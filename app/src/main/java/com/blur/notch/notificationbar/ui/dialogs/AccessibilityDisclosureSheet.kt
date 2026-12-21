package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes

private data class AccessibilityUse(val glyph: PillGlyph, @StringRes val title: Int, @StringRes val detail: Int)

private val accessibilityUses = listOf(
    AccessibilityUse(
        PillGlyph.Notch,
        R.string.w4m_a11y_use1_title,
        R.string.w4m_a11y_use1_detail
    ),
    AccessibilityUse(
        PillGlyph.Expand,
        R.string.w4m_a11y_use2_title,
        R.string.w4m_a11y_use2_detail
    ),
    AccessibilityUse(
        PillGlyph.Sparkles,
        R.string.w4m_a11y_use3_title,
        R.string.w4m_a11y_use3_detail
    )
)

private val accessibilityData = listOf(
    R.string.w4m_a11y_data1,
    R.string.w4m_a11y_data2
)

private val accessibilityNever = listOf(
    R.string.w4m_a11y_never1,
    R.string.w4m_a11y_never2,
    R.string.w4m_a11y_never3,
    R.string.w4m_a11y_never4
)

/**
 * Play prominent disclosure for the AccessibilityService API (D-84). Every path to the system
 * Accessibility settings must pass through this sheet and its explicit "Agree".
 */
@Composable
fun AccessibilityDisclosureSheet(
    isGranted: Boolean,
    onDismiss: () -> Unit,
    onAgree: () -> Unit
) {
    AppSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_a11y_title),
        subtitle = stringResource(R.string.w4m_a11y_subtitle),
        glyph = PillGlyph.Notch,
        actions = {
            AppDialogActions(
                primary = if (isGranted) stringResource(R.string.w4m_dlg_open_settings) else stringResource(R.string.w4m_dlg_agree),
                onPrimary = onAgree,
                secondary = stringResource(R.string.upsell_not_now),
                onSecondary = onDismiss
            )
        }
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
        ) {
            AppText(
                stringResource(R.string.w4m_a11y_intro),
                style = AppTheme.typography.body,
                color = AppTheme.colors.textPrimary
            )

            Heading(stringResource(R.string.w4m_a11y_h_why))
            AppListCard {
                accessibilityUses.forEachIndexed { index, use ->
                    if (index > 0) AppRowDivider()
                    UseRow(use)
                }
            }

            Heading(stringResource(R.string.w4m_a11y_h_data))
            BulletCard(accessibilityData, PillGlyph.Check, AppTheme.colors.textSecondary)

            Heading(stringResource(R.string.w4m_a11y_h_never))
            BulletCard(accessibilityNever, PillGlyph.Close, AppTheme.colors.error)

            Heading(stringResource(R.string.w4m_a11y_h_shared))
            Body(
                stringResource(R.string.w4m_a11y_shared_body)
            )

            Heading(stringResource(R.string.w4m_a11y_h_choice))
            Body(
                stringResource(R.string.w4m_a11y_choice_body)
            )
        }
    }
}

@Composable
private fun UseRow(use: AccessibilityUse) {
    Row(Modifier.fillMaxWidth().padding(AppTheme.layout.cardPadding)) {
        PillIcon(glyph = use.glyph, tint = AppTheme.colors.accent, size = AppTheme.size.iconSmall)
        Spacer(Modifier.width(AppTheme.spacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
            AppText(stringResource(use.title), style = AppTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
            AppText(stringResource(use.detail), style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun BulletCard(items: List<Int>, glyph: PillGlyph, tint: Color) {
    AppListCard {
        Column(
            Modifier.fillMaxWidth().padding(AppTheme.layout.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            items.forEach { item ->
                Row {
                    PillIcon(glyph = glyph, tint = tint, size = AppTheme.size.iconSmall)
                    Spacer(Modifier.width(AppTheme.spacing.sm))
                    AppText(stringResource(item), style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    AppText(text, style = AppTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
}

@Composable
private fun Body(text: String) {
    AppText(text, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
}
