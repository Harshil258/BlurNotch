package com.blur.notch.notificationbar.ui.island.compact

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout

internal object CompactIconPair {
    val leadingInset = IslandLayout.compactLeadingInset
    val trailingInset = IslandLayout.compactTrailingInset
    val leadingSize = IslandLayout.compactGlyph
    val trailingSize = IslandLayout.compactTrailingGlyph
    // R-29: a PillIcon draws ~75 % of its box, so a glyph box this size reads as the same 22 dp, 7 dp in, as an app icon.
    val glyphBox = IslandLayout.compactGlyph / 0.75f
    val glyphBoxInset = IslandLayout.compactLeadingInset - (glyphBox - IslandLayout.compactGlyph) / 2
    /** D-89: the cap inset that makes a round item of [size] concentric with the capsule end. */
    fun concentricInset(size: Dp): Dp = ((com.blur.notch.notificationbar.ui.components.PillIslandSpec.pillHeight.dp - size) / 2).coerceAtLeast(0.dp)
}

/** D-89: receives the natural leading / trailing wing widths (insets included, px) so the shell can hug them. */
val LocalCompactWingsReporter = staticCompositionLocalOf<((leadingPx: Float, trailingPx: Float) -> Unit)?> { null }

/** Leading wing at the start cap, trailing wing at the end cap; the camera gap between them belongs to the shell. */
@Composable
internal fun CompactPillSlots(
    modifier: Modifier = Modifier,
    startInset: Dp = CompactIconPair.leadingInset,
    endInset: Dp = CompactIconPair.trailingInset,
    leading: @Composable RowScope.() -> Unit,
    trailing: @Composable RowScope.() -> Unit,
) {
    val report = LocalCompactWingsReporter.current
    Layout(
        content = {
            Row(verticalAlignment = Alignment.CenterVertically, content = leading)
            Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
        },
        modifier = modifier.fillMaxSize(),
    ) { measurables, constraints ->
        val start = startInset.roundToPx()
        val end = endInset.roundToPx()
        val h = constraints.maxHeight
        val trailingPlaceable = measurables[1].measure(Constraints(maxHeight = h))
        val leadingNatural = measurables[0].maxIntrinsicWidth(h)
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth
            else start + leadingNatural + trailingPlaceable.width + end
        // An over-long leading wing ellipsizes in its own slot, never under the trailing wing.
        val leadingPlaceable = measurables[0].measure(
            Constraints(maxWidth = (width - start - end - trailingPlaceable.width).coerceAtLeast(0), maxHeight = h)
        )
        report?.invoke((start + leadingNatural).toFloat(), (trailingPlaceable.width + end).toFloat())
        val height = if (constraints.hasBoundedHeight) h else maxOf(leadingPlaceable.height, trailingPlaceable.height)
        layout(width, height) {
            leadingPlaceable.placeRelative(start, (height - leadingPlaceable.height) / 2)
            trailingPlaceable.placeRelative(width - end - trailingPlaceable.width, (height - trailingPlaceable.height) / 2)
        }
    }
}
