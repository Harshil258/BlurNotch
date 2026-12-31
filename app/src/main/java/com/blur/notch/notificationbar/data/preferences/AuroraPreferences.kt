package com.blur.notch.notificationbar.data.preferences

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings
import com.blur.notch.notificationbar.data.model.IslandInteractionPolicy
import com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Immutable snapshot of persisted Google Play billing state for proactive entitlement reconciliation.
 */
data class BillingEntitlementRecord(
    val isPaidPro: Boolean = false,
    val proExpiresAt: Long? = null,
    val proSource: String = "none",
    val planId: String? = null,
    val productId: String? = null,
    val isLifetime: Boolean = false,
    val lastVerifiedAt: Long? = null,
    val isAutoRenewing: Boolean = false,
    val reconciliationState: String = "verified"
)

private val Context.auroraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aurora_island_preferences",
    // A damaged file starts fresh instead of crashing every launch; Pro returns with the Play reconcile.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

/**
 * Reactive DataStore Preferences repository for Blur notch notification bar Island settings.
 */
class AuroraPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_VERTICAL_OFFSET_DP = 11
        const val DEFAULT_PREVIEW_MS = 3_500
        const val DEFAULT_HORIZONTAL_OFFSET_DP = 0

        /**
         * name → value type of every key this class declares. The factories below shadow the DataStore
         * imports inside this class, so each KEY_* registers itself; [restoreSetup] validates against it.
         * Must stay above the first KEY_* (companion init order).
         */
        private val DECLARED_KEY_TYPES = java.util.concurrent.ConcurrentHashMap<String, kotlin.reflect.KClass<*>>()
        private fun <T : Any> declare(key: Preferences.Key<T>, type: kotlin.reflect.KClass<*>): Preferences.Key<T> =
            key.also { DECLARED_KEY_TYPES[it.name] = type }
        private fun booleanPreferencesKey(name: String) = declare(androidx.datastore.preferences.core.booleanPreferencesKey(name), Boolean::class)
        private fun intPreferencesKey(name: String) = declare(androidx.datastore.preferences.core.intPreferencesKey(name), Int::class)
        private fun longPreferencesKey(name: String) = declare(androidx.datastore.preferences.core.longPreferencesKey(name), Long::class)
        private fun floatPreferencesKey(name: String) = declare(androidx.datastore.preferences.core.floatPreferencesKey(name), Float::class)
        private fun stringPreferencesKey(name: String) = declare(androidx.datastore.preferences.core.stringPreferencesKey(name), String::class)
        private fun stringSetPreferencesKey(name: String) = declare(androidx.datastore.preferences.core.stringSetPreferencesKey(name), Set::class)

        private val KEY_ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        private val KEY_SETUP_DONE = booleanPreferencesKey("setup_done")
        private val KEY_WELCOME_SHOWN = booleanPreferencesKey("welcome_popup_shown")
        private val KEY_HOME_REACHED = booleanPreferencesKey("home_reached")
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_LANGUAGE_SELECTION_COMPLETED = booleanPreferencesKey("language_selection_completed")
        private val KEY_VERTICAL_OFFSET = intPreferencesKey("vertical_offset")
        private val KEY_HORIZONTAL_OFFSET = intPreferencesKey("horizontal_offset")
        private val KEY_CAMERA_ALIGN_PENDING = booleanPreferencesKey("camera_alignment_pending")
        private val KEY_CAMERA_ALIGN_SEEN = booleanPreferencesKey("camera_alignment_seen")
        private val KEY_CAMERA_ALIGN_CONFIRMED = booleanPreferencesKey("camera_alignment_confirmed")
        private val KEY_CAMERA_ALIGN_ELIGIBLE_AT = longPreferencesKey("camera_alignment_eligible_at")
        private val KEY_CAMERA_ALIGN_TIP_DISMISSED = booleanPreferencesKey("camera_alignment_tip_dismissed")

        /** D-90: rotation-independent display id, so folded and unfolded screens keep their own alignment. */
        fun displayKey(widthPx: Int, heightPx: Int): String = "${minOf(widthPx, heightPx)}x${maxOf(widthPx, heightPx)}"

        private fun perDisplay(key: Preferences.Key<Int>, display: String) = intPreferencesKey("${key.name}@$display")
        private val KEY_WIDTH_SCALE = floatPreferencesKey("width_scale")
        private val KEY_AUTO_EXPAND = booleanPreferencesKey("auto_expand")
        private val KEY_VOLUME_HUD = booleanPreferencesKey("volume_hud")
        private val KEY_RINGER_MODE = booleanPreferencesKey("ringer_mode")
        private val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")
        private val KEY_PRO_ACTIVE = booleanPreferencesKey("pro_active")
        private val KEY_PRO_EXPIRES_AT = longPreferencesKey("pro_expires_at")
        private val KEY_PRO_SOURCE = stringPreferencesKey("pro_source")
        private val KEY_PRO_PLAN_ID = stringPreferencesKey("pro_plan_id")
        private val KEY_PRO_PRODUCT_ID = stringPreferencesKey("pro_product_id")
        private val KEY_PRO_PURCHASE_TOKEN = stringPreferencesKey("pro_purchase_token")
        private val KEY_PRO_ORDER_ID = stringPreferencesKey("pro_order_id")
        private val KEY_PRO_LAST_VERIFIED_AT = longPreferencesKey("pro_last_verified_at")
        private val KEY_PRO_IS_LIFETIME = booleanPreferencesKey("pro_is_lifetime")
        private val KEY_PRO_AUTO_RENEWING = booleanPreferencesKey("pro_auto_renewing")
        private val KEY_PRO_RECONCILIATION_STATE = stringPreferencesKey("pro_reconciliation_state")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ALWAYS_ON_TOP = booleanPreferencesKey("always_on_top")
        private val KEY_SHOW_ON_LOCK_SCREEN = booleanPreferencesKey("show_on_lock_screen")
        private val KEY_HIDE_SENSITIVE_CONTENT = booleanPreferencesKey("hide_sensitive_content")
        private val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val KEY_ICON_ONLY_ACTIVITIES = booleanPreferencesKey("icon_only_activities")
        private val KEY_COMPACT_MUSIC_CONTROLS = booleanPreferencesKey("compact_music_controls")
        private val KEY_SHOW_BATTERY_NOTIFICATIONS = booleanPreferencesKey("show_battery_notifications")
        private val KEY_CALL_BANNER = booleanPreferencesKey("call_banner")
        private val KEY_CALL_TIMER = booleanPreferencesKey("call_timer")
        private val KEY_CALL_SUMMARY = booleanPreferencesKey("call_summary")
        private val KEY_MUSIC_ISLAND = booleanPreferencesKey("music_island")
        private val KEY_CHARGING_ANIMATION = booleanPreferencesKey("charging_animation")
        private val KEY_LOW_BATTERY_ALERT = booleanPreferencesKey("low_battery_alert")
        private val KEY_MUTE_INDICATOR = booleanPreferencesKey("mute_indicator")
        private val KEY_VIBRATE_INDICATOR = booleanPreferencesKey("vibrate_indicator")
        private val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")

        // Trial, Rewarded & Feature Control Keys
        private val KEY_TRIAL_START_TIME = longPreferencesKey("trial_start_time")
        private val KEY_TRIAL_DURATION_DAYS = intPreferencesKey("trial_duration_days")
        private val KEY_TRIAL_EXPIRES_AT = longPreferencesKey("trial_expires_at")
        private val KEY_LAST_OBSERVED_TIMESTAMP = longPreferencesKey("last_observed_timestamp")
        private val KEY_REWARD_PREMIUM_EXPIRY = longPreferencesKey("reward_premium_expiry")
        private val KEY_LAST_AD_WATCH_TIMESTAMP = longPreferencesKey("last_ad_watch_timestamp")
        private val KEY_AD_REWARD_DAYS_JSON = stringPreferencesKey("ad_reward_days_json")
        private val KEY_QUICK_CONTROLS_ENABLED = booleanPreferencesKey("quick_controls_enabled")
        private val KEY_IDLE_AUTO_HIDE_ENABLED = booleanPreferencesKey("idle_auto_hide_enabled")
        private val KEY_IDLE_AUTO_HIDE_TIMEOUT_SECONDS = intPreferencesKey("idle_auto_hide_timeout_seconds")
        private val KEY_USER_CLOSE_AFTER_SECONDS = intPreferencesKey("user_close_after_seconds")
        const val DEFAULT_CLOSE_AFTER_SECONDS = 8
        val CLOSE_AFTER_RANGE = 4..30
        private val KEY_CALL_SUMMARY_SECONDS = intPreferencesKey("call_summary_seconds")
        const val DEFAULT_CALL_SUMMARY_SECONDS = 6
        private val KEY_CAMERA_CUTOUT_MODE = booleanPreferencesKey("camera_cutout_mode")
        private val KEY_CUTOUT_SIZE_PX = intPreferencesKey("cutout_size_px")
        private val KEY_NOTCH_FLAT_TOP = booleanPreferencesKey("notch_flat_top")
        private val KEY_NOTCH_BACKGROUND_ARGB = intPreferencesKey("notch_background_argb")
        private val KEY_BLOCKED_NOTIFICATION_PACKAGES = stringSetPreferencesKey("blocked_notification_packages")
        private val KEY_IGNORED_MUSIC_PACKAGES = stringSetPreferencesKey("ignored_music_packages")
        private val KEY_RECORDED_TRANSACTION_IDS = stringSetPreferencesKey("recorded_transaction_ids")

        // Gestures & Actions
        private val KEY_GESTURE_SINGLE_TAP_ACTION = stringPreferencesKey("gesture_single_tap_action")
        private val KEY_GESTURE_LONG_PRESS_ACTION = stringPreferencesKey("gesture_long_press_action")
        private val KEY_GESTURE_SWIPE_LEFT_ACTION = stringPreferencesKey("gesture_swipe_left_action")
        private val KEY_GESTURE_SWIPE_RIGHT_ACTION = stringPreferencesKey("gesture_swipe_right_action")
        private val KEY_GESTURE_PARTITIONING_ENABLED = booleanPreferencesKey("gesture_partitioning_enabled")
        private val KEY_GESTURE_HAPTIC_ENABLED = booleanPreferencesKey("gesture_haptic_enabled")

        // Hide in Selected Apps (Blacklist)
        private val KEY_APP_HIDE_ISLAND_PACKAGES = stringSetPreferencesKey("app_hide_island_packages")

        // Legacy style keys: only the IslandStyleRepository migration reads them (D-87).
        private val KEY_BORDER_ANIMATION_ENABLED = booleanPreferencesKey("border_animation_enabled")
        private val KEY_BORDER_ANIMATION_STYLE = intPreferencesKey("border_animation_style")
        private val KEY_BORDER_ANIMATION_THICKNESS = floatPreferencesKey("border_animation_thickness")
        private val KEY_BORDER_ANIMATION_SPEED = floatPreferencesKey("border_animation_speed")

        // Reference Settings Parity Keys
        // 1. Notification
        private val KEY_NOTIF_SHOW_WHILE_DND = booleanPreferencesKey("notif_show_while_dnd")
        private val KEY_NOTIF_COMPACT_DISAPPEAR_SECONDS = intPreferencesKey("notif_compact_disappear_seconds")
        private val KEY_NOTIF_SWIPE_TO_DISMISS = booleanPreferencesKey("notif_swipe_to_dismiss")
        private val KEY_LOCK_SCREEN_ISLAND = stringPreferencesKey("lock_screen_island")
        // Read once for migration: the old "Expanded banner" switch on means FULL.
        private val LEGACY_KEY_NOTIF_LOCK_SHOW_EXPANDED = booleanPreferencesKey("notif_lock_show_expanded")
        private val KEY_NOTIF_PREVIEW_MS = intPreferencesKey("notif_preview_ms")
        private val KEY_ISLAND_HEARTBEAT_AT = longPreferencesKey("island_heartbeat_at")
        private val KEY_ISLAND_TAP_ACTION = stringPreferencesKey("island_tap_action")
        private val KEY_NOTIF_GAME_MODE_ALLOW = booleanPreferencesKey("notif_game_mode_allow")
        private val KEY_NOTIF_EXPAND_SILENT = booleanPreferencesKey("notif_expand_silent")

        // 2. Display & Notch Calibration
        private val KEY_NOTCH_ANIMATION_PHYSICS = intPreferencesKey("notch_animation_physics")
        private val KEY_NOTCH_GAME_MODE_HIDE = booleanPreferencesKey("notch_game_mode_hide")
        private val KEY_RULE_CALLS_ON_LOCK = booleanPreferencesKey("rule_calls_on_lock")
        private val KEY_RULE_HIDE_IN_GAMES = booleanPreferencesKey("rule_hide_in_games")
        private val KEY_RULE_CALLS_IN_GAMES = booleanPreferencesKey("rule_calls_in_games")
        private val KEY_RULE_CAMERA_ASIDE = booleanPreferencesKey("rule_camera_aside")
        private val KEY_RULE_KEEP_LANDSCAPE = booleanPreferencesKey("rule_keep_landscape")

        // 3. Music & Media
        private val KEY_MUSIC_LONG_PRESS_VOLUME = booleanPreferencesKey("music_long_press_volume")

        // 5. Battery & Charging
        private val KEY_BATTERY_LOW_THRESHOLD = intPreferencesKey("battery_low_threshold")

        // 7. Live Alerts & Timers
        private val KEY_LIVE_ALERT_HOTSPOT = booleanPreferencesKey("live_alert_hotspot")
        private val KEY_LIVE_ALERT_DOWNLOAD = booleanPreferencesKey("live_alert_download")
        private val KEY_LIVE_ALERT_VOICE_REC = booleanPreferencesKey("live_alert_voice_rec")
        private val KEY_LIVE_ALERT_SCREEN_REC = booleanPreferencesKey("live_alert_screen_rec")
        private val KEY_LIVE_ALERT_FLASHLIGHT = booleanPreferencesKey("live_alert_flashlight")
        private val KEY_LIVE_ALERT_MAPS_NAV = booleanPreferencesKey("live_alert_maps_nav")
        private val KEY_LIVE_ALERT_PRIVACY_DOT = booleanPreferencesKey("live_alert_privacy_dot")
        private val KEY_LIVE_ALERT_PRIVACY_DOT_LOCKSCREEN = booleanPreferencesKey("live_alert_privacy_dot_lockscreen")

        // 8. Weather Settings
        private val KEY_WEATHER_ENABLED = booleanPreferencesKey("weather_enabled")

        // 10. Live Alerts Additional Controls (Reference ActivityLiveAlerts)
        private val KEY_LIVE_ALERT_ALARM = booleanPreferencesKey("live_alert_alarm")
        private val KEY_LIVE_ALERT_TIMER = booleanPreferencesKey("live_alert_timer")
        private val KEY_LIVE_ALERT_STOPWATCH = booleanPreferencesKey("live_alert_stopwatch")
        private val KEY_LIVE_ALERT_FACE_UNLOCK_ENABLED = booleanPreferencesKey("live_alert_face_unlock_enabled")
        private val KEY_LIVE_ALERT_WIFI = booleanPreferencesKey("live_alert_wifi")
        private val KEY_LIVE_ALERT_VPN = booleanPreferencesKey("live_alert_vpn")
        private val KEY_LIVE_ALERT_USB = booleanPreferencesKey("live_alert_usb")
        private val KEY_LIVE_ALERT_HEADPHONES = booleanPreferencesKey("live_alert_headphones")
        private val KEY_LIVE_ALERT_BATTERY_SAVER = booleanPreferencesKey("live_alert_battery_saver")
        private val KEY_LIVE_ALERT_EARBUD_BATTERY = booleanPreferencesKey("live_alert_earbud_battery")
        private val KEY_LIVE_ALERT_BATTERY_FULL = booleanPreferencesKey("live_alert_battery_full")
        private val KEY_LIVE_ALERT_BT_LOW = booleanPreferencesKey("live_alert_bt_low")
        private val KEY_LIVE_ALERT_ROTATION_LOCK = booleanPreferencesKey("live_alert_rotation_lock")
        private val KEY_LIVE_ALERT_LOCATION = booleanPreferencesKey("live_alert_location")
        private val KEY_LIVE_ALERT_APP_INSTALLED = booleanPreferencesKey("live_alert_app_installed")
        private val KEY_LIVE_ALERT_APP_REMOVED = booleanPreferencesKey("live_alert_app_removed")
        private val KEY_LIVE_ALERT_SIGNAL = booleanPreferencesKey("live_alert_signal")
        private val KEY_LIVE_ALERT_USB_DEVICE = booleanPreferencesKey("live_alert_usb_device")
        private val KEY_LOCK_MORPH = booleanPreferencesKey("lock_morph")
        private val KEY_GESTURE_RULES = stringPreferencesKey("gesture_rules")
        private val KEY_HIDE_SOURCE_APP = booleanPreferencesKey("hide_source_app")
        // P1 (D-120..D-124)
        private val KEY_MORE_LIVE_UPDATES = booleanPreferencesKey("more_live_updates")
        private val KEY_TICKER_LYRICS = booleanPreferencesKey("ticker_lyrics")
        private val KEY_QUIET_ALERTS_IN_DND = booleanPreferencesKey("quiet_device_alerts_in_dnd")
        private val KEY_ALERTS_ONLY_UNLOCKED = stringSetPreferencesKey("device_alerts_only_unlocked")
        // P2 (D-130..)
        private val KEY_CALENDAR_COUNTDOWN = booleanPreferencesKey("calendar_countdown")
        private val KEY_UNLOCK_SCAN = booleanPreferencesKey("unlock_scan")
        private val KEY_UNLOCK_SCAN_STYLE = stringPreferencesKey("unlock_scan_style")
        private val KEY_ONLINE_LYRICS = booleanPreferencesKey("online_lyrics")
        private val KEY_IDLE_WIDGETS = stringSetPreferencesKey("idle_widgets")
        private val KEY_IDLE_WIDGETS_CLOCK_DATE_OFF = booleanPreferencesKey("idle_widgets_clock_date_default_off")

        private val KEY_ISLAND_STYLE_DOC = stringPreferencesKey("island_style_doc")
    }

    internal data class LegacyIslandStyle(
        val widthScale: Float?,
        val flatTop: Boolean?,
        val backgroundArgb: Int?,
        val borderEnabled: Boolean?,
        val borderStyle: Int?,
        val borderThickness: Float?,
        val borderSpeed: Float?,
        val animationPhysics: Int?,
        val haptic: Boolean?,
    )

    private fun Preferences.legacyIslandStyle() = LegacyIslandStyle(
        widthScale = this[KEY_WIDTH_SCALE],
        flatTop = this[KEY_NOTCH_FLAT_TOP],
        backgroundArgb = this[KEY_NOTCH_BACKGROUND_ARGB],
        borderEnabled = this[KEY_BORDER_ANIMATION_ENABLED],
        borderStyle = this[KEY_BORDER_ANIMATION_STYLE],
        borderThickness = this[KEY_BORDER_ANIMATION_THICKNESS],
        borderSpeed = this[KEY_BORDER_ANIMATION_SPEED],
        animationPhysics = this[KEY_NOTCH_ANIMATION_PHYSICS],
        haptic = this[KEY_HAPTIC_FEEDBACK],
    )

    internal val islandStyleSource: Flow<Pair<String?, LegacyIslandStyle>> =
        context.auroraDataStore.data.map { it[KEY_ISLAND_STYLE_DOC] to it.legacyIslandStyle() }

    // Read-modify-write in one edit so migration from legacy keys is atomic.
    internal suspend fun updateIslandStyleJson(transform: (current: String?, legacy: LegacyIslandStyle) -> String) {
        context.auroraDataStore.edit { it[KEY_ISLAND_STYLE_DOC] = transform(it[KEY_ISLAND_STYLE_DOC], it.legacyIslandStyle()) }
    }

    // Flows
    val recordedTransactionIds: Flow<Set<String>> = context.auroraDataStore.data.map {
        it[KEY_RECORDED_TRANSACTION_IDS] ?: emptySet()
    }
    val blockedNotificationPackages: Flow<Set<String>> = context.auroraDataStore.data.map {
        it[KEY_BLOCKED_NOTIFICATION_PACKAGES] ?: emptySet()
    }
    val ignoredMusicPackages: Flow<Set<String>> = context.auroraDataStore.data.map {
        it[KEY_IGNORED_MUSIC_PACKAGES] ?: emptySet()
    }
    val islandEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_ISLAND_ENABLED] ?: true }
    val welcomeShown: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_WELCOME_SHOWN] ?: false }
    val homeReached: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_HOME_REACHED] ?: false }
    val setupDone: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_SETUP_DONE] ?: false }
    val onboardingCompleted: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_ONBOARDING_COMPLETED] ?: false }
    val languageSelectionCompleted: Flow<Boolean> = context.auroraDataStore.data.map {
        it[KEY_LANGUAGE_SELECTION_COMPLETED] ?: false
    }
    // D-90: this display's own value, else the shared one (the last alignment made on any display).
    fun verticalOffsetFor(display: String): Flow<Int> = context.auroraDataStore.data.map {
        it[perDisplay(KEY_VERTICAL_OFFSET, display)] ?: it[KEY_VERTICAL_OFFSET] ?: DEFAULT_VERTICAL_OFFSET_DP
    }.distinctUntilChanged()
    fun horizontalOffsetFor(display: String): Flow<Int> = context.auroraDataStore.data.map {
        it[perDisplay(KEY_HORIZONTAL_OFFSET, display)] ?: it[KEY_HORIZONTAL_OFFSET] ?: DEFAULT_HORIZONTAL_OFFSET_DP
    }.distinctUntilChanged()

    val cameraAlignmentPending: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_CAMERA_ALIGN_PENDING] ?: false }
    /** When the "Align it" tip window started; null once confirmed or dismissed. */
    val cameraAlignmentTipSince: Flow<Long?> = context.auroraDataStore.data.map {
        it[KEY_CAMERA_ALIGN_ELIGIBLE_AT].takeUnless { _ -> it[KEY_CAMERA_ALIGN_CONFIRMED] == true || it[KEY_CAMERA_ALIGN_TIP_DISMISSED] == true }
    }.distinctUntilChanged()
    val autoExpand: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_AUTO_EXPAND] ?: true }
    val volumeHud: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_VOLUME_HUD] ?: true }
    val ringerMode: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_RINGER_MODE] ?: true }
    val languageCode: Flow<String> = context.auroraDataStore.data.map { it[KEY_LANGUAGE_CODE] ?: "en" }
    val proExpiresAt: Flow<Long?> = context.auroraDataStore.data.map { preferences ->
        preferences[KEY_PRO_EXPIRES_AT]?.takeIf { it > 0L }
    }
    val proSource: Flow<String> = context.auroraDataStore.data.map { it[KEY_PRO_SOURCE] ?: "none" }
    val proPlanId: Flow<String?> = context.auroraDataStore.data.map { it[KEY_PRO_PLAN_ID] }
    val proProductId: Flow<String?> = context.auroraDataStore.data.map { it[KEY_PRO_PRODUCT_ID] }
    val proLastVerifiedAt: Flow<Long?> = context.auroraDataStore.data.map { it[KEY_PRO_LAST_VERIFIED_AT] }
    val proIsLifetime: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_PRO_IS_LIFETIME] ?: false }
    val proAutoRenewing: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_PRO_AUTO_RENEWING] ?: false }
    val proReconciliationState: Flow<String> = context.auroraDataStore.data.map { it[KEY_PRO_RECONCILIATION_STATE] ?: "verified" }

    val billingRecord: Flow<BillingEntitlementRecord> = context.auroraDataStore.data.map { preferences ->
        val enabled = preferences[KEY_PRO_ACTIVE] ?: false
        val isLifetime = preferences[KEY_PRO_IS_LIFETIME] ?: false
        val expiresAt = preferences[KEY_PRO_EXPIRES_AT]?.takeIf { it > 0L }
        val source = preferences[KEY_PRO_SOURCE] ?: "none"
        val planId = preferences[KEY_PRO_PLAN_ID]
        val productId = preferences[KEY_PRO_PRODUCT_ID]
        val lastVerifiedAt = preferences[KEY_PRO_LAST_VERIFIED_AT]
        val autoRenewing = preferences[KEY_PRO_AUTO_RENEWING] ?: false
        val reconciliationState = preferences[KEY_PRO_RECONCILIATION_STATE] ?: "verified"

        val now = System.currentTimeMillis()
        val isPaid = com.blur.notch.notificationbar.data.premium.PaidAccessPolicy.isPaid(
            enabled, source, isLifetime, expiresAt, lastVerifiedAt, now
        )

        BillingEntitlementRecord(
            isPaidPro = isPaid,
            proExpiresAt = expiresAt,
            proSource = source,
            planId = planId,
            productId = productId,
            isLifetime = isLifetime,
            lastVerifiedAt = lastVerifiedAt,
            isAutoRenewing = autoRenewing,
            reconciliationState = reconciliationState
        )
    }

    val isPaidPro: Flow<Boolean> = billingRecord.map { it.isPaidPro }
    val isAdFree: Flow<Boolean> = isPaidPro
    val isAdFreePaidUser: Flow<Boolean> = isAdFree
    val themeMode: Flow<String> = context.auroraDataStore.data.map { it[KEY_THEME_MODE] ?: "system" }
    val alwaysOnTop: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_ALWAYS_ON_TOP] ?: true }
    val showOnLockScreen: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_SHOW_ON_LOCK_SCREEN] ?: true }
    val hideSensitiveContent: Flow<Boolean> = context.auroraDataStore.data.map {
        it[KEY_HIDE_SENSITIVE_CONTENT] ?: true
    }
    val reduceMotion: Flow<Boolean> = context.auroraDataStore.data.map {
        it[KEY_REDUCE_MOTION] ?: false
    }
    val iconOnlyActivities: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_ICON_ONLY_ACTIVITIES] ?: false }

    suspend fun setIconOnlyActivities(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_ICON_ONLY_ACTIVITIES] = enabled }
    }

    val compactMusicControls: Flow<Boolean> = context.auroraDataStore.data.map {
        it[KEY_COMPACT_MUSIC_CONTROLS] ?: false
    }
    val showBatteryNotifications: Flow<Boolean> = context.auroraDataStore.data.map {
        it[KEY_SHOW_BATTERY_NOTIFICATIONS] ?: true
    }
    val callBannerEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_CALL_BANNER] ?: true }
    val callTimerEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_CALL_TIMER] ?: true }
    val callSummaryEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_CALL_SUMMARY] ?: true }
    val musicIslandEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_MUSIC_ISLAND] ?: true }
    val chargingAnimationEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_CHARGING_ANIMATION] ?: true }
    val lowBatteryAlertEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LOW_BATTERY_ALERT] ?: true }
    val muteIndicatorEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_MUTE_INDICATOR] ?: true }
    val vibrateIndicatorEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_VIBRATE_INDICATOR] ?: true }

    // Reference-compatible names for the sound settings surface.
    val showRingerModeIndicator: Flow<Boolean> = ringerMode
    val showVolumeIndicator: Flow<Boolean> = volumeHud

    // Trial, Rewarded & Feature Control Flows
    val trialStartTime: Flow<Long> = context.auroraDataStore.data.map { it[KEY_TRIAL_START_TIME] ?: 0L }
    val trialDurationDays: Flow<Int> = context.auroraDataStore.data.map { it[KEY_TRIAL_DURATION_DAYS] ?: 0 }
    val trialExpiresAt: Flow<Long> = context.auroraDataStore.data.map { it[KEY_TRIAL_EXPIRES_AT] ?: 0L }
    val lastObservedTimestamp: Flow<Long> = context.auroraDataStore.data.map { it[KEY_LAST_OBSERVED_TIMESTAMP] ?: 0L }
    val rewardPremiumExpiry: Flow<Long> = context.auroraDataStore.data.map { it[KEY_REWARD_PREMIUM_EXPIRY] ?: 0L }
    // Same truth as EntitlementManager (overlay + screens); a getter, because EntitlementManager builds an AuroraPreferences.
    val isProActive: Flow<Boolean>
        get() = com.blur.notch.notificationbar.data.premium.EntitlementManager.getInstance(context).entitlement
            .filter { it.isResolved }
            .map { it.isActive }
            .distinctUntilChanged()

    /** Changes whenever any stored setting changes; used to detect "left a settings screen after editing". */
    val settingsFingerprint: Flow<Int> = context.auroraDataStore.data.map { it.asMap().hashCode() }
    val lastAdWatchTimestamp: Flow<Long> = context.auroraDataStore.data.map { it[KEY_LAST_AD_WATCH_TIMESTAMP] ?: 0L }
    val adRewardDaysJson: Flow<String> = context.auroraDataStore.data.map { it[KEY_AD_REWARD_DAYS_JSON] ?: "{}" }
    val quickControlsEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_QUICK_CONTROLS_ENABLED] ?: true }
    val idleAutoHideEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_IDLE_AUTO_HIDE_ENABLED] ?: false }
    val idleAutoHideTimeoutSeconds: Flow<Int> = context.auroraDataStore.data.map { it[KEY_IDLE_AUTO_HIDE_TIMEOUT_SECONDS] ?: 10 }
    // D-108: how long an opened card stays after the last touch.
    /** The saved choice; [com.blur.notch.notificationbar.data.premium.PremiumFeaturePolicy.callSummarySeconds] decides what applies. */
    val callSummarySeconds: Flow<Int> = context.auroraDataStore.data.map {
        (it[KEY_CALL_SUMMARY_SECONDS] ?: DEFAULT_CALL_SUMMARY_SECONDS).coerceIn(CLOSE_AFTER_RANGE)
    }.distinctUntilChanged()
    val closeAfterSeconds: Flow<Int> = context.auroraDataStore.data.map {
        (it[KEY_USER_CLOSE_AFTER_SECONDS] ?: DEFAULT_CLOSE_AFTER_SECONDS).coerceIn(CLOSE_AFTER_RANGE)
    }
    val cameraCutoutMode: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_CAMERA_CUTOUT_MODE] ?: false }
    val cutoutSizePx: Flow<Int> = context.auroraDataStore.data.map { it[KEY_CUTOUT_SIZE_PX] ?: 80 }

    val gestureSingleTapAction: Flow<String> = context.auroraDataStore.data.map { it[KEY_GESTURE_SINGLE_TAP_ACTION] ?: "EXPAND_COLLAPSE" }
    val gestureLongPressAction: Flow<String> = context.auroraDataStore.data.map { it[KEY_GESTURE_LONG_PRESS_ACTION] ?: "QUICK_CONTROLS" }
    val gestureSwipeLeftAction: Flow<String> = context.auroraDataStore.data.map { it[KEY_GESTURE_SWIPE_LEFT_ACTION] ?: "PREV_NOTIFICATION" }
    val gestureSwipeRightAction: Flow<String> = context.auroraDataStore.data.map { it[KEY_GESTURE_SWIPE_RIGHT_ACTION] ?: "NEXT_NOTIFICATION" }
    val gesturePartitioningEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_GESTURE_PARTITIONING_ENABLED] ?: false }
    val gestureHapticEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_GESTURE_HAPTIC_ENABLED] ?: true }

    val appHideIslandPackages: Flow<Set<String>> = context.auroraDataStore.data.map { it[KEY_APP_HIDE_ISLAND_PACKAGES] ?: emptySet() }

    // 1. Notification Parity Flows
    val notifShowWhileDnd: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_NOTIF_SHOW_WHILE_DND] ?: false }
    val notifCompactDisappearSeconds: Flow<Int> = context.auroraDataStore.data.map { it[KEY_NOTIF_COMPACT_DISAPPEAR_SECONDS] ?: 5 }
    val notifPreviewMs: Flow<Int> = context.auroraDataStore.data.map { it[KEY_NOTIF_PREVIEW_MS] ?: DEFAULT_PREVIEW_MS }
    val notifSwipeToDismiss: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_NOTIF_SWIPE_TO_DISMISS] ?: false }
    // OFF is the existing show-on-lock-screen switch turned off; the stored level is COMPACT or FULL.
    val lockScreenIsland: Flow<String> = context.auroraDataStore.data.map {
        if (it[KEY_SHOW_ON_LOCK_SCREEN] == false) LockScreenPrivacyPolicy.LOCK_OFF
        else it[KEY_LOCK_SCREEN_ISLAND]
            ?: if (it[LEGACY_KEY_NOTIF_LOCK_SHOW_EXPANDED] == true) LockScreenPrivacyPolicy.LOCK_FULL else LockScreenPrivacyPolicy.LOCK_COMPACT
    }
    val islandTapAction: Flow<String> = context.auroraDataStore.data.map { it[KEY_ISLAND_TAP_ACTION] ?: IslandInteractionPolicy.TAP_OPEN_APP }
    val notifGameModeAllow: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_NOTIF_GAME_MODE_ALLOW] ?: false }
    val notifExpandSilent: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_NOTIF_EXPAND_SILENT] ?: false }

    // 2. Display & Notch Calibration Flows
    val notchGameModeHide: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_NOTCH_GAME_MODE_HIDE] ?: false }
    val ruleCallsOnLock: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_RULE_CALLS_ON_LOCK] ?: true }
    val ruleHideInGames: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_RULE_HIDE_IN_GAMES] ?: true }
    val ruleCallsInGames: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_RULE_CALLS_IN_GAMES] ?: true }
    val ruleCameraAside: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_RULE_CAMERA_ASIDE] ?: true }
    val ruleKeepLandscape: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_RULE_KEEP_LANDSCAPE] ?: false }

    // 3. Music & Media Flows
    val musicLongPressVolume: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_MUSIC_LONG_PRESS_VOLUME] ?: false }

    // 5. Battery & Charging Flows
    val batteryLowThreshold: Flow<Int> = context.auroraDataStore.data.map { it[KEY_BATTERY_LOW_THRESHOLD] ?: 20 }

    // 7. Live Alerts & Timers Flows
    val liveAlertHotspot: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_HOTSPOT] ?: true }
    val liveAlertDownload: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_DOWNLOAD] ?: true }
    val liveAlertVoiceRec: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_VOICE_REC] ?: true }
    val liveAlertScreenRec: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_SCREEN_REC] ?: true }
    val liveAlertFlashlight: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_FLASHLIGHT] ?: true }
    val liveAlertMapsNav: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_MAPS_NAV] ?: true }
    val liveAlertPrivacyDot: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_PRIVACY_DOT] ?: true }
    val liveAlertPrivacyDotLockscreen: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_PRIVACY_DOT_LOCKSCREEN] ?: true }

    // 8. Weather Settings Flows
    val weatherEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_WEATHER_ENABLED] ?: true }

    // 10. Live Alerts Additional Flows
    val liveAlertAlarm: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_ALARM] ?: true }
    val liveAlertTimer: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_TIMER] ?: true }
    val liveAlertStopwatch: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_STOPWATCH] ?: true }
    val liveActivityAlertSettings: Flow<LiveActivityAlertSettings> = context.auroraDataStore.data.map { prefs ->
        LiveActivityAlertSettings(
            mapsNavigation = prefs[KEY_LIVE_ALERT_MAPS_NAV] ?: true,
            alarm = prefs[KEY_LIVE_ALERT_ALARM] ?: true,
            timer = prefs[KEY_LIVE_ALERT_TIMER] ?: true,
            stopwatch = prefs[KEY_LIVE_ALERT_STOPWATCH] ?: true,
            screenRecording = prefs[KEY_LIVE_ALERT_SCREEN_REC] ?: true,
            voiceRecording = prefs[KEY_LIVE_ALERT_VOICE_REC] ?: true,
            transfers = prefs[KEY_LIVE_ALERT_DOWNLOAD] ?: true,
            wifi = prefs[KEY_LIVE_ALERT_WIFI] ?: true,
            vpn = prefs[KEY_LIVE_ALERT_VPN] ?: true,
            usb = prefs[KEY_LIVE_ALERT_USB] ?: true,
            headphones = prefs[KEY_LIVE_ALERT_HEADPHONES] ?: true,
            batterySaver = prefs[KEY_LIVE_ALERT_BATTERY_SAVER] ?: true,
            earbudBattery = prefs[KEY_LIVE_ALERT_EARBUD_BATTERY] ?: true,
            batteryFull = prefs[KEY_LIVE_ALERT_BATTERY_FULL] ?: true,
            bluetoothLow = prefs[KEY_LIVE_ALERT_BT_LOW] ?: true,
            rotationLock = prefs[KEY_LIVE_ALERT_ROTATION_LOCK] ?: true,
            location = prefs[KEY_LIVE_ALERT_LOCATION] ?: true,
            appInstalled = prefs[KEY_LIVE_ALERT_APP_INSTALLED] ?: false,
            appRemoved = prefs[KEY_LIVE_ALERT_APP_REMOVED] ?: false,
            signal = prefs[KEY_LIVE_ALERT_SIGNAL] ?: true,
            usbDevice = prefs[KEY_LIVE_ALERT_USB_DEVICE] ?: false
        )
    }
    /** D-109: hide a live activity, call or song while its own app is in front (default on, free). */
    val hideSourceApp: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_HIDE_SOURCE_APP] ?: true }
    val liveAlertFaceUnlockEnabled: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LIVE_ALERT_FACE_UNLOCK_ENABLED] ?: true }
    /** D-37: opt-in, empty (off) by default; holds IdleWidgetKind names. */
    val idleWidgets: Flow<Set<String>> = context.auroraDataStore.data.map { it[KEY_IDLE_WIDGETS] ?: emptySet() }

    // 1. Notification Setters
    suspend fun setNotifShowWhileDnd(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_NOTIF_SHOW_WHILE_DND] = enabled } }
    suspend fun setNotifCompactDisappearSeconds(seconds: Int) { context.auroraDataStore.edit { it[KEY_NOTIF_COMPACT_DISAPPEAR_SECONDS] = seconds } }
    suspend fun setNotifPreviewMs(ms: Int) { context.auroraDataStore.edit { it[KEY_NOTIF_PREVIEW_MS] = ms } }
    suspend fun setNotifSwipeToDismiss(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_NOTIF_SWIPE_TO_DISMISS] = enabled } }
    suspend fun setLockScreenIsland(mode: String) {
        context.auroraDataStore.edit {
            it[KEY_SHOW_ON_LOCK_SCREEN] = mode != LockScreenPrivacyPolicy.LOCK_OFF
            if (mode != LockScreenPrivacyPolicy.LOCK_OFF) it[KEY_LOCK_SCREEN_ISLAND] = mode
            it.remove(LEGACY_KEY_NOTIF_LOCK_SHOW_EXPANDED)
        }
    }
    suspend fun setIslandTapAction(action: String) { context.auroraDataStore.edit { it[KEY_ISLAND_TAP_ACTION] = action } }
    suspend fun setNotifGameModeAllow(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_NOTIF_GAME_MODE_ALLOW] = enabled } }
    suspend fun setNotifExpandSilent(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_NOTIF_EXPAND_SILENT] = enabled } }

    // 2. Display & Notch Calibration Setters
    suspend fun setNotchGameModeHide(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_NOTCH_GAME_MODE_HIDE] = enabled } }
    suspend fun setRuleCallsOnLock(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_RULE_CALLS_ON_LOCK] = enabled } }
    suspend fun setRuleHideInGames(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_RULE_HIDE_IN_GAMES] = enabled } }
    suspend fun setRuleCallsInGames(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_RULE_CALLS_IN_GAMES] = enabled } }
    suspend fun setRuleCameraAside(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_RULE_CAMERA_ASIDE] = enabled } }
    suspend fun setRuleKeepLandscape(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_RULE_KEEP_LANDSCAPE] = enabled } }

    // 3. Music & Media Setters
    suspend fun setMusicLongPressVolume(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_MUSIC_LONG_PRESS_VOLUME] = enabled } }

    // 5. Battery & Charging Setters
    suspend fun setBatteryLowThreshold(threshold: Int) { context.auroraDataStore.edit { it[KEY_BATTERY_LOW_THRESHOLD] = threshold } }

    // 7. Live Alerts & Timers Setters
    suspend fun setLiveAlertHotspot(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_HOTSPOT] = enabled } }
    suspend fun setLiveAlertDownload(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_DOWNLOAD] = enabled } }
    suspend fun setLiveAlertVoiceRec(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_VOICE_REC] = enabled } }
    suspend fun setLiveAlertScreenRec(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_SCREEN_REC] = enabled } }
    suspend fun setLiveAlertFlashlight(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_FLASHLIGHT] = enabled } }
    suspend fun setLiveAlertMapsNav(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_MAPS_NAV] = enabled } }
    suspend fun setLiveAlertPrivacyDot(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_PRIVACY_DOT] = enabled } }
    suspend fun setLiveAlertPrivacyDotLockscreen(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_PRIVACY_DOT_LOCKSCREEN] = enabled } }

    // 8. Weather Settings Setters
    suspend fun setWeatherEnabled(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_WEATHER_ENABLED] = enabled } }

    // 10. Live Alerts Additional Setters
    suspend fun setLiveAlertAlarm(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_ALARM] = enabled } }
    suspend fun setLiveAlertTimer(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_TIMER] = enabled } }
    suspend fun setLiveAlertStopwatch(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_STOPWATCH] = enabled } }
    suspend fun setLiveAlertFaceUnlockEnabled(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_FACE_UNLOCK_ENABLED] = enabled } }
    suspend fun setLiveAlertWifi(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_WIFI] = enabled } }
    suspend fun setLiveAlertVpn(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_VPN] = enabled } }
    suspend fun setLiveAlertUsb(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_USB] = enabled } }
    suspend fun setLiveAlertHeadphones(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_HEADPHONES] = enabled } }
    suspend fun setLiveAlertBatterySaver(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_BATTERY_SAVER] = enabled } }
    suspend fun setLiveAlertEarbudBattery(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_EARBUD_BATTERY] = enabled } }
    suspend fun setLiveAlertBatteryFull(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_BATTERY_FULL] = enabled } }
    suspend fun setLiveAlertBluetoothLow(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_BT_LOW] = enabled } }
    suspend fun setLiveAlertRotationLock(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_ROTATION_LOCK] = enabled } }
    suspend fun setLiveAlertLocation(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_LOCATION] = enabled } }
    suspend fun setLiveAlertAppInstalled(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_APP_INSTALLED] = enabled } }
    suspend fun setLiveAlertAppRemoved(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_APP_REMOVED] = enabled } }
    suspend fun setLiveAlertSignal(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_SIGNAL] = enabled } }
    suspend fun setLiveAlertUsbDevice(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LIVE_ALERT_USB_DEVICE] = enabled } }
    /** P2-10: brief lock / unlock glyph on the pill (default off). */
    val lockMorph: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_LOCK_MORPH] ?: false }
    suspend fun setLockMorph(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_LOCK_MORPH] = enabled } }

    /** D-138 gesture rules (JSON list of GestureRule); empty = every gesture runs its normal action. */
    val gestureRules: Flow<List<com.blur.notch.notificationbar.data.model.GestureRule>> =
        context.auroraDataStore.data.map { com.blur.notch.notificationbar.data.model.GestureRuleEngine.decode(it[KEY_GESTURE_RULES]) }
    suspend fun setGestureRules(rules: List<com.blur.notch.notificationbar.data.model.GestureRule>) {
        context.auroraDataStore.edit { it[KEY_GESTURE_RULES] = com.blur.notch.notificationbar.data.model.GestureRuleEngine.encode(rules) }
    }
    suspend fun setHideSourceApp(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_HIDE_SOURCE_APP] = enabled } }

    // ---- P2 block (D-130..) ----
    /** D-132: next-meeting countdown live activity (Pro, needs READ_CALENDAR; off until the user turns it on). */
    val calendarCountdown: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_CALENDAR_COUNTDOWN] ?: false }
    suspend fun setCalendarCountdown(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_CALENDAR_COUNTDOWN] = enabled } }
    /** D-133: face-unlock scan ring while the system face unlock looks (Pro; camera availability only). */
    val unlockScan: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_UNLOCK_SCAN] ?: false }
    suspend fun setUnlockScan(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_UNLOCK_SCAN] = enabled } }
    /** P2-2: face-scan look, one of `FaceScanStyles.ALL` (default "sweep"). */
    val unlockScanStyle: Flow<String> = context.auroraDataStore.data.map { it[KEY_UNLOCK_SCAN_STYLE] ?: "sweep" }
    suspend fun setUnlockScanStyle(style: String) { context.auroraDataStore.edit { it[KEY_UNLOCK_SCAN_STYLE] = style } }
    /** D-141: synced lyrics from lrclib.net (Pro, network egress, default OFF). */
    val onlineLyrics: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_ONLINE_LYRICS] ?: false }
    suspend fun setOnlineLyrics(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_ONLINE_LYRICS] = enabled } }

    // ---- P1 block (D-120..D-124) ----
    /** D-120: unclaimed ongoing notifications whose text keeps changing show as Live Updates. */
    val moreLiveUpdates: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_MORE_LIVE_UPDATES] ?: true }
    suspend fun setMoreLiveUpdates(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_MORE_LIVE_UPDATES] = enabled } }
    /** D-124: on-device lyric lines from the playing app's status-bar ticker. */
    val tickerLyrics: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_TICKER_LYRICS] ?: true }
    suspend fun setTickerLyrics(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_TICKER_LYRICS] = enabled } }
    /** D-123: device alerts stay quiet while Do Not Disturb is on (the DND alert itself still shows). */
    val quietDeviceAlertsInDnd: Flow<Boolean> = context.auroraDataStore.data.map { it[KEY_QUIET_ALERTS_IN_DND] ?: true }
    suspend fun setQuietDeviceAlertsInDnd(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_QUIET_ALERTS_IN_DND] = enabled } }
    /** W3: SystemEventType names that only show while unlocked; empty by default. */
    val deviceAlertsOnlyUnlocked: Flow<Set<String>> = context.auroraDataStore.data.map { it[KEY_ALERTS_ONLY_UNLOCKED] ?: emptySet() }
    suspend fun setDeviceAlertOnlyUnlocked(alertName: String, onlyUnlocked: Boolean) {
        context.auroraDataStore.edit {
            val current = it[KEY_ALERTS_ONLY_UNLOCKED] ?: emptySet()
            it[KEY_ALERTS_ONLY_UNLOCKED] = if (onlyUnlocked) current + alertName else current - alertName
        }
    }

    /** D-122: every stored setting by name; [SetupBackupCodec] drops the non-portable ones. */
    suspend fun exportSetup(): Map<String, Any?> =
        context.auroraDataStore.data.first().asMap().mapKeys { it.key.name } +
            com.blur.notch.notificationbar.data.repository.exportQuickControls(context)

    /** D-122: replaces every portable setting with the backup's; purchase, trial and setup state are untouched. */
    suspend fun restoreSetup(values: Map<String, Any>) {
        com.blur.notch.notificationbar.data.repository.restoreQuickControls(context, values)
        context.auroraDataStore.edit { prefs ->
            val stored = prefs.asMap().entries.associate { (k, v) -> k.name to (if (v is Set<*>) Set::class else v::class) }
            // Declared type first, then the type already on disk, then the base of a per-display "name@display" key.
            val safe = SetupBackupCodec.restorable(values) { name ->
                DECLARED_KEY_TYPES[name] ?: stored[name] ?: name.substringBefore('@', "").let { DECLARED_KEY_TYPES[it] }
            }
            prefs.asMap().keys.filter { SetupBackupCodec.isPortable(it.name) }
                .forEach { @Suppress("UNCHECKED_CAST") prefs.remove(it as Preferences.Key<Any>) }
            safe.forEach { (name, value) ->
                if (!SetupBackupCodec.isPortable(name)) return@forEach
                when (value) {
                    is Boolean -> prefs[booleanPreferencesKey(name)] = value
                    is Int -> prefs[intPreferencesKey(name)] = value
                    is Long -> prefs[longPreferencesKey(name)] = value
                    is Float -> prefs[floatPreferencesKey(name)] = value
                    is Double -> prefs[androidx.datastore.preferences.core.doublePreferencesKey(name)] = value
                    is String -> prefs[stringPreferencesKey(name)] = value
                    is Set<*> -> prefs[stringSetPreferencesKey(name)] = value.filterIsInstance<String>().toSet()
                }
            }
        }
    }
    // ---- end P1 block ----
    suspend fun setIdleWidgetEnabled(name: String, enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_IDLE_WIDGETS] = (it[KEY_IDLE_WIDGETS] ?: emptySet()).let { set -> if (enabled) set + name else set - name } }
    }

    /** Clock and date start off. Clears a previously saved CLOCK/DATE choice once. */
    suspend fun ensureIdleClockAndDateOff() {
        context.auroraDataStore.edit { prefs ->
            if (prefs[KEY_IDLE_WIDGETS_CLOCK_DATE_OFF] == true) return@edit
            prefs[KEY_IDLE_WIDGETS] = (prefs[KEY_IDLE_WIDGETS] ?: emptySet()) - "CLOCK" - "DATE"
            prefs[KEY_IDLE_WIDGETS_CLOCK_DATE_OFF] = true
        }
    }

    // Reset Helpers
    suspend fun resetNotificationSettingsToDefaults() {
        context.auroraDataStore.edit {
            it[KEY_AUTO_EXPAND] = true
            it[KEY_NOTIF_SHOW_WHILE_DND] = false
            it[KEY_NOTIF_COMPACT_DISAPPEAR_SECONDS] = 5
            it.remove(KEY_NOTIF_PREVIEW_MS)
            it[KEY_NOTIF_SWIPE_TO_DISMISS] = false
            it[KEY_LOCK_SCREEN_ISLAND] = LockScreenPrivacyPolicy.LOCK_COMPACT
            it[KEY_SHOW_ON_LOCK_SCREEN] = true // Off is stored here and wins on read
            it.remove(LEGACY_KEY_NOTIF_LOCK_SHOW_EXPANDED)
            it[KEY_NOTIF_GAME_MODE_ALLOW] = false
            it[KEY_NOTIF_EXPAND_SILENT] = false
            it.remove(KEY_BLOCKED_NOTIFICATION_PACKAGES)
        }
    }

    suspend fun resetOtherNotchSettingsToDefaults() {
        context.auroraDataStore.edit {
            it[KEY_ICON_ONLY_ACTIVITIES] = false
            it[KEY_IDLE_AUTO_HIDE_ENABLED] = false
            it[KEY_IDLE_AUTO_HIDE_TIMEOUT_SECONDS] = 10
            it[KEY_NOTCH_GAME_MODE_HIDE] = false
            it.remove(KEY_IDLE_WIDGETS)
            it.remove(KEY_USER_CLOSE_AFTER_SECONDS)
        }
    }

    // Setters
    suspend fun setGestureSingleTapAction(action: String) { context.auroraDataStore.edit { it[KEY_GESTURE_SINGLE_TAP_ACTION] = action } }
    suspend fun setGestureLongPressAction(action: String) { context.auroraDataStore.edit { it[KEY_GESTURE_LONG_PRESS_ACTION] = action } }
    suspend fun setGestureSwipeLeftAction(action: String) { context.auroraDataStore.edit { it[KEY_GESTURE_SWIPE_LEFT_ACTION] = action } }
    suspend fun setGestureSwipeRightAction(action: String) { context.auroraDataStore.edit { it[KEY_GESTURE_SWIPE_RIGHT_ACTION] = action } }
    suspend fun setGesturePartitioningEnabled(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_GESTURE_PARTITIONING_ENABLED] = enabled } }
    suspend fun setGestureHapticEnabled(enabled: Boolean) { context.auroraDataStore.edit { it[KEY_GESTURE_HAPTIC_ENABLED] = enabled } }

    suspend fun setAppHideIslandPackage(packageName: String, hide: Boolean) {
        context.auroraDataStore.edit { preferences ->
            val current = preferences[KEY_APP_HIDE_ISLAND_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (hide) current.add(packageName) else current.remove(packageName)
            preferences[KEY_APP_HIDE_ISLAND_PACKAGES] = current
        }
    }

    suspend fun clearAllAppHideIslandPackages() {
        context.auroraDataStore.edit { preferences ->
            preferences[KEY_APP_HIDE_ISLAND_PACKAGES] = emptySet()
        }
    }

    suspend fun setNotificationPackageBlocked(packageName: String, blocked: Boolean) {
        context.auroraDataStore.edit { preferences ->
            val current = preferences[KEY_BLOCKED_NOTIFICATION_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (blocked) {
                current.add(packageName)
            } else {
                current.remove(packageName)
            }
            preferences[KEY_BLOCKED_NOTIFICATION_PACKAGES] = current
        }
    }

    suspend fun setMusicPackageIgnored(packageName: String, ignored: Boolean) {
        context.auroraDataStore.edit { preferences ->
            val current = preferences[KEY_IGNORED_MUSIC_PACKAGES].orEmpty().toMutableSet()
            if (ignored) current.add(packageName) else current.remove(packageName)
            preferences[KEY_IGNORED_MUSIC_PACKAGES] = current
        }
    }

    suspend fun clearIgnoredMusicPackages() {
        context.auroraDataStore.edit { it.remove(KEY_IGNORED_MUSIC_PACKAGES) }
    }

    suspend fun clearAllBlockedNotificationPackages() {
        context.auroraDataStore.edit { preferences ->
            preferences.remove(KEY_BLOCKED_NOTIFICATION_PACKAGES)
        }
    }

    suspend fun setIslandEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_ISLAND_ENABLED] = enabled }
    }

    /** Records that the required permission hub was completed at least once. */
    suspend fun setWelcomeShown(shown: Boolean) {
        context.auroraDataStore.edit { it[KEY_WELCOME_SHOWN] = shown }
    }

    suspend fun setHomeReached(reached: Boolean) {
        context.auroraDataStore.edit { it[KEY_HOME_REACHED] = reached }
    }

    /** Wall-clock ms of the overlay's last accessibility event; 0 until the first one. */
    val islandHeartbeatAt: Flow<Long> = context.auroraDataStore.data.map { it[KEY_ISLAND_HEARTBEAT_AT] ?: 0L }
    suspend fun setIslandHeartbeatAt(ms: Long) { context.auroraDataStore.edit { it[KEY_ISLAND_HEARTBEAT_AT] = ms } }

    suspend fun setSetupDone(done: Boolean) {
        context.auroraDataStore.edit { it[KEY_SETUP_DONE] = done }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.auroraDataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguageSelectionCompleted(completed: Boolean) {
        context.auroraDataStore.edit { it[KEY_LANGUAGE_SELECTION_COMPLETED] = completed }
    }

    suspend fun setVerticalOffset(offset: Int, display: String) {
        context.auroraDataStore.edit {
            it[KEY_VERTICAL_OFFSET] = offset
            it[perDisplay(KEY_VERTICAL_OFFSET, display)] = offset
        }
    }

    suspend fun setHorizontalOffset(offset: Int, display: String) {
        context.auroraDataStore.edit {
            it[KEY_HORIZONTAL_OFFSET] = offset
            it[perDisplay(KEY_HORIZONTAL_OFFSET, display)] = offset
        }
    }

    suspend fun setOffsets(x: Int, y: Int, display: String) {
        context.auroraDataStore.edit {
            it[KEY_HORIZONTAL_OFFSET] = x
            it[KEY_VERTICAL_OFFSET] = y
            it[perDisplay(KEY_HORIZONTAL_OFFSET, display)] = x
            it[perDisplay(KEY_VERTICAL_OFFSET, display)] = y
        }
    }

    /** The overlay calls this on every attach; only the very first attach queues the full-screen step. */
    suspend fun noteIslandShown(firstActivation: Boolean, nowMillis: Long) {
        context.auroraDataStore.edit {
            if (it[KEY_CAMERA_ALIGN_ELIGIBLE_AT] == null) it[KEY_CAMERA_ALIGN_ELIGIBLE_AT] = nowMillis
            if (firstActivation && it[KEY_CAMERA_ALIGN_SEEN] != true) it[KEY_CAMERA_ALIGN_PENDING] = true
        }
    }

    suspend fun clearCameraAlignmentPending() {
        context.auroraDataStore.edit { it[KEY_CAMERA_ALIGN_PENDING] = false }
    }

    suspend fun finishCameraAlignment(confirmed: Boolean) {
        context.auroraDataStore.edit {
            it[KEY_CAMERA_ALIGN_SEEN] = true
            it[KEY_CAMERA_ALIGN_PENDING] = false
            if (confirmed) it[KEY_CAMERA_ALIGN_CONFIRMED] = true
        }
    }

    suspend fun dismissCameraAlignmentTip() {
        context.auroraDataStore.edit { it[KEY_CAMERA_ALIGN_TIP_DISMISSED] = true }
    }

    suspend fun setAutoExpand(autoExpand: Boolean) {
        context.auroraDataStore.edit { it[KEY_AUTO_EXPAND] = autoExpand }
    }

    suspend fun setVolumeHud(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_VOLUME_HUD] = enabled }
    }

    suspend fun setRingerMode(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_RINGER_MODE] = enabled }
    }

    suspend fun setLanguageCode(code: String) {
        context.auroraDataStore.edit { it[KEY_LANGUAGE_CODE] = code }
    }

    suspend fun setProActive(active: Boolean) {
        context.auroraDataStore.edit {
            it[KEY_PRO_ACTIVE] = active
            if (!active) {
                it.remove(KEY_PRO_EXPIRES_AT)
                it[KEY_PRO_SOURCE] = "none"
            }
        }
    }

    /**
     * Persists verified Google Play billing entitlement with plan identity, verification timestamp,
     * and explicit lifetime/renewal flags.
     */
    suspend fun setVerifiedBillingEntitlement(
        planId: String,
        productId: String,
        isLifetime: Boolean,
        purchaseToken: String?,
        orderId: String?,
        isAutoRenewing: Boolean,
        expiresAt: Long? = null,
        lastVerifiedAt: Long = System.currentTimeMillis(),
        keepLifetime: Boolean = false
    ) {
        context.auroraDataStore.edit {
            // Play answered only half the question: never downgrade a stored Lifetime on that.
            if (keepLifetime && !isLifetime && it[KEY_PRO_ACTIVE] == true && it[KEY_PRO_IS_LIFETIME] == true) return@edit
            it[KEY_PRO_ACTIVE] = true
            it[KEY_PRO_SOURCE] = if (isLifetime) "play_billing_lifetime" else "play_billing_$planId"
            it[KEY_PRO_PLAN_ID] = planId
            it[KEY_PRO_PRODUCT_ID] = productId
            it[KEY_PRO_IS_LIFETIME] = isLifetime
            it[KEY_PRO_AUTO_RENEWING] = isAutoRenewing
            it[KEY_PRO_LAST_VERIFIED_AT] = lastVerifiedAt
            it[KEY_PRO_RECONCILIATION_STATE] = "verified"
            if (purchaseToken != null) it[KEY_PRO_PURCHASE_TOKEN] = purchaseToken else it.remove(KEY_PRO_PURCHASE_TOKEN)
            if (orderId != null) it[KEY_PRO_ORDER_ID] = orderId else it.remove(KEY_PRO_ORDER_ID)
            if (expiresAt != null) it[KEY_PRO_EXPIRES_AT] = expiresAt else it.remove(KEY_PRO_EXPIRES_AT)
        }
    }

    /**
     * Authoritatively revokes paid Google Play Pro entitlement when Google Play confirms
     * no active subscription or lifetime purchase exists on this account.
     */
    suspend fun revokeProEntitlement() {
        context.auroraDataStore.edit {
            it[KEY_PRO_ACTIVE] = false
            it[KEY_PRO_SOURCE] = "none"
            it[KEY_PRO_IS_LIFETIME] = false
            it[KEY_PRO_AUTO_RENEWING] = false
            it[KEY_PRO_RECONCILIATION_STATE] = "revoked"
            it.remove(KEY_PRO_EXPIRES_AT)
            it.remove(KEY_PRO_PLAN_ID)
            it.remove(KEY_PRO_PRODUCT_ID)
            it.remove(KEY_PRO_PURCHASE_TOKEN)
            it.remove(KEY_PRO_ORDER_ID)
            it.remove(KEY_PRO_LAST_VERIFIED_AT)
        }
    }

    /**
     * Marks legacy ambiguous entitlement (source == "play_billing" without verified plan)
     * for verification against Google Play.
     */
    suspend fun markLegacyEntitlementPendingReconciliation(firstObserved: Long = System.currentTimeMillis()) {
        context.auroraDataStore.edit {
            it[KEY_PRO_RECONCILIATION_STATE] = "pending_reconciliation"
            if (it[KEY_PRO_LAST_VERIFIED_AT] == null) {
                it[KEY_PRO_LAST_VERIFIED_AT] = firstObserved
            }
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.auroraDataStore.edit { it[KEY_THEME_MODE] = mode }
    }

    suspend fun setAlwaysOnTop(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_ALWAYS_ON_TOP] = enabled }
    }

    suspend fun setShowOnLockScreen(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_SHOW_ON_LOCK_SCREEN] = enabled }
    }

    suspend fun setHideSensitiveContent(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_HIDE_SENSITIVE_CONTENT] = enabled }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_REDUCE_MOTION] = enabled }
    }

    suspend fun setCompactMusicControls(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_COMPACT_MUSIC_CONTROLS] = enabled }
    }

    suspend fun setShowBatteryNotifications(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_SHOW_BATTERY_NOTIFICATIONS] = enabled }
    }

    suspend fun setCallBannerEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_CALL_BANNER] = enabled }
    }

    suspend fun setCallTimerEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_CALL_TIMER] = enabled }
    }

    suspend fun setCallSummaryEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_CALL_SUMMARY] = enabled }
    }

    suspend fun setMusicIslandEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_MUSIC_ISLAND] = enabled }
    }

    suspend fun setChargingAnimationEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_CHARGING_ANIMATION] = enabled }
    }

    suspend fun setLowBatteryAlertEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_LOW_BATTERY_ALERT] = enabled }
    }

    suspend fun setMuteIndicatorEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_MUTE_INDICATOR] = enabled }
    }

    suspend fun setVibrateIndicatorEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_VIBRATE_INDICATOR] = enabled }
    }

    suspend fun setShowRingerModeIndicator(enabled: Boolean) = setRingerMode(enabled)

    suspend fun setShowVolumeIndicator(enabled: Boolean) = setVolumeHud(enabled)

    // Trial, Rewarded & Feature Control Setters
    suspend fun setTrial(startTime: Long, durationDays: Int, expiresAt: Long) {
        context.auroraDataStore.edit {
            it[KEY_TRIAL_START_TIME] = startTime
            it[KEY_TRIAL_DURATION_DAYS] = durationDays
            it[KEY_TRIAL_EXPIRES_AT] = expiresAt
            it[KEY_LAST_OBSERVED_TIMESTAMP] = startTime
        }
    }

    suspend fun updateObservedTimestamp(timestamp: Long) {
        context.auroraDataStore.edit {
            val current = it[KEY_LAST_OBSERVED_TIMESTAMP] ?: 0L
            if (timestamp > current) {
                it[KEY_LAST_OBSERVED_TIMESTAMP] = timestamp
            }
        }
    }

    suspend fun setRewardPremium(expiry: Long, lastWatchTime: Long, daysJson: String) {
        context.auroraDataStore.edit {
            it[KEY_REWARD_PREMIUM_EXPIRY] = expiry
            it[KEY_LAST_AD_WATCH_TIMESTAMP] = lastWatchTime
            it[KEY_AD_REWARD_DAYS_JSON] = daysJson
        }
    }

    suspend fun setLastAdWatchTimestamp(timestamp: Long) {
        context.auroraDataStore.edit { it[KEY_LAST_AD_WATCH_TIMESTAMP] = timestamp }
    }

    suspend fun setQuickControlsEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_QUICK_CONTROLS_ENABLED] = enabled }
    }

    suspend fun setIdleAutoHideEnabled(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_IDLE_AUTO_HIDE_ENABLED] = enabled }
    }

    suspend fun setIdleAutoHideTimeoutSeconds(seconds: Int) {
        context.auroraDataStore.edit { it[KEY_IDLE_AUTO_HIDE_TIMEOUT_SECONDS] = seconds }
    }

    suspend fun setCallSummarySeconds(seconds: Int) {
        context.auroraDataStore.edit { it[KEY_CALL_SUMMARY_SECONDS] = seconds.coerceIn(CLOSE_AFTER_RANGE) }
    }

    suspend fun setCloseAfterSeconds(seconds: Int) {
        context.auroraDataStore.edit { it[KEY_USER_CLOSE_AFTER_SECONDS] = seconds.coerceIn(CLOSE_AFTER_RANGE) }
    }

    suspend fun setCameraCutoutMode(enabled: Boolean) {
        context.auroraDataStore.edit { it[KEY_CAMERA_CUTOUT_MODE] = enabled }
    }

    suspend fun setCutoutSizePx(sizePx: Int) {
        context.auroraDataStore.edit { it[KEY_CUTOUT_SIZE_PX] = sizePx }
    }

    suspend fun recordTransactionId(transactionId: String) {
        context.auroraDataStore.edit { preferences ->
            val current = preferences[KEY_RECORDED_TRANSACTION_IDS]?.toMutableSet() ?: mutableSetOf()
            current.add(transactionId)
            preferences[KEY_RECORDED_TRANSACTION_IDS] = current
        }
    }

    suspend fun resetNotchDisplayToDefaults() {
        context.auroraDataStore.edit {
            it[KEY_VERTICAL_OFFSET] = DEFAULT_VERTICAL_OFFSET_DP
            it[KEY_HORIZONTAL_OFFSET] = DEFAULT_HORIZONTAL_OFFSET_DP
            it.asMap().keys.filter { key ->
                key.name.startsWith("${KEY_VERTICAL_OFFSET.name}@") || key.name.startsWith("${KEY_HORIZONTAL_OFFSET.name}@")
            }.forEach { key -> @Suppress("UNCHECKED_CAST") it.remove(key as Preferences.Key<Any>) }
            it[KEY_IDLE_AUTO_HIDE_ENABLED] = false
            it[KEY_IDLE_AUTO_HIDE_TIMEOUT_SECONDS] = 10
            it[KEY_CAMERA_CUTOUT_MODE] = false
            it[KEY_CUTOUT_SIZE_PX] = 80
        }
    }
}

private const val MAX_ISLAND_BACKGROUND_LUMINANCE = 0.12

/** Scales a colour down (hue kept) until its relative luminance is at most 0.12. */
internal fun darkIslandBackground(argb: Int): Int {
    fun linear(c: Int): Double = (c / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
    fun encode(v: Double): Int = (if (v <= 0.0031308) v * 12.92 else 1.055 * Math.pow(v, 1 / 2.4) - 0.055)
        .times(255).toInt().coerceIn(0, 255)
    val r = linear(argb shr 16 and 0xFF)
    val g = linear(argb shr 8 and 0xFF)
    val b = linear(argb and 0xFF)
    val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
    if (luminance <= MAX_ISLAND_BACKGROUND_LUMINANCE) return argb
    val k = MAX_ISLAND_BACKGROUND_LUMINANCE / luminance
    return (argb and 0xFF000000.toInt()) or (encode(r * k) shl 16) or (encode(g * k) shl 8) or encode(b * k)
}
