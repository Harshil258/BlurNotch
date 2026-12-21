package com.blur.notch.notificationbar.ui.island.compact

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PackageIcon
import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.island.kit.IslandBadge
import com.blur.notch.notificationbar.ui.island.model.CompactNotificationModel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal fun stackCountLabel(count: Int): String = if (count > 99) "99+" else count.coerceAtLeast(1).toString()

@Composable
fun CompactNotificationPill(
    model: CompactNotificationModel,
    modifier: Modifier = Modifier,
    isStacked: Boolean = false
) {
    CompactPillSlots(modifier, leading = {
        if (model.packageName.isNotBlank()) {
            PackageIcon(
                packageName = model.packageName,
                modifier = Modifier
                    .size(CompactIconPair.leadingSize)
                    .clip(CircleShape),
                contentDescription = stringResource(R.string.w4i_i_app_icon, model.appName.ifBlank { stringResource(R.string.w4i_i_notification) })
            )
        } else {
            Box(
                modifier = Modifier
                    .size(CompactIconPair.leadingSize)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF007AFF))
                    .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(12.dp)) {
                    drawIslandVector(
                        vector = FigmaExactGlyphCatalog.Chat,
                        tint = Color.White
                    )
                }
            }
        }
    }, trailing = {
        if (isStacked || model.count > 1) {
            IslandBadge(stackCountLabel(model.count), Color.White)
        } else {
            Box(
                modifier = Modifier
                    .size(CompactIconPair.trailingSize)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(10.dp)) {
                    drawIslandVector(
                        vector = FigmaExactGlyphCatalog.Bell,
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    })
}
