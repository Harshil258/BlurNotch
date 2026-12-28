package com.blur.notch.notificationbar.ui.island.compact

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.island.model.CompactLiveActivityModel
import com.blur.notch.notificationbar.ui.island.primitives.ReferenceWaveformView
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CompactTimerPill(
    timeText: String,
    modifier: Modifier = Modifier,
    stopwatch: Boolean = false,
    centiseconds: Int? = null,
) {
    val orange = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange
    CompactPillSlots(
        modifier = modifier,
        startInset = CompactIconPair.leadingInset,
        endInset = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.compactDigitsTrailingInset,
        leading = {
            // Ref photo 23-03-12: outline orange stopwatch (not the filled reference-app clock), 22 x 24 at x 6.7.
            CompactGlyph(if (stopwatch) PillGlyph.Stopwatch else PillGlyph.Timer, orange)
        }, trailing = {
            val digits = com.blur.notch.notificationbar.ui.island.tokens.IslandType.compactValue.copy(color = orange, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
            if (centiseconds == null) {
                // Ref photo 423069: regular-weight digits, not SemiBold.
                com.blur.notch.notificationbar.ui.island.kit.IslandRollingText(text = timeText, style = digits)
            } else Row(verticalAlignment = Alignment.Top) {
                // Ref photo 23-03-12: "0:07" cap 9.3 pt with raised hundredths at the cap top.
                com.blur.notch.notificationbar.ui.island.kit.IslandRollingText(text = timeText, style = digits.copy(fontSize = 14.sp, lineHeight = 17.sp))
                // #14: raised hundredths stay at the 11 sp compact floor; 1 dp aligns their cap top with the digits.
                Text("%02d".format(centiseconds), style = com.blur.notch.notificationbar.ui.island.tokens.IslandType.compactFraction.copy(color = orange), modifier = Modifier.padding(top = 1.dp))
            }
        },
    )
}

@Composable
fun CompactAlarmPill(
    timeText: String,
    modifier: Modifier = Modifier
) {
    // relSmallAlarmLayout: alarm_icon 18sdp marginStart 4sdp centerVertical
    // + alarm_time 11sdp pill_medium alarm_primary textAllCaps marginEnd 5sdp.
    CompactPillSlots(
        modifier = modifier,
        endInset = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.compactDigitsTrailingInset,
        leading = {
            Image(
                painter = painterResource(R.drawable.ref_alarm_glyph),
                contentDescription = null,
                modifier = Modifier.size(CompactIconPair.leadingSize)
            )
        },
        trailing = {
            Text(
                text = timeText,
                style = com.blur.notch.notificationbar.ui.island.tokens.IslandType.compactValue.copy(color = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange),
                maxLines = 1,
            )
        },
    )
}

@Composable
internal fun rememberChronometerSeconds(baseElapsedRealtime: Long, countDown: Boolean): Long {
    fun now(): Long = if (baseElapsedRealtime <= 0L) 0L else {
        val delta = (android.os.SystemClock.elapsedRealtime() - baseElapsedRealtime) / 1000L
        if (countDown) (-delta).coerceAtLeast(0L) else delta.coerceAtLeast(0L)
    }
    // Seeded with the current value: a 0 seed flashes "00:00" on the first frame of a collapse.
    val seconds by produceState(now(), baseElapsedRealtime, countDown) {
        while (true) {
            value = now()
            kotlinx.coroutines.delay(500L)
        }
    }
    return seconds
}

internal fun formatClockSeconds(seconds: Long): String =
    String.format("%02d:%02d", seconds / 60, seconds % 60)

/** Compact live activity: tinted glyph leading, tabular value trailing (ETA, distance, status); value omitted when unknown. */
@Composable
fun CompactLiveValuePill(
    glyph: PillGlyph,
    accent: Color,
    value: String?,
    modifier: Modifier = Modifier
) {
    // Same slots, insets, glyph box and digits as every other compact pill.
    CompactPillSlots(
        modifier = modifier,
        endInset = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.compactDigitsTrailingInset,
        leading = { CompactGlyph(glyph, accent) },
        trailing = {
            if (!value.isNullOrBlank()) com.blur.notch.notificationbar.ui.island.kit.IslandWingText(
                value,
                com.blur.notch.notificationbar.ui.island.tokens.IslandType.compactValue.copy(color = accent)
            )
        }
    )
}

/** Android 16 Live Update: app icon leading, shortCriticalText (else percent, else app name) trailing; never an empty pill. */
@Composable
fun CompactLiveUpdatePill(info: com.blur.notch.notificationbar.data.model.LiveActivityInfo?, title: String, modifier: Modifier = Modifier) {
    // A running timer shows its time. The app's name is never the value: the icon already says which app.
    val running = info != null && info.showChronometer && info.chronometerBaseElapsedRealtime > 0L
    val seconds = rememberChronometerSeconds(if (running) info!!.chronometerBaseElapsedRealtime else 0L, info?.chronometerCountDown == true)
    val value = info?.primaryMetric?.ifBlank { null }
        ?: formatClockSeconds(seconds).takeIf { running }
        ?: info?.progress?.takeIf { it in 0f..1f }?.let { "${(it * 100).toInt()}%" }
        ?: info?.statusBadgeText?.ifBlank { null }
    val done = info != null && !info.isRunning && info.progress == 1f
    CompactPillSlots(
        modifier = modifier,
        endInset = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.compactDigitsTrailingInset,
        leading = {
            com.blur.notch.notificationbar.ui.components.PackageIcon(
                packageName = info?.sourcePackage,
                modifier = Modifier.size(CompactIconPair.leadingSize).clip(CircleShape),
                contentDescription = null
            )
        },
        trailing = {
            com.blur.notch.notificationbar.ui.island.kit.IslandDoneMorph(done) {
                if (value != null) com.blur.notch.notificationbar.ui.island.kit.IslandWingText(
                    value, com.blur.notch.notificationbar.ui.island.tokens.IslandType.compactValue
                )
            }
        }
    )
}

@Composable
fun CompactRecordingPill(
    isScreen: Boolean,
    seconds: Long,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Leading: Recording Indicator Dot (matches reference screenRecordingDot #ff3b30)
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(IslandReferenceTokens.RecordingRed)
        )

        val minutes = seconds / 60
        val sec = seconds % 60
        val formatted = String.format("%02d:%02d", minutes, sec)

        // Trailing: Elapsed Recording Timer (matches reference small_textCount)
        com.blur.notch.notificationbar.ui.island.kit.IslandRollingText(
            text = formatted,
            style = IslandReferenceTokens.CompactTitle.copy(
                color = IslandReferenceTokens.RecordingRed,
                fontWeight = FontWeight.SemiBold,
                fontFamily = IslandReferenceFonts.Text
            )
        )
    }
}
