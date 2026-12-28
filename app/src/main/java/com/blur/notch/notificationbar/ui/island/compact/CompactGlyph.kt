package com.blur.notch.notificationbar.ui.island.compact

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.vector
import com.blur.notch.notificationbar.ui.icons.IslandVector
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.icons.inkBounds
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout

/**
 * The leading icon of a compact island. The source drawings carry different built-in padding, so they are fitted by
 * their ink: every icon's longest side is [ink], centred in the same [IslandLayout.compactGlyph] box an app icon uses.
 */
@Composable
fun CompactGlyph(glyph: PillGlyph, tint: Color, modifier: Modifier = Modifier, ink: Dp = IslandLayout.compactInk) =
    CompactGlyph(glyph.vector, tint, modifier, ink)

@Composable
fun CompactGlyph(vector: IslandVector, tint: Color, modifier: Modifier = Modifier, ink: Dp = IslandLayout.compactInk) {
    val bounds = remember(vector) { vector.inkBounds() }
    Canvas(modifier.size(ink * (IslandLayout.compactGlyph / IslandLayout.compactInk))) {
        val scale = ink.toPx() / maxOf(bounds.width, bounds.height)
        drawIslandVector(
            vector, tint, side = vector.viewport * scale,
            topLeft = Offset(size.width / 2 - bounds.center.x * scale, size.height / 2 - bounds.center.y * scale),
        )
    }
}
