package com.blur.notch.notificationbar.ui.island.compact

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import com.blur.notch.notificationbar.ui.island.model.CompactSystemModel
import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CompactBatteryPill(
    model: CompactSystemModel,
    modifier: Modifier = Modifier
) {
    if (model.isCharging) {
        ChargingBatteryCapsule(batteryPercent = model.batteryPercent, modifier = modifier)
        return
    }

    // vendor alert pill: label leading, value + battery ring trailing (same shape as Charging).
    val accent = if (model.isLowBattery) com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red else com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green
    com.blur.notch.notificationbar.ui.island.kit.IslandAlertPill(
        label = if (model.isLowBattery) stringResource(R.string.w4i_i_low_battery) else stringResource(R.string.w4i_i_battery),
        modifier = modifier,
        leading = { PillIcon(glyph = PillGlyph.Battery, tint = accent, size = 22.dp) },
        trailing = { com.blur.notch.notificationbar.ui.island.kit.IslandBatteryValue(model.batteryPercent, accent) }
    )
}

/**
 * Faithful rebuild of the reference default compact charging animation (id 23,
 * version 2 / subVersion 1 -> CustomChargingContainerView). A battery-shaped capsule
 * sized 1.3h x 0.72h (h = pill height), end-aligned with rightMargin (h*0.28)/2.
 * Card background = chargeFillColor #4CF075 at ~50% alpha; a solid #4CF075 fill spans
 * percent% of the width; a shimmer highlight sweeps the fill (1500ms); centered black
 * "NN%" in google_sans_flex_bold at 0.6 x capsule height. The character Lottie is
 * 0-sized for this animation (scaleX = 0), so the capsule is the whole visible content.
 */
@Composable
private fun ChargingBatteryCapsule(
    batteryPercent: Int,
    modifier: Modifier = Modifier
) {
    val fillColor = Color(0xFF4CF075)
    val highlightColor = lerp(fillColor, Color.White, 0.28f).copy(alpha = 0.5f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(),
        contentAlignment = Alignment.CenterEnd
    ) {
        val pillHeight = maxHeight
        val capsuleHeight = pillHeight * 0.72f
        val capsuleWidth = pillHeight * 1.3f
        val endMargin = (pillHeight * 0.28f) / 2f
        val capsuleShape = RoundedCornerShape(percent = 50)
        val fraction = (batteryPercent / 100f).coerceIn(0f, 1f)

        val shimmerX = if (LocalReducedMotion.current) null else rememberInfiniteTransition(label = "charging_shimmer").animateFloat(
            initialValue = -0.4f,
            targetValue = 1.4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "charging_shimmer_x"
        )

        Box(
            modifier = Modifier
                .padding(end = endMargin)
                .width(capsuleWidth)
                .height(capsuleHeight)
                .clip(capsuleShape)
                .background(fillColor.copy(alpha = 127f / 255f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .background(fillColor)
            )
            if (shimmerX != null) Canvas(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
            ) {
                val bandWidth = size.width * 0.4f
                val x = shimmerX.value * size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, highlightColor, Color.Transparent),
                        start = Offset(x, 0f),
                        end = Offset(x + bandWidth, 0f)
                    )
                )
            }
            Text(
                text = "$batteryPercent%",
                color = Color.Black,
                fontSize = (capsuleHeight.value * 0.6f).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = IslandReferenceFonts.Display,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun CompactBluetoothPill(
    model: CompactSystemModel,
    modifier: Modifier = Modifier
) {
    CompactPillSlots(modifier, startInset = 12.dp, endInset = 12.dp, leading = {
        // Leading: Earbuds / Device Glyph
        Canvas(modifier = Modifier.size(16.dp)) {
            drawIslandVector(
                vector = FigmaExactGlyphCatalog.Earbuds,
                tint = Color.White
            )
        }
    }, trailing = {
        Text(
            text = "${model.bluetoothBattery}%",
            style = IslandReferenceTokens.CompactTitle.copy(
                color = IslandReferenceTokens.ChargingGreen,
                fontWeight = FontWeight.SemiBold,
                fontFamily = IslandReferenceFonts.Text
            )
        )
    })
}

@Composable
fun CompactRingerModePill(
    model: CompactSystemModel,
    modifier: Modifier = Modifier
) {
    val isSilent = model.ringerModeName.equals("Silent", ignoreCase = true)
    val iconColor = if (isSilent) IslandReferenceTokens.CallDeclineRed else IslandReferenceTokens.CallAcceptGreen

    CompactPillSlots(modifier, startInset = 12.dp, endInset = 12.dp, leading = {
        // Leading: Bell / BellSlash glyph
        Canvas(modifier = Modifier.size(15.dp)) {
            drawIslandVector(
                vector = if (isSilent) FigmaExactGlyphCatalog.BellSlash else FigmaExactGlyphCatalog.Bell,
                tint = iconColor
            )
        }
    }, trailing = {
        Text(
            text = model.ringerModeName,
            style = IslandReferenceTokens.CompactTitle.copy(
                color = iconColor,
                fontWeight = FontWeight.SemiBold,
                fontFamily = IslandReferenceFonts.Text
            )
        )
    })
}

@Composable
fun CompactHotspotPill(
    modifier: Modifier = Modifier
) {
    CompactPillSlots(modifier, startInset = CompactIconPair.concentricInset(15.dp), endInset = 12.dp, leading = {
        Canvas(modifier = Modifier.size(15.dp)) {
            drawIslandVector(
                vector = FigmaExactGlyphCatalog.PersonalHotspot,
                tint = IslandReferenceTokens.ChargingGreen
            )
        }
    }, trailing = {
        Text(
            // Client count needs the hidden tethering API; show the state, not a guess.
            text = stringResource(R.string.w4i_i_hotspot),
            style = IslandReferenceTokens.CompactTitle.copy(
                color = IslandReferenceTokens.ChargingGreen,
                fontWeight = FontWeight.SemiBold,
                fontFamily = IslandReferenceFonts.Text
            )
        )
    })
}

@Composable
fun CompactPrivacyIndicatorPill(
    isCamera: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(if (isCamera) IslandReferenceTokens.ChargingGreen else com.blur.notch.notificationbar.ui.island.kit.IslandAccent.orange)
        )
    }
}
