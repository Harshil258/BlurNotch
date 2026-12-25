package com.blur.notch.notificationbar.ui.kit

import androidx.compose.ui.semantics.selected
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.islandInspectableRegion
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.Tone

@Composable
fun AppSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val trackWidth = 51.dp
    val thumbSize = 27.dp
    val thumbPadding = 2.dp
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackWidth - thumbSize - thumbPadding * 2 else 0.dp,
        animationSpec = AppMotion.toggleSpring(),
        label = "switch_thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) AppTheme.colors.accent else AppTheme.colors.controlTrack,
        label = "switch_track"
    )
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.38f)
            .size(width = trackWidth, height = 31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .then(
                if (onCheckedChange == null) Modifier
                else Modifier.toggleable(
                    value = checked,
                    role = Role.Switch,
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onValueChange = onCheckedChange
                )
            )
            .padding(thumbPadding),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) AppTheme.colors.onAccent else AppTheme.colors.controlThumb),
            contentAlignment = Alignment.Center
        ) {
            // The state also reads without colour.
            if (checked) PillIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.accent, size = 16.dp)
        }
    }
}

enum class AppButtonStyle { Primary, Secondary, Plain, Destructive, DestructiveTonal, Pro }

enum class AppButtonSize { Large, Medium, Small, Dialog }

/** The only button. Primary and Pro share shape and size; Pro only adds the sparkle mark. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.Primary,
    glyph: PillGlyph? = null,
    enabled: Boolean = true,
    fillMaxWidth: Boolean = true,
    size: AppButtonSize = if (fillMaxWidth) AppButtonSize.Large else AppButtonSize.Medium,
    loading: Boolean = false
) {
    val colors = AppTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) 0.97f else 1f,
        animationSpec = AppMotion.pressSpring(),
        label = "button_scale"
    )
    val (container, content) = when (style) {
        AppButtonStyle.Primary, AppButtonStyle.Pro -> colors.accent to colors.onAccent
        AppButtonStyle.Destructive -> colors.error to Color.White
        AppButtonStyle.DestructiveTonal -> colors.error.copy(alpha = 0.14f) to colors.error
        AppButtonStyle.Secondary -> colors.surfaceVariant to colors.textPrimary
        AppButtonStyle.Plain -> Color.Transparent to colors.accent
    }
    val height = when (size) {
        AppButtonSize.Large -> AppTheme.size.buttonLarge
        AppButtonSize.Medium -> AppTheme.size.buttonMedium
        AppButtonSize.Small -> AppTheme.size.buttonSmall
        AppButtonSize.Dialog -> AppTheme.size.buttonDialog
    }
    val small = size == AppButtonSize.Small
    val textStyle = if (small) AppTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold) else AppTheme.typography.button
    val shape = CircleShape
    val pressOverlay = if (style == AppButtonStyle.Plain) colors.accentSoft else content.copy(alpha = 0.12f)

    Box(
        modifier = modifier.islandInspectableRegion("Action")
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier.wrapContentWidth())
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.38f)
            .heightIn(min = height)
            .clip(shape)
            .background(container)
            .then(if (pressed) Modifier.background(pressOverlay) else Modifier)
            .clickable(
                enabled = enabled && !loading,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = appButtonContentPadding(size), vertical = AppTheme.spacing.xs),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = content, strokeWidth = 2.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val lead = glyph ?: if (style == AppButtonStyle.Pro) PillGlyph.Sparkles else null
                if (lead != null) {
                    PillIcon(glyph = lead, tint = content, size = AppTheme.size.iconSmall)
                    Spacer(modifier = Modifier.size(AppTheme.spacing.sm))
                }
                AppText(text = text, style = textStyle, color = content, maxLines = if (size == AppButtonSize.Dialog) 1 else 2, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun appButtonContentPadding(size: AppButtonSize): Dp = when (size) {
    AppButtonSize.Small -> AppTheme.spacing.md
    AppButtonSize.Dialog -> AppTheme.spacing.lg
    else -> AppTheme.spacing.xl
}

/** Inline accent text action: Skip, Restore, Terms. */
@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color? = null,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val base = color ?: AppTheme.colors.accent
    Box(
        modifier = modifier
            .heightIn(min = AppTheme.size.touchTarget)
            .clip(RoundedCornerShape(AppTheme.radius.sm))
            .clickable(enabled = enabled, role = Role.Button, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.sm),
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = text,
            style = AppTheme.typography.button,
            color = base.copy(alpha = base.alpha * if (!enabled) 0.38f else if (pressed) 0.55f else 1f),
            maxLines = 1
        )
    }
}

/** Horizontally scrollable filter tabs; same look as [AppChip]. */
@Composable
fun AppScrollableTabs(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in options.indices) {
            scrollState.animateScrollTo((selectedIndex * 280 - 180).coerceAtLeast(0))
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(vertical = AppTheme.spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            AppChip(label = option, selected = index == selectedIndex, onClick = { onOptionSelected(index) })
        }
    }
}

/** Segmented control with a sliding thumb. More than 4 options fall back to [AppScrollableTabs]. */
@Composable
fun AppSegmented(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (options.size > 4) {
        AppScrollableTabs(options, selectedIndex, onOptionSelected, modifier)
        return
    }
    val isDark = AppTheme.isDark
    val thumbShape = RoundedCornerShape(AppTheme.radius.sm - 2.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(AppTheme.size.segmented)
            .clip(RoundedCornerShape(AppTheme.radius.sm))
            .background(AppTheme.colors.surfaceVariant)
            .padding(2.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex.coerceIn(0, count - 1),
            animationSpec = AppMotion.toggleSpring(),
            label = "segment_indicator"
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .then(if (isDark) Modifier else Modifier.shadow(2.dp, thumbShape, clip = false))
                .clip(thumbShape)
                .background(if (isDark) AppTheme.colors.fillPressed else AppTheme.colors.surface)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onOptionSelected(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AppText(
                        text = option,
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textPrimary,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Labelled slider with a live readout, draggable and tappable. */
@Composable
fun AppSlider(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueFormatter: (Float) -> String = { it.toInt().toString() },
    enabled: Boolean = true,
    trailingLabel: String? = null,
    onLockedInteraction: (() -> Unit)? = null,
    showHeader: Boolean = true
) {
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it != 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    // A range that crosses zero fills from zero, so "0" reads as the middle and not as half full.
    val origin = if (valueRange.start < 0f && valueRange.endInclusive > 0f) -valueRange.start / span else 0f
    val thumb = 24.dp

    fun emitFromX(x: Float) {
        if (!enabled) {
            onLockedInteraction?.invoke()
            return
        }
        if (trackWidthPx <= 0f) return
        onValueChange(valueRange.start + (x / trackWidthPx).coerceIn(0f, 1f) * span)
    }
    // The gesture block starts once; it must reach the current callback and lock state, not the first ones.
    val emit by androidx.compose.runtime.rememberUpdatedState<(Float) -> Unit> { emitFromX(it) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
        if (showHeader) Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppText(text = title, style = AppTheme.typography.body, color = AppTheme.colors.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailingLabel != null) {
                    AppStatusPill(
                        text = trailingLabel,
                        tone = Tone.Pro,
                        showDot = false,
                        modifier = Modifier.padding(end = AppTheme.spacing.sm)
                    )
                }
                AppText(
                    text = valueFormatter(value),
                    style = AppTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.colors.textSecondary
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppTheme.size.touchTarget)
                .alpha(if (enabled) 1f else 0.38f)
                .semantics {
                    contentDescription = title
                    stateDescription = valueFormatter(value)
                    progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange), valueRange)
                    if (enabled) setProgress { target ->
                        onValueChange(target.coerceIn(valueRange))
                        true
                    }
                }
                .pointerInput(valueRange) { detectTapGestures { emit(it.x) } }
                .pointerInput(valueRange) { detectHorizontalDragGestures { change, _ -> emit(change.position.x) } },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(AppTheme.colors.controlTrack))
            Box(Modifier.fillMaxSize().onSizeChanged { trackWidthPx = it.width.toFloat() })
            val trackWidthDp = with(density) { trackWidthPx.toDp() }
            Box(
                Modifier
                    .offset(x = trackWidthDp * minOf(fraction, origin))
                    .width(trackWidthDp * kotlin.math.abs(fraction - origin))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(AppTheme.colors.accent)
            )
            val thumbOffset = (trackWidthDp * fraction - thumb / 2).coerceIn(0.dp, (trackWidthDp - thumb).coerceAtLeast(0.dp))
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumb)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(AppTheme.colors.controlThumb)
            )
        }
    }
}

/** Selectable tile used for quick toggles and choices. */
@Composable
fun AppTile(
    label: String,
    glyph: PillGlyph,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, AppMotion.pressSpring(), label = "tile_scale")
    val shape = RoundedCornerShape(AppTheme.radius.md)
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.surfaceVariant)
            .border(AppTheme.stroke.focus, if (selected) colors.accent else Color.Transparent, shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(vertical = AppTheme.spacing.lg, horizontal = AppTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
    ) {
        PillIcon(glyph = glyph, tint = if (selected) colors.accent else colors.textPrimary, size = AppTheme.size.icon)
        AppText(
            text = label,
            style = AppTheme.typography.caption,
            color = if (selected) colors.accent else colors.textSecondary,
            maxLines = 1
        )
    }
}

/** Filter / choice chip. Selected = accent wash + accent label. */
@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = AppTheme.size.chip)
            .clip(CircleShape)
            .background(if (selected) colors.accentSoft else colors.surfaceVariant)
            .selectable(
                selected = selected,
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = label,
            style = AppTheme.typography.bodySmall,
            color = if (selected) colors.accent else colors.textPrimary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

/** Slim linear progress used for setup and charging indicators. */
@Composable
fun AppProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color? = null,
    height: Dp = 4.dp
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), AppMotion.settleSpring(), label = "progress")
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(AppTheme.colors.controlTrack)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color ?: AppTheme.colors.accent)
        )
    }
}

/** Pager dots: active is an accent capsule, inactive a tertiary dot. */
@Composable
fun AppPageIndicator(
    count: Int,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    onSelect: ((Int) -> Unit)? = null
) {
    Row(
        modifier = modifier.semantics {
            progressBarRangeInfo = ProgressBarRangeInfo(selectedIndex + 1f, 1f..count.coerceAtLeast(2).toFloat())
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { index ->
            val selected = index == selectedIndex
            val width by animateDpAsState(if (selected) 20.dp else 6.dp, AppMotion.toggleSpring(), label = "dot_width")
            Box(
                modifier = Modifier
                    .then(
                        if (onSelect != null) Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button
                        ) { onSelect(index) } else Modifier
                    )
                    .padding(vertical = AppTheme.spacing.sm)
                    .size(width = width, height = 6.dp)
                    .clip(CircleShape)
                    .background(if (selected) AppTheme.colors.accent else AppTheme.colors.textTertiary)
            )
        }
    }
}
