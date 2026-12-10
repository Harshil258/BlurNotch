package com.blur.notch.notificationbar.ui.components.live

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.island.compact.CompactLiveValuePill
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandBadge
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import com.blur.notch.notificationbar.ui.island.kit.IslandProgressBar
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

private val RouteCodes = Regex("""\b([A-Z]{3})\s*(?:→|->|–|-|to)\s*([A-Z]{3})\b""")

private fun flightAccent(badge: String?, progress: Float?): Color {
    val b = badge.orEmpty().uppercase()
    return when {
        "LANDED" in b || "ARRIVED" in b || (progress != null && progress >= 1f) -> IslandAccent.green
        "DELAY" in b || "CANCEL" in b -> IslandAccent.orange
        else -> IslandAccent.teal
    }
}

@Composable
fun FlightIslandExpanded(
    info: LiveActivityInfo?,
    progressOverride: Float? = null,
    title: String = "",
    subtitle: String = "",
) {
    val progress = (info?.progress ?: progressOverride)?.coerceIn(0f, 1f)
    val badge = info?.statusBadgeText?.ifBlank { null }
    val accent = flightAccent(badge, progress)
    val name = info?.entityName?.ifBlank { null } ?: info?.title?.ifBlank { null } ?: title.ifBlank { "Flight" }
    val route = listOfNotNull(info?.secondaryText, info?.subtitle, info?.title).firstNotNullOfOrNull { RouteCodes.find(it) }
    val sub = listOf(info?.subtitle, info?.secondaryText, subtitle)
        .firstOrNull { !it.isNullOrBlank() && !it.equals(name, true) && (route == null || RouteCodes.find(it) == null) }
    val details = listOfNotNull(info?.primaryMetric?.ifBlank { null }, info?.secondaryMetric?.ifBlank { null })
    IslandExpandedScaffold(
        title = name,
        subtitle = sub,
        titleBadge = if (badge == null) null else {{ IslandBadge(badge, accent) }},
        leading = { IslandGlyphTile(PillGlyph.Airplane, accent) },
        body = if (progress == null && route == null && details.isEmpty()) null else {{
            if (route != null || progress != null) Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)
            ) {
                route?.let { IslandLine(it.groupValues[1], IslandType.value) }
                if (progress != null) IslandProgressBar(progress, accent, Modifier.weight(1f))
                else androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                route?.let { IslandLine(it.groupValues[2], IslandType.value) }
            }
            if (details.isNotEmpty()) IslandLine(details.joinToString(" · "), IslandType.caption)
        }}
    )
}

@Composable
fun FlightIslandCompact(info: LiveActivityInfo?, title: String = "") {
    val badge = info?.statusBadgeText?.ifBlank { null }
    val value = info?.secondaryMetric?.ifBlank { null }?.removeSuffix(" left")
        ?: badge?.lowercase()?.replaceFirstChar(Char::uppercase)
        ?: title.ifBlank { null }
    CompactLiveValuePill(PillGlyph.Airplane, flightAccent(badge, info?.progress), value)
}
