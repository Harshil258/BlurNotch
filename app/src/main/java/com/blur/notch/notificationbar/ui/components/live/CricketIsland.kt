package com.blur.notch.notificationbar.ui.components.live

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.ui.island.compact.CompactSportsPill
import com.blur.notch.notificationbar.ui.island.expanded.LiveScoreboardCard
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import androidx.compose.runtime.Composable

@Composable
fun CricketIslandCompact(info: LiveActivityInfo?, title: String = "") = CompactSportsPill(info, fallbackTitle = title)

@Composable
fun CricketIslandExpanded(
    info: LiveActivityInfo?,
    title: String = "",
    onControlAction: (IslandControlAction) -> Unit = {},
) = LiveScoreboardCard(info, IslandAccent.teal, fallbackTitle = title, onControlAction = onControlAction)
