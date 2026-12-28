package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.IslandActionPill
import com.blur.notch.notificationbar.ui.components.IslandActionStyle
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width

/** Earbuds: name + one 36 ring per known battery (L / R / Case); unknown batteries are omitted. */
@Composable
fun ExpandedEarbudsCard(
    name: String,
    subtitle: String?,
    batteries: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
) {
    IslandExpandedScaffold(
        modifier = modifier,
        title = name,
        subtitle = subtitle,
        leading = { com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile(PillGlyph.Earbuds, Color.White) },
        // One overall value sits in the header; a tall card for a single ring was mostly empty.
        trailing = if (batteries.singleOrNull()?.first != "Battery") null else {{
            val percent = batteries.first().second
            com.blur.notch.notificationbar.ui.island.kit.IslandBatteryValue(percent,
                if (percent <= 20) com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red else com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green)
        }},
        body = if (batteries.isEmpty() || batteries.singleOrNull()?.first == "Battery") null else {{
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                batteries.forEach { (label, percent) ->
                    val accent = if (percent <= 20) com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red else com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(IslandLayout.textGap * 2)
                    ) {
                        com.blur.notch.notificationbar.ui.island.kit.IslandProgressRing(percent / 100f, accent)
                        IslandLine("${earbudLabel(label)} $percent%", IslandType.caption)
                    }
                }
            }
        }}
    )
}

/** Parser keys stay English; only the shown text is localized. */
@Composable
private fun earbudLabel(key: String): String = when (key) {
    "Case" -> stringResource(R.string.w4i_i_case)
    "Battery" -> stringResource(R.string.w4i_i_battery)
    else -> key
}

private val EarbudBattery = Regex("""\b(L|R|Left|Right|Case)\s*:?\s*(\d{1,3})\s*%""", RegexOption.IGNORE_CASE)

/** "L 80% · R 78%" + "Case 64%" -> [(L,80),(R,78),(Case,64)]; [fallbackPercent] is a single overall reading. */
fun earbudBatteries(vararg sources: String?, fallbackPercent: Int? = null): List<Pair<String, Int>> {
    val parsed = sources.filterNotNull().flatMap { EarbudBattery.findAll(it).toList() }.map { m ->
        val label = when (m.groupValues[1].lowercase()) { "l", "left" -> "L"; "r", "right" -> "R"; else -> "Case" }
        label to m.groupValues[2].toInt().coerceIn(0, 100)
    }.distinctBy { it.first }
    return parsed.ifEmpty { listOfNotNull(fallbackPercent?.takeIf { it in 0..100 }?.let { "Battery" to it }) }
}

@Composable
fun ExpandedMapNavigationCard(
    maneuver: String = "Turn right on Grand Ave",
    distanceRemaining: String = "200 m",
    eta: String = "12:45 PM",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = IslandReferenceTokens.ExpandedPaddingHorizontal,
                vertical = IslandReferenceTokens.ExpandedPaddingVertical
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(IslandReferenceTokens.NavigationCyan.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                PillIcon(
                    glyph = PillGlyph.NavigationRight,
                    tint = IslandReferenceTokens.NavigationCyan,
                    size = 24.dp
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(
                    text = maneuver,
                    style = IslandReferenceTokens.ExpandedTitle
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.w4i_i_nav_eta, distanceRemaining, eta),
                    style = IslandReferenceTokens.ExpandedSubtitle.copy(
                        color = IslandReferenceTokens.NavigationCyan,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
fun ExpandedRecordingCard(
    isScreen: Boolean,
    durationSeconds: Long,
    modifier: Modifier = Modifier,
    onStop: () -> Unit = {}
) {
    val time = "%02d:%02d".format(durationSeconds / 60, durationSeconds % 60)
    if (isScreen) PillRecordingBanner(time, stringResource(R.string.live_payload_screen_recording), modifier) {
        IslandStopButton(onStop, stringResource(R.string.w4i_i_stop_screen_recording))
    } else PillVoiceMemoBanner(durationSeconds, modifier, onStop)
}

private val BannerText = IslandType.title.copy(fontSize = 17.5.sp, lineHeight = 20.6.sp, fontWeight = FontWeight.Medium)

/** system recording banner (photos 23-22-52, 23-22-55): 14 pt dot + time over the title, 28 pt text inset, 83.3 tall. */
@Composable
fun PillRecordingBanner(
    time: String,
    title: String,
    modifier: Modifier = Modifier,
    dimStatus: Boolean = false,
    trailing: @Composable () -> Unit,
) {
    val red = IslandReferenceTokens.RecordingRed.copy(alpha = if (dimStatus) 0.5f else 1f)
    Row(modifier.fillMaxWidth().height(83.3.dp).padding(horizontal = IslandLayout.controlInset), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            // A saved recording has no running time: no dot hanging on a line of its own.
            if (time.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).clip(CircleShape).background(red))
                Spacer(Modifier.width(8.dp))
                Text(time, style = BannerText.copy(color = red, fontFeatureSettings = "tnum"), maxLines = 1)
            }
            Text(title, style = BannerText, maxLines = 1)
        }
        trailing()
    }
}

/** system "Recording Saved to Photos" (photo 23-22-55): bright status, 52 pt rounded thumbnail trailing. */
@Composable
fun PillRecordingSavedBanner(durationSeconds: Long?, thumbnail: androidx.compose.ui.graphics.ImageBitmap?, modifier: Modifier = Modifier) {
    // No duration in the saved notification: the time line stays empty rather than inventing one (D-29).
    val time = durationSeconds?.let { "%02d:%02d".format(it / 60, it % 60) }.orEmpty()
    PillRecordingBanner(time, stringResource(R.string.w4i_i_recording_saved), modifier) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(IslandLayout.artworkRadius)).background(IslandLayout.surfaceRaised)) {
            if (thumbnail != null) androidx.compose.foundation.Image(thumbnail, null, Modifier.fillMaxWidth().fillMaxHeight(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        }
    }
}

/** system Voice Memos expanded (photo 23-22-03): red live waveform with a grey dotted tail, red time, stop. */
@Composable
fun PillVoiceMemoBanner(durationSeconds: Long, modifier: Modifier = Modifier, onStop: () -> Unit = {}) {
    val red = IslandReferenceTokens.RecordingRed
    Row(modifier.fillMaxWidth().height(83.3.dp).padding(horizontal = IslandLayout.controlInset), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            com.blur.notch.notificationbar.ui.components.VoiceMemoWaveform(red, barWidth = 3.6.dp, pitch = 6.6.dp, maxHeight = 32.dp, bars = 14, tailDots = 11)
        }
        Text("%d:%02d".format(durationSeconds / 60, durationSeconds % 60), style = BannerText.copy(fontSize = 20.sp, lineHeight = 24.sp, color = red, fontFeatureSettings = "tnum"))
        Spacer(Modifier.width(14.dp))
        IslandStopButton(onStop, stringResource(R.string.w4i_i_stop_voice_memo), size = 51.5.dp)
    }
}

/** vendor's record stop: 52 ring with a red rounded square, concentric with the 44 corner. */
@Composable
fun IslandStopButton(onClick: () -> Unit, contentDescription: String, size: androidx.compose.ui.unit.Dp = 54.dp) {
    Box(
        Modifier
            .size(size) // ref photos: 54 ring (voice memo 51.5), 21 red square
            .clip(CircleShape)
            .border(3.dp, Color.White, CircleShape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(21.dp).clip(RoundedCornerShape(5.dp)).background(IslandReferenceTokens.RecordingRed))
    }
}
