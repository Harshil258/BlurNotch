package com.blur.notch.notificationbar.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** Skeleton rows for an app list while installed apps load (shared by Hide in apps, Blocked apps, gesture app picker). */
@Composable
fun AppRowPlaceholders(count: Int = 6) {
    val tone = AppTheme.colors.surfaceVariant
    repeat(count) { index ->
        if (index > 0) AppRowDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(AppTheme.radius.sm)).background(tone))
            Spacer(Modifier.width(AppTheme.spacing.md))
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth(0.5f).height(AppTheme.spacing.md).clip(RoundedCornerShape(AppTheme.radius.xs)).background(tone))
                Spacer(Modifier.height(AppTheme.spacing.xs))
                Box(Modifier.fillMaxWidth(0.7f).height(AppTheme.spacing.sm).clip(RoundedCornerShape(AppTheme.radius.xs)).background(tone))
            }
        }
    }
}
