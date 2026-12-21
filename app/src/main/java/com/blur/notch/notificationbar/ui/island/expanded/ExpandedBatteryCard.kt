package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandAlertPill
import com.blur.notch.notificationbar.ui.island.kit.IslandBatteryValue
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
private fun ReferenceChargingBanner(label: String, glyph: PillGlyph, batteryPercent: Int?, accent: Color, modifier: Modifier = Modifier) =
    IslandAlertPill(
        label = label,
        modifier = modifier,
        leading = { PillIcon(glyph = glyph, tint = accent, size = 22.dp) },
        trailing = if (batteryPercent != null) {{ IslandBatteryValue(batteryPercent, accent) }} else null
    )

@Composable
fun ExpandedChargingCard(
    batteryPercent: Int? = null,
    modifier: Modifier = Modifier
) {
    val isFull = (batteryPercent ?: 0) >= 100
    ReferenceChargingBanner(
        label = if (isFull) stringResource(R.string.w4i_i_full_battery) else stringResource(R.string.w4i_i_charging),
        glyph = PillGlyph.Charging,
        batteryPercent = batteryPercent,
        accent = IslandAccent.green, // Charging is always green; red is reserved for Low Battery.
        modifier = modifier
    )
}

/**
 * Matches reference layout_notch_big_volume_alert.xml:
 * - Height: 30sdp (~34dp) slim banner
 * - Left: Alert Icon pill (Red pill for Silent, Waveform for Vibrate, Bell for Ring)
 * - Right: Label ("Silent" in red #FF3B30, "Vibrate" in amber #FF9F0A, "Ring" in white)
 */
enum class VolumeAlertMode {
    SILENT,
    VIBRATE,
    RING
}

@Composable
fun ExpandedVolumeAlertCard(
    mode: VolumeAlertMode = VolumeAlertMode.SILENT,
    modifier: Modifier = Modifier
) {
    val (label, labelColor, iconVector) = when (mode) {
        VolumeAlertMode.SILENT -> Triple(stringResource(R.string.w4i_i_silent), Color(0xFFFF3B30), FigmaExactGlyphCatalog.BellSlash)
        VolumeAlertMode.VIBRATE -> Triple(stringResource(R.string.w4i_i_vibrate), Color(0xFFFF9F0A), FigmaExactGlyphCatalog.Waveform)
        VolumeAlertMode.RING -> Triple(stringResource(R.string.w4i_i_ring), Color.White, FigmaExactGlyphCatalog.Bell)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp)
            // layout_notch_big_volume_alert: silent pill has 4sdp margin + 8sdp text end; ring/vibrate 10sdp both sides
            .padding(
                start = if (mode == VolumeAlertMode.SILENT) 4.dp else 10.dp,
                end = if (mode == VolumeAlertMode.SILENT) 8.dp else 10.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(if (mode == VolumeAlertMode.SILENT) Color(0xFFF44336).copy(alpha = 0.25f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                drawIslandVector(
                    vector = iconVector,
                    tint = labelColor
                )
            }
        }

        // Right: Label
        Text(
            text = label,
            color = labelColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ExpandedLowBatteryCard(
    batteryPercent: Int? = null,
    modifier: Modifier = Modifier
) {
    ReferenceChargingBanner(
        label = stringResource(R.string.w4i_i_low_battery),
        glyph = PillGlyph.Battery,
        batteryPercent = batteryPercent,
        accent = IslandAccent.red,
        modifier = modifier
    )
}
