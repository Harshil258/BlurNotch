package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig

/**
 * Central entitlement checks for settings that also change live overlay behavior.
 * Keeping this pure prevents a stale preference from becoming a premium bypass.
 */
object PremiumFeaturePolicy {
    const val QUICK_CONTROL = "quick_control"
    const val THEME_SETTINGS = "theme_settings"
    const val SOUND_SETTINGS = "sound_settings"
    const val CALL_END_DISABLE = "call_end_disable"
    const val CALL_END_CUSTOMIZATION = "call_end_customization"
    const val COMPACT_MUSIC = "compact_music"
    const val NOTIFICATION_DURATION = "notification_duration"
    const val DISPLAY_HORIZONTAL_OFFSET = "display_horizontal_offset"

    /** Remote Config decides which features are Pro; call-end customization follows call-end disable. */
    fun isPremium(featureId: String, config: ReleaseRuntimeConfig = AppReleaseRuntimeConfig.current()): Boolean =
        isProFeatureId(featureId, config)

    fun isLocked(featureId: String, isProActive: Boolean): Boolean =
        !isProActive && isPremium(featureId) && !FeatureTrials.isActive(featureId)

    fun compactMusicControlsEnabled(
        isProActive: Boolean,
        requested: Boolean
    ): Boolean = requested && !isLocked(COMPACT_MUSIC, isProActive)

    fun horizontalOffsetEnabled(isProActive: Boolean): Boolean = !isLocked(DISPLAY_HORIZONTAL_OFFSET, isProActive)

    /**
     * All users (free and Pro) have complete control over enabling/disabling sound and ringer HUDs.
     * Prevents silent restarts of indicators when entitlements transition.
     */
    fun soundSettingEnabled(isProActive: Boolean, requested: Boolean): Boolean = requested

    /**
     * Resolves AUR-P0-004: All users (free and Pro) have complete, honest control
     * over whether call summaries appear. Free users are never forced to see call summaries.
     */
    fun callSummaryEnabled(isProActive: Boolean, requested: Boolean): Boolean = requested

    /**
     * Pro users can choose how long the call summary stays on the island.
     */
    fun callSummaryCustomizationEnabled(isProActive: Boolean): Boolean = !isLocked(CALL_END_CUSTOMIZATION, isProActive)

    /** Without Pro the summary keeps its 6 s; the saved choice stays and applies again when Pro returns. */
    fun callSummarySeconds(canCustomize: Boolean, requested: Int): Int =
        if (canCustomize) requested else com.blur.notch.notificationbar.data.preferences.AuroraPreferences.DEFAULT_CALL_SUMMARY_SECONDS
}
