package com.blur.notch.notificationbar.ui.island.system

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** D-37 opt-in idle widgets, in rotation order. Stored by [name] in `idle_widgets`. */
enum class IdleWidgetKind(@StringRes val title: Int, @StringRes val subtitle: Int, val glyph: PillGlyph) {
    CLOCK(R.string.idle_widget_clock, R.string.idle_widget_clock_subtitle, PillGlyph.History),
    DATE(R.string.idle_widget_date, R.string.idle_widget_date_subtitle, PillGlyph.Bell),
    ALARM(R.string.idle_widget_alarm, R.string.idle_widget_alarm_subtitle, PillGlyph.Timer),
    NET_SPEED(R.string.idle_widget_net_speed, R.string.idle_widget_net_speed_subtitle, PillGlyph.NavigationStraight),
    UNREAD(R.string.idle_widget_unread, R.string.idle_widget_unread_subtitle, PillGlyph.Chat),
    DND(R.string.idle_widget_dnd, R.string.idle_widget_dnd_subtitle, PillGlyph.Moon),
}

/** [leading] replaces the glyph (calendar weekday); [down] flips the speed arrow; [description] is spoken. */
@Immutable
data class IdleWidgetInfo(
    val kind: IdleWidgetKind,
    val value: String,
    val leading: String? = null,
    val down: Boolean = false,
    val description: String = value,
)

private fun IdleWidgetKind.accent(): Color = when (this) {
    IdleWidgetKind.CLOCK -> Color.White
    IdleWidgetKind.DATE -> IslandAccent.red
    IdleWidgetKind.ALARM -> IslandAccent.orange
    IdleWidgetKind.NET_SPEED -> IslandAccent.teal
    IdleWidgetKind.UNREAD -> IslandAccent.green
    IdleWidgetKind.DND -> IslandAccent.indigo
}

/** Leading glyph (or weekday), trailing value; widgets cross-fade as they take turns. */
@Composable
fun IdleWidgetPill(widget: IdleWidgetInfo?, modifier: Modifier = Modifier) {
    if (widget == null) return
    val reduced = LocalReducedMotion.current
    AnimatedContent(
        targetState = widget,
        modifier = modifier.semantics { contentDescription = widget.description },
        transitionSpec = {
            if (reduced || initialState.kind == targetState.kind) EnterTransition.None togetherWith ExitTransition.None
            else fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(160))
        },
        label = "idle_widget"
    ) { w ->
        val accent = w.kind.accent()
        com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(
            endInset = IslandLayout.compactDigitsTrailingInset,
            leading = {
                if (w.leading != null) Text(w.leading, style = IslandType.compactValue.copy(color = accent), maxLines = 1)
                else PillIcon(w.kind.glyph, tint = accent, size = IslandLayout.compactGlyph,
                    modifier = if (w.down) Modifier.rotate(180f) else Modifier)
            },
            trailing = { com.blur.notch.notificationbar.ui.island.kit.IslandWingText(w.value, IslandType.compactValue.copy(color = Color.White)) }
        )
    }
}
