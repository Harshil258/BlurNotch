package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.release.AnalyticsEvent
import com.blur.notch.notificationbar.data.release.AppAnalytics
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** Small, explicit upgrade affordance shown only beside a loaded ad surface. */
@Composable
fun RemoveAdsInlineCta(
    placement: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                AppAnalytics.track(
                    AnalyticsEvent("remove_ads_cta_tapped", mapOf("placement" to placement))
                )
                onClick()
            }
            .padding(horizontal = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)
    ) {
        PillIcon(
            glyph = PillGlyph.Crown,
            tint = AppTheme.colors.pro,
            size = 15.dp
        )
        AppText(
            text = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.remove_ads_link),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textSecondary
        )
    }
}
