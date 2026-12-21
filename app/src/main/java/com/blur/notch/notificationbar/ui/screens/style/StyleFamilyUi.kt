package com.blur.notch.notificationbar.ui.screens.style

import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.StyleGate
import com.blur.notch.notificationbar.data.style.IslandFill
import com.blur.notch.notificationbar.data.style.IslandMaterial
import com.blur.notch.notificationbar.data.style.MotionPreset
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph

internal data class StyleDemo(val label: String, val compact: IslandDemoState, val expanded: IslandDemoState) {
    val canExpand: Boolean get() = compact != expanded
}

internal val StyleFamily.label: String
    get() = when (this) {
        StyleFamily.IDLE -> "Idle"
        StyleFamily.MUSIC -> "Music"
        StyleFamily.CALLS -> "Calls"
        StyleFamily.NOTIFICATIONS -> "Notifications"
        StyleFamily.POWER -> "Battery & charging"
        StyleFamily.CONNECTIVITY -> "Connectivity"
        StyleFamily.TIMERS -> "Timers"
        StyleFamily.LIVE -> "Live activities"
        StyleFamily.HUDS -> "Volume & modes"
        StyleFamily.SYSTEM -> "System"
    }

internal val StyleFamily.glyph: PillGlyph
    get() = when (this) {
        StyleFamily.IDLE -> PillGlyph.Notch
        StyleFamily.MUSIC -> PillGlyph.Music
        StyleFamily.CALLS -> PillGlyph.Phone
        StyleFamily.NOTIFICATIONS -> PillGlyph.Bell
        StyleFamily.POWER -> PillGlyph.Charging
        StyleFamily.CONNECTIVITY -> PillGlyph.Bluetooth
        StyleFamily.TIMERS -> PillGlyph.Timer
        StyleFamily.LIVE -> PillGlyph.Maps
        StyleFamily.HUDS -> PillGlyph.Speaker
        StyleFamily.SYSTEM -> PillGlyph.Settings
    }

internal val StyleFamily.demos: List<StyleDemo>
    get() = when (this) {
        StyleFamily.IDLE -> listOf(StyleDemo("Idle", IslandDemoState.Idle, IslandDemoState.Idle))
        StyleFamily.MUSIC -> listOf(StyleDemo("Now playing", IslandDemoState.MusicCompact, IslandDemoState.MusicExpanded))
        StyleFamily.CALLS -> listOf(StyleDemo("Call", IslandDemoState.CallCompact, IslandDemoState.CallExpanded))
        StyleFamily.NOTIFICATIONS -> listOf(
            StyleDemo("Message", IslandDemoState.NotificationCompact, IslandDemoState.NotificationExpanded)
        )
        StyleFamily.POWER -> listOf(
            StyleDemo("Charging", IslandDemoState.ChargingCompact, IslandDemoState.ChargingExpanded),
            StyleDemo("Low battery", IslandDemoState.LowBatteryCompact, IslandDemoState.LowBatteryExpanded),
        )
        StyleFamily.CONNECTIVITY -> listOf(
            StyleDemo("Earbuds", IslandDemoState.EarbudsConnected, IslandDemoState.EarbudsConnected),
            StyleDemo("Bluetooth", IslandDemoState.BluetoothConnected, IslandDemoState.BluetoothConnected),
        )
        StyleFamily.TIMERS -> listOf(
            StyleDemo("Timer", IslandDemoState.TimerCompact, IslandDemoState.TimerExpanded),
            StyleDemo("Stopwatch", IslandDemoState.StopwatchCompact, IslandDemoState.StopwatchExpanded),
        )
        StyleFamily.LIVE -> listOf(StyleDemo("Download", IslandDemoState.DownloadCompact, IslandDemoState.DownloadExpanded))
        StyleFamily.HUDS -> listOf(
            StyleDemo("Silent", IslandDemoState.SilentModeCompact, IslandDemoState.SilentModeExpanded),
            StyleDemo("Flashlight", IslandDemoState.FlashlightCompact, IslandDemoState.FlashlightExpanded),
        )
        StyleFamily.SYSTEM -> listOf(
            StyleDemo("Quick controls", IslandDemoState.ActionControlCompact, IslandDemoState.ActionControlExpanded)
        )
    }

internal val StyleFamily.isFree: Boolean get() = this == StyleGate.FREE_FAMILY

internal fun Feature.headline(): String = when (this) {
    Feature.STYLE_GRADIENT -> "Gradient fills are Pro"
    Feature.STYLE_FROSTED -> "Frosted glass is Pro"
    Feature.STYLE_GLOW_BORDER -> "Animated glow is Pro"
    Feature.STYLE_MOTION_PRO -> "Bouncy and Liquid motion are Pro"
    Feature.STYLE_TEXT_WEIGHT -> "Text weight is Pro"
    Feature.STYLE_PER_FAMILY -> "Styling each island is Pro"
    Feature.PRESET_PRO -> "This preset is Pro"
    Feature.USER_PRESETS_UNLIMITED -> "Save more presets with Pro"
    Feature.SOUND_SETTINGS -> "Volume and ringer looks are Pro"
    Feature.COMPACT_MUSIC -> "Compact music controls are Pro"
    Feature.QUICK_CONTROL -> "Quick Controls are Pro"
    Feature.CALL_END_CUSTOMIZATION -> "After-call screen options are Pro"
    Feature.CALENDAR_COUNTDOWN -> "Meeting countdown is Pro"
    Feature.UNLOCK_SCAN -> "Face unlock scan is Pro"
    Feature.STYLE_FONT -> "Typefaces are Pro"
    Feature.AUTO_BACKUP -> "Automatic backup is Pro"
    Feature.GESTURE_RULES -> "More rules are Pro"
    Feature.ONLINE_LYRICS -> "Online lyrics are Pro"
    else -> "Unlock the full Style Studio"
}

internal fun featureFor(fill: IslandFill?): Feature? = if (fill is IslandFill.Gradient) Feature.STYLE_GRADIENT else null
internal fun featureFor(material: IslandMaterial): Feature? = if (material == IslandMaterial.FROSTED) Feature.STYLE_FROSTED else null
internal fun featureFor(motion: MotionPreset): Feature? =
    if (motion == MotionPreset.BOUNCY || motion == MotionPreset.LIQUID) Feature.STYLE_MOTION_PRO else null

internal val MotionPreset.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

internal val MotionPreset.blurb: String
    get() = when (this) {
        MotionPreset.SNAPPY -> "Quick and crisp"
        MotionPreset.SMOOTH -> "Balanced, the default"
        MotionPreset.CALM -> "Soft and unhurried"
        MotionPreset.BOUNCY -> "A playful overshoot"
        MotionPreset.LIQUID -> "Fluid, gooey stretch"
    }

internal val IslandMaterial.label: String
    get() = when (this) {
        IslandMaterial.SOLID -> "Solid"
        IslandMaterial.TINTED -> "Tinted"
        IslandMaterial.FROSTED -> "Frosted"
    }

/** Low-cardinality analytics bucket for a slider value. */
internal fun bucketOf(value: Float, range: ClosedFloatingPointRange<Float>): String {
    val f = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    return when {
        f < 0.34f -> "low"
        f < 0.67f -> "mid"
        else -> "high"
    }
}

internal val com.blur.notch.notificationbar.data.style.IslandTextWeight.label: String
    get() = name.lowercase().replaceFirstChar { it.uppercase() }

internal val com.blur.notch.notificationbar.data.style.IslandFont.label: String
    get() = when (this) {
        com.blur.notch.notificationbar.data.style.IslandFont.INTER -> "Default"
        com.blur.notch.notificationbar.data.style.IslandFont.SYSTEM -> "System"
        com.blur.notch.notificationbar.data.style.IslandFont.CONDENSED -> "Condensed"
        com.blur.notch.notificationbar.data.style.IslandFont.MONO -> "Mono"
    }
