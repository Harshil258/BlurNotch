package com.blur.notch.notificationbar.ui.components

import androidx.compose.ui.res.stringResource

import com.blur.notch.notificationbar.R

import com.blur.notch.notificationbar.ui.motion.rememberBreathing
import com.blur.notch.notificationbar.ui.motion.pressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentHeight
import com.blur.notch.notificationbar.ui.theme.contextualRadarVerticalInset
import com.blur.notch.notificationbar.ui.theme.navigationLaneTopInset
import com.blur.notch.notificationbar.ui.theme.navigationBottomInset
import com.blur.notch.notificationbar.ui.theme.navigationLaneInset
import com.blur.notch.notificationbar.ui.theme.navigationContentInset
import com.blur.notch.notificationbar.ui.theme.navigationInactiveColor
import com.blur.notch.notificationbar.ui.theme.navigationSubtitleColor
import com.blur.notch.notificationbar.ui.theme.videoRegionGap
import com.blur.notch.notificationbar.ui.theme.mediaControlLeadingInset
import com.blur.notch.notificationbar.ui.theme.mediaControlTrailingInset
import com.blur.notch.notificationbar.ui.theme.deviceBatteryVerticalInset
import com.blur.notch.notificationbar.ui.theme.deviceBatteryTrailingInset
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.theme.IslandColors
import kotlin.math.roundToInt
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.expanded.IslandRoundControl
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.kit.IslandProgressRing
import androidx.compose.animation.core.animateFloat

@Composable
private fun AlertAction(
    label: String,
    onClick: () -> Unit,
    glyph: PillGlyph? = null,
    style: IslandActionStyle = IslandActionStyle.Secondary,
    accent: IslandSemanticAccent? = null,
    contentDescription: String = label,
    modifier: Modifier = Modifier,
) {
    IslandActionPill(
        label = label,
        onClick = onClick,
        modifier = modifier,
        glyph = glyph,
        style = style,
        accent = accent,
        contentDescription = contentDescription
    )
}

@Composable
private fun LeadingGlyph(glyph: PillGlyph, tint: Color) = com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile(glyph, tint)

@Composable
private fun LeadingArt(res: Int, contentDescription: String) = Image(
    painter = painterResource(res),
    contentDescription = contentDescription,
    modifier = Modifier.size(IslandLayout.avatar).clip(androidx.compose.foundation.shape.CircleShape),
    contentScale = ContentScale.Crop
)

@Composable
internal fun AirplaneAlertContent(onControlAction: (IslandControlAction) -> Unit = {}) {
    IslandExpandedScaffold(
        title = stringResource(R.string.w4i_c_airplane_mode),
        subtitle = stringResource(R.string.w4i_c_airplane_mode_sub),
        leading = { LeadingGlyph(PillGlyph.Airplane, com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange) },
        actions = {
            AlertAction(stringResource(R.string.w4i_c_open_settings), { onControlAction(IslandControlAction.OpenSettings) }, PillGlyph.Settings, modifier = Modifier.weight(1f))
        }
    )
}

@Composable
internal fun ScreenMirroringContent(
    title: String = "",
    subtitle: String? = null,
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    IslandExpandedScaffold(
        title = title.ifBlank { stringResource(R.string.w4i_c_screen_mirroring) },
        subtitle = subtitle?.ifBlank { null },
        leading = { LeadingGlyph(PillGlyph.ScreenMirroring, IslandAccent.blue) },
        actions = if (!canRenderIslandControl(IslandControlAction.ScreenMirroringStop)) null else {{
            IslandButton(stringResource(R.string.w4i_c_stop_mirroring), { onControlAction(IslandControlAction.ScreenMirroringStop) }, Modifier.weight(1f), IslandButtonStyle.Destructive)
        }}
    )
}

@Composable
internal fun MobileDataContent(onControlAction: (IslandControlAction) -> Unit = {}) {
    IslandExpandedScaffold(
        title = stringResource(R.string.w4i_c_mobile_data_off),
        subtitle = stringResource(R.string.w4i_c_mobile_data_off_sub),
        leading = { LeadingGlyph(PillGlyph.Cellular, com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green) },
        actions = {
            AlertAction(stringResource(R.string.w4i_c_ok), { onControlAction(IslandControlAction.MobileDataOk) },
                style = IslandActionStyle.Tertiary, contentDescription = stringResource(R.string.w4i_c_dismiss_mobile_data), modifier = Modifier.weight(1f))
            AlertAction(stringResource(R.string.w4i_c_settings), { onControlAction(IslandControlAction.MobileDataSettings) }, PillGlyph.Settings,
                IslandActionStyle.Primary, IslandSemanticAccent.Cyan, stringResource(R.string.w4i_c_open_cellular_settings), modifier = Modifier.weight(1f))
        }
    )
}

@Composable
internal fun TransitRouteContent(
    title: String? = null,
    subtitle: String? = null,
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    IslandExpandedScaffold(
        title = title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.w4i_c_transit_route),
        subtitle = subtitle?.ifBlank { null },
        leading = { LeadingGlyph(PillGlyph.TransitTrain, IslandAccent.green) },
        actions = if (!canRenderIslandControl(IslandControlAction.TransitEndRoute)) null else {{
            IslandButton(stringResource(R.string.w4i_c_end_route), { onControlAction(IslandControlAction.TransitEndRoute) }, Modifier.weight(1f), IslandButtonStyle.Destructive)
        }}
    )
}

/** Comparison fixture for Figma19:1034; live source navigation uses its own supplied fields. */
@Composable
internal fun TurnByTurnNavigationContent(onControlAction: (IslandControlAction) -> Unit = {}) {
    var activeLane by remember { mutableStateOf(3) }
    val tokens = AppTheme.island
    Column(Modifier.fillMaxWidth().padding(top = tokens.navigationLaneTopInset,
        bottom = tokens.navigationBottomInset), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
        // Lane direction is physical. Locale direction must not turn a right maneuver into a left one.
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = tokens.navigationLaneInset),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                val lanes = listOf(
                    Triple(PillGlyph.NavigationLeft, IslandControlAction.NavigationLeft, stringResource(R.string.w4i_c_lane_left)),
                    Triple(PillGlyph.NavigationStraight, IslandControlAction.NavigationStraight, stringResource(R.string.w4i_c_lane_straight_first)),
                    Triple(PillGlyph.NavigationStraight, IslandControlAction.NavigationStraight, stringResource(R.string.w4i_c_lane_straight_second)),
                    Triple(PillGlyph.NavigationRight, IslandControlAction.NavigationRight, stringResource(R.string.w4i_c_lane_right))
                )
                lanes.forEachIndexed { index, (glyph, action, label) ->
                    androidx.compose.material3.IconButton(
                        onClick = { activeLane = index; onControlAction(action) },
                        enabled = canRenderIslandControl(action),
                        modifier = Modifier.size(tokens.minimumActionTarget).semantics { contentDescription = label }
                    ) {
                        PillIcon(glyph, tint = if (activeLane == index) Color.White else IslandColors.navigationInactiveColor,
                            size = if (glyph == PillGlyph.NavigationStraight) 34.dp else 33.dp)
                    }
                }
            }
        }
        Text("90 ft", color = Color.White,
            style = AppTheme.typography.body.copy(fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
                textDirection = androidx.compose.ui.text.style.TextDirection.Ltr),
            modifier = Modifier.padding(horizontal = tokens.navigationContentInset))
        Row(Modifier.fillMaxWidth().padding(horizontal = tokens.navigationContentInset),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            Image(painterResource(com.blur.notch.notificationbar.R.drawable.navigation_shield),
                contentDescription = "Interstate 280", modifier = Modifier.size(51.dp,39.dp), contentScale = ContentScale.Fit)
            Column(Modifier.weight(1f)) {
                Text("North", color = Color.White, style = AppTheme.typography.body.copy(
                    fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold))
                Text("San Francisco", color = IslandColors.navigationSubtitleColor, style = AppTheme.typography.bodySmall.copy(
                    fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium))
            }
        }
    }
}

/** Reference recording banners own their vertical padding; no fillMaxSize in an unbounded viewport. */
@Composable
private fun RecordingStopControl(action: IslandControlAction, onControlAction: (IslandControlAction) -> Unit) {
    if (!canRenderIslandControl(action)) return
    val tokens = AppTheme.island
    val interaction = remember { MutableInteractionSource() }
    val stopLabel = if (action == IslandControlAction.VoiceMemoStop) stringResource(R.string.w4i_c_stop_voice_memo) else stringResource(R.string.w4i_c_stop_screen_recording)
    Box(
        Modifier.size(tokens.recordingControlSize)
            .pressScale(interaction, pressedScale = 0.94f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = { onControlAction(action) }
            )
            .semantics { contentDescription = stopLabel },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.fillMaxSize().clip(CircleShape).border(2.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
            Box(Modifier.size(tokens.recordingStopSize).clip(RoundedCornerShape(5.dp)).background(IslandColors.CapsuleRed))
        }
    }
}

@Composable
internal fun VoiceMemoExpandedContent(onControlAction: (IslandControlAction) -> Unit = {}) {
    VoiceRecordingIslandExpanded(
        durationText = "00:06",
        title = stringResource(R.string.w4i_c_voice_memo),
        onStop = { onControlAction(IslandControlAction.VoiceMemoStop) }
    )
}

@Composable
internal fun ScreenRecordingExpandedContent(onControlAction: (IslandControlAction) -> Unit = {}) {
    ScreenRecordingIslandExpanded(
        durationText = "00:06",
        title = stringResource(R.string.w4i_c_screen_recording),
        onStop = { onControlAction(IslandControlAction.ScreenRecordingStop) }
    )
}

internal enum class ShortcutPhase { Running, Done, Failed }

internal fun shortcutPhase(status: String?): ShortcutPhase {
    val s = status.orEmpty().lowercase()
    return when {
        listOf("couldn", "fail", "error", "stopped").any { it in s } -> ShortcutPhase.Failed
        listOf("done", "complete", "finished").any { it in s } -> ShortcutPhase.Done
        else -> ShortcutPhase.Running
    }
}

@Composable
internal fun ShortcutExpandedContent(
    onControlAction: (IslandControlAction) -> Unit = {},
    title: String = "",
    subtitle: String? = null,
    progress: Float? = null,
) {
    val phase = shortcutPhase(subtitle)
    val accent = when (phase) {
        ShortcutPhase.Running -> IslandAccent.indigo
        ShortcutPhase.Done -> IslandAccent.green
        ShortcutPhase.Failed -> IslandAccent.red
    }
    IslandExpandedScaffold(
        modifier = Modifier.clickable { onControlAction(IslandControlAction.ShortcutOpen) },
        title = title.ifBlank { stringResource(R.string.w4i_c_shortcut) },
        subtitle = subtitle?.ifBlank { null },
        leading = { LeadingGlyph(PillGlyph.Shortcut, if (phase == ShortcutPhase.Failed) IslandAccent.red else IslandAccent.indigo) },
        trailing = {
            Box(Modifier.size(IslandLayout.touchTarget), contentAlignment = Alignment.Center) {
                when (phase) {
                    ShortcutPhase.Running -> if (progress != null) IslandProgressRing(progress, accent) else {
                        val angle = spinAngle()
                        IslandProgressRing(0.25f, accent, Modifier.graphicsLayer { rotationZ = angle.value })
                    }
                    ShortcutPhase.Done -> StatusRing(PillGlyph.Check, accent)
                    ShortcutPhase.Failed -> StatusRing(PillGlyph.Close, accent)
                }
            }
        }
    )
}

@Composable
private fun StatusRing(glyph: PillGlyph, accent: Color) {
    Box(contentAlignment = Alignment.Center) {
        IslandProgressRing(1f, accent)
        PillIcon(glyph, tint = accent, size = IslandLayout.closeVisual * 0.5f)
    }
}

// Indeterminate spinner; holds still under reduced motion.
@Composable
private fun spinAngle(): androidx.compose.runtime.State<Float> {
    if (com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current) return remember { mutableStateOf(0f) }
    return androidx.compose.animation.core.rememberInfiniteTransition(label = "shortcut_spin").animateFloat(
        0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1000, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "shortcut_spin_angle"
    )
}

@Composable
internal fun FocusModeExpandedContent(title: String = "", subtitle: String? = null) {
    IslandExpandedScaffold(
        title = title.ifBlank { stringResource(R.string.w4i_c_focus) },
        subtitle = subtitle?.ifBlank { null },
        leading = { LeadingGlyph(PillGlyph.Moon, IslandAccent.indigo) }
    )
}

@Composable
internal fun NearbyShareActivityContent(onControlAction: (IslandControlAction) -> Unit = {}) {
    var isPaused by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        val radarSize = (56.dp)
        val buttonTouchSize = (56.dp)
        val ringSize = (56.dp)
        val innerBoxSize = (22.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.island.contextualRadarVerticalInset),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(com.blur.notch.notificationbar.R.drawable.nearbyshare_icon),
                    contentDescription = "NearbyShare",
                    modifier = Modifier.size(radarSize),
                    contentScale = ContentScale.FillBounds
                )

                Spacer(modifier = Modifier.width(AppTheme.spacing.sm))

                Text(
                    text = androidx.compose.ui.text.buildAnnotatedString {
                        append("NearbyShare ")
                        pushStyle(androidx.compose.ui.text.SpanStyle(color = IslandColors.Gray))
                        append("from Chi")
                        pop()
                    },
                    modifier = Modifier.weight(1f), color = Color.White,
                    style = AppTheme.typography.body.copy(fontSize = 16.sp, fontWeight = FontWeight.Normal)
                )
            }

            Box(
                modifier = Modifier
                    .size(buttonTouchSize)
                    .clickable {
                        isPaused = !isPaused
                        onControlAction(IslandControlAction.NearbySharePause)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 4.42.dp.toPx()
                        val pad = strokeW / 2f
                        val arcSize = androidx.compose.ui.geometry.Size(size.width - strokeW, size.height - strokeW)

                        drawArc(
                            color = Color(0xFF37A3DE).copy(alpha = 0.5f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW)
                        )

                        drawArc(
                            color = Color(0xFF37A3DE),
                            startAngle = -90f,
                            sweepAngle = 190f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(innerBoxSize)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF37A3DE).copy(alpha = if (isPaused) 0.55f else 1f))
                    )
                }
            }
        }
    }
}

@Composable
internal fun EarbudsConnectedContent(
    title: String = "Ladislav’s Air Pods",
    subtitle: String = "Connected · 75%",
    batteryProgress: Float? = 0.75f,
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        val avatarSize = (44.dp)
        val ringSize = 57.44.dp + AppTheme.spacing.xxl * (androidx.compose.ui.platform.LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)

        val identity: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.size(avatarSize),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(com.blur.notch.notificationbar.R.drawable.earbuds_art),
                        contentDescription = stringResource(R.string.w4i_c_earbuds),
                        modifier = Modifier.size(30.dp),
                        contentScale = ContentScale.FillBounds
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        text = subtitle.substringBefore(" · ").ifBlank { stringResource(R.string.w4i_c_connected) },
                        color = Color(0xFFA4A4A9),
                        fontSize = 14.sp, lineHeight = 18.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.1).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title.ifBlank { "Ladislav’s Air Pods" },
                        color = Color.White,
                        fontSize = 14.sp, lineHeight = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp,
                    )
                }
            }
        }
        val battery: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .size(ringSize)
                    .clickable { onControlAction(IslandControlAction.EarbudsOpen) },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 4.42.dp.toPx()
                    val pad = strokeW / 2f
                    val arcSize = androidx.compose.ui.geometry.Size(size.width - strokeW, size.height - strokeW)

                    drawArc(
                        color = Color(0xFF13351F),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )

                    drawArc(
                        color = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green,
                        startAngle = -90f,
                        sweepAngle = 360f * (batteryProgress ?: 0f).coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = Offset(pad, pad),
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                Text(
                    text = batteryProgress?.let { "${(it * 100).roundToInt()}%" } ?: "—",
                    color = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts.Text
                )
            }
        }
        val contentModifier = Modifier.fillMaxWidth().padding(start = AppTheme.spacing.xxl,
            end = AppTheme.island.deviceBatteryTrailingInset, top = AppTheme.island.deviceBatteryVerticalInset,
            bottom = AppTheme.island.deviceBatteryVerticalInset)
        if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) {
            Column(contentModifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)) {
                identity()
                Box(Modifier.align(Alignment.End)) { battery() }
            }
        } else Row(contentModifier, verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
            Box(Modifier.weight(1f)) { identity() }
            battery()
        }
    }
}

@Composable
internal fun SatelliteConnectionContent(
    title: String = "",
    subtitle: String = "",
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    val green = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
    IslandExpandedScaffold(
        status = title.ifBlank { stringResource(R.string.w4i_c_connected) },
        statusColor = green,
        title = subtitle.ifBlank { stringResource(R.string.w4i_c_satellite_keep_pointing) },
        leading = { LeadingArt(com.blur.notch.notificationbar.R.drawable.satellite_radar, stringResource(R.string.w4i_c_satellite_signal)) },
        trailing = {
            IslandRoundControl(PillGlyph.Chat, { onControlAction(IslandControlAction.SatelliteMessage) },
                stringResource(R.string.w4i_c_satellite_message))
        }
    )
}

private val LocatorDistance = Regex("""\d+(?:[.,]\d+)?\s*(?:m|km|ft|mi)\b""", RegexOption.IGNORE_CASE)

@Composable
internal fun LocatorAlertContent(
    title: String = "",
    subtitle: String? = null,
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    val distance = subtitle?.let { LocatorDistance.find(it)?.value }
    val rest = subtitle?.let { if (distance == null) it else it.replace(distance, "") }
        ?.trim()?.trim('·', '-', ',')?.trim()?.ifBlank { null }
    IslandExpandedScaffold(
        modifier = Modifier.clickable { onControlAction(IslandControlAction.LiveActivityOpen) },
        title = title.ifBlank { stringResource(R.string.w4i_c_locator) },
        subtitle = rest,
        leading = { LeadingArt(com.blur.notch.notificationbar.R.drawable.locator_radar, stringResource(R.string.w4i_c_locator_signal)) },
        trailing = if (distance == null) null else {{ IslandLine(distance, IslandType.value.copy(color = IslandAccent.green)) }}
    )
}

@Composable
internal fun MovedToPhoneContent(
    title: String = "",
    subtitle: String? = null,
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    IslandExpandedScaffold(
        title = title.ifBlank { stringResource(R.string.w4i_c_moved_to_phone) },
        subtitle = subtitle?.ifBlank { null },
        leading = { LeadingArt(com.blur.notch.notificationbar.R.drawable.moved_earbuds_art, stringResource(R.string.w4i_c_earbuds)) },
        trailing = if (!canRenderIslandControl(IslandControlAction.MovedUndo)) null else {{
            IslandRoundControl(PillGlyph.Undo, { onControlAction(IslandControlAction.MovedUndo) }, stringResource(R.string.w4i_c_undo_move))
        }}
    )
}

@Composable
internal fun NearbyShareTransferContent(
    title: String = "",
    subtitle: String? = null,
    progress: Float? = null,
    onControlAction: (IslandControlAction) -> Unit = {}
) {
    val canStop = canRenderIslandControl(IslandControlAction.NearbySharePause)
    val cancelTransferLabel = stringResource(R.string.w4i_c_cancel_transfer)
    IslandExpandedScaffold(
        title = title.ifBlank { "NearbyShare" },
        subtitle = subtitle?.ifBlank { null },
        leading = { LeadingGlyph(PillGlyph.NearbyShare, IslandAccent.blue) },
        trailing = if (progress == null && !canStop) null else {{
            Box(
                Modifier.size(IslandLayout.touchTarget).clip(CircleShape)
                    .then(if (canStop) Modifier.clickable(role = androidx.compose.ui.semantics.Role.Button) {
                        onControlAction(IslandControlAction.NearbySharePause)
                    }.semantics { contentDescription = cancelTransferLabel } else Modifier),
                contentAlignment = Alignment.Center
            ) {
                IslandProgressRing(progress ?: 0f, IslandAccent.blue)
                if (canStop) PillIcon(PillGlyph.Close, tint = IslandAccent.blue, size = IslandLayout.closeVisual * 0.5f)
            }
        }}
    )
}
