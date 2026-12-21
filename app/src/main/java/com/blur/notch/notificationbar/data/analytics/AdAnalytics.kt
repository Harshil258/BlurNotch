package com.blur.notch.notificationbar.data.analytics

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.blur.notch.notificationbar.BuildConfig
import com.blur.notch.notificationbar.data.premium.AdFormat
import com.blur.notch.notificationbar.data.premium.FullscreenAdPolicy
import com.google.android.libraries.ads.mobile.sdk.common.AdValue
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import java.util.concurrent.ConcurrentHashMap

/** Why a due full-screen/rewarded opportunity did not become an impression. */
enum class AdSkipReason {
    CAP_DAILY, COOLDOWN, FIRST_SESSION, NOT_READY, CONSENT, AD_FREE, BLOCKED_SCREEN, DEMO_RUNNING, FLAG_OFF, PAYWALL_COOLDOWN;

    val wireName: String get() = name.lowercase()
}

/**
 * The only place ad code logs analytics: a per-placement success funnel to Firebase
 * (dictionary in docs/ADS_MONETIZATION.md). Debug builds echo each event to `adb logcat -s AdAnalytics`.
 */
object AdAnalytics {
    private const val TAG = "AdAnalytics"
    private const val ATTRIBUTION_WINDOW_MILLIS = 30L * 60L * 1000L

    @Volatile
    private var tracker: AnalyticsTracker? = null
    @Volatile
    private var revenueTracker: AdMobRevenueTracker? = null
    @Volatile
    private var prefs: SharedPreferences? = null
    @Volatile
    var entitlementTier: String = "free"

    private val requestedAt = ConcurrentHashMap<String, Long>()
    private val shownAt = ConcurrentHashMap<String, Long>()
    @Volatile
    private var lastFullscreenPlacement: String? = null
    @Volatile
    private var lastFullscreenAt = 0L
    @Volatile
    private var seenBucket: String? = null

    @Synchronized
    fun init(context: Context) {
        if (tracker != null) return
        val firebase = FirebaseAnalyticsTracker(context.applicationContext)
        tracker = firebase
        revenueTracker = AdMobRevenueTracker(firebase)
        prefs = context.applicationContext.getSharedPreferences("ad_analytics", Context.MODE_PRIVATE)
    }

    fun request(format: AdFormat, placement: String, unitId: String) {
        requestedAt[key(format, placement)] = System.currentTimeMillis()
        log(AnalyticsEventNames.AD_REQUEST, format, placement, unitId)
    }

    fun loaded(format: AdFormat, placement: String, unitId: String, responseInfo: ResponseInfo? = null) {
        val now = System.currentTimeMillis()
        val started = requestedAt.put(key(format, placement), now)
        log(
            AnalyticsEventNames.AD_LOADED, format, placement, unitId, responseInfo,
            started?.let { mapOf(AnalyticsParamNames.LATENCY_MS to now - it) }.orEmpty()
        )
    }

    fun failedLoad(format: AdFormat, placement: String, unitId: String, errorCode: String, errorMessage: String) =
        log(AnalyticsEventNames.AD_FAILED_LOAD, format, placement, unitId, extra = error(errorCode, errorMessage))

    fun showSkipped(format: AdFormat, placement: String, reason: AdSkipReason) =
        log(AnalyticsEventNames.AD_SHOW_SKIPPED, format, placement, extra = mapOf(AnalyticsParamNames.REASON to reason.wireName))

    fun shown(format: AdFormat, placement: String, unitId: String, responseInfo: ResponseInfo? = null) {
        val now = System.currentTimeMillis()
        if (format.isFullscreen) {
            shownAt[key(format, placement)] = now
            lastFullscreenPlacement = placement
            lastFullscreenAt = now
        }
        log(AnalyticsEventNames.AD_SHOWN, format, placement, unitId, responseInfo)
        countSeenToday(now)
    }

    fun click(format: AdFormat, placement: String, unitId: String) =
        log(AnalyticsEventNames.AD_CLICK, format, placement, unitId)

    fun dismissed(format: AdFormat, placement: String, unitId: String) {
        val started = shownAt.remove(key(format, placement))
        log(
            AnalyticsEventNames.AD_DISMISSED, format, placement, unitId,
            extra = started?.let { mapOf(AnalyticsParamNames.VISIBLE_MS to System.currentTimeMillis() - it) }.orEmpty()
        )
    }

    fun failedShow(format: AdFormat, placement: String, unitId: String, errorCode: String, errorMessage: String) =
        log(AnalyticsEventNames.AD_FAILED_SHOW, format, placement, unitId, extra = error(errorCode, errorMessage))

    fun rewardOfferViewed(format: AdFormat, placement: String) =
        log(AnalyticsEventNames.AD_REWARD_OFFER_VIEWED, format, placement)

    fun rewardStarted(format: AdFormat, placement: String) =
        log(AnalyticsEventNames.AD_REWARD_STARTED, format, placement)

    fun rewardEarned(format: AdFormat, placement: String, rewardType: String) =
        log(AnalyticsEventNames.AD_REWARD_EARNED, format, placement, extra = mapOf(AnalyticsParamNames.REWARD_TYPE to rewardType))

    fun rewardAbandoned(format: AdFormat, placement: String) =
        log(AnalyticsEventNames.AD_REWARD_ABANDONED, format, placement)

    fun slotCollapsed(format: AdFormat, placement: String) =
        log(AnalyticsEventNames.AD_SLOT_COLLAPSED, format, placement)

    /** Paid (GA4 `ad_impression` with value) stays separate from `ad_shown` so revenue is never double counted. */
    fun paid(value: AdValue, format: AdFormat, unitId: String, placement: String) {
        revenueTracker?.trackAdRevenue(value, format.wireName, unitId, placement)
    }

    /** Added to paywall/purchase events when a full-screen ad was seen in the last 30 minutes. */
    fun attributionParams(nowMillis: Long = System.currentTimeMillis()): Map<String, Any> {
        val placement = lastFullscreenPlacement ?: return emptyMap()
        val age = nowMillis - lastFullscreenAt
        if (age < 0 || age > ATTRIBUTION_WINDOW_MILLIS) return emptyMap()
        return mapOf(
            AnalyticsParamNames.LAST_AD_PLACEMENT to placement,
            AnalyticsParamNames.MINUTES_SINCE_AD to age / 60_000L
        )
    }

    fun seenTodayBucket(count: Int): String = when {
        count <= 0 -> "0"
        count <= 3 -> "1-3"
        count <= 10 -> "4-10"
        else -> "10+"
    }

    private fun countSeenToday(nowMillis: Long) {
        val store = prefs ?: return
        val today = FullscreenAdPolicy.localDay(nowMillis)
        val count = (if (store.getLong("day", -1L) == today) store.getInt("seen", 0) else 0) + 1
        store.edit().putLong("day", today).putInt("seen", count).apply()
        val bucket = seenTodayBucket(count)
        if (bucket != seenBucket) {
            seenBucket = bucket
            tracker?.setUserProperty(AnalyticsUserProperties.ADS_SEEN_TODAY, bucket)
        }
    }

    private fun error(code: String, message: String) = mapOf(
        AnalyticsParamNames.ERROR_CODE to code.take(40),
        AnalyticsParamNames.ERROR_MESSAGE to message.take(100)
    )

    private fun log(
        name: String,
        format: AdFormat,
        placement: String,
        unitId: String = "",
        responseInfo: ResponseInfo? = null,
        extra: Map<String, Any> = emptyMap()
    ) {
        val params = buildMap<String, Any> {
            put(AnalyticsParamNames.AD_FORMAT, format.wireName)
            put(AnalyticsParamNames.AD_PLACEMENT, placement.take(100))
            if (unitId.isNotBlank()) put(AnalyticsParamNames.AD_UNIT, unitId.takeLast(10))
            sourceName(responseInfo)?.let { put(AnalyticsParamNames.AD_SOURCE, it.take(100)) }
            put(AnalyticsParamNames.ENTITLEMENT_TIER, entitlementTier)
            putAll(extra)
        }
        tracker?.logEvent(name, params)
        if (BuildConfig.DEBUG) Log.d(TAG, "$name $params")
    }

    private fun sourceName(responseInfo: ResponseInfo?): String? =
        runCatching { responseInfo?.loadedAdSourceResponseInfo?.name }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun key(format: AdFormat, placement: String) = "${format.name}:$placement"

    private val AdFormat.isFullscreen: Boolean
        get() = this != AdFormat.BANNER && this != AdFormat.NATIVE

    private val AdFormat.wireName: String get() = name.lowercase()
}
