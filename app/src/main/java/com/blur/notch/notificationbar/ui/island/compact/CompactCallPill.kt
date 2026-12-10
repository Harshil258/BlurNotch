package com.blur.notch.notificationbar.ui.island.compact

import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.expanded.IslandRoundControl
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun CompactDialingCallPill(onEndCall: () -> Unit) {
    CompactPillSlots(
        startInset = 0.dp,
        leading = {
            IslandRoundControl(
                glyph = PillGlyph.EndCall,
                onClick = onEndCall,
                contentDescription = "End call",
                modifier = Modifier.width(CompactIconPair.leadingSize + CompactIconPair.leadingInset * 2),
                size = CompactIconPair.leadingSize,
                fill = IslandReferenceTokens.CallDeclineRed,
            )
        },
        trailing = {
            IslandLine("Calling…", IslandType.status.copy(color = IslandReferenceTokens.CallAcceptGreen))
        },
    )
}
