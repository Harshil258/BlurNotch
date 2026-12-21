package com.blur.notch.notificationbar.ui.screens.style

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppIconButton
import com.blur.notch.notificationbar.ui.kit.AppSlider
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppSwitch
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.Tone

/** Where a field's value comes from: [inherited] = no value in the edited layer, [overridden] = resettable. */
internal data class FieldSource(val inherited: Boolean, val overridden: Boolean, val inheritedLabel: String)

// AppSlider has no release callback; the parent watches the gesture without consuming it.
internal fun Modifier.onGestureEnd(onEnd: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
        } while (event.changes.any { it.pressed })
        onEnd()
    }
}

@Composable
internal fun ProBadge(modifier: Modifier = Modifier) {
    AppStatusPill(text = stringResource(R.string.pro_mark), tone = Tone.Pro, showDot = false, modifier = modifier)
}

@Composable
internal fun FieldHeader(
    title: String,
    source: FieldSource,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    pro: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = AppTheme.size.touchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
    ) {
        AppText(
            text = title,
            style = AppTheme.typography.body,
            color = AppTheme.colors.textPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (pro) ProBadge()
        if (source.inherited) AppStatusPill(text = source.inheritedLabel, tone = Tone.Neutral, showDot = false)
        Spacer(Modifier.weight(1f))
        if (value != null) {
            AppText(
                text = value,
                style = AppTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = AppTheme.colors.textSecondary,
                maxLines = 1,
            )
        }
        if (source.overridden) {
            AppIconButton(
                glyph = PillGlyph.Reset,
                onClick = onReset,
                contentDescription = stringResource(R.string.w4h_reset_fmt, title),
                iconSize = AppTheme.size.iconSmall,
                filled = false,
            )
        }
        trailing?.invoke()
    }
}

@Composable
internal fun StyleSliderField(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    source: FieldSource,
    onChange: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    onReset: () -> Unit,
    format: (Float) -> String,
    modifier: Modifier = Modifier,
    pro: Boolean = false,
) {
    val latest by rememberUpdatedState(value)
    Column(modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.xs)) {
        FieldHeader(title = title, source = source, onReset = onReset, value = format(value), pro = pro)
        AppSlider(
            title = title,
            value = value,
            valueRange = range,
            onValueChange = onChange,
            valueFormatter = format,
            showHeader = false,
            modifier = Modifier.onGestureEnd { onCommit(latest) },
        )
    }
}

@Composable
internal fun StyleToggleField(
    title: String,
    checked: Boolean,
    source: FieldSource,
    onCheckedChange: (Boolean) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    pro: Boolean = false,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppTheme.radius.md))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = AppTheme.spacing.xs)
    ) {
        FieldHeader(
            title = title,
            source = source,
            onReset = onReset,
            pro = pro,
            trailing = { AppSwitch(checked = checked, onCheckedChange = null) },
        )
        if (subtitle != null) {
            AppText(text = subtitle, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
    }
}

internal data class ChoiceOption<T>(val value: T, val label: String, val pro: Boolean = false)

@Composable
internal fun <T> StyleChoiceField(
    title: String,
    options: List<ChoiceOption<T>>,
    selected: T,
    source: FieldSource,
    onSelect: (T) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.xs)) {
        FieldHeader(title = title, source = source, onReset = onReset)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
        ) {
            options.forEach { option ->
                StyleChip(
                    label = option.label,
                    selected = option.value == selected,
                    pro = option.pro,
                    onClick = { onSelect(option.value) },
                )
            }
        }
    }
}

@Composable
internal fun StyleChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, pro: Boolean = false) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = AppTheme.island.minimumActionTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(AppTheme.size.chip)
                .clip(CircleShape)
                .background(if (selected) colors.accentSoft else colors.surfaceVariant)
                .then(if (selected) Modifier.border(AppTheme.stroke.focus, colors.accent, CircleShape) else Modifier)
                .padding(horizontal = AppTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = label,
                style = AppTheme.typography.bodySmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.accent else colors.textPrimary,
                maxLines = 1,
            )
            if (pro) {
                Spacer(Modifier.width(AppTheme.spacing.xs))
                Box(Modifier.size(AppTheme.spacing.sm - AppTheme.spacing.xxs).clip(CircleShape).background(colors.pro))
            }
        }
    }
}
