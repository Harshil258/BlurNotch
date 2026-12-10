package com.blur.notch.notificationbar.ui.components.live

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.IslandControlAction
import com.blur.notch.notificationbar.ui.components.LiveActivityControlPolicy
import com.blur.notch.notificationbar.ui.components.canRenderIslandControl
import com.blur.notch.notificationbar.ui.island.compact.CompactLiveValuePill
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.expanded.IslandRoundControl
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

internal fun maneuverGlyph(type: String?): PillGlyph = when (type?.lowercase()) {
    "left", "sharp_left", "slight_left", "keep_left" -> PillGlyph.NavigationLeft
    "right", "sharp_right", "slight_right", "keep_right" -> PillGlyph.NavigationRight
    null, "" -> PillGlyph.Maps
    else -> PillGlyph.NavigationStraight
}

internal fun isTurnNow(info: LiveActivityInfo?): Boolean =
    info?.statusBadgeText.equals("NOW", true) || info?.primaryMetric.equals("now", true) ||
        info?.subtitle.orEmpty().contains(Regex("""\bnow\b""", RegexOption.IGNORE_CASE))

@Composable
fun NavigationIslandExpanded(
    info: LiveActivityInfo?,
    title: String = "",
    onControlAction: (IslandControlAction) -> Unit = {},
    isMuted: Boolean = LiveActivityControlPolicy.navigationIsMuted(info),
) {
    val now = isTurnNow(info)
    val accent = if (now) IslandAccent.green else IslandAccent.blue
    val distance = info?.primaryMetric?.ifBlank { null }
    val street = info?.entityName?.ifBlank { null } ?: info?.secondaryText?.ifBlank { null } ?: info?.title?.ifBlank { null } ?: title.ifBlank { "Navigation" }
    val eta = info?.secondaryMetric?.ifBlank { null }?.takeUnless { it.equals(street, true) }
    val canMute = LiveActivityControlPolicy.navigationSourceAction(info, IslandControlAction.NavigationMute) != null &&
        canRenderIslandControl(IslandControlAction.NavigationMute)
    val canExit = LiveActivityControlPolicy.navigationSourceAction(info, IslandControlAction.NavigationExit) != null &&
        canRenderIslandControl(IslandControlAction.NavigationExit)
    val canOpenMaps = !canExit && info?.sourceHasContentIntent == true && info.sourceNotificationId != null &&
        canRenderIslandControl(IslandControlAction.LiveActivityOpen)
    IslandExpandedScaffold(
        title = street,
        subtitle = eta,
        leading = { IslandGlyphTile(maneuverGlyph(info?.maneuverType), accent) },
        trailing = if (distance == null) null else {{ IslandLine(distance, IslandType.value.copy(color = if (now) accent else Color.White)) }},
        actions = if (!canMute && !canExit && !canOpenMaps) null else {{
            if (canMute) IslandRoundControl(
                glyph = if (isMuted) PillGlyph.Mute else PillGlyph.Speaker,
                onClick = { onControlAction(IslandControlAction.NavigationMute) },
                contentDescription = if (isMuted) "Unmute navigation" else "Mute navigation"
            )
            if (canExit) IslandButton(
                "End Route", { onControlAction(IslandControlAction.NavigationExit) }, Modifier.weight(1f), IslandButtonStyle.Destructive
            ) else if (canOpenMaps) IslandButton(
                "Open Maps", { onControlAction(IslandControlAction.LiveActivityOpen) }, Modifier.weight(1f)
            )
        }}
    )
}

@Composable
fun NavigationIslandCompact(info: LiveActivityInfo?, title: String = "") {
    val now = isTurnNow(info)
    val value = info?.primaryMetric?.ifBlank { null }
        ?: info?.secondaryMetric?.removePrefix("Arrive")?.trim()?.ifBlank { null }
        ?: title.ifBlank { null }
    // The filled map glyph reads oversized next to line glyphs; compact always shows a direction arrow.
    CompactLiveValuePill(maneuverGlyph(info?.maneuverType).takeUnless { it == PillGlyph.Maps } ?: PillGlyph.NavigationStraight, if (now) IslandAccent.green else IslandAccent.blue, value)
}
