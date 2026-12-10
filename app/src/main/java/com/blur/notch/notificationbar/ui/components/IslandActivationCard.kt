package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.model.IslandActivationSnapshot
import com.blur.notch.notificationbar.data.model.IslandActivationStatus
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppSwitch
import com.blur.notch.notificationbar.ui.theme.AppTheme

/**
 * Prominent, compact Island Activation Card placed in the initial viewport of the Home screen.
 * Accurately displays real system readiness, service connection, and provides the primary contextual action.
 */
@Composable
fun IslandActivationCard(
    snapshot: IslandActivationSnapshot,
    onPrimaryAction: () -> Unit,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (snapshot.badgeType) {
        IslandActivationSnapshot.BadgeType.SUCCESS -> AppTheme.colors.success
        IslandActivationSnapshot.BadgeType.WARNING -> AppTheme.colors.warning
        IslandActivationSnapshot.BadgeType.ERROR -> AppTheme.colors.error
        IslandActivationSnapshot.BadgeType.NEUTRAL -> AppTheme.colors.textSecondary
    }

    val glyph = when (snapshot.status) {
        IslandActivationStatus.RUNNING -> PillGlyph.Power
        IslandActivationStatus.READY_OFF -> PillGlyph.Power
        IslandActivationStatus.SERVICE_PAUSED -> PillGlyph.Reset
        IslandActivationStatus.SETUP_REQUIRED,
        IslandActivationStatus.PERMISSION_NEEDED -> PillGlyph.Shield
        IslandActivationStatus.STARTING -> PillGlyph.Reset
        IslandActivationStatus.ERROR -> PillGlyph.Info
    }

    AppCard(
        modifier = modifier.fillMaxWidth()
    ) {
        if (snapshot.canToggleDirectly) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppGlyphBadge(
                    glyph = glyph,
                    tint = badgeColor,
                    size = 36.dp
                )
                Spacer(modifier = Modifier.size(AppTheme.spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
                    ) {
                        AppText(
                            text = snapshot.title,
                            style = AppTheme.typography.body,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.colors.textPrimary
                        )
                        AppStatusPill(
                            text = snapshot.badgeLabel,
                            color = badgeColor
                        )
                    }
                    Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                    AppText(
                        text = snapshot.subtitle,
                        style = AppTheme.typography.caption,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.size(AppTheme.spacing.sm))
                AppSwitch(
                    checked = snapshot.isRunning,
                    onCheckedChange = onToggle
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppGlyphBadge(
                        glyph = glyph,
                        tint = badgeColor,
                        size = 36.dp
                    )
                    Spacer(modifier = Modifier.size(AppTheme.spacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = snapshot.title,
                            style = AppTheme.typography.body,
                            fontWeight = FontWeight.SemiBold,
                            color = AppTheme.colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))
                        AppText(
                            text = snapshot.subtitle,
                            style = AppTheme.typography.caption,
                            color = AppTheme.colors.textSecondary,
                            maxLines = 2
                        )
                    }
                    AppStatusPill(
                        text = snapshot.badgeLabel,
                        color = badgeColor
                    )
                }
                Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                AppButton(
                    text = snapshot.primaryActionText,
                    onClick = onPrimaryAction,
                    glyph = glyph,
                    style = AppButtonStyle.Primary,
                    fillMaxWidth = true
                )
            }
        }
    }
}
