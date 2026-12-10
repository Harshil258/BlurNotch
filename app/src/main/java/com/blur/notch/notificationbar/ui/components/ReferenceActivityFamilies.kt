package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.layout.padding
import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.live.FlightIslandExpanded
import com.blur.notch.notificationbar.ui.island.expanded.IncomingCallControls
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import com.blur.notch.notificationbar.ui.island.kit.IslandProgressBar
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
internal fun TransportReferenceContent(
    info: LiveActivityInfo? = null,
    @Suppress("UNUSED_PARAMETER") onControlAction: (IslandControlAction) -> Unit = {},
    title: String = "",
    subtitle: String = "",
    progressOverride: Float? = null,
) {
    val route = listOfNotNull(info?.secondaryMetric, info?.entityName).filter { it.isNotBlank() }.joinToString(" → ").ifBlank { null }
    val progress = (info?.progress ?: progressOverride)?.coerceIn(0f, 1f)
    val eta = info?.primaryMetric?.takeIf { it.isNotBlank() }
    IslandExpandedScaffold(
        title = info?.title?.takeIf { it.isNotBlank() } ?: title.ifBlank { "Transit" },
        subtitle = listOf(info?.subtitle, info?.secondaryText, subtitle).firstOrNull { !it.isNullOrBlank() },
        leading = { IslandGlyphTile(PillGlyph.TransitTrain, IslandAccent.teal) },
        trailing = if (eta == null) null else ({ IslandLine(eta, IslandType.value.copy(color = IslandAccent.teal)) }),
        body = if (route == null && progress == null) null else ({
            if (route != null) IslandLine(route, IslandType.body)
            if (progress != null) IslandProgressBar(progress, IslandAccent.teal)
        })
    )
}

@Composable
internal fun GroupCallReferenceContent(
    participants: List<ContactInfo>,
    onAccept: () -> Unit = {},
    onDecline: () -> Unit = {},
    canDecline: Boolean = true,
) {
    IslandExpandedScaffold(
        title = participants.joinToString { it.name }.ifBlank { "Group call" },
        subtitle = "Group call · ${participants.size} people",
        leading = {
            Row(horizontalArrangement = Arrangement.spacedBy(-IslandLayout.identityGap)) {
                participants.take(2).forEach { person ->
                    ContactAvatar(name = person.name, avatarUri = person.avatarUri,
                        modifier = Modifier.size(IslandLayout.avatar).border(2.dp, Color.Black, CircleShape))
                }
            }
        },
        trailing = { IncomingCallControls(onAccept, onDecline, canDecline) }
    )
}

@Composable
internal fun TimerImageReferenceContent(timer: String) {
    IslandExpandedScaffold(
        title = "Timer",
        leading = { IslandGlyphTile(PillGlyph.Timer, IslandAccent.orange) },
        // Trailing text, not a control: keep it on the 24 text inset.
        trailing = if (timer.isBlank()) null else ({ IslandLine(timer, IslandType.value.copy(color = IslandAccent.orange), Modifier.padding(end = IslandLayout.textInset - IslandLayout.controlInset)) })
    )
}

@Composable
internal fun FlightTrackerReferenceContent(info: LiveActivityInfo?, progress: Float?, title: String = "", subtitle: String = "") =
    FlightIslandExpanded(info, progress, title, subtitle)
