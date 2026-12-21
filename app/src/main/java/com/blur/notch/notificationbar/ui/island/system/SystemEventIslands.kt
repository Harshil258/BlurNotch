package com.blur.notch.notificationbar.ui.island.system

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.PillIslandSpec
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandAlertPill
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** One-row system announcements; the name is stored in [LiveActivityInfo.sourceStyle]. */
enum class SystemEventType(val glyph: PillGlyph, val accent: Color, @StringRes val label: Int) {
    WIFI(PillGlyph.Wifi, IslandAccent.blue, R.string.island_event_wifi),
    VPN(PillGlyph.Shield, IslandAccent.blue, R.string.island_event_vpn),
    USB(PillGlyph.Link, Color.White, R.string.island_event_usb),
    HEADPHONES(PillGlyph.Earbuds, Color.White, R.string.island_event_headphones),
    BATTERY_SAVER(PillGlyph.Battery, IslandAccent.yellow, R.string.island_event_battery_saver),
    BATTERY_FULL(PillGlyph.Charging, IslandAccent.green, R.string.island_event_battery_full),
    BLUETOOTH_LOW(PillGlyph.Bluetooth, IslandAccent.red, R.string.island_event_bluetooth_low),
    ROTATION_LOCK(PillGlyph.Rotate, Color.White, R.string.island_event_rotation_lock),
    LOCATION(PillGlyph.Location, IslandAccent.blue, R.string.island_event_location),
    APP_INSTALLED(PillGlyph.Check, IslandAccent.green, R.string.island_event_app_installed),
    APP_REMOVED(PillGlyph.Trash, Color.White, R.string.island_event_app_removed),
    SIGNAL(PillGlyph.Cellular, IslandAccent.orange, R.string.island_event_signal),
    CAMERA(PillGlyph.Camera, IslandAccent.green, R.string.island_event_camera),
    MICROPHONE(PillGlyph.Microphone, IslandAccent.orange, R.string.island_event_microphone),
    USB_DEVICE(PillGlyph.Link, Color.White, R.string.island_event_usb_device),
    // P2-10 lock morph; the pill's own size/content transition does the morph (reduced motion handled there).
    LOCKED(PillGlyph.Lock, Color.White, R.string.island_event_locked),
    UNLOCKED(PillGlyph.Unlock, IslandAccent.green, R.string.island_event_unlocked);

    companion object {
        fun of(style: String?): SystemEventType? = entries.firstOrNull { it.name == style }
    }
}

private val Muted = Color.White.copy(alpha = 0.6f)

/** D-29 one-row alert: glyph, label, value. `isRunning = false` mutes the value (VPN off, headphones out). */
@Composable
fun SystemEventAlert(info: LiveActivityInfo?, modifier: Modifier = Modifier) {
    if (info == null) return
    val type = SystemEventType.of(info.sourceStyle) ?: return
    val tint = if (info.isRunning) type.accent else Muted
    val label = info.title.ifBlank { stringResource(type.label) }
    IslandAlertPill(
        label = label,
        modifier = modifier.semantics { contentDescription = "$label ${info.subtitle}" },
        endsWithText = true,
        leading = { PillIcon(glyph = type.glyph, tint = tint, size = IslandLayout.compactGlyph) },
        trailing = info.subtitle.takeIf { it.isNotBlank() }?.let { value ->
            {
                Text(value, style = IslandType.status.copy(color = tint), maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp))
            }
        }
    )
}

private val PrivacyDot = 7.dp

/** vendor privacy indicator inside the island: green = camera (and maybe mic), orange = mic only (D-38). */
@Composable
fun PrivacyDotPill(info: LiveActivityInfo?, modifier: Modifier = Modifier) {
    val type = SystemEventType.of(info?.sourceStyle) ?: return
    val reduced = LocalReducedMotion.current
    val scale = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) { if (!reduced) scale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 400f)) }
    val label = stringResource(type.label)
    val inUse = stringResource(R.string.island_value_in_use)
    // Concentric with the trailing cap.
    val end = (PillIslandSpec.pillHeight.dp - PrivacyDot) / 2
    com.blur.notch.notificationbar.ui.island.compact.CompactPillSlots(
        modifier.semantics { contentDescription = "$label $inUse" }, startInset = 0.dp, endInset = end, leading = {}, trailing = {
            Box(
                Modifier.size(PrivacyDot)
                    .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                    .clip(CircleShape).background(type.accent)
            )
        })
}
