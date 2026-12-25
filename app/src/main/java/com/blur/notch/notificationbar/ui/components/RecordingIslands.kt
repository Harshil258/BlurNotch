package com.blur.notch.notificationbar.ui.components

import androidx.compose.runtime.remember
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.theme.IslandColors
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts

/**
 * =============================================================================
 * RECORDING ISLANDS (SCREEN RECORDING & VOICE RECORDING)
 *
 * Faithfully mirrors the reference layout 6.61:
 * - layout_notch_big_screen_recording.xml & relSmallScreenRecordingLayout
 * - layout_notch_big_voice_recording.xml & relSmallVoiceRecordLayout
 * =============================================================================
 */

// -----------------------------------------------------------------------------
// SCREEN RECORDING
// -----------------------------------------------------------------------------
@Composable
fun ScreenRecordingIslandExpanded(
    durationText: String = "00:32",
    title: String = "Screen Recording",
    subtitle: String = "",
    isPaused: Boolean = false,
    onStop: () -> Unit = {},
    onPauseResume: (() -> Unit)? = null,
    onOpenApp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Column: matches reference layout_notch_big_screen_recording
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClick = onOpenApp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Top Row: 10sdp red oval dot + 11sdp red duration text (matches linScRecorderTime)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF3B30))
                )
                Text(
                    text = durationText,
                    color = Color(0xFFFF3B30),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = IslandReferenceFonts.Text
                )
            }

            // Bottom Row: 13sdp Title (matches txtTitleScrnRecord)
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = IslandReferenceFonts.Text,
                maxLines = 1
            )
        }

        // Right Button: 35sdp circular stop button with white square inside (matches btnStopScrnRecording / ic_stop)
        if (canRenderIslandControl(IslandControlAction.ScreenRecordingStop)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF3B30))
                    .clickable(role = Role.Button, onClick = onStop)
                    .semantics { contentDescription = "Stop screen recording" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
fun ScreenRecordingIslandCompact(
    durationText: String = "0:24",
    isPaused: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "compactScreenPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPaused || com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current) 1f else 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Leading: pulsing red dot + time
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .graphicsLayer { alpha = pulseAlpha }
                    .clip(CircleShape)
                    .background(Color(0xFFFF3B30))
            )
            Text(
                text = durationText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = IslandReferenceFonts.Text
            )
        }

        // Trailing: red recording waveform
        RecordingWaveformMini(
            color = if (isPaused) Color(0xFFFF9F0A) else Color(0xFFFF3B30),
            isAnimating = !isPaused
        )
    }
}

// -----------------------------------------------------------------------------
// VOICE RECORDING
// -----------------------------------------------------------------------------
@Composable
fun VoiceRecordingIslandExpanded(
    durationText: String = "00:15",
    title: String = "Voice Memo",
    isPaused: Boolean = false,
    onStop: () -> Unit = {},
    onPauseResume: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left Column: matches reference layout_notch_big_voice_recording
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Top: Red dot + time text in red (matches textVoiceRecordTime)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF3B30))
                )
                Text(
                    text = durationText,
                    color = Color(0xFFFF3B30),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = IslandReferenceFonts.Text
                )
            }

            // Bottom: Title in 14sp white
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = IslandReferenceFonts.Text,
                maxLines = 1
            )
        }

        // Right Stop Button: 35sdp red circle with white square inside (matches btnStopVoiceRecord / ic_stop)
        if (canRenderIslandControl(IslandControlAction.VoiceMemoStop)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF3B30))
                    .clickable(role = Role.Button, onClick = onStop)
                    .semantics { contentDescription = "Stop voice recording" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(13.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
fun VoiceRecordingIslandCompact(
    durationText: String = "00:15",
    isPaused: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Ref photo 23-22-03 2: red waveform 41 pt wide at x 10, red time 15 pt ending 10.7 from the edge.
    val tint = if (isPaused) Color(0xFFFF9F0A) else Color(0xFFFF3B30)
    com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(modifier, startInset = 10.dp, endInset = 10.7.dp, leading = {
        VoiceMemoWaveform(tint, barWidth = 1.6.dp, pitch = 2.65.dp, maxHeight = 19.dp, bars = 16, animate = !isPaused)
    }, trailing = {
        Text(
            text = durationText.removePrefix("0").ifEmpty { "0" },
            color = tint,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = IslandReferenceFonts.Text,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
        )
    })
}

private val VoiceMemoLevels = floatArrayOf(.31f, .44f, .77f, .67f, 1f, .35f, .4f, .83f, .69f, .23f, .33f, .4f, .58f, .17f, .9f, .5f)

/** Voice Memos level bars (newest right), optionally followed by a grey dotted tail; scrolls while recording. */
@Composable
fun VoiceMemoWaveform(
    color: Color,
    barWidth: androidx.compose.ui.unit.Dp,
    pitch: androidx.compose.ui.unit.Dp,
    maxHeight: androidx.compose.ui.unit.Dp,
    bars: Int,
    modifier: Modifier = Modifier,
    tailDots: Int = 0,
    animate: Boolean = true,
) {
    val step = if (animate && !com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current) {
        val t = rememberInfiniteTransition(label = "vm_wave").animateFloat(0f, VoiceMemoLevels.size.toFloat(),
            infiniteRepeatable(tween(VoiceMemoLevels.size * 120, easing = androidx.compose.animation.core.LinearEasing)), label = "vm_step")
        remember(t) { androidx.compose.runtime.derivedStateOf { t.value.toInt() } }
    } else null
    Canvas(modifier.size(width = pitch * (bars + tailDots), height = maxHeight)) {
        val shift = step?.value ?: 0 // read while drawing: redraws once per step, never recomposes
        val bw = barWidth.toPx(); val p = pitch.toPx(); val cy = size.height / 2f
        for (i in 0 until bars) {
            val h = (VoiceMemoLevels[(i + shift) % VoiceMemoLevels.size] * size.height).coerceAtLeast(bw)
            drawRoundRect(color, Offset(i * p, cy - h / 2f), Size(bw, h), CornerRadius(bw / 2f))
        }
        for (i in 0 until tailDots) drawCircle(Color.White.copy(alpha = 0.3f), bw * 0.4f, Offset((bars + i) * p + bw / 2f, cy))
    }
}

/**
 * Animated mini waveform bars for compact and expanded recording views
 */
@Composable
fun RecordingWaveformMini(
    color: Color = Color(0xFFFF3B30),
    isAnimating: Boolean = true,
    modifier: Modifier = Modifier.size(width = 18.dp, height = 12.dp)
) {
    val animate = isAnimating && !com.blur.notch.notificationbar.ui.motion.LocalReducedMotion.current
    val transition = rememberInfiniteTransition(label = "waveformAnim")
    val b1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val b2 by transition.animateFloat(
        initialValue = 0.8f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(550, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val b3 by transition.animateFloat(
        initialValue = 0.4f, targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )
    val b4 by transition.animateFloat(
        initialValue = 0.7f, targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b4"
    )

    Canvas(modifier = modifier) {
        val barWidth = 2.dp.toPx()
        val spacing = (size.width - (barWidth * 4)) / 3f
        val heights = if (animate) {
            floatArrayOf(b1, b2, b3, b4)
        } else {
            floatArrayOf(0.4f, 0.4f, 0.4f, 0.4f)
        }

        for (i in 0 until 4) {
            val barH = (size.height * heights[i]).coerceAtLeast(2.dp.toPx())
            val x = i * (barWidth + spacing)
            val y = (size.height - barH) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

