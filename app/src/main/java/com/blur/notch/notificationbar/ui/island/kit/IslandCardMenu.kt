package com.blur.notch.notificationbar.ui.island.kit

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.PillIslandSpec
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The item a long-pressed expanded card represents: a notification or a live activity. */
@Immutable
data class IslandCardMenuTarget(val itemId: String, val packageName: String?, val appName: String?)

/** #10 open card menu; process-wide so the service's back key and outside tap can close it first. */
object IslandCardMenuState {
    private val _target = MutableStateFlow<IslandCardMenuTarget?>(null)
    val target: StateFlow<IslandCardMenuTarget?> = _target.asStateFlow()

    fun open(target: IslandCardMenuTarget) {
        _target.value = target
    }

    /** True when a menu was open; callers then consume the back / outside tap. */
    fun dismiss(): Boolean = _target.value != null && run { _target.value = null; true }
}

private const val IdleDismissMs = 4_000L

/** Inline action sheet that replaces the card body; the card re-measures to fit it. */
@Composable
fun IslandCardMenu(
    target: IslandCardMenuTarget,
    onHideItem: (String) -> Unit,
    onMuteApp: (String) -> Unit,
    onOpenIslandSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var touches by remember { mutableIntStateOf(0) }
    LaunchedEffect(target, touches) {
        kotlinx.coroutines.delay(IdleDismissMs)
        IslandCardMenuState.dismiss()
    }
    fun choose(action: () -> Unit) {
        IslandCardMenuState.dismiss()
        action()
    }
    val sheetShape = RoundedCornerShape(PillIslandSpec.expandedRadius.dp - IslandLayout.controlInset)
    Box(
        modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touches++
                }
            }
            // A tap beside the sheet closes it without reaching the island's own tap.
            .clickable(remember { MutableInteractionSource() }, indication = null) { IslandCardMenuState.dismiss() }
            .padding(horizontal = IslandLayout.controlInset, vertical = IslandLayout.verticalInset)
    ) {
        Column(Modifier.fillMaxWidth().clip(sheetShape).background(IslandLayout.controlFill)) {
            MenuRow(PillGlyph.Close, stringResource(R.string.w4i_i_hide_this)) { choose { onHideItem(target.itemId) } }
            val pkg = target.packageName
            if (pkg != null) {
                MenuDivider()
                MenuRow(PillGlyph.BellSlash, stringResource(R.string.w4i_i_dont_show_app, target.appName?.ifBlank { null } ?: stringResource(R.string.w4i_i_this_app))) { choose { onMuteApp(pkg) } }
            }
            MenuDivider()
            MenuRow(PillGlyph.Settings, stringResource(R.string.w4i_i_island_settings)) { choose(onOpenIslandSettings) }
        }
    }
}

@Composable
private fun MenuRow(glyph: PillGlyph, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(IslandLayout.touchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = IslandLayout.controlInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IslandLayout.identityGap)
    ) {
        PillIcon(glyph = glyph, tint = Color.White, size = IslandLayout.compactTrailingGlyph)
        Text(label, style = IslandType.menuRow, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MenuDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = IslandLayout.controlInset + IslandLayout.compactTrailingGlyph + IslandLayout.identityGap)
            .height(IslandLayout.hairline)
            .background(Color.White.copy(alpha = 0.1f))
    )
}
