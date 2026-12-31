package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIslandSpec
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import com.blur.notch.notificationbar.R
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val TimerTint = IslandAccent.orange.copy(alpha = 0.25f)

enum class PillTimerSecondary { Reset, Cancel, Lap, AddMinute }

/** system stopwatch/timer expanded: vendor-measured 377x87 shell, pause/play + reset/cancel leading, orange time trailing. */
@Composable
fun PillTimerExpanded(
    timeText: String,
    isRunning: Boolean,
    secondary: PillTimerSecondary,
    modifier: Modifier = Modifier,
    onToggleRunning: (() -> Unit)? = {},
    onSecondary: (() -> Unit)? = {},
) {
    Row(
        // Ref 439310 pixels: 86 tall, 50 pt buttons at x 17 with an 11 pt gap, digits ~31 pt Regular 30 pt from the edge.
        modifier.fillMaxWidth().height(PillIslandSpec.timerExpandedHeight.dp).padding(horizontal = IslandLayout.controlInset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        if (onToggleRunning != null) IslandRoundControl(
            glyph = if (isRunning) PillGlyph.Pause else PillGlyph.Play, onClick = onToggleRunning,
            // Ref 439310: pause bars 22.5 tall, reset arrow 28.7, close x 19.4.
            contentDescription = if (isRunning) stringResource(R.string.live_pause) else stringResource(R.string.home_action_resume), size = 50.dp, glyphSize = 22.5.dp, fill = TimerTint, tint = IslandAccent.orange
        )
        if (onSecondary != null) {
            if (secondary == PillTimerSecondary.AddMinute) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(TimerTint)
                        .clickable(onClick = onSecondary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.timer_add_one_minute),
                        style = IslandType.caption.copy(
                            color = IslandAccent.orange,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            } else {
                IslandRoundControl(
                    glyph = when (secondary) {
                        PillTimerSecondary.Reset -> PillGlyph.Reset
                        PillTimerSecondary.Cancel -> PillGlyph.Close
                        PillTimerSecondary.Lap -> PillGlyph.Stopwatch
                        PillTimerSecondary.AddMinute -> PillGlyph.Timer
                    },
                    onClick = onSecondary,
                    contentDescription = secondary.name,
                    size = 50.dp,
                    glyphSize = if (secondary == PillTimerSecondary.Cancel) 19.5.dp else 28.dp,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        val timeStyle = IslandType.hero.copy(
            color = IslandAccent.orange,
            fontSize = 31.sp,
            lineHeight = 36.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
            fontFeatureSettings = "tnum",
        )
        if (timeText.contains('.')) Text(timeText, style = timeStyle, maxLines = 1)
        else com.blur.notch.notificationbar.ui.island.kit.IslandRollingText(timeText, timeStyle)
    }
}

/** Firing alarm: alarm tile, the alarm time over "Alarm", orange snooze + stop. Time comes from the source; blank omits it. */
private val AlarmOrange = Color(0xFFEE8133) // sampled from ref 465525 f0340

/** Filled system alarm clock: orange face + bells + legs, black hands; fills its box. */
@Composable
private fun AlarmClockGlyph(size: androidx.compose.ui.unit.Dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val w = this.size.width
        val c = androidx.compose.ui.geometry.Offset(w * 0.5f, w * 0.55f)
        val r = w * 0.38f
        val stroke = w * 0.08f
        // legs
        drawLine(AlarmOrange, androidx.compose.ui.geometry.Offset(w * 0.30f, w * 0.85f), androidx.compose.ui.geometry.Offset(w * 0.18f, w * 0.98f), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(AlarmOrange, androidx.compose.ui.geometry.Offset(w * 0.70f, w * 0.85f), androidx.compose.ui.geometry.Offset(w * 0.82f, w * 0.98f), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
        // bells
        drawArc(AlarmOrange, 180f, 180f, true, androidx.compose.ui.geometry.Offset(w * 0.02f, w * 0.06f), androidx.compose.ui.geometry.Size(w * 0.30f, w * 0.26f))
        drawArc(AlarmOrange, 180f, 180f, true, androidx.compose.ui.geometry.Offset(w * 0.68f, w * 0.06f), androidx.compose.ui.geometry.Size(w * 0.30f, w * 0.26f))
        drawCircle(AlarmOrange, r, c)
        // hands
        drawLine(Color.Black, c, androidx.compose.ui.geometry.Offset(c.x, c.y - r * 0.62f), stroke * 0.9f, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(Color.Black, c, androidx.compose.ui.geometry.Offset(c.x + r * 0.5f, c.y), stroke * 0.9f, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** system snooze: a large Z with two smaller z stepping down-right. */
@Composable
private fun SnoozeGlyph() {
    Box(Modifier.size(24.dp)) {
        val st = IslandType.value.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = AlarmOrange)
        // Ref 465525: big Z top-left, small z bottom-left, larger Z right-middle, tight cluster.
        androidx.compose.material3.Text("Z", style = st.copy(fontSize = 13.sp, lineHeight = 13.sp), modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp))
        androidx.compose.material3.Text("z", style = st.copy(fontSize = 10.sp, lineHeight = 10.sp), modifier = Modifier.align(Alignment.BottomStart).padding(start = 3.dp))
        androidx.compose.material3.Text("Z", style = st.copy(fontSize = 15.sp, lineHeight = 15.sp), modifier = Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
fun IslandAlarmExpanded(
    time: String,
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.w4i_i_alarm),
    snoozeLabel: String = stringResource(R.string.w4i_i_snooze),
    onSnooze: (() -> Unit)? = {},
    onStop: (() -> Unit)? = {},
) {
    // Ref 465525 f0340: one row, 32 pt orange alarm clock at x 22, title + dim time on one baseline, Zzz + x circles 44 pt.
    Row(
        modifier.fillMaxWidth().height(PillIslandSpec.timerExpandedHeight.dp).padding(horizontal = IslandLayout.controlInset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AlarmClockGlyph(32.dp)
        Spacer(Modifier.size(14.dp))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
            androidx.compose.material3.Text(title, color = AlarmOrange, maxLines = 1,
                style = IslandType.value.copy(fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                modifier = Modifier.alignByBaseline())
            if (time.isNotBlank()) {
                Spacer(Modifier.size(6.dp))
                androidx.compose.material3.Text(time, color = AlarmOrange.copy(alpha = 0.6f), maxLines = 1,
                    style = IslandType.value.copy(fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Normal, fontFeatureSettings = "tnum"),
                    modifier = Modifier.alignByBaseline())
            }
        }
        if (onSnooze != null) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(AlarmOrange.copy(alpha = 0.3f))
                .clickable(onClickLabel = snoozeLabel, onClick = onSnooze), contentAlignment = Alignment.Center) { SnoozeGlyph() }
        }
        if (onSnooze != null && onStop != null) Spacer(Modifier.size(8.dp))
        if (onStop != null) {
            IslandRoundControl(PillGlyph.Close, onStop, stringResource(R.string.style_trial_stop), size = 44.dp, glyphSize = 16.dp, fill = Color(0xFF3A3A3C))
        }
    }
}

/** Live elapsed milliseconds from an elapsedRealtime base; ticks every frame only while running. */
@Composable
fun rememberStopwatchMillis(baseElapsedRealtime: Long, running: Boolean): Long {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(baseElapsedRealtime, running) {
        now = SystemClock.elapsedRealtime()
        while (running) withFrameMillis { now = SystemClock.elapsedRealtime() }
    }
    return (now - baseElapsedRealtime).coerceAtLeast(0L)
}

/** system stopwatch format: MM:SS.cc (hours prepended past 60 min). */
fun formatStopwatch(millis: Long): String {
    val totalSeconds = millis / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds / 60) % 60
    val s = totalSeconds % 60
    val cs = (millis % 1000) / 10
    return if (h > 0) "%d:%02d:%02d.%02d".format(h, m, s, cs) else "%02d:%02d.%02d".format(m, s, cs)
}

/** system timer format: M:SS, H:MM:SS past an hour. */
fun formatTimer(seconds: Long): String {
    val v = seconds.coerceAtLeast(0L)
    val h = v / 3600
    return if (h > 0) "%d:%02d:%02d".format(h, (v / 60) % 60, v % 60) else "%d:%02d".format(v / 60, v % 60)
}
