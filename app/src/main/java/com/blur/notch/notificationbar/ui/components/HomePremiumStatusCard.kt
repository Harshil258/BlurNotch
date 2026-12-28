package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.ui.kit.AppIcon
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.data.premium.EntitlementSnapshot
import com.blur.notch.notificationbar.data.premium.EntitlementSource
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.theme.AppTheme

@Composable
fun HomePremiumStatusCard(
    snapshot: EntitlementSnapshot,
    onNavigateToPremium: () -> Unit,
    onOpenRewardDialog: () -> Unit,
    onOpenTrialDialog: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = AppTheme.isDark
    val textPrimary = AppTheme.colors.textPrimary
    val textSecondary = AppTheme.colors.textSecondary

    AppCard(
        modifier = modifier.fillMaxWidth(),
        padding = AppTheme.spacing.lg
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
        ) {
            // Top Row: Icon + Title + Plan Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppTheme.radius.md))
                    .clickable {
                        if (snapshot.source == EntitlementSource.INSTALL_TRIAL) {
                            onOpenTrialDialog()
                        } else {
                            onNavigateToPremium()
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Icon Badge
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (snapshot.isPro) AppTheme.colors.pro.copy(alpha = 0.15f)
                            else AppTheme.colors.accent.copy(alpha = 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AppIcon(
                        glyph = if (snapshot.isPro) PillGlyph.Crown else PillGlyph.Sparkles,
                        tint = if (snapshot.isPro) AppTheme.colors.pro else AppTheme.colors.accent,
                        size = 18.dp
                    )
                }

                Spacer(modifier = Modifier.width(AppTheme.spacing.md))

                // Center Title & Subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                    ) {
                        AppText(
                            text = when (snapshot.source) {
                                EntitlementSource.LIFETIME,
                                EntitlementSource.YEARLY,
                                EntitlementSource.MONTHLY,
                                EntitlementSource.WEEKLY -> "Blur notch notification bar Pro Active"
                                EntitlementSource.INSTALL_TRIAL -> "7-Day Free Trial"
                                EntitlementSource.REWARDED_ACCESS -> "Reward Pass Active"
                                EntitlementSource.FREE -> "Blur notch notification bar Pro"
                            },
                            style = AppTheme.typography.body.copy(fontWeight = FontWeight.SemiBold),
                            color = textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )

                        // Status Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(AppTheme.radius.pill))
                                .background(
                                    when (snapshot.source) {
                                        EntitlementSource.LIFETIME,
                                        EntitlementSource.YEARLY,
                                        EntitlementSource.MONTHLY,
                                        EntitlementSource.WEEKLY -> AppTheme.colors.pro.copy(alpha = 0.15f)
                                        EntitlementSource.INSTALL_TRIAL -> AppTheme.colors.accent.copy(alpha = 0.15f)
                                        EntitlementSource.REWARDED_ACCESS -> AppTheme.colors.success.copy(alpha = 0.15f)
                                        EntitlementSource.FREE -> AppTheme.colors.surfaceVariant
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            AppText(
                                text = when (snapshot.source) {
                                    EntitlementSource.LIFETIME -> "LIFETIME"
                                    EntitlementSource.YEARLY -> "YEARLY"
                                    EntitlementSource.MONTHLY -> "MONTHLY"
                                    EntitlementSource.WEEKLY -> "WEEKLY"
                                    EntitlementSource.INSTALL_TRIAL -> "TRIAL"
                                    EntitlementSource.REWARDED_ACCESS -> "PASS"
                                    EntitlementSource.FREE -> "FREE"
                                },
                                style = AppTheme.typography.caption.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = when (snapshot.source) {
                                    EntitlementSource.LIFETIME,
                                    EntitlementSource.YEARLY,
                                    EntitlementSource.MONTHLY,
                                    EntitlementSource.WEEKLY -> AppTheme.colors.pro
                                    EntitlementSource.INSTALL_TRIAL -> AppTheme.colors.accent
                                    EntitlementSource.REWARDED_ACCESS -> AppTheme.colors.success
                                    EntitlementSource.FREE -> textSecondary
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(AppTheme.spacing.xxs))

                    AppText(
                        text = when (snapshot.source) {
                            EntitlementSource.LIFETIME -> "Permanent Pro access · no ads"
                            EntitlementSource.YEARLY,
                            EntitlementSource.MONTHLY,
                            EntitlementSource.WEEKLY -> "Subscription active · no ads"
                            EntitlementSource.INSTALL_TRIAL -> "${snapshot.remainingDays} days remaining · All Pro features unlocked"
                            EntitlementSource.REWARDED_ACCESS -> "${snapshot.remainingDays} days remaining · Pro features active"
                            EntitlementSource.FREE -> "Style every island, Pro presets, bigger Quick Controls, no ads"
                        },
                        style = AppTheme.typography.caption,
                        color = textSecondary
                    )
                }
            }

            // Action Buttons
            if (snapshot.source != EntitlementSource.LIFETIME &&
                snapshot.source != EntitlementSource.YEARLY &&
                snapshot.source != EntitlementSource.MONTHLY &&
                snapshot.source != EntitlementSource.WEEKLY
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    AppButton(
                        text = "Watch ad",
                        glyph = PillGlyph.Play,
                        style = AppButtonStyle.Secondary,
                        onClick = onOpenRewardDialog,
                        modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        text = if (snapshot.isPro) "Keep Pro" else "Get Pro",
                        glyph = PillGlyph.Crown,
                        style = AppButtonStyle.Primary,
                        onClick = onNavigateToPremium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
