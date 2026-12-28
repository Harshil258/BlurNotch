package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.ui.kit.AppIcon
import androidx.compose.ui.res.pluralStringResource

import androidx.compose.ui.res.stringResource

import com.blur.notch.notificationbar.R

import com.blur.notch.notificationbar.data.model.ActionAppShortcut
import com.blur.notch.notificationbar.data.model.ActionContactShortcut
import com.blur.notch.notificationbar.data.model.ActionCustomShortcut
import com.blur.notch.notificationbar.data.model.ActionSystemTile
import com.blur.notch.notificationbar.data.model.ActionUtilityAction
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandBadge
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Experience-led sizing, spacing, and surface tokens for the expanded Blur notch notification bar panel.
 *
 * Spacing hierarchy:
 * - Level A (Internal / Tight, 5–7dp): Connects icon+label, slider+flanks, pill icon+text.
 * - Level B (Component / Moderate, 8–10dp): Separates sibling controls in the same zone.
 * - Level C (Section / Relaxed, 16–18dp): Separates distinct functional zones.
 */
private object ActionControlTokens {
    // Outer Container Insets (symmetrical breathing room inside the island shell)
    val horizontalPadding = 16.dp
    val topPadding = 16.dp
    val bottomPadding = 16.dp

    // Level C: Section Gaps (Relaxed separation between functional zones)
    val headerToTogglesGap = 16.dp
    val togglesToSlidersGap = 18.dp
    val slidersToActionsGap = 18.dp
    val actionsToShortcutsGap = 14.dp

    // Level B: Component Gaps (Moderate spacing between neighboring controls)
    val headerButtonGroupGap = 8.dp
    val sliderToSliderGap = 10.dp
    val actionButtonGap = 10.dp

    // Level A: Internal Gaps (Tight cohesion within a single control unit)
    val toggleLabelGap = 5.dp
    val sliderFlankGap = 6.dp
    val actionButtonContentGap = 7.dp

    // Zone 1: Top Header Utilities (Secondary controls — compact relative to primary toggles)
    val headerButtonSize = 35.dp
    val headerButtonGlyphSize = 15.5.dp

    // Zone 2: Connectivity & Device Toggles (Primary switches — prominent visual weight)
    val toggleCircleSize = 42.dp
    val toggleIconSize = 19.dp
    val toggleLabelStyle = TextStyle(
        fontFamily = IslandReferenceFonts.Text,
        fontSize = 11.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.2).sp,
        textAlign = TextAlign.Center
    )

    // Zones 3 & 4: Unified Horizontal Sliders (Volume & Brightness)
    val sliderRowHeight = 38.dp
    val sliderFlankButtonSize = 38.dp
    val sliderFlankGlyphSize = 16.dp
    val sliderTrackHeight = 38.dp
    val sliderTrackCorner = 19.dp
    val sliderIconSize = 15.5.dp

    // Zone 5: Bottom Action Pills (History & AI — equal weight & comfortable tap height)
    val actionButtonHeight = 40.dp
    val actionButtonCorner = 20.dp
    val actionButtonIconSize = 15.dp
    val actionButtonTextStyle = TextStyle(
        fontFamily = IslandReferenceFonts.Text,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    )

    // Surface & Depth Hierarchy
    val utilityFill = Color.White.copy(alpha = 0.11f)
    val utilityBorder = Color.White.copy(alpha = 0.08f)
    val sliderTrackFill = Color.White.copy(alpha = 0.12f)
    val sliderTrackBorder = Color.White.copy(alpha = 0.07f)
    val actionPillFill = Color.White.copy(alpha = 0.13f)
    val actionPillBorder = Color.White.copy(alpha = 0.09f)
    val controlBorderWidth = 0.5.dp

    // Connectivity Active / Inactive States
    val activeToggleFill = Color.White
    val activeToggleIcon = Color(0xFF111113)
    val activeToggleLabel = Color.White.copy(alpha = 0.96f)

    val inactiveToggleFill = Color.White.copy(alpha = 0.13f)
    val inactiveToggleBorder = Color.White.copy(alpha = 0.09f)
    val inactiveToggleIcon = Color.White.copy(alpha = 0.92f)
    val inactiveToggleLabel = Color.White.copy(alpha = 0.68f)
}

private val ShortcutWidth = 52.dp

@Composable
internal fun ActionControlExpandedContent(
    systemTiles: List<ActionSystemTile>,
    systemStates: Map<ActionSystemTile, Boolean?>,
    apps: List<ActionAppShortcut>,
    contacts: List<ActionContactShortcut>,
    customActions: List<ActionCustomShortcut>,
    onAppClick: (String) -> Unit,
    onContactClick: (String) -> Unit,
    onCustomActionClick: (String) -> Unit,
    onSystemTileClick: (ActionSystemTile) -> Unit,
    brightnessLevel: Float,
    mediaVolumeLevel: Float,
    onBrightnessChange: (Float) -> Unit,
    onMediaVolumeChange: (Float) -> Unit,
    notificationCount: Int,
    onUtilityAction: (ActionUtilityAction) -> Unit,
    onOpenNotifications: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = ActionControlTokens.horizontalPadding,
                end = ActionControlTokens.horizontalPadding,
                top = ActionControlTokens.topPadding,
                bottom = ActionControlTokens.bottomPadding
            )
    ) {
        // Zone 1: Top Header Utilities (2 anchored left, 3+ anchored right around camera cutout)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(ActionControlTokens.headerButtonGroupGap)) {
                HeaderUtilityButton(
                    glyph = PillGlyph.Lock,
                    onClick = { onUtilityAction(ActionUtilityAction.LOCK) },
                    contentDescription = stringResource(R.string.w4i_c_lock_screen)
                )
                HeaderUtilityButton(
                    glyph = PillGlyph.Timer,
                    onClick = { onUtilityAction(ActionUtilityAction.STANDBY) },
                    contentDescription = stringResource(R.string.w4i_c_standby_mode)
                )
            }

            Spacer(Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(ActionControlTokens.headerButtonGroupGap)) {
                if (notificationCount > 0) {
                    Box {
                        HeaderUtilityButton(
                            glyph = PillGlyph.Bell,
                            onClick = onOpenNotifications,
                            contentDescription = pluralStringResource(R.plurals.w4i_c_notifications_count, notificationCount, notificationCount)
                        )
                        IslandBadge(
                            text = if (notificationCount > 99) "99+" else "$notificationCount",
                            color = IslandAccent.orange,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
                HeaderUtilityButton(
                    glyph = PillGlyph.Camera,
                    onClick = { onSystemTileClick(ActionSystemTile.SCREENSHOT) },
                    contentDescription = stringResource(R.string.w4i_c_take_screenshot)
                )
                HeaderUtilityButton(
                    glyph = PillGlyph.Controls,
                    onClick = { onUtilityAction(ActionUtilityAction.EDIT) },
                    contentDescription = stringResource(R.string.w4i_c_edit_quick_controls)
                )
                HeaderUtilityButton(
                    glyph = PillGlyph.Settings,
                    onClick = { onUtilityAction(ActionUtilityAction.SETTINGS) },
                    contentDescription = stringResource(R.string.w4i_c_settings)
                )
            }
        }

        Spacer(Modifier.height(ActionControlTokens.headerToTogglesGap))

        // Zone 2: Connectivity & Device Controls (6-column flush-edge layout)
        if (systemTiles.isNotEmpty()) {
            if (systemTiles.size <= 6) {
                ConnectivityControlsRow(
                    tiles = systemTiles,
                    states = systemStates,
                    onTileClick = onSystemTileClick
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (tile in systemTiles) {
                        QuickControlChip(
                            tile = tile,
                            state = systemStates[tile],
                            modifier = Modifier.width(ShortcutWidth),
                            onClick = { onSystemTileClick(tile) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(ActionControlTokens.togglesToSlidersGap))

        // Zone 3: Volume Control (Mute -> Continuous Pill Slider -> Speaker)
        SliderRow(
            glyph = PillGlyph.Speaker,
            accent = IslandAccent.blue,
            value = mediaVolumeLevel,
            onValueChange = onMediaVolumeChange,
            onDown = { onUtilityAction(ActionUtilityAction.VOLUME_DOWN) },
            downGlyph = PillGlyph.Mute,
            downLabel = stringResource(R.string.w4i_c_lower_media_volume),
            onUp = { onUtilityAction(ActionUtilityAction.VOLUME_UP) },
            upLabel = stringResource(R.string.w4i_c_raise_media_volume),
            sliderLabel = stringResource(R.string.w4i_c_media_volume)
        )

        Spacer(Modifier.height(ActionControlTokens.sliderToSliderGap))

        // Zone 4: Brightness Control (Dim -> Continuous Pill Slider -> Bright)
        SliderRow(
            glyph = PillGlyph.SunMax,
            accent = IslandAccent.yellow,
            value = brightnessLevel,
            onValueChange = onBrightnessChange,
            onDown = { onUtilityAction(ActionUtilityAction.BRIGHTNESS_DOWN) },
            downGlyph = PillGlyph.SunMin,
            downLabel = stringResource(R.string.w4i_c_lower_brightness),
            downGlyphSize = 16.dp,
            downGlyphAlpha = 0.90f,
            onUp = { onUtilityAction(ActionUtilityAction.BRIGHTNESS_UP) },
            upLabel = stringResource(R.string.w4i_c_raise_brightness),
            upGlyphSize = 16.5.dp,
            upGlyphAlpha = 0.96f,
            sliderLabel = stringResource(R.string.w4i_c_screen_brightness)
        )

        Spacer(Modifier.height(ActionControlTokens.slidersToActionsGap))

        // Zone 5: Bottom Actions (History & AI — equal weight & comfortable targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ActionControlTokens.actionButtonHeight),
            horizontalArrangement = Arrangement.spacedBy(ActionControlTokens.actionButtonGap)
        ) {
            ActionPillButton(
                label = stringResource(R.string.w4i_c_history),
                glyph = PillGlyph.Phone,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { onUtilityAction(ActionUtilityAction.CALL_HISTORY) }
            )
            ActionPillButton(
                label = stringResource(R.string.w4i_c_ai),
                glyph = PillGlyph.Sparkles,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = { onUtilityAction(ActionUtilityAction.ASK_AI) }
            )
        }

        // Optional Shortcut Rows (Apps, Contacts, Custom actions)
        if (apps.isNotEmpty()) {
            Spacer(Modifier.height(ActionControlTokens.actionsToShortcutsGap))
            ShortcutRow(apps) { app ->
                ShortcutChip(app.appName, { onAppClick(app.packageName) }) {
                    PackageIcon(
                        packageName = app.packageName,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentDescription = app.appName
                    )
                }
            }
        }
        if (contacts.isNotEmpty()) {
            Spacer(Modifier.height(ActionControlTokens.actionsToShortcutsGap))
            ShortcutRow(contacts) { contact ->
                ShortcutChip(contact.name, { onContactClick(contact.phoneNumber) }) {
                    ContactAvatar(
                        name = contact.name,
                        avatarUri = contact.photoUri,
                        modifier = Modifier.fillMaxSize(),
                        contentDescription = contact.name
                    )
                }
            }
        }
        if (customActions.isNotEmpty()) {
            Spacer(Modifier.height(ActionControlTokens.actionsToShortcutsGap))
            ShortcutRow(customActions) { action ->
                ShortcutChip(com.blur.notch.notificationbar.data.model.ActionCustomPreset.entries.firstOrNull { it.actionId == action.actionId }?.let { stringResource(it.titleRes) } ?: action.label, { onCustomActionClick(action.actionId) }) {
                    AppIcon(glyph = action.toGlyph(), tint = IslandAccent.teal, size = 16.dp)
                }
            }
        }
    }
}

/**
 * Places up to 6 connectivity controls so the outer edges of the first and last circles
 * align flush with the panel margins while inner spacing remains evenly distributed
 * and labels never clip or overlap.
 */
@Composable
private fun ConnectivityControlsRow(
    tiles: List<ActionSystemTile>,
    states: Map<ActionSystemTile, Boolean?>,
    onTileClick: (ActionSystemTile) -> Unit,
    modifier: Modifier = Modifier
) {
    val circleRadiusPx = with(LocalDensity.current) { (ActionControlTokens.toggleCircleSize / 2).toPx() }
    Layout(
        modifier = modifier.fillMaxWidth(),
        content = {
            for (tile in tiles) {
                QuickControlChip(
                    tile = tile,
                    state = states[tile],
                    modifier = Modifier,
                    onClick = { onTileClick(tile) }
                )
            }
        }
    ) { measurables, constraints ->
        val count = measurables.size
        if (count == 0) return@Layout layout(constraints.minWidth, 0) {}

        val totalWidth = constraints.maxWidth
        val colMaxWidth = (totalWidth / count).coerceAtLeast(1)
        val placeables = measurables.map { measurable ->
            measurable.measure(
                constraints.copy(
                    minWidth = 0,
                    maxWidth = colMaxWidth
                )
            )
        }
        val height = placeables.maxOf { it.height }

        layout(totalWidth, height) {
            if (count == 1) {
                val p = placeables[0]
                p.placeRelative((totalWidth - p.width) / 2, 0)
            } else {
                val startCenter = circleRadiusPx
                val endCenter = (totalWidth - circleRadiusPx).coerceAtLeast(startCenter)
                val step = (endCenter - startCenter) / (count - 1)
                placeables.forEachIndexed { index, placeable ->
                    val centerX = startCenter + step * index
                    val x = (centerX - placeable.width / 2f).toInt()
                        .coerceIn(0, (totalWidth - placeable.width).coerceAtLeast(0))
                    placeable.placeRelative(x, 0)
                }
            }
        }
    }
}

/** Header action button in the top utility row. */
@Composable
private fun HeaderUtilityButton(
    glyph: PillGlyph,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(ActionControlTokens.headerButtonSize)
            .clip(shape)
            .background(ActionControlTokens.utilityFill)
            .border(ActionControlTokens.controlBorderWidth, ActionControlTokens.utilityBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            glyph = glyph,
            tint = Color.White.copy(alpha = 0.92f),
            size = ActionControlTokens.headerButtonGlyphSize
        )
    }
}

/** Unified horizontal slider row: flank button -> capsule slider -> flank button. */
@Composable
private fun SliderRow(
    glyph: PillGlyph,
    accent: Color,
    value: Float,
    onValueChange: (Float) -> Unit,
    onDown: () -> Unit,
    downGlyph: PillGlyph,
    downLabel: String,
    onUp: () -> Unit,
    upLabel: String,
    sliderLabel: String,
    downGlyphSize: Dp = ActionControlTokens.sliderFlankGlyphSize,
    downGlyphAlpha: Float = 0.92f,
    upGlyphSize: Dp = ActionControlTokens.sliderFlankGlyphSize,
    upGlyphAlpha: Float = 0.92f
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(ActionControlTokens.sliderRowHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ActionControlTokens.sliderFlankGap)
    ) {
        SliderFlankButton(
            glyph = downGlyph,
            glyphSize = downGlyphSize,
            glyphAlpha = downGlyphAlpha,
            onClick = onDown,
            contentDescription = downLabel
        )
        ActionUtilitySlider(
            glyph = glyph,
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .semantics {
                    contentDescription = sliderLabel
                    stateDescription = "${(value.coerceIn(0f, 1f) * 100).toInt()}%"
                },
            accent = accent
        )
        SliderFlankButton(
            glyph = glyph,
            glyphSize = upGlyphSize,
            glyphAlpha = upGlyphAlpha,
            onClick = onUp,
            contentDescription = upLabel
        )
    }
}

/** Circular flank control matching the slider track height and corner curvature. */
@Composable
private fun SliderFlankButton(
    glyph: PillGlyph,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    glyphSize: Dp = ActionControlTokens.sliderFlankGlyphSize,
    glyphAlpha: Float = 0.92f
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(ActionControlTokens.sliderFlankButtonSize)
            .clip(shape)
            .background(ActionControlTokens.utilityFill)
            .border(ActionControlTokens.controlBorderWidth, ActionControlTokens.utilityBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        AppIcon(
            glyph = glyph,
            tint = Color.White.copy(alpha = glyphAlpha),
            size = glyphSize
        )
    }
}

/**
 * Continuous capsule slider whose active fill expands from a true leading circle (width == trackHeight)
 * to full track width, keeping the inner glyph optically centered and never clipped by narrow values.
 */
@Composable
internal fun ActionUtilitySlider(
    glyph: PillGlyph,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = IslandAccent.blue,
) {
    val progress = value.coerceIn(0f, 1f)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val shape = RoundedCornerShape(ActionControlTokens.sliderTrackCorner)
    val iconInset = (ActionControlTokens.sliderTrackHeight - ActionControlTokens.sliderIconSize) / 2

    BoxWithConstraints(
        modifier = modifier
            .height(ActionControlTokens.sliderTrackHeight)
            .clip(shape)
            .background(ActionControlTokens.sliderTrackFill)
            .border(ActionControlTokens.controlBorderWidth, ActionControlTokens.sliderTrackBorder, shape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val trackH = ActionControlTokens.sliderTrackHeight.toPx()
                        val usable = (size.width - trackH).coerceAtLeast(1f)
                        val mapped = ((offset.x - trackH / 2f) / usable).coerceIn(0f, 1f)
                        latestOnValueChange(mapped)
                    }
                )
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val trackH = ActionControlTokens.sliderTrackHeight.toPx()
                    val usable = (size.width - trackH).coerceAtLeast(1f)
                    val mapped = ((change.position.x - trackH / 2f) / usable).coerceIn(0f, 1f)
                    latestOnValueChange(mapped)
                }
            }
    ) {
        val isFilled = progress > 0.005f
        if (isFilled) {
            val fillWidth = ActionControlTokens.sliderTrackHeight +
                (maxWidth - ActionControlTokens.sliderTrackHeight).coerceAtLeast(0.dp) * progress
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(fillWidth)
                    .clip(shape)
                    .background(accent)
            )
        }
        Row(
            Modifier
                .fillMaxSize()
                .padding(start = iconInset),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val onFill = if (accent == IslandAccent.yellow) Color(0xFF111113) else Color.White
            AppIcon(
                glyph = glyph,
                tint = if (isFilled) onFill else Color.White.copy(alpha = 0.72f),
                size = ActionControlTokens.sliderIconSize
            )
        }
    }
}

/** Bottom capsule action button (e.g. History, AI) with centered icon and semi-bold typography. */
@Composable
private fun ActionPillButton(
    label: String,
    glyph: PillGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(ActionControlTokens.actionButtonCorner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(ActionControlTokens.actionPillFill)
            .border(ActionControlTokens.controlBorderWidth, ActionControlTokens.actionPillBorder, shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ActionControlTokens.actionButtonContentGap, Alignment.CenterHorizontally)
        ) {
            AppIcon(
                glyph = glyph,
                tint = Color.White.copy(alpha = 0.94f),
                size = ActionControlTokens.actionButtonIconSize
            )
            Text(
                text = label,
                style = ActionControlTokens.actionButtonTextStyle.copy(color = Color.White),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Quick control toggle chip: 42dp circle with high-contrast active state and tight caption. */
@Composable
internal fun QuickControlChip(
    tile: ActionSystemTile,
    state: Boolean?,
    modifier: Modifier = Modifier.width(ShortcutWidth),
    onClick: () -> Unit
) {
    val active = state == true
    val onLabel = stringResource(R.string.w4i_c_on)
    val offLabel = stringResource(R.string.w4i_c_off)
    val shape = CircleShape
    val labelColor = if (active) ActionControlTokens.activeToggleLabel else ActionControlTokens.inactiveToggleLabel

    Column(
        modifier = modifier
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (state != null) stateDescription = if (active) onLabel else offLabel },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ActionControlTokens.toggleLabelGap)
    ) {
        Box(
            modifier = Modifier
                .size(ActionControlTokens.toggleCircleSize)
                .clip(shape)
                .background(if (active) ActionControlTokens.activeToggleFill else ActionControlTokens.inactiveToggleFill)
                .then(
                    if (!active) {
                        Modifier.border(
                            ActionControlTokens.controlBorderWidth,
                            ActionControlTokens.inactiveToggleBorder,
                            shape
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            AppIcon(
                glyph = tile.toGlyph(),
                tint = if (active) ActionControlTokens.activeToggleIcon else ActionControlTokens.inactiveToggleIcon,
                size = ActionControlTokens.toggleIconSize
            )
        }
        BasicText(
            text = stringResource(if (tile == com.blur.notch.notificationbar.data.model.ActionSystemTile.MOBILE_DATA) R.string.w4i_c_data else tile.titleRes),
            style = ActionControlTokens.toggleLabelStyle.copy(color = labelColor),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun <T> ShortcutRow(items: List<T>, chip: @Composable (T) -> Unit) {
    if (items.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { chip(it) }
    }
}

@Composable
private fun ShortcutChip(label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val shape = CircleShape
    Column(
        Modifier
            .width(ShortcutWidth)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ActionControlTokens.toggleLabelGap)
    ) {
        Box(
            Modifier
                .size(ActionControlTokens.toggleCircleSize)
                .clip(shape)
                .background(ActionControlTokens.utilityFill)
                .border(ActionControlTokens.controlBorderWidth, ActionControlTokens.utilityBorder, shape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) { icon() }
        }
        BasicText(
            text = label,
            style = ActionControlTokens.toggleLabelStyle.copy(color = Color.White.copy(alpha = 0.78f)),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun ActionSystemTile.toGlyph(): PillGlyph = when (this) {
    ActionSystemTile.WIFI -> PillGlyph.Wifi
    ActionSystemTile.BLUETOOTH -> PillGlyph.Bluetooth
    ActionSystemTile.MOBILE_DATA -> PillGlyph.Globe
    ActionSystemTile.TORCH -> PillGlyph.Torch
    ActionSystemTile.LOCATION -> PillGlyph.Location
    ActionSystemTile.ROTATION_LOCK -> PillGlyph.Rotate
    ActionSystemTile.AIRPLANE_MODE -> PillGlyph.Airplane
    ActionSystemTile.DO_NOT_DISTURB -> PillGlyph.Moon
    ActionSystemTile.HOTSPOT -> PillGlyph.PersonalHotspot
    ActionSystemTile.SCREENSHOT -> PillGlyph.Camera
    ActionSystemTile.DARK_MODE -> PillGlyph.Moon
    ActionSystemTile.AUTO_BRIGHTNESS -> PillGlyph.SunMax
    ActionSystemTile.POWER_SAVER -> PillGlyph.Power
    ActionSystemTile.SYNC -> PillGlyph.Reset
    ActionSystemTile.NFC -> PillGlyph.Link
    ActionSystemTile.RINGER_SILENT -> PillGlyph.BellSlash
    ActionSystemTile.RINGER_VIBRATE -> PillGlyph.Waveform
}

internal fun ActionCustomShortcut.toGlyph(): PillGlyph = when (iconKey) {
    "camera" -> PillGlyph.Camera
    "bell" -> PillGlyph.Bell
    "torch" -> PillGlyph.Torch
    "lock" -> PillGlyph.Lock
    "calendar" -> PillGlyph.History
    else -> PillGlyph.Settings
}

@Composable
private fun PremiumPerkChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.5.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(6.dp))
            .padding(vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = IslandReferenceFonts.Text,
            maxLines = 1
        )
    }
}

/**
 * Compact representation of Quick Controls in Blur notch notification bar pill.
 * Matches reference layout_floating_small_real.xml relSmallQuickLayout:
 * - Start: 24dp ic_small_notch_quick vector (#7B61FF)
 * - End: "Controls" label (13sp, white)
 */
@Composable
fun QuickControlIslandCompact(
    modifier: Modifier = Modifier
) {
    com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(modifier, endInset = 11.dp, leading = {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.blur.notch.notificationbar.R.drawable.ic_small_notch_quick),
            contentDescription = stringResource(R.string.w4i_c_quick_controls),
            modifier = Modifier.size(24.dp)
        )
    }, trailing = {
        Text(stringResource(R.string.w4i_c_controls), style = IslandType.status.copy(color = Color.White), maxLines = 1)
    })
}
