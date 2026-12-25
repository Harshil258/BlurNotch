package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.foundation.layout.padding
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.blur.notch.notificationbar.data.style.IslandStyleRepository
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.ui.components.LocalIslandStyle
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow

/** Static settings previews render in the user's island style. */
@Composable
internal fun UserIslandStyle(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val sheet by remember { IslandStyleRepository.getInstance(context).effectiveSheet }
        .collectAsState(initial = IslandStyleSheet.Default)
    CompositionLocalProvider(LocalIslandStyle provides sheet, content = content)
}

@Composable
internal fun StyleThisIslandCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppListCard(modifier = modifier) {
        AppNavRow(
            title = stringResource(R.string.w4s_style_this_island),
            subtitle = stringResource(R.string.w4s_colour_shape_and_motion_in_the),
            glyph = PillGlyph.Palette,
            onClick = onClick
        )
    }
}

/** Compact / Expanded switch under a settings preview, the same control as on Live. */
@Composable
internal fun PreviewSizeSwitch(expanded: Boolean, onExpandedChange: (Boolean) -> Unit) {
    AppSegmented(
        options = listOf(stringResource(R.string.live_compact), stringResource(R.string.live_expanded)),
        selectedIndex = if (expanded) 1 else 0,
        onOptionSelected = { onExpandedChange(it == 1) },
        modifier = Modifier.padding(top = AppTheme.spacing.md)
    )
}
