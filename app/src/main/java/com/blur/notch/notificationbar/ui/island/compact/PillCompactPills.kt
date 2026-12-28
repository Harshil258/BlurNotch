package com.blur.notch.notificationbar.ui.island.compact

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.UriArtwork
import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.island.primitives.ReferenceWaveformView
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import com.blur.notch.notificationbar.data.model.RingerModeType
import com.blur.notch.notificationbar.ui.components.RingerModeGlyph
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout

// Leading content hugs the left wing, trailing the right wing; the camera sits between.
private val PillGreen = Color(0xFF30D158)
private val TrackGray = Color(0xFF3A3A3C)
private val MusicWave = Color(0xFF36C8F5)
private val compactText = TextStyle(
    fontFamily = IslandReferenceFonts.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
    fontFeatureSettings = "tnum"
)

@Composable
private fun Wings(modifier: Modifier, leading: @Composable () -> Unit, trailing: @Composable () -> Unit,
                  inset: androidx.compose.ui.unit.Dp = IslandLayout.compactTrailingInset,
                  startInset: androidx.compose.ui.unit.Dp = IslandLayout.compactLeadingInset) {
    CompactPillSlots(modifier, startInset = startInset, endInset = inset, leading = { leading() }, trailing = { trailing() })
}

/** Active call: green phone + elapsed time | green waveform. */
@Composable
fun PillCallCompact(durationSeconds: Long, modifier: Modifier = Modifier, showDuration: Boolean = true) {
    // D-46: the connected call keeps its 14 dp total inset.
    Wings(modifier, inset = 14.dp, startInset = 14.dp,
        leading = {
            Canvas(Modifier.size(15.dp)) { drawIslandVector(FigmaExactGlyphCatalog.Phone, PillGreen) }
            Spacer(Modifier.width(IslandLayout.compactGap))
            // The tick lives in IslandStateManager.callDurationSeconds; durationSeconds is only the start value.
            val seconds = maxOf(durationSeconds, com.blur.notch.notificationbar.ui.components.rememberCallDurationSeconds())
            if (showDuration) Text(
                if (seconds >= 3600) "%d:%02d:%02d".format(seconds / 3600, seconds / 60 % 60, seconds % 60)
                else "%d:%02d".format(seconds / 60, seconds % 60),
                color = PillGreen, style = compactText, maxLines = 1
            )
        },
        trailing = { ReferenceWaveformView(barCount = 6, activeColor = PillGreen, maxHeight = IslandLayout.compactWaveHeight) },
    )
}

/** Now playing: small rounded album art | waveform. */
@Composable
fun PillMusicCompact(albumArtUri: String?, modifier: Modifier = Modifier, isPlaying: Boolean = true) {
    CompactPillSlots(modifier, startInset = CompactIconPair.concentricInset(IslandLayout.compactArtwork), leading = {
        UriArtwork(
            uri = albumArtUri, fallbackRes = R.drawable.music_default_art, contentDescription = null,
            modifier = Modifier.size(IslandLayout.compactArtwork).clip(RoundedCornerShape(IslandLayout.compactArtworkRadius)),
        )
    }, trailing = {
        // Paused = static bars at low alpha (vendor).
        ReferenceWaveformView(barCount = 5,
            activeColor = MusicWave.copy(alpha = if (isPlaying) 1f else 0.35f), maxHeight = IslandLayout.compactWaveHeight, isAnimated = isPlaying)
    })
}

/** Charging alert: "Charging" | green percent + battery glyph filled to the level. */
@Composable
fun PillChargingCompact(batteryPercent: Int, modifier: Modifier = Modifier) {
    // The shell already insets ~11 pt; ref text/battery sit 13 pt from the edges.
    Wings(modifier, inset = 10.2.dp, startInset = 11.3.dp,
        // Ref 479172 pixels: label 61.4 wide at x 12.3, 15 pt percent, 36.8x18.4 battery 5.2 after it, 10.2 from the edge.
        leading = { Text(stringResource(R.string.w4i_i_charging), color = Color.White, style = compactText.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium)) },
        trailing = {
            com.blur.notch.notificationbar.ui.island.kit.IslandRollingText("$batteryPercent%", compactText.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium, color = PillGreen))
            Spacer(Modifier.width(4.dp))
            BatteryGlyph(batteryPercent / 100f)
        },
    )
}

@Composable
private fun BatteryGlyph(level: Float) {
    Canvas(Modifier.size(width = 36.8.dp, height = 18.4.dp)) {
        val nub = 2.dp.toPx()
        val body = Size(size.width - nub - 1.dp.toPx(), size.height)
        val r = CornerRadius(5.dp.toPx())
        // Ref 479172: the empty part is a dim green, not grey.
        drawRoundRect(PillGreen.copy(alpha = 0.35f), size = body, cornerRadius = r)
        drawRoundRect(PillGreen, size = Size(body.width * level.coerceIn(0f, 1f), body.height), cornerRadius = r)
        drawRoundRect(PillGreen.copy(alpha = 0.35f), topLeft = Offset(body.width + 1.dp.toPx(), size.height * 0.3f),
            size = Size(nub, size.height * 0.4f), cornerRadius = CornerRadius(1.dp.toPx()))
    }
}

/** Accessory connected: Earbuds glyph | green battery ring. */
@Composable
fun PillEarbudsCompact(batteryPercent: Int?, modifier: Modifier = Modifier) {
    Wings(modifier, startInset = CompactIconPair.concentricInset(20.dp), inset = CompactIconPair.concentricInset(20.dp),
        leading = { CompactGlyph(FigmaExactGlyphCatalog.Earbuds, Color.White) },
        trailing = {
            val level = (batteryPercent ?: 0) / 100f
            Canvas(Modifier.size(20.dp)) {
                val w = 2.5.dp.toPx()
                val inset = w / 2
                val arc = Size(size.width - w, size.height - w)
                drawArc(TrackGray, 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(w))
                if (batteryPercent != null) {
                    drawArc(PillGreen, -90f, 360f * level, false, Offset(inset, inset), arc,
                        style = Stroke(w, cap = StrokeCap.Round))
                }
            }
        },
    )
}

private val PillRed = Color(0xFFFF453A)
private val PillOrange = Color(0xFFFF9F0A)

/** Ringer alert (system v7 recording): Silent = white bell.slash on a red capsule + red label; Ring = white bell + white label. */
@Composable
fun PillRingerCompact(mode: RingerModeType, modifier: Modifier = Modifier) {
    val (label, labelColor) = ringerLabel(mode)
    // Ref 486215: capsule 53x23.5 at x 8.2, labels end 12.3 from the edge.
    CompactPillSlots(modifier, startInset = 8.dp, endInset = 12.dp, leading = {
        if (mode == RingerModeType.SILENT) {
            Box(
                Modifier.size(width = 53.dp, height = 23.5.dp).clip(RoundedCornerShape(percent = 50)).background(PillRed),
                contentAlignment = Alignment.Center
            ) { RingerModeGlyph(mode = mode, tint = Color.White, glyphSize = 16.dp) }
        } else {
            // Ref 486215 pixels: bell ~13 pt wide 13 pt from the edge, label ~14 pt.
            if (mode == RingerModeType.NORMAL) CompactGlyph(com.blur.notch.notificationbar.ui.components.PillGlyph.Bell, labelColor)
            else Box(Modifier.padding(start = 1.dp)) { RingerModeGlyph(mode = mode, tint = labelColor, glyphSize = IslandLayout.compactInk) }
        }
    }, trailing = {
        Text(label, color = labelColor, style = compactText.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium))
    })
}

@Composable
private fun ringerLabel(mode: RingerModeType): Pair<String, Color> = when (mode) {
    RingerModeType.SILENT -> stringResource(R.string.w4i_i_silent) to PillRed
    RingerModeType.VIBRATE -> stringResource(R.string.w4i_i_vibrate) to PillOrange
    RingerModeType.NORMAL -> stringResource(R.string.w4i_i_ring) to Color.White
}

/**
 * system large ringer (v1): opens with the new glyph and the old label dimmed and blurred; once the
 * system confirms, the new label sharpens in and the bell rings (or the slashed bell pops).
 */
@Composable
fun PillRingerLarge(mode: RingerModeType, confirmed: Boolean, modifier: Modifier = Modifier) {
    val (label, labelColor) = ringerLabel(mode)
    val (oldLabel, oldColor) = ringerLabel(if (mode == RingerModeType.NORMAL) RingerModeType.SILENT else RingerModeType.NORMAL)
    val settle = remember { androidx.compose.animation.core.Animatable(if (confirmed) 1f else 0f) }
    LaunchedEffect(confirmed) {
        if (confirmed) settle.animateTo(1f, androidx.compose.animation.core.tween(650, easing = androidx.compose.animation.core.LinearEasing))
    }
    val blurPx = with(androidx.compose.ui.platform.LocalDensity.current) { 7.dp.toPx() }
    Row(
        // Ref 387840 ratios: glyph 0.36 of the height at x 18, label ends 17 from the edge.
        modifier.fillMaxSize().padding(start = 18.dp, end = 17.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RingerModeGlyph(
            mode = mode,
            tint = labelColor,
            glyphSize = 20.dp,
            modifier = Modifier.graphicsLayer {
                val p = settle.value
                alpha = 0.55f + 0.45f * kotlin.math.min(1f, p * 3f)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.1f)
                if (mode == RingerModeType.SILENT) {
                    val pop = 1f + 0.18f * kotlin.math.sin(kotlin.math.min(1f, p * 1.6f) * kotlin.math.PI.toFloat())
                    scaleX = pop; scaleY = pop
                } else {
                    rotationZ = kotlin.math.sin(p * 4f * kotlin.math.PI.toFloat()) * 16f * (1f - p)
                }
            }
        )
        Box(contentAlignment = Alignment.CenterEnd) {
            val labelStyle = compactText.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Text(oldLabel, color = oldColor, style = labelStyle, modifier = Modifier.graphicsLayer {
                val c = kotlin.math.min(1f, settle.value * 2.5f)
                alpha = 0.5f * (1f - c)
                if (android.os.Build.VERSION.SDK_INT >= 31) renderEffect = androidx.compose.ui.graphics.BlurEffect(blurPx, blurPx)
            })
            Text(label, color = labelColor, style = labelStyle, modifier = Modifier.graphicsLayer {
                val c = kotlin.math.min(1f, settle.value * 2.5f)
                alpha = c
                val r = (1f - c) * blurPx
                if (android.os.Build.VERSION.SDK_INT >= 31 && r > 0.5f) renderEffect = androidx.compose.ui.graphics.BlurEffect(r, r)
            })
        }
    }
}

/** S1 attached minimal: a 12.5 pt red dot concentric with the leading cap, breathing 1.0↔1.12 / 0.8↔1.0 every ~1.8 s. */
@Composable
fun PillRecordingDot(reduceMotion: Boolean, modifier: Modifier = Modifier) {
    val breath = if (reduceMotion) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "rec_dot")
        .animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "rec_dot_breath"
        )
    CompactPillSlots(modifier, startInset = CompactIconPair.concentricInset(12.5.dp), endInset = 0.dp, leading = {
        Box(
            Modifier
                .size(12.5.dp)
                .graphicsLayer {
                    // Ref videos: 12.3-14.3 pt; reduced motion rests at the small end, fully opaque.
                    val b = breath?.value ?: 0f
                    val s = 1f + 0.12f * b
                    scaleX = s; scaleY = s
                    alpha = if (breath == null) 1f else 0.8f + 0.2f * b
                }
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(PillRed)
        )
    }, trailing = {})
}

/** Leading glyph of an activity, used in the split main pill and the detached bubble (S2/S3); [state] covers kind-less mains (call, music). */
@Composable
fun ActivityGlyph(
    kind: com.blur.notch.notificationbar.data.model.LiveActivityKind?,
    modifier: Modifier = Modifier,
    state: com.blur.notch.notificationbar.ui.components.IslandDemoState? = null,
    size: androidx.compose.ui.unit.Dp = 16.dp,
) {
    val glyph = kind?.let(::activityGlyph) ?: state?.let(::stateGlyph)
    when {
        glyph == null -> Unit
        glyph.first == null -> Box(modifier.size(12.dp).clip(androidx.compose.foundation.shape.CircleShape).background(com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red))
        // [size] is the box of the matching app icon; the ink keeps the same ratio in the pill, bubble and badge.
        else -> CompactGlyph(glyph.first!!, glyph.second, modifier, ink = size * (IslandLayout.compactInk / IslandLayout.compactGlyph))
    }
}

private typealias ActivityGlyphSpec = Pair<com.blur.notch.notificationbar.ui.components.PillGlyph?, Color>

// null glyph = the red recording dot.
private fun activityGlyph(kind: com.blur.notch.notificationbar.data.model.LiveActivityKind): ActivityGlyphSpec {
    return when (kind) {
        com.blur.notch.notificationbar.data.model.LiveActivityKind.TIMER -> com.blur.notch.notificationbar.ui.components.PillGlyph.Timer to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
        com.blur.notch.notificationbar.data.model.LiveActivityKind.STOPWATCH -> com.blur.notch.notificationbar.ui.components.PillGlyph.Stopwatch to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
        com.blur.notch.notificationbar.data.model.LiveActivityKind.ALARM -> com.blur.notch.notificationbar.ui.components.PillGlyph.Bell to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
        com.blur.notch.notificationbar.data.model.LiveActivityKind.SCREEN_RECORDING, com.blur.notch.notificationbar.data.model.LiveActivityKind.VOICE_MEMO -> null to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red
        com.blur.notch.notificationbar.data.model.LiveActivityKind.NAVIGATION -> com.blur.notch.notificationbar.ui.components.PillGlyph.NavigationStraight to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue
        com.blur.notch.notificationbar.data.model.LiveActivityKind.TRANSIT_ROUTE_ALERT -> com.blur.notch.notificationbar.ui.components.PillGlyph.TransitTrain to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.data.model.LiveActivityKind.DELIVERY -> com.blur.notch.notificationbar.ui.components.PillGlyph.Car to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
        com.blur.notch.notificationbar.data.model.LiveActivityKind.RIDE -> com.blur.notch.notificationbar.ui.components.PillGlyph.Car to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.data.model.LiveActivityKind.FLIGHT -> com.blur.notch.notificationbar.ui.components.PillGlyph.Airplane to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.teal
        com.blur.notch.notificationbar.data.model.LiveActivityKind.SPORTS -> com.blur.notch.notificationbar.ui.components.PillGlyph.Star to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.yellow
        com.blur.notch.notificationbar.data.model.LiveActivityKind.SHORTCUT -> com.blur.notch.notificationbar.ui.components.PillGlyph.Shortcut to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.indigo
        com.blur.notch.notificationbar.data.model.LiveActivityKind.FOCUS_MODE -> com.blur.notch.notificationbar.ui.components.PillGlyph.Moon to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.indigo
        com.blur.notch.notificationbar.data.model.LiveActivityKind.AIR_DROP -> com.blur.notch.notificationbar.ui.components.PillGlyph.NearbyShare to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue
        com.blur.notch.notificationbar.data.model.LiveActivityKind.EARBUDS -> com.blur.notch.notificationbar.ui.components.PillGlyph.Earbuds to Color.White
        com.blur.notch.notificationbar.data.model.LiveActivityKind.SATELLITE -> com.blur.notch.notificationbar.ui.components.PillGlyph.Satellite to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.data.model.LiveActivityKind.FIND_MY -> com.blur.notch.notificationbar.ui.components.PillGlyph.Location to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.data.model.LiveActivityKind.MOVED_TO_PHONE -> com.blur.notch.notificationbar.ui.components.PillGlyph.AudioRoute to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue
        com.blur.notch.notificationbar.data.model.LiveActivityKind.AIRPLANE_ALERT -> com.blur.notch.notificationbar.ui.components.PillGlyph.Airplane to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
        com.blur.notch.notificationbar.data.model.LiveActivityKind.SCREEN_MIRRORING_ALERT -> com.blur.notch.notificationbar.ui.components.PillGlyph.ScreenMirroring to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue
        com.blur.notch.notificationbar.data.model.LiveActivityKind.MOBILE_DATA_ALERT -> com.blur.notch.notificationbar.ui.components.PillGlyph.Cellular to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.data.model.LiveActivityKind.DOWNLOAD -> com.blur.notch.notificationbar.ui.components.PillGlyph.Globe to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue
        com.blur.notch.notificationbar.data.model.LiveActivityKind.WEATHER -> com.blur.notch.notificationbar.ui.components.PillGlyph.Globe to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.teal
        com.blur.notch.notificationbar.data.model.LiveActivityKind.FLASHLIGHT -> com.blur.notch.notificationbar.ui.components.PillGlyph.Torch to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.yellow
        com.blur.notch.notificationbar.data.model.LiveActivityKind.HOTSPOT -> com.blur.notch.notificationbar.ui.components.PillGlyph.PersonalHotspot to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.data.model.LiveActivityKind.FACE_UNLOCK -> com.blur.notch.notificationbar.ui.components.PillGlyph.FaceCheck to Color.White
        com.blur.notch.notificationbar.data.model.LiveActivityKind.ASK_AI -> com.blur.notch.notificationbar.ui.components.PillGlyph.Sparkles to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.purple
        com.blur.notch.notificationbar.data.model.LiveActivityKind.VOLUME_ALERT -> com.blur.notch.notificationbar.ui.components.PillGlyph.Speaker to Color.White
        com.blur.notch.notificationbar.data.model.LiveActivityKind.SYSTEM_EVENT -> com.blur.notch.notificationbar.ui.components.PillGlyph.Settings to Color.White
        com.blur.notch.notificationbar.data.model.LiveActivityKind.PRIVACY_INDICATOR -> com.blur.notch.notificationbar.ui.components.PillGlyph.Camera to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.data.model.LiveActivityKind.LIVE_UPDATE -> com.blur.notch.notificationbar.ui.components.PillGlyph.Bell to Color.White
    }
}

private fun stateGlyph(state: com.blur.notch.notificationbar.ui.components.IslandDemoState): ActivityGlyphSpec? {
    return when (state) {
        com.blur.notch.notificationbar.ui.components.IslandDemoState.CallCompact, com.blur.notch.notificationbar.ui.components.IslandDemoState.CallExpanded, com.blur.notch.notificationbar.ui.components.IslandDemoState.OngoingCallBanner -> com.blur.notch.notificationbar.ui.components.PillGlyph.Phone to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.ui.components.IslandDemoState.MusicCompact, com.blur.notch.notificationbar.ui.components.IslandDemoState.MusicExpanded -> com.blur.notch.notificationbar.ui.components.PillGlyph.Music to Color.White
        com.blur.notch.notificationbar.ui.components.IslandDemoState.ScreenRecordingCompact, com.blur.notch.notificationbar.ui.components.IslandDemoState.VoiceMemoCompact -> null to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red
        com.blur.notch.notificationbar.ui.components.IslandDemoState.TimerCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.Timer to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
        com.blur.notch.notificationbar.ui.components.IslandDemoState.NavigationCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.NavigationStraight to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue
        com.blur.notch.notificationbar.ui.components.IslandDemoState.DeliveryCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.Car to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
        com.blur.notch.notificationbar.ui.components.IslandDemoState.FlightCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.Airplane to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.teal
        com.blur.notch.notificationbar.ui.components.IslandDemoState.SportsCompact, com.blur.notch.notificationbar.ui.components.IslandDemoState.BasketballCompact, com.blur.notch.notificationbar.ui.components.IslandDemoState.CricketCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.Star to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.yellow
        com.blur.notch.notificationbar.ui.components.IslandDemoState.ChargingCompact, com.blur.notch.notificationbar.ui.components.IslandDemoState.LowBatteryCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.Charging to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.ui.components.IslandDemoState.HotspotCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.PersonalHotspot to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
        com.blur.notch.notificationbar.ui.components.IslandDemoState.FlashlightCompact -> com.blur.notch.notificationbar.ui.components.PillGlyph.Torch to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.yellow
        com.blur.notch.notificationbar.ui.components.IslandDemoState.BluetoothConnected, com.blur.notch.notificationbar.ui.components.IslandDemoState.BluetoothConnecting -> com.blur.notch.notificationbar.ui.components.PillGlyph.Bluetooth to com.blur.notch.notificationbar.ui.island.kit.IslandAccent.blue
        else -> null
    }
}
