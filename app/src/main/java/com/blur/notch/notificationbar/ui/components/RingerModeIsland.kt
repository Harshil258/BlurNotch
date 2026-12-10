package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.IslandColors
import com.blur.notch.notificationbar.data.model.RingerModeType

/**
 * RINGER HUD (Compact).
 *
 * On system this is a compact presentation: the ring/silent glyph on the leading edge
 * and a single word on the trailing edge.
 */
@Composable
fun RingerModeIsland(
    isSilent: Boolean = true,
    onToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val accent = if (isSilent) IslandColors.CapsuleRed else Color.White

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PillIcon(
            glyph = if (isSilent) PillGlyph.BellSlash else PillGlyph.Bell,
            tint = accent,
            size = 17.dp
        )

        AppText(
            text = if (isSilent) "Silent" else "Ring",
            style = AppTheme.typography.islandSubtitle,
            color = accent.copy(alpha = 0.95f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/** Shared mode-aware glyph used by both compact and expanded ringer surfaces. */
@Composable
fun RingerModeGlyph(
    mode: RingerModeType,
    tint: Color,
    glyphSize: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    when (mode) {
        RingerModeType.SILENT -> PillIcon(
            glyph = PillGlyph.BellSlash,
            tint = tint,
            size = glyphSize,
            modifier = modifier
        )
        RingerModeType.NORMAL -> PillIcon(
            glyph = PillGlyph.Bell,
            tint = tint,
            size = glyphSize,
            modifier = modifier
        )
        // SF "iphone.radiowaves" shape: phone outline with a zig-zag on each side.
        RingerModeType.VIBRATE -> Canvas(modifier = modifier.size(glyphSize)) {
            val sw = (size.minDimension * 0.09f).coerceAtLeast(1f)
            val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
            val bw = size.width * 0.36f; val bh = size.height * 0.78f
            val left = (size.width - bw) / 2f; val top = (size.height - bh) / 2f
            drawRoundRect(tint, Offset(left, top), Size(bw, bh), CornerRadius(bw * 0.22f), style = stroke)
            drawLine(tint, Offset(size.width / 2f - bw * 0.15f, top + bh * 0.86f), Offset(size.width / 2f + bw * 0.15f, top + bh * 0.86f), sw * 0.8f, StrokeCap.Round)
            fun zig(x: Float, dir: Float) {
                val y0 = size.height * 0.26f; val step = size.height * 0.12f; val amp = size.width * 0.07f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(x, y0)
                    for (i in 1..4) lineTo(x + if (i % 2 == 1) amp * dir else 0f, y0 + step * i)
                }
                drawPath(path, tint, style = stroke)
            }
            zig(left - size.width * 0.13f, -1f)
            zig(left + bw + size.width * 0.13f, 1f)
        }
    }
}

/**
 * SILENT MODE ALERT (86dp capsule) matching `BlurNotch-9.svg`.
 *
 * Left: BellSlash icon (24dp white)
 * Center: "Silent Mode" (#A4A4A9, 12sp) + "On" (white bold 17sp)
 * Right: Dark pill badge (79x34dp, rx=17dp, #2C2C2D) with "Silent" / "Unmute"
 */
@Composable
fun RingerModeIslandExpanded(
    mode: RingerModeType = RingerModeType.SILENT,
    onToggle: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isSilent = mode == RingerModeType.SILENT
    val modeLabel = when (mode) {
        RingerModeType.SILENT -> "SilentMode"
        RingerModeType.VIBRATE -> "Vibrate mode"
        RingerModeType.NORMAL -> "Ringer on"
    }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val scale = (maxWidth / 367.dp).coerceIn(0.68f, 1.15f)
        val hPad = (24.dp * scale)
        val vPad = (16.dp * scale)
        val actionLabel = if (mode == RingerModeType.NORMAL) "Mute" else "Unmute"
        val actionMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
        val actionWidth = with(androidx.compose.ui.platform.LocalDensity.current) {
            actionMeasurer.measure(actionLabel, AppTheme.typography.button.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)).size.width.toDp()
        } + AppTheme.spacing.md * 2

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.width(50.dp).height(48.dp), contentAlignment = Alignment.Center) {
                    RingerModeGlyph(mode = mode, tint = Color.White, glyphSize = 25.dp)
                }
                Spacer(modifier = Modifier.width(10.dp))

                    Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    AppText(
                        text = modeLabel,
                        style = AppTheme.typography.caption,
                        fontSize = 14.sp,
                        color = Color(0xFFA4A4A9),
                        fontWeight = FontWeight.Normal
                    )
                    Spacer(modifier = Modifier.height(2.dp * scale))
                    AppText(
                        text = when (mode) {
                            RingerModeType.SILENT -> "On"
                            RingerModeType.VIBRATE -> "Active"
                            RingerModeType.NORMAL -> "Active"
                        },
                        style = AppTheme.typography.islandTitle,
                        fontSize = 16.sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (canRenderIslandControl(IslandControlAction.SilentToggle)) IslandPillAction(actionLabel, onToggle,
                Modifier.width(maxOf(79.dp, actionWidth)), visualHeight = 34.dp, textSize = 14.sp, textWeight = FontWeight.SemiBold)
        }
    }
}
