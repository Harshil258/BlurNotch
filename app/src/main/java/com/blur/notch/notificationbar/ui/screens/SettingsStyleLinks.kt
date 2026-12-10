package com.blur.notch.notificationbar.ui.screens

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
            title = "Style this island",
            subtitle = "Colour, shape and motion in the Style Studio",
            glyph = PillGlyph.Palette,
            onClick = onClick
        )
    }
}
