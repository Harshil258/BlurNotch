package com.blur.notch.notificationbar.ui.island.system

import com.blur.notch.notificationbar.data.liveactivity.NotificationLiveActivityMapper
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.TransferProgressCard
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate

fun isTransferStyle(style: String?): Boolean = style == NotificationLiveActivityMapper.TRANSFER_UPLOAD ||
    style == NotificationLiveActivityMapper.TRANSFER_BACKUP || style == NotificationLiveActivityMapper.TRANSFER_INSTALL

@Composable
fun TransferProgressExpanded(
    info: LiveActivityInfo?,
    modifier: Modifier = Modifier,
    onSourceAction: ((String, String) -> Unit)? = null,
) {
    if (info == null) return
    TransferProgressCard(info.title, info.subtitle, info.progress, info, onSourceAction, modifier) {
        when (info.sourceStyle) {
            NotificationLiveActivityMapper.TRANSFER_BACKUP -> IslandGlyphTile(PillGlyph.Rotate, IslandAccent.teal)
            NotificationLiveActivityMapper.TRANSFER_INSTALL ->
                IslandGlyphTile(PillGlyph.NavigationStraight, IslandAccent.green, Modifier.rotate(180f))
            else -> IslandGlyphTile(PillGlyph.NavigationStraight, IslandAccent.blue)
        }
    }
}
