package com.blur.notch.notificationbar.ui.island.compact

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.expanded.parseScoreline
import com.blur.notch.notificationbar.ui.island.expanded.teamAbbreviation
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

private val CrestSize = 26.dp

/** Compact score for football, basketball and cricket: [abbr score] … [score abbr]; falls back to the title, never demo teams. */
@Composable
fun CompactSportsPill(
    info: LiveActivityInfo?,
    modifier: Modifier = Modifier,
    fallbackTitle: String = "",
) {
    val line = parseScoreline(info, fallbackTitle)
    if (line.leftScore == null && line.rightScore == null) {
        // A centred label would sit under the camera; it takes the trailing wing like every live value.
        val label = info?.title?.ifBlank { null } ?: fallbackTitle
        CompactLiveValuePill(com.blur.notch.notificationbar.ui.components.PillGlyph.Star,
            com.blur.notch.notificationbar.ui.island.kit.IslandAccent.yellow, label, modifier)
        return
    }
    // Crests stay concentric with the capsule ends.
    val crestInset = (com.blur.notch.notificationbar.ui.components.PillIslandSpec.pillHeight.dp - CrestSize) / 2
    CompactPillSlots(modifier, startInset = crestInset, endInset = crestInset, leading = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(IslandLayout.textGap * 2)) {
            line.leftName?.let { Crest(it) }
            line.leftScore?.let { IslandLine(it, IslandType.value) }
        }
    }, trailing = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(IslandLayout.textGap * 2)) {
            line.rightScore?.let { IslandLine(it, IslandType.value) }
            line.rightName?.let { Crest(it) }
        }
    })
}

@Composable
private fun Crest(name: String) {
    Box(Modifier.size(CrestSize).clip(CircleShape).background(IslandLayout.controlFill), contentAlignment = Alignment.Center) {
        IslandLine(teamAbbreviation(name), IslandType.badge)
    }
}
