package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.analytics.AdSkipReason
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Formats the app is allowed to request. Picture-in-picture and squeezeback stay unused. */
enum class AdFormat {
    APP_OPEN,
    INTERSTITIAL,
    BANNER,
    NATIVE,
    REWARDED,
    REWARDED_INTERSTITIAL
}

/**
 * Process-wide ad permission. Starts ad-free so a paid user cannot request an
 * ad during the brief window before entitlement and consent are known.
 */
data class AdAccess(
    val adsEnabled: Boolean = false,
    val canRequestAds: Boolean = false,
    val adFree: Boolean = true
)

/**
 * Single visibility rule for every format.
 * Paid ad removal (`EntitlementSnapshot.isAdFreePaidUser`) blocks interruptive
 * ads and optional rewarded ads, because those rewards only grant Pro time a
 * paid member already has. Install trials and rewarded passes do not set ad
 * removal, so they still see ads and can watch another optional reward.
 */
object AdAccessPolicy {
    fun allows(format: AdFormat, access: AdAccess): Boolean {
        if (!access.adsEnabled || !access.canRequestAds || access.adFree) return false
        return when (format) {
            AdFormat.APP_OPEN,
            AdFormat.INTERSTITIAL,
            AdFormat.BANNER,
            AdFormat.NATIVE,
            AdFormat.REWARDED,
            AdFormat.REWARDED_INTERSTITIAL -> true
        }
    }
}

/** Ad-free is a paid-only benefit: trial and rewarded-pass users keep seeing ads (D-60). */
object AdFreePolicy {
    fun isAdFree(snapshot: EntitlementSnapshot): Boolean = snapshot.isAdFreePaidUser

    fun showsRewardedEntryPoints(snapshot: EntitlementSnapshot): Boolean = !snapshot.isAdFreePaidUser
}

/** Stable placement ids, each switchable from Remote Config. Island, call, music and editor surfaces are intentionally absent. */
object AdPlacements {
    const val SETTINGS_NATIVE = "settings_membership_native"
    const val EXIT_NATIVE = "exit_dialog"
    const val ABOUT_BANNER = "about_banner"
    const val FAQ_BANNER = "faq_banner"
    const val HELP_BANNER = "help_banner"
    const val PLAYGROUND_NATIVE = "playground_native"
    const val STUDIO_NATIVE = "studio_native"
    const val LIVE_NATIVE = "live_native"
    const val CALL_END_NATIVE = "call_end_native"
    const val DISPLAY_SETTINGS_BANNER = "display_settings_banner"
    const val NOTIFICATION_SETTINGS_BANNER = "notification_settings_banner"
    const val CALL_SETTINGS_BANNER = "call_settings_banner"
    const val OTHER_NOTCH_SETTINGS_BANNER = "other_notch_settings_banner"
    const val BATTERY_SETTINGS_BANNER = "battery_settings_banner"
    const val MUSIC_SETTINGS_BANNER = "music_settings_banner"
    const val SOUND_SETTINGS_BANNER = "sound_settings_banner"
    const val THEME_SETTINGS_BANNER = "theme_settings_banner"
    const val TAB_INTERSTITIAL = "tab_transition"
    const val SETTINGS_EXIT_INTERSTITIAL = "settings_exit_interstitial"
    const val TASK_COMPLETE_INTERSTITIAL = "task_complete"
    const val FEATURE_TRY = "feature_try"
    const val APP_OPEN = "app_resume"
    const val REWARDED_PASS = "rewarded_pass"
    const val REWARDED_INTERSTITIAL_BONUS = "rewarded_interstitial_bonus"

    private val detailSettingsBanners = setOf(
        DISPLAY_SETTINGS_BANNER, NOTIFICATION_SETTINGS_BANNER, CALL_SETTINGS_BANNER,
        OTHER_NOTCH_SETTINGS_BANNER, BATTERY_SETTINGS_BANNER, MUSIC_SETTINGS_BANNER,
        SOUND_SETTINGS_BANNER, THEME_SETTINGS_BANNER
    )

    fun isEnabled(placement: String, config: ReleaseRuntimeConfig): Boolean = config.adsEnabled && when (placement) {
        SETTINGS_NATIVE -> config.settingsVaultNativeEnabled
        EXIT_NATIVE -> config.isExitNativeEnabled
        ABOUT_BANNER, FAQ_BANNER, HELP_BANNER -> config.infoBannersEnabled
        PLAYGROUND_NATIVE -> config.playgroundNativeEnabled
        STUDIO_NATIVE -> config.studioNativeEnabled
        LIVE_NATIVE -> config.liveNativeEnabled
        CALL_END_NATIVE -> config.callEndNativeEnabled
        in detailSettingsBanners -> config.settingsBannerEnabled
        TAB_INTERSTITIAL -> config.tabInterstitialEnabled
        SETTINGS_EXIT_INTERSTITIAL, TASK_COMPLETE_INTERSTITIAL -> config.isBackInterstitialEnabled
        FEATURE_TRY -> config.featureTryEnabled
        APP_OPEN -> config.resumeAdEnabled
        REWARDED_PASS -> config.rewardedPassEnabled
        REWARDED_INTERSTITIAL_BONUS -> config.premiumRewardedAccessEnabled
        else -> false
    }
}

object AdRuntime {
    private val accessState = MutableStateFlow(AdAccess())
    val access: StateFlow<AdAccess> = accessState.asStateFlow()

    fun update(adsEnabled: Boolean, canRequestAds: Boolean, adFree: Boolean) {
        val next = AdAccess(
            adsEnabled = adsEnabled,
            canRequestAds = canRequestAds,
            adFree = adFree
        )
        if (accessState.value == next) return
        accessState.value = next
        if (!allowsAny()) AdPreloadManager.stopAll()
    }

    fun allows(format: AdFormat): Boolean = AdAccessPolicy.allows(format, accessState.value)

    fun allowsAny(): Boolean = AdFormat.entries.any(::allows)

    fun skipReason(format: AdFormat): AdSkipReason? {
        val access = accessState.value
        return when {
            !access.adsEnabled -> AdSkipReason.FLAG_OFF
            !access.canRequestAds -> AdSkipReason.CONSENT
            access.adFree -> AdSkipReason.AD_FREE
            !allows(format) -> AdSkipReason.FLAG_OFF
            else -> null
        }
    }
}
