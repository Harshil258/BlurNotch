package com.blur.notch.notificationbar.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.vector
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.icons.inkBounds

/**
 * Every icon on an app screen. The drawings differ in padding, line width and solid/line style, so each is fitted by
 * its ink inside [size]: solid shapes a little smaller than line shapes (they read heavier), and one line width.
 */
@Composable
fun AppIcon(glyph: PillGlyph, tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier, alpha: Float = 1f) {
    val source = glyph.vector
    val bounds = remember(source) { source.inkBounds() }
    val solid = remember(source) { source.paths.none { it.stroked } }
    val share = when (glyph) {
        PillGlyph.Close, PillGlyph.ChevronLeft, PillGlyph.ChevronRight -> 0.62f
        PillGlyph.Check -> 0.72f
        else -> if (solid) 0.76f else 0.86f
    }
    // Line width follows the icon size, whatever the drawing was authored with.
    val vector = remember(source) {
        val units = LINE_WIDTH / share * maxOf(bounds.width, bounds.height)
        val paths = source.paths.map { if (it.stroked) it.copy(strokeWidth = units) else it }
        // Line art exported as thin filled shapes is outlined once more, to the same weight as the rest.
        source.copy(paths = if (glyph !in ThinDrawings) paths else paths + paths.map { it.copy(stroked = true, strokeWidth = units * 0.45f) })
    }
    Canvas(modifier.size(size)) {
        val scale = this.size.minDimension * share / maxOf(bounds.width, bounds.height)
        drawIslandVector(
            vector, tint, side = vector.viewport * scale,
            topLeft = Offset(center.x - bounds.center.x * scale, center.y - bounds.center.y * scale), alpha = alpha,
        )
    }
}

private val ThinDrawings = setOf(
    PillGlyph.Speaker, PillGlyph.Check, PillGlyph.Link, PillGlyph.PersonalHotspot, PillGlyph.Laptop,
    PillGlyph.Info, PillGlyph.Timer, PillGlyph.FaceCheck,
)

/** Line width as a share of the icon size: about 2 dp on a 20 dp icon. */
private const val LINE_WIDTH = 0.1f
