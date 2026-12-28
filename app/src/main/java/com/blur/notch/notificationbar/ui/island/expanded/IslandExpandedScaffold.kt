package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.islandInspectableRegion
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp

/**
 * The one expanded layout (D-25): header row [leading · status/title/subtitle · trailing · close],
 * optional body band, optional action row. Height wraps content; insets keep everything off the corner.
 */
@Composable
fun IslandExpandedScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    status: String? = null,
    statusColor: Color = Color.White,
    titleBadge: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    body: (@Composable ColumnScope.() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    val hasEndControl = trailing != null || onClose != null
    // The close circle is drawn smaller than its touch target; let the target overhang so the circle meets the edge.
    val closeOverhang = if (onClose != null) (IslandLayout.touchTarget - IslandLayout.closeVisual) / 2 else 0.dp
    val actionTouchOverhang = ((IslandLayout.touchTarget - IslandLayout.actionHeight) / 2).coerceAtLeast(0.dp)
    Column(
        modifier
            .fillMaxWidth()
            .padding(
                start = if (leading != null) IslandLayout.controlInset else IslandLayout.textInset,
                end = if (hasEndControl) IslandLayout.controlInset else IslandLayout.textInset,
                top = IslandLayout.verticalInset,
                bottom = if (actions != null) (IslandLayout.verticalInset - actionTouchOverhang).coerceAtLeast(0.dp) else IslandLayout.verticalInset
            )
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (leading != null) {
                Box(Modifier.islandInspectableRegion("Leading"), contentAlignment = Alignment.Center) { leading() }
                Spacer(Modifier.width(IslandLayout.identityGap))
            }
            Column(Modifier.weight(1f).islandInspectableRegion("Text"), verticalArrangement = Arrangement.spacedBy(IslandLayout.textGap)) {
                if (status != null) IslandLine(status, IslandType.status.copy(color = statusColor))
                if (titleBadge == null) IslandLine(title, IslandType.title)
                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)) {
                    IslandLine(title, IslandType.title, Modifier.weight(1f, fill = false))
                    titleBadge()
                }
                if (!subtitle.isNullOrBlank()) IslandLine(subtitle, IslandType.subtitle)
            }
            if (trailing != null) {
                Spacer(Modifier.width(IslandLayout.rowGap))
                Row(Modifier.offset(x = if (onClose != null) closeOverhang + 12.dp else 0.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)) { trailing() }
            }
            if (onClose != null) {
                Spacer(Modifier.width(IslandLayout.rowGap))
                IslandCloseButton(onClose, Modifier.offset(x = closeOverhang))
            }
        }
        if (body != null) {
            Spacer(Modifier.height(IslandLayout.blockGap))
            // Body text aligns to the 24 text inset even when the header starts at the 16 control inset.
            Column(
                Modifier.fillMaxWidth().padding(
                    start = if (leading != null) IslandLayout.textInset - IslandLayout.controlInset else 0.dp,
                    end = if (hasEndControl) IslandLayout.textInset - IslandLayout.controlInset else 0.dp
                ),
                verticalArrangement = Arrangement.spacedBy(IslandLayout.rowGap)
            ) { body() }
        }
        if (actions != null) {
            Spacer(Modifier.height((IslandLayout.blockGap - actionTouchOverhang + 2.dp).coerceAtLeast(4.dp)))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(IslandLayout.actionGap)) { actions() }
        }
    }
}

@Composable
fun IslandLine(text: String, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) =
    Text(text, style = style, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier)

@Composable
fun IslandCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) =
    IslandRoundControl(PillGlyph.Close, onClick, stringResource(R.string.w4i_i_close), modifier, size = IslandLayout.closeVisual, glyphSize = IslandLayout.closeVisual * 0.4f)

@Composable
fun IslandRoundControl(
    glyph: PillGlyph,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = IslandLayout.roundControl,
    fill: Color = IslandLayout.controlFill,
    tint: Color = Color.White,
    glyphSize: Dp = size * 0.45f,
) {
    val touch = if (size < IslandLayout.touchTarget) IslandLayout.touchTarget else size
    Box(
        modifier
            .size(touch)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(size).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
            PillIcon(glyph = glyph, tint = tint, size = glyphSize)
        }
    }
}
