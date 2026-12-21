package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandAlertPill
import com.blur.notch.notificationbar.ui.island.kit.IslandBatteryValue
import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.island.primitives.ReferenceCircularProgress
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ExpandedBluetoothCard(
    deviceName: String? = null,
    batteryPercent: Int? = null,
    subtitle: String = stringResource(R.string.island_value_connected),
    leftBattery: Int? = null,
    rightBattery: Int? = null,
    caseBattery: Int? = null,
    modifier: Modifier = Modifier,
    connecting: Boolean = false,
) {
    if (leftBattery != null && rightBattery != null) {
        ExpandedMultiBluetoothCard(
            deviceName = deviceName.orEmpty(),
            leftBattery = leftBattery,
            rightBattery = rightBattery,
            caseBattery = caseBattery,
            modifier = modifier
        )
        return
    }
    val name = deviceName?.ifBlank { null } ?: stringResource(R.string.w4i_i_bluetooth_device)
    val earbuds = name.contains("pods", true) || name.contains("buds", true)
    val connectingLabel = stringResource(R.string.w4i_i_connecting)
    IslandAlertPill(
        label = if (connecting) stringResource(R.string.w4i_i_connecting) else subtitle,
        labelColor = if (connecting) IslandAccent.blue else Color.White,
        modifier = modifier.semantics { contentDescription = "$name ${if (connecting) connectingLabel else subtitle}" },
        leading = { PillIcon(glyph = if (earbuds) PillGlyph.Earbuds else PillGlyph.Bluetooth, tint = IslandAccent.blue, size = 22.dp) },
        trailing = when {
            !connecting && batteryPercent != null -> {{ IslandBatteryValue(batteryPercent, IslandAccent.green) }}
            else -> null
        }
    )
}

private val BatteryRing = 36.dp
private val BatteryRingStroke = 3.dp
private val BatteryGreen = Color(0xFF34C759)

@Composable
fun ExpandedMultiBluetoothCard(
    deviceName: String = "",
    leftBattery: Int? = null,
    rightBattery: Int? = null,
    caseBattery: Int? = null,
    modifier: Modifier = Modifier,
    batteryPercent: Int? = null
) {
    val levels = listOfNotNull(
        batteryPercent?.let { null to it },
        leftBattery?.let { "L" to it },
        rightBattery?.let { "R" to it },
        caseBattery?.let { stringResource(R.string.w4i_i_case) to it }
    )
    IslandExpandedScaffold(
        modifier = modifier,
        status = stringResource(R.string.island_value_connected),
        statusColor = BatteryGreen,
        title = deviceName.ifBlank { stringResource(R.string.island_event_headphones) },
        leading = {
            Canvas(Modifier.size(IslandLayout.leadingGlyph)) {
                drawIslandVector(vector = FigmaExactGlyphCatalog.Earbuds, tint = Color.White)
            }
        },
        trailing = if (levels.isEmpty()) null else {{
            levels.forEach { (label, percent) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(IslandLayout.textGap)) {
                    ReferenceCircularProgress(
                        progress = percent.coerceIn(0, 100) / 100f,
                        size = BatteryRing,
                        strokeWidth = BatteryRingStroke,
                        trackColor = IslandLayout.controlFill,
                        progressColor = BatteryGreen
                    ) { if (label != null) IslandLine(label, IslandType.caption.copy(color = Color.White)) }
                    IslandLine("$percent%", IslandType.caption)
                }
            }
        }}
    )
}

@Composable
fun ExpandedVolumeCard(
    initialVolume: Float = 0.7f,
    modeName: String = stringResource(R.string.w4i_i_media),
    modifier: Modifier = Modifier,
    onVolumeChange: (Float) -> Unit = {}
) {
    var volume by remember { mutableFloatStateOf(initialVolume) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    drawIslandVector(
                        vector = FigmaExactGlyphCatalog.Speaker,
                        tint = Color.White
                    )
                }
                Text(
                    text = stringResource(R.string.w4i_i_mode_volume, modeName),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = "${(volume * 100).toInt()}%",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = volume,
            onValueChange = {
                volume = it
                onVolumeChange(it)
            },
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}
