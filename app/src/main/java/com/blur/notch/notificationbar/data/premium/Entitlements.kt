package com.blur.notch.notificationbar.data.premium

import android.content.Context
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

enum class Feature(val id: String) {
    STYLE_PER_FAMILY("style_per_family"),
    STYLE_GRADIENT("style_gradient"),
    STYLE_FROSTED("style_frosted"),
    STYLE_GLOW_BORDER("style_glow_border"),
    STYLE_MOTION_PRO("style_motion_pro"),
    STYLE_TEXT_WEIGHT("style_text_weight"),
    PRESET_PRO("preset_pro"),
    USER_PRESETS_UNLIMITED("user_presets_unlimited"),
    COMPACT_MUSIC("compact_music"),
    QUICK_CONTROL("quick_control"),
    THEME_SETTINGS("theme_settings"),
    SOUND_SETTINGS("sound_settings"),
    CALL_END_DISABLE("call_end_disable"),
    CALL_END_CUSTOMIZATION("call_end_customization"),
    NOTIFICATION_DURATION("notification_duration"),
    DISPLAY_HORIZONTAL_OFFSET("display_horizontal_offset"),
    CALENDAR_COUNTDOWN("calendar_countdown"),
    STYLE_FONT("style_font"),
    AUTO_BACKUP("auto_backup"),
    UNLOCK_SCAN("unlock_scan"),
    GESTURE_RULES("gesture_rules"),
    ONLINE_LYRICS("online_lyrics"),
    AD_FREE("ad_free"),
}

private val proByDefaultIds = setOf(
    Feature.STYLE_PER_FAMILY, Feature.STYLE_GRADIENT, Feature.STYLE_FROSTED, Feature.STYLE_GLOW_BORDER,
    Feature.STYLE_MOTION_PRO, Feature.STYLE_TEXT_WEIGHT, Feature.PRESET_PRO, Feature.USER_PRESETS_UNLIMITED,
    Feature.AD_FREE, Feature.CALENDAR_COUNTDOWN, Feature.UNLOCK_SCAN, Feature.STYLE_FONT, Feature.AUTO_BACKUP,
    Feature.GESTURE_RULES, Feature.ONLINE_LYRICS,
).mapTo(HashSet()) { it.id }

/** The one rule for "is this a Pro feature right now"; [PremiumFeaturePolicy] delegates here. */
internal fun isProFeatureId(featureId: String, config: ReleaseRuntimeConfig): Boolean {
    if (!config.premiumFeatureGatesEnabled || featureId in config.freeFeatures) return false
    // D-90: camera alignment is essential; Remote Config can never make it Pro.
    if (featureId == Feature.DISPLAY_HORIZONTAL_OFFSET.id) return false
    if (featureId == Feature.CALL_END_DISABLE.id || featureId == Feature.CALL_END_CUSTOMIZATION.id) {
        return config.callEndPremiumControlEnabled &&
            (Feature.CALL_END_DISABLE.id in config.premiumFeatures || featureId in config.premiumFeatures)
    }
    return featureId in config.premiumFeatures || featureId in proByDefaultIds
}

// Unresolved snapshots are never entitled; callers that strip/revoke must wait for isResolved first.
// A 24 h feature try (D-102) unlocks only that feature, never ad-free.
internal fun canUseFeature(
    feature: Feature,
    snapshot: EntitlementSnapshot,
    config: ReleaseRuntimeConfig,
    tried: Boolean = false
): Boolean =
    if (feature == Feature.AD_FREE) snapshot.isResolved && snapshot.isAdFree
    else !isProFeatureId(feature.id, config) || tried || (snapshot.isResolved && snapshot.isActive)

class Entitlements private constructor(context: Context) {
    companion object {
        @Volatile
        private var INSTANCE: Entitlements? = null

        fun getInstance(context: Context): Entitlements = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Entitlements(context.applicationContext).also { INSTANCE = it }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val snapshot: StateFlow<EntitlementSnapshot> = EntitlementManager.getInstance(context).entitlement

    val isProActive: StateFlow<Boolean> = snapshot
        .map { it.isResolved && it.isActive }
        .stateIn(scope, SharingStarted.Eagerly, false)

    fun isPro(feature: Feature): Boolean = isProFeatureId(feature.id, AppReleaseRuntimeConfig.current())

    private val upsellStore = UpsellStore(context)

    fun canUse(feature: Feature): Boolean {
        val config = AppReleaseRuntimeConfig.current()
        val s = snapshot.value
        // ponytail: "used" = a gate was asked while the trial was on; good enough for the expiry sheet list.
        if (s.isTrial && isProFeatureId(feature.id, config)) upsellStore.recordProFeatureUsed(feature.id)
        return canUseFeature(feature, s, config, FeatureTrials.isActive(feature.id))
    }

    /** Emits only once the snapshot is resolved, and again on entitlement, Remote Config or try grant/expiry changes. */
    fun canUseFlow(feature: Feature): Flow<Boolean> =
        combine(snapshot.filter { it.isResolved }, AppReleaseRuntimeConfig.updates, FeatureTrials.changes) { s, config, _ ->
            canUseFeature(feature, s, config, FeatureTrials.isActive(feature.id))
        }.distinctUntilChanged()

    suspend fun awaitResolved(): EntitlementSnapshot = snapshot.first { it.isResolved }

    suspend fun canUseResolved(feature: Feature): Boolean {
        awaitResolved()
        return canUse(feature)
    }
}
