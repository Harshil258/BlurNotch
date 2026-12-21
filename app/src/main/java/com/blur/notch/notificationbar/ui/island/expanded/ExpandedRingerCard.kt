package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.ReferenceRingerMode
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandAlertPill
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Reference: layout_notch_big_volume_alert.xml + pb/eo.java (g0/d0) + pb/e1.java.
// A transient 30sdp black banner (bg_bluetoothlayout, radius 90sdp) that morphs from
// the notch when the ringer mode changes. One of three Lottie variants is shown:
//   Silent  -> red box (#f44336, aspectRatio 2.5 usingHeight, margin 4sdp) + "Silent" #ff3b30
//   Vibrate -> lottie_vibration (marginStart 10sdp) + "Vibrate" #ff9f0a + shake_animation_vb
//   Ring    -> lottie_ring (margin 4sdp / marginStart 10sdp) + "Ring" white + shake_animation_ring
// Labels: 13sdp pill_reg, alignParentEnd, centerVertical.


@Composable
private fun ringerLabel(mode: ReferenceRingerMode): String = when (mode) {
    ReferenceRingerMode.Silent -> stringResource(R.string.w4i_i_silent)
    ReferenceRingerMode.Vibrate -> stringResource(R.string.w4i_i_vibrate)
    ReferenceRingerMode.Ring -> stringResource(R.string.w4i_i_ring)
}

private fun ringerColor(mode: ReferenceRingerMode): Color = when (mode) {
    ReferenceRingerMode.Silent -> IslandAccent.red
    ReferenceRingerMode.Vibrate -> IslandAccent.orange
    ReferenceRingerMode.Ring -> Color.White
}

private fun ReferenceRingerMode.toRingerModeType() = when (this) {
    ReferenceRingerMode.Silent -> com.blur.notch.notificationbar.data.model.RingerModeType.SILENT
    ReferenceRingerMode.Vibrate -> com.blur.notch.notificationbar.data.model.RingerModeType.VIBRATE
    ReferenceRingerMode.Ring -> com.blur.notch.notificationbar.data.model.RingerModeType.NORMAL
}

// shake_animation_ring: translate X 0->10px, cycle, 150ms, repeat 4 reverse.
// shake_animation_vb:   translate X 0->10px, cycle, 250ms, repeat 5 reverse.
@Composable
private fun ringerShakePx(mode: ReferenceRingerMode): Float {
    val reducedMotion = LocalReducedMotion.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(mode, reducedMotion) {
        shake.snapTo(0f)
        if (mode == ReferenceRingerMode.Silent || reducedMotion) return@LaunchedEffect
        val duration = if (mode == ReferenceRingerMode.Ring) 150 else 250
        val amplitudePx = 10f // reference uses raw 10px
        repeat(if (mode == ReferenceRingerMode.Ring) 4 else 5) {
            shake.animateTo(amplitudePx, tween(duration, easing = LinearEasing))
            shake.animateTo(-amplitudePx, tween(duration, easing = LinearEasing))
        }
        shake.animateTo(0f, tween(duration / 2, easing = LinearEasing))
    }
    return shake.value
}

@Composable
fun ReferenceRingerBanner(
    mode: ReferenceRingerMode = ReferenceRingerMode.Silent,
    modifier: Modifier = Modifier
) {
    val shakePx = ringerShakePx(mode)
    val accent = ringerColor(mode)
    IslandAlertPill(
        label = ringerLabel(mode),
        labelColor = accent,
        modifier = modifier,
        leading = {
            com.blur.notch.notificationbar.ui.components.RingerModeGlyph(
                mode = mode.toRingerModeType(),
                tint = accent,
                glyphSize = 22.dp,
                modifier = Modifier.graphicsLayer { translationX = shakePx }
            )
        }
    )
}

// Compact adaptation: the reference shows only the banner (the compact notch has no
// ringer glyph). This pill reuses the reference Lottie glyph + label/colors so the
// compact slot stays consistent with the banner instead of an invented system design.
@Composable
fun ReferenceRingerCompactPill(
    mode: ReferenceRingerMode = ReferenceRingerMode.Silent,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.blur.notch.notificationbar.ui.components.RingerModeGlyph(
            mode = mode.toRingerModeType(),
            tint = ringerColor(mode),
            glyphSize = 22.dp
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = ringerLabel(mode),
            color = ringerColor(mode),
            style = com.blur.notch.notificationbar.ui.island.tokens.IslandType.status,
            maxLines = 1
        )
    }
}