package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource

@Composable
fun RatingDialog(
    onDismiss: () -> Unit,
    onRateClick: (Int) -> Unit
) {
    // No preselection: the rating must be the user's own choice.
    var selectedStars by remember { mutableIntStateOf(0) }

    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_rating_title),
        subtitle = stringResource(R.string.w4m_rating_subtitle),
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4m_rating_rate),
                onPrimary = { onRateClick(selectedStars) },
                primaryEnabled = selectedStars > 0,
                secondary = stringResource(R.string.upsell_not_now),
                onSecondary = onDismiss
            )
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (star in 1..5) {
                val isSelected = star <= selectedStars
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = 0.5f),
                    label = "star_scale"
                )
                val starDescription = pluralStringResource(R.plurals.w4m_rating_stars_cd, star, star)
                Box(
                    modifier = Modifier
                        .size(AppTheme.size.touchTarget + AppTheme.spacing.xs)
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = starDescription
                            selected = star == selectedStars
                        }
                        .clickable(role = Role.Button) { selectedStars = star },
                    contentAlignment = Alignment.Center
                ) {
                    PillIcon(
                        glyph = PillGlyph.Star,
                        tint = if (isSelected) AppTheme.colors.pro else AppTheme.colors.disabled,
                        size = AppTheme.size.touchTarget - AppTheme.spacing.md,
                        modifier = Modifier.scale(scale)
                    )
                }
            }
        }
    }
}
