package com.blur.notch.notificationbar.ui.kit

import androidx.compose.foundation.selection.toggleable
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AppSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    enabled: Boolean = true
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(AppTheme.radius.md))
            .background(colors.surfaceVariant)
            .padding(horizontal = AppTheme.spacing.md)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        verticalAlignment = Alignment.CenterVertically
    ) {
        PillIcon(glyph = PillGlyph.Search, tint = colors.textSecondary, size = 16.dp)
        Spacer(Modifier.width(AppTheme.spacing.sm))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                AppText(placeholder, style = AppTheme.typography.body, color = colors.textSecondary, maxLines = 1)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                enabled = enabled,
                textStyle = AppTheme.typography.body.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(role = Role.Button, onClickLabel = androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.live_clear)) { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                PillIcon(glyph = PillGlyph.Close, tint = colors.textSecondary, size = 14.dp)
            }
        }
    }
}

/** Installed-app row: real app icon, name, package, trailing switch. Use inside [AppListCard]. */
@Composable
fun AppInstalledAppRow(
    name: String,
    packageName: String,
    icon: ImageBitmap?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(bitmap = icon, contentDescription = null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(AppTheme.radius.sm)))
        } else {
            AppGlyphBadge(glyph = PillGlyph.Sparkles, tint = AppTheme.colors.textSecondary)
        }
        Spacer(Modifier.width(AppTheme.spacing.md))
        Column(Modifier.weight(1f)) {
            AppText(name, style = AppTheme.typography.body, fontWeight = FontWeight.Medium, maxLines = 1)
            AppText(packageName, style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary, maxLines = 1)
        }
        AppSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
