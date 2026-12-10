package com.blur.notch.notificationbar.ui.island.compact

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout

internal enum class LandscapeDotStatus { Call, Navigation, Recording }

internal fun landscapeDotStatus(state: IslandDemoState, info: LiveActivityInfo?): LandscapeDotStatus? = when {
    state == IslandDemoState.CallCompact || state == IslandDemoState.CallExpanded ||
        state == IslandDemoState.OngoingCallBanner -> LandscapeDotStatus.Call
    state == IslandDemoState.NavigationCompact || info?.kind == LiveActivityKind.NAVIGATION -> LandscapeDotStatus.Navigation
    state == IslandDemoState.ScreenRecordingCompact || state == IslandDemoState.VoiceMemoCompact ||
        info?.kind == LiveActivityKind.SCREEN_RECORDING || info?.kind == LiveActivityKind.VOICE_MEMO -> LandscapeDotStatus.Recording
    else -> null
}

/** Landscape: the pill collapses to a 28 dp black dot with one status glyph; an unknown status draws a bare dot. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IslandLandscapeDot(
    state: IslandDemoState,
    info: LiveActivityInfo?,
    description: String,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = landscapeDotStatus(state, info)
    val glyphSize = IslandLayout.landscapeDot - IslandLayout.bubbleInset * 3
    Box(
        modifier
            .size(IslandLayout.landscapeDot)
            .clip(CircleShape)
            .background(Color.Black)
            .semantics { contentDescription = description }
            .combinedClickable(onLongClick = onLongPress, onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        when (status) {
            LandscapeDotStatus.Call -> PillIcon(PillGlyph.Phone, IslandAccent.green, glyphSize)
            LandscapeDotStatus.Navigation -> PillIcon(PillGlyph.Maps, IslandAccent.blue, glyphSize)
            LandscapeDotStatus.Recording -> Box(Modifier.size(glyphSize / 2).clip(CircleShape).background(IslandAccent.red))
            null -> Unit
        }
    }
}
