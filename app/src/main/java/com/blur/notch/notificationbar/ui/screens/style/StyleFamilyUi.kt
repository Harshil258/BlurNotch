package com.blur.notch.notificationbar.ui.screens.style

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.StyleGate
import com.blur.notch.notificationbar.data.style.IslandFill
import com.blur.notch.notificationbar.data.style.IslandMaterial
import com.blur.notch.notificationbar.data.style.MotionPreset
import com.blur.notch.notificationbar.data.style.StyleFamily
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph

internal data class StyleDemo(@StringRes val label: Int, val compact: IslandDemoState, val expanded: IslandDemoState) {
    val canExpand: Boolean get() = compact != expanded
}

@get:StringRes
internal val StyleFamily.labelRes: Int
    get() = when (this) {
        StyleFamily.IDLE -> R.string.w4h_family_idle
        StyleFamily.MUSIC -> R.string.w4h_family_music
        StyleFamily.CALLS -> R.string.w4h_family_calls
        StyleFamily.NOTIFICATIONS -> R.string.w4h_family_notifications
        StyleFamily.POWER -> R.string.w4h_family_power
        StyleFamily.CONNECTIVITY -> R.string.w4h_family_connectivity
        StyleFamily.TIMERS -> R.string.w4h_family_timers
        StyleFamily.LIVE -> R.string.w4h_family_live
        StyleFamily.HUDS -> R.string.w4h_family_huds
        StyleFamily.SYSTEM -> R.string.w4h_family_system
    }

internal val StyleFamily.label: String
    @Composable get() = stringResource(labelRes)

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
        StyleFamily.IDLE -> listOf(StyleDemo(R.string.idle_widget_clock, IslandDemoState.IdleWidget, IslandDemoState.IdleWidget), StyleDemo(R.string.w4h_demo_idle, IslandDemoState.Idle, IslandDemoState.Idle))
        StyleFamily.MUSIC -> listOf(StyleDemo(R.string.w4h_demo_now_playing, IslandDemoState.MusicCompact, IslandDemoState.MusicExpanded))
        StyleFamily.CALLS -> listOf(StyleDemo(R.string.w4h_demo_call, IslandDemoState.CallCompact, IslandDemoState.CallExpanded))
        StyleFamily.NOTIFICATIONS -> listOf(
            StyleDemo(R.string.w4h_demo_message, IslandDemoState.NotificationCompact, IslandDemoState.NotificationExpanded)
        )
        StyleFamily.POWER -> listOf(
            StyleDemo(R.string.w4h_demo_charging, IslandDemoState.ChargingCompact, IslandDemoState.ChargingCompact),
            StyleDemo(R.string.w4h_demo_low_battery, IslandDemoState.LowBatteryCompact, IslandDemoState.LowBatteryExpanded),
        )
        StyleFamily.CONNECTIVITY -> listOf(
            StyleDemo(R.string.w4h_demo_earbuds, IslandDemoState.EarbudsConnected, IslandDemoState.EarbudsConnected),
            StyleDemo(R.string.w4h_demo_bluetooth, IslandDemoState.BluetoothConnected, IslandDemoState.BluetoothConnected),
        )
        StyleFamily.TIMERS -> listOf(
            StyleDemo(R.string.w4h_demo_timer, IslandDemoState.TimerCompact, IslandDemoState.TimerExpanded),
            StyleDemo(R.string.w4h_demo_stopwatch, IslandDemoState.StopwatchCompact, IslandDemoState.StopwatchExpanded),
        )
        StyleFamily.LIVE -> listOf(StyleDemo(R.string.w4h_demo_download, IslandDemoState.DownloadCompact, IslandDemoState.DownloadExpanded))
        StyleFamily.HUDS -> listOf(
            StyleDemo(R.string.w4h_demo_silent, IslandDemoState.SilentModeCompact, IslandDemoState.SilentModeExpanded),
            StyleDemo(R.string.w4h_demo_flashlight, IslandDemoState.FlashlightCompact, IslandDemoState.FlashlightExpanded),
        )
        StyleFamily.SYSTEM -> listOf(
            StyleDemo(R.string.w4h_demo_quick_controls, IslandDemoState.ActionControlCompact, IslandDemoState.ActionControlExpanded)
        )
    }

internal val StyleFamily.isFree: Boolean get() = this == StyleGate.FREE_FAMILY

/** Paywall headline, e.g. "Gradient fills are Pro". */
@Composable
internal fun Feature.headline(): String = stringResource(headlineRes())

/** The bare feature name (headline without "is/are Pro") for check lists. */
@Composable
internal fun Feature.shortName(): String = stringResource(shortNameRes())

@StringRes
private fun Feature.headlineRes(): Int = when (this) {
    Feature.STYLE_GRADIENT -> R.string.w4h_pro_style_gradient
    Feature.STYLE_FROSTED -> R.string.w4h_pro_style_frosted
    Feature.STYLE_GLOW_BORDER -> R.string.w4h_pro_style_glow_border
    Feature.STYLE_MOTION_PRO -> R.string.w4h_pro_style_motion_pro
    Feature.STYLE_TEXT_WEIGHT -> R.string.w4h_pro_style_text_weight
    Feature.STYLE_PER_FAMILY -> R.string.w4h_pro_style_per_family
    Feature.PRESET_PRO -> R.string.w4h_pro_preset_pro
    Feature.USER_PRESETS_UNLIMITED -> R.string.w4h_pro_user_presets_unlimited
    Feature.SOUND_SETTINGS -> R.string.w4h_pro_sound_settings
    Feature.COMPACT_MUSIC -> R.string.w4h_pro_compact_music
    Feature.QUICK_CONTROL -> R.string.w4h_pro_quick_control
    Feature.CALL_END_CUSTOMIZATION -> R.string.w4h_pro_call_end_customization
    Feature.CALENDAR_COUNTDOWN -> R.string.w4h_pro_calendar_countdown
    Feature.UNLOCK_SCAN -> R.string.w4h_pro_unlock_scan
    Feature.STYLE_FONT -> R.string.w4h_pro_style_font
    Feature.AUTO_BACKUP -> R.string.w4h_pro_auto_backup
    Feature.GESTURE_RULES -> R.string.w4h_pro_gesture_rules
    Feature.ONLINE_LYRICS -> R.string.w4h_pro_online_lyrics
    else -> R.string.w4h_pro_unlock_full_studio
}

@StringRes
private fun Feature.shortNameRes(): Int = when (this) {
    Feature.STYLE_GRADIENT -> R.string.w4h_pro_style_gradient_short
    Feature.STYLE_FROSTED -> R.string.w4h_pro_style_frosted_short
    Feature.STYLE_GLOW_BORDER -> R.string.w4h_pro_style_glow_border_short
    Feature.STYLE_MOTION_PRO -> R.string.w4h_pro_style_motion_pro_short
    Feature.STYLE_TEXT_WEIGHT -> R.string.w4h_pro_style_text_weight_short
    Feature.STYLE_PER_FAMILY -> R.string.w4h_pro_style_per_family_short
    Feature.PRESET_PRO -> R.string.w4h_pro_preset_pro_short
    Feature.SOUND_SETTINGS -> R.string.w4h_pro_sound_settings_short
    Feature.COMPACT_MUSIC -> R.string.w4h_pro_compact_music_short
    Feature.QUICK_CONTROL -> R.string.w4h_pro_quick_control_short
    Feature.CALL_END_CUSTOMIZATION -> R.string.w4h_pro_call_end_customization_short
    Feature.CALENDAR_COUNTDOWN -> R.string.w4h_pro_calendar_countdown_short
    Feature.UNLOCK_SCAN -> R.string.w4h_pro_unlock_scan_short
    Feature.STYLE_FONT -> R.string.w4h_pro_style_font_short
    Feature.AUTO_BACKUP -> R.string.w4h_pro_auto_backup_short
    Feature.GESTURE_RULES -> R.string.w4h_pro_gesture_rules_short
    Feature.ONLINE_LYRICS -> R.string.w4h_pro_online_lyrics_short
    else -> headlineRes()
}

internal fun featureFor(fill: IslandFill?): Feature? = if (fill is IslandFill.Gradient) Feature.STYLE_GRADIENT else null
internal fun featureFor(material: IslandMaterial): Feature? = if (material == IslandMaterial.FROSTED) Feature.STYLE_FROSTED else null
internal fun featureFor(motion: MotionPreset): Feature? =
    if (motion == MotionPreset.BOUNCY || motion == MotionPreset.LIQUID) Feature.STYLE_MOTION_PRO else null

internal val MotionPreset.label: String
    @Composable get() = stringResource(
        when (this) {
            MotionPreset.SNAPPY -> R.string.w4h_motion_snappy
            MotionPreset.SMOOTH -> R.string.w4h_motion_smooth
            MotionPreset.CALM -> R.string.w4h_motion_calm
            MotionPreset.BOUNCY -> R.string.w4h_motion_bouncy
            MotionPreset.LIQUID -> R.string.w4h_motion_liquid
        }
    )

internal val MotionPreset.blurb: String
    @Composable get() = stringResource(when (this) {
        MotionPreset.SNAPPY -> R.string.w4h_motion_snappy_blurb
        MotionPreset.SMOOTH -> R.string.w4h_motion_smooth_blurb
        MotionPreset.CALM -> R.string.w4h_motion_calm_blurb
        MotionPreset.BOUNCY -> R.string.w4h_motion_bouncy_blurb
        MotionPreset.LIQUID -> R.string.w4h_motion_liquid_blurb
    })

internal val IslandMaterial.label: String
    @Composable get() = stringResource(when (this) {
        IslandMaterial.SOLID -> R.string.w4h_material_solid
        IslandMaterial.TINTED -> R.string.w4h_material_tinted
        IslandMaterial.FROSTED -> R.string.w4h_material_frosted
    })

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
    @Composable get() = stringResource(
        when (this) {
            com.blur.notch.notificationbar.data.style.IslandTextWeight.MEDIUM -> R.string.w4h_weight_medium
            com.blur.notch.notificationbar.data.style.IslandTextWeight.SEMIBOLD -> R.string.w4h_weight_semibold
            com.blur.notch.notificationbar.data.style.IslandTextWeight.BOLD -> R.string.w4h_weight_bold
        }
    )

internal val com.blur.notch.notificationbar.data.style.IslandFont.label: String
    @Composable get() = stringResource(when (this) {
        com.blur.notch.notificationbar.data.style.IslandFont.INTER -> R.string.w4h_font_inter
        com.blur.notch.notificationbar.data.style.IslandFont.SYSTEM -> R.string.w4h_font_system
        com.blur.notch.notificationbar.data.style.IslandFont.CONDENSED -> R.string.w4h_font_condensed
        com.blur.notch.notificationbar.data.style.IslandFont.MONO -> R.string.w4h_font_mono
    })
